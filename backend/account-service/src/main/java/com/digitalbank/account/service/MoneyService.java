package com.digitalbank.account.service;

import com.digitalbank.account.dto.MoneyCommand;
import com.digitalbank.account.dto.MovementResult;
import com.digitalbank.account.entity.Account;
import com.digitalbank.account.entity.AccountStatus;
import com.digitalbank.account.entity.KycStatus;
import com.digitalbank.account.entity.MoneyMovement;
import com.digitalbank.account.entity.MovementType;
import com.digitalbank.account.exception.AccountNotFoundException;
import com.digitalbank.account.exception.MoneyMovementException;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.repository.KycApplicationRepository;
import com.digitalbank.account.repository.MoneyMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/** The only place where a balance changes. */
@Service
@RequiredArgsConstructor
public class MoneyService {

    private final AccountRepository accountRepository;
    private final MoneyMovementRepository movementRepository;
    private final KycApplicationRepository kycRepository;

    /** Both balances and the record are saved together, or not at all. */
    @Transactional
    public MovementResult move(MoneyCommand command) {
        checkRequest(command);

        // 1. Lock first. A second request with the same key waits here until the first one is finished.
        List<Account> locked = accountRepository.findAllForUpdate(
                Stream.of(command.fromAccount(), command.toAccount()).filter(Objects::nonNull).toList());
        Account from = findSender(command, locked);
        Account to = findReceiver(command, locked);

        // 2. Was this key already done? Then return the first result and move nothing.
        Optional<MoneyMovement> earlier = movementRepository.findByIdempotencyKey(command.idempotencyKey());
        if (earlier.isPresent()) {
            if (!isSameRequest(earlier.get(), command, from, to)) {
                throw MoneyMovementException.keyReused();
            }
            return MovementResult.from(earlier.get(), true);
        }

        // 3. All rules are checked before any balance changes.
        checkCanSend(from, command.amount());
        checkCanReceive(to);
        checkPan(command);

        // 4. Move the money and keep a record of it.
        if (from != null) {
            from.setBalance(from.getBalance().subtract(command.amount()));
        }
        if (to != null) {
            to.setBalance(to.getBalance().add(command.amount()));
        }
        return MovementResult.from(movementRepository.save(record(command, from, to)), false);
    }

    // ---------- private helpers ----------

    private void checkRequest(MoneyCommand command) {
        BigDecimal amount = command.amount();
        if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2) {
            throw MoneyMovementException.invalidAmount();
        }
        if (command.fromAccount() != null && command.fromAccount().equals(command.toAccount())) {
            throw MoneyMovementException.sameAccount();
        }
    }

    /** Money can only leave the customer's own account. */
    private Account findSender(MoneyCommand command, List<Account> locked) {
        if (command.fromAccount() == null) {
            return null;
        }
        return find(command.fromAccount(), locked)
                .filter(account -> account.getUserId().equals(command.userId()))
                .orElseThrow(AccountNotFoundException::new);
    }

    /** A deposit goes to the customer's own account; a transfer can go to anyone. */
    private Account findReceiver(MoneyCommand command, List<Account> locked) {
        if (command.toAccount() == null) {
            return null;
        }
        Optional<Account> account = find(command.toAccount(), locked);
        if (command.fromAccount() != null) {
            return account.orElseThrow(MoneyMovementException::receiverNotFound);
        }
        return account
                .filter(own -> own.getUserId().equals(command.userId()))
                .orElseThrow(AccountNotFoundException::new);
    }

    private Optional<Account> find(String accountNumber, List<Account> accounts) {
        return accounts.stream()
                .filter(account -> account.getAccountNumber().equals(accountNumber))
                .findFirst();
    }

    /** The minimum balance must stay in the account. */
    private void checkCanSend(Account from, BigDecimal amount) {
        if (from == null) {
            return;
        }
        if (from.getStatus() == AccountStatus.FROZEN) {
            throw MoneyMovementException.frozen();
        }
        if (from.getStatus() == AccountStatus.CLOSED) {
            throw MoneyMovementException.closed();
        }
        BigDecimal available = from.getBalance()
                .subtract(from.getAreaType().getMinimumBalance())
                .max(BigDecimal.ZERO);
        if (available.compareTo(amount) < 0) {
            throw MoneyMovementException.insufficientBalance(available);
        }
    }

    /** A frozen account can still receive money; only a closed one can't. */
    private void checkCanReceive(Account to) {
        if (to != null && to.getStatus() == AccountStatus.CLOSED) {
            throw MoneyMovementException.closed();
        }
    }

    /** transaction-service knows today's total and asks for this check; the PAN itself never leaves this service. */
    private void checkPan(MoneyCommand command) {
        if (command.type() != MovementType.DEPOSIT || !command.panRequired()) {
            return;
        }
        boolean panOnFile = kycRepository.findByUserIdInAndStatus(List.of(command.userId()), KycStatus.APPROVED)
                .stream()
                .anyMatch(kyc -> kyc.getPan() != null && !kyc.getPan().isBlank());
        if (!panOnFile) {
            throw MoneyMovementException.panRequired();
        }
    }

    private boolean isSameRequest(MoneyMovement earlier, MoneyCommand command, Account from, Account to) {
        return earlier.getType() == command.type()
                && earlier.getUserId().equals(command.userId())
                && earlier.getAmount().compareTo(command.amount()) == 0
                && Objects.equals(earlier.getFromAccountId(), idOf(from))
                && Objects.equals(earlier.getToAccountId(), idOf(to));
    }

    private MoneyMovement record(MoneyCommand command, Account from, Account to) {
        MoneyMovement movement = new MoneyMovement();
        movement.setIdempotencyKey(command.idempotencyKey());
        movement.setType(command.type());
        movement.setUserId(command.userId());
        movement.setAmount(command.amount());
        movement.setFromAccountId(idOf(from));
        movement.setToAccountId(idOf(to));
        movement.setFromBalanceAfter(from == null ? null : from.getBalance());
        movement.setToBalanceAfter(to == null ? null : to.getBalance());
        return movement;
    }

    private Long idOf(Account account) {
        return account == null ? null : account.getId();
    }
}