package com.digitalbank.transaction.service;

import com.digitalbank.transaction.dto.HistoryFilter;
import com.digitalbank.transaction.dto.HistoryItem;
import com.digitalbank.transaction.dto.PageResponse;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.InvalidDateRangeException;
import com.digitalbank.transaction.exception.TransactionNotFoundException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoryServiceTest {

    private static final Long RIYA = 3L;
    private static final HistoryFilter NO_FILTER = new HistoryFilter(null, null, null, null);

    /** 10 AM on 30 December 2026 in India. */
    private static final Clock CLOCK =
            Clock.fixed(Instant.parse("2026-12-30T04:30:00Z"), ZoneId.of("Asia/Kolkata"));

    @Mock BankTransactionRepository repository;

    private HistoryService historyService;

    @BeforeEach
    void setUp() {
        historyService = new HistoryService(repository, CLOCK);
    }

    // ---------- filters ----------

    @Test
    void withoutFilters_showsTheLastYearNewestFirst() {
        found();

        historyService.search(RIYA, NO_FILTER, 0);

        verify(repository).search(RIYA, "", EnumSet.allOf(TransactionType.class),
                Instant.parse("2025-12-29T18:30:00Z"),      // midnight in India on 30 Dec 2025
                Instant.parse("2026-12-30T18:30:00Z"),      // the end of today in India
                PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
    }

    @Test
    void theToDate_isIncluded() {
        found();
        HistoryFilter filter = new HistoryFilter("500100000003", TransactionType.DEPOSIT,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 10));

        historyService.search(RIYA, filter, 0);

        verify(repository).search(eq(RIYA), eq("500100000003"), eq(EnumSet.of(TransactionType.DEPOSIT)),
                eq(Instant.parse("2026-11-30T18:30:00Z")),
                eq(Instant.parse("2026-12-10T18:30:00Z")), any());
    }

    @Test
    void fromAfterTo_isRefused() {
        HistoryFilter filter = new HistoryFilter(null, null,
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1));

        assertThatThrownBy(() -> historyService.search(RIYA, filter, 0))
                .isInstanceOf(InvalidDateRangeException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void olderThanOneYear_isRefused() {
        HistoryFilter filter = new HistoryFilter(null, null, LocalDate.of(2025, 12, 29), null);

        assertThatThrownBy(() -> historyService.search(RIYA, filter, 0))
                .isInstanceOf(InvalidDateRangeException.class)
                .hasMessageContaining("visit a branch");
        verifyNoInteractions(repository);
    }

    // ---------- rows ----------

    @Test
    void aDepositIsPlus_andAWithdrawalIsMinus() {
        found(transaction(TransactionType.DEPOSIT, "1000"), transaction(TransactionType.WITHDRAWAL, "500"));

        PageResponse<HistoryItem> page = historyService.search(RIYA, NO_FILTER, 0);

        assertThat(page.totalItems()).isEqualTo(2);
        HistoryItem deposit = page.items().get(0);
        assertThat(deposit.amount()).isEqualByComparingTo("1000");
        assertThat(deposit.description()).isEqualTo("App deposit");
        assertThat(deposit.accountNumber()).isEqualTo("500100000003");
        HistoryItem withdrawal = page.items().get(1);
        assertThat(withdrawal.amount()).isEqualByComparingTo("-500");
        assertThat(withdrawal.description()).isEqualTo("App withdrawal");
        assertThat(withdrawal.accountNumber()).isEqualTo("500100000003");
    }

    // ---------- one transaction ----------

    @Test
    void myOwnTransaction_canBeOpened() {
        when(repository.findByReferenceAndUserId("TXN1", RIYA))
                .thenReturn(Optional.of(transaction(TransactionType.DEPOSIT, "1000")));

        assertThat(historyService.getMine(RIYA, "TXN1").reference()).isEqualTo("TXN1");
    }

    @Test
    void someoneElsesTransaction_looksLikeNotFound() {
        when(repository.findByReferenceAndUserId("TXN9", RIYA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> historyService.getMine(RIYA, "TXN9"))
                .isInstanceOf(TransactionNotFoundException.class);
    }

    // ---------- helpers ----------

    private void found(BankTransaction... transactions) {
        when(repository.search(any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(transactions)));
    }

    private BankTransaction transaction(TransactionType type, String amount) {
        BankTransaction transaction = new BankTransaction();
        transaction.setReference("TXN1");
        transaction.setType(type);
        if (type == TransactionType.DEPOSIT) {
            transaction.setToAccount("500100000003");
        } else {
            transaction.setFromAccount("500100000003");
        }
        transaction.setAmount(new BigDecimal(amount));
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setCreatedAt(Instant.now(CLOCK));
        return transaction;
    }
}