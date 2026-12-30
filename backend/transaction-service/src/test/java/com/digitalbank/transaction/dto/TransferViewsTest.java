package com.digitalbank.transaction.dto;

import com.digitalbank.transaction.entity.BankTransaction;
import com.digitalbank.transaction.entity.TransactionStatus;
import com.digitalbank.transaction.entity.TransactionType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** The same transfer, seen by the sender and by the receiver. */
class TransferViewsTest {

    private static final Long RIYA = 3L;
    private static final Long AMIT = 2L;
    private static final String RIYA_ACCOUNT = "500100000003";
    private static final String AMIT_ACCOUNT = "500100000001";

    @Test
    void theSender_seesMoneyGoingOut() {
        HistoryItem row = HistoryItem.from(transfer(AMIT), RIYA, "");

        assertThat(row.description()).isEqualTo("Transfer to A*** P****");
        assertThat(row.amount()).isEqualByComparingTo("-500");
        assertThat(row.accountNumber()).isEqualTo(RIYA_ACCOUNT);
        assertThat(row.balanceAfter()).isEqualByComparingTo("4500");
    }

    @Test
    void theReceiver_seesMoneyComingIn() {
        HistoryItem row = HistoryItem.from(transfer(AMIT), AMIT, "");

        assertThat(row.description()).isEqualTo("Transfer from R*** S*****");
        assertThat(row.amount()).isEqualByComparingTo("500");
        assertThat(row.accountNumber()).isEqualTo(AMIT_ACCOUNT);
        assertThat(row.balanceAfter()).isEqualByComparingTo("700");
    }

    @Test
    void betweenOwnAccounts_itDependsOnTheAccountYouLookAt() {
        BankTransaction own = transfer(RIYA);

        assertThat(HistoryItem.from(own, RIYA, "").amount()).isEqualByComparingTo("-500");
        assertThat(HistoryItem.from(own, RIYA, RIYA_ACCOUNT).amount()).isEqualByComparingTo("-500");
        assertThat(HistoryItem.from(own, RIYA, AMIT_ACCOUNT).amount()).isEqualByComparingTo("500");
    }

    @Test
    void theReceiver_neverSeesTheSendersAccountOrBalance() {
        TransactionResponse details = TransactionResponse.received(transfer(AMIT));

        assertThat(details.accountNumber()).isEqualTo(AMIT_ACCOUNT);
        assertThat(details.balanceAfter()).isEqualByComparingTo("700");
        assertThat(details.message()).isEqualTo("₹500 was received from R*** S*****.");
        assertThat(details.toString()).doesNotContain(RIYA_ACCOUNT).doesNotContain("4500");
    }

    private BankTransaction transfer(Long receiverUserId) {
        BankTransaction transaction = new BankTransaction();
        transaction.setReference("TXN1");
        transaction.setType(TransactionType.TRANSFER);
        transaction.setStatus(TransactionStatus.SUCCESS);
        transaction.setUserId(RIYA);
        transaction.setReceiverUserId(receiverUserId);
        transaction.setFromAccount(RIYA_ACCOUNT);
        transaction.setToAccount(AMIT_ACCOUNT);
        transaction.setSenderName("R*** S*****");
        transaction.setReceiverName("A*** P****");
        transaction.setAmount(new BigDecimal("500"));
        transaction.setFromBalanceAfter(new BigDecimal("4500"));
        transaction.setToBalanceAfter(new BigDecimal("700"));
        return transaction;
    }
}