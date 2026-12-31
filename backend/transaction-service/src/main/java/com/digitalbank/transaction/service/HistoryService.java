package com.digitalbank.transaction.service;

import com.digitalbank.transaction.dto.HistoryFilter;
import com.digitalbank.transaction.dto.HistoryItem;
import com.digitalbank.transaction.dto.PageResponse;
import com.digitalbank.transaction.dto.TransactionResponse;
import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionType;
import com.digitalbank.transaction.exception.InvalidDateRangeException;
import com.digitalbank.transaction.exception.TransactionNotFoundException;
import com.digitalbank.transaction.repository.BankTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class HistoryService {

    private static final int PAGE_SIZE = 10;

    /** The id decides when two transactions have the same time, so a row never appears on two pages. */
    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final BankTransactionRepository repository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<HistoryItem> search(Long userId, HistoryFilter filter, int page) {
        LocalDate today = LocalDate.now(clock);
        LocalDate oneYearAgo = today.minusYears(1);
        LocalDate from = filter.from() == null ? oneYearAgo : filter.from();
        LocalDate to = filter.to() == null ? today : filter.to();
        if (from.isBefore(oneYearAgo)) {
            throw InvalidDateRangeException.tooOld();
        }
        if (from.isAfter(to)) {
            throw InvalidDateRangeException.fromAfterTo();
        }

        Set<TransactionType> types = filter.type() == null
                ? EnumSet.allOf(TransactionType.class)
                : EnumSet.of(filter.type());
        String accountNumber = filter.accountNumber() == null ? "" : filter.accountNumber().trim();
        int safePage = Math.max(page, 0);

        // The whole "to" day is included, so we search until the start of the next day.
        Page<BankTransaction> found = repository.search(userId, accountNumber, types,
                startOf(from), startOf(to.plusDays(1)), PageRequest.of(safePage, PAGE_SIZE, NEWEST_FIRST));

        return new PageResponse<>(
                found.getContent().stream()
                        .map(transaction -> HistoryItem.from(transaction, userId, accountNumber))
                        .toList(),
                safePage, PAGE_SIZE, found.getTotalElements(), found.getTotalPages());
    }

    /** One the customer made, or one they received. Anyone else's looks exactly like "not found". */
    @Transactional(readOnly = true)
    public TransactionResponse getMine(Long userId, String reference) {
        return repository.findByReferenceAndUserId(reference, userId)
                .map(TransactionResponse::from)
                .or(() -> repository.findReceived(reference, userId).map(TransactionResponse::received))
                .orElseThrow(TransactionNotFoundException::new);
    }

    /** Midnight in India. */
    private Instant startOf(LocalDate day) {
        return day.atStartOfDay(clock.getZone()).toInstant();
    }
}