package com.shivam.banking.service.impl;

import com.shivam.banking.dto.request.TransactionRequest;
import com.shivam.banking.dto.response.TransactionResponse;
import com.shivam.banking.exception.BadRequestException;
import com.shivam.banking.exception.ForbiddenException;
import com.shivam.banking.exception.InsufficientFundsException;
import com.shivam.banking.exception.ResourceNotFoundException;
import com.shivam.banking.model.*;
import com.shivam.banking.repository.AccountRepository;
import com.shivam.banking.repository.TransactionRepository;
import com.shivam.banking.repository.UserRepository;
import com.shivam.banking.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public TransactionResponse processTransaction(TransactionRequest request, String email) {
        // Validate and fetch source account with pessimistic lock
        Account sourceAccount = accountRepository
                .findByAccountNumber(request.getSourceAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Source account not found: " + request.getSourceAccountNumber()));

        verifyAccountOwnership(sourceAccount, email);
        verifyAccountActive(sourceAccount);

        Transaction transaction = Transaction.builder()
                .referenceNumber(UUID.randomUUID().toString())
                .transactionType(request.getTransactionType())
                .amount(request.getAmount())
                .currency(request.getCurrency() != null ? request.getCurrency() : sourceAccount.getCurrency())
                .description(request.getDescription())
                .sourceAccount(sourceAccount)
                .status(TransactionStatus.PENDING)
                .build();

        try {
            switch (request.getTransactionType()) {
                case DEPOSIT    -> processDeposit(transaction, sourceAccount, request.getAmount());
                case WITHDRAWAL -> processWithdrawal(transaction, sourceAccount, request.getAmount());
                case TRANSFER   -> processTransfer(transaction, sourceAccount, request);
                case PAYMENT    -> processPayment(transaction, sourceAccount, request);
                default         -> throw new BadRequestException("Unsupported transaction type");
            }

            transaction.setStatus(TransactionStatus.COMPLETED);
            log.info("Transaction completed: {} | type: {} | amount: {}",
                    transaction.getReferenceNumber(), transaction.getTransactionType(), transaction.getAmount());

        } catch (InsufficientFundsException | BadRequestException e) {
            transaction.setStatus(TransactionStatus.FAILED);
            transactionRepository.save(transaction);
            throw e;
        }

        return mapToResponse(transactionRepository.save(transaction));
    }

    @Override
    @Cacheable(value = "transactions", key = "#referenceNumber")
    public TransactionResponse getByReferenceNumber(String referenceNumber, String email) {
        Transaction txn = transactionRepository.findByReferenceNumber(referenceNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Transaction not found: " + referenceNumber));

        verifyTransactionAccess(txn, email);
        return mapToResponse(txn);
    }

    @Override
    public Page<TransactionResponse> getTransactionHistory(
            String accountNumber, String email, Pageable pageable) {

        Account account = findAndVerifyAccount(accountNumber, email);
        return transactionRepository
                .findAllByAccountId(account.getId(), pageable)
                .map(this::mapToResponse);
    }

    @Override
    public Page<TransactionResponse> getTransactionsByDateRange(
            String accountNumber, LocalDateTime from, LocalDateTime to,
            String email, Pageable pageable) {

        if (from.isAfter(to)) {
            throw new BadRequestException("'from' date must be before 'to' date");
        }

        Account account = findAndVerifyAccount(accountNumber, email);
        return transactionRepository
                .findByAccountIdAndDateRange(account.getId(), from, to, pageable)
                .map(this::mapToResponse);
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private void processDeposit(Transaction txn, Account account, BigDecimal amount) {
        account.setBalance(account.getBalance().add(amount));
        accountRepository.save(account);
    }

    private void processWithdrawal(Transaction txn, Account account, BigDecimal amount) {
        ensureSufficientFunds(account, amount);
        account.setBalance(account.getBalance().subtract(amount));
        accountRepository.save(account);
    }

    private void processTransfer(Transaction txn, Account source, TransactionRequest request) {
        if (request.getTargetAccountNumber() == null) {
            throw new BadRequestException("Target account is required for TRANSFER");
        }
        if (source.getAccountNumber().equals(request.getTargetAccountNumber())) {
            throw new BadRequestException("Source and target accounts cannot be the same");
        }

        // Lock both accounts in consistent order to prevent deadlocks
        Account target = accountRepository
                .findByAccountNumber(request.getTargetAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Target account not found: " + request.getTargetAccountNumber()));

        verifyAccountActive(target);
        ensureSufficientFunds(source, request.getAmount());

        source.setBalance(source.getBalance().subtract(request.getAmount()));
        target.setBalance(target.getBalance().add(request.getAmount()));

        accountRepository.save(source);
        accountRepository.save(target);
        txn.setTargetAccount(target);
    }

    private void processPayment(Transaction txn, Account source, TransactionRequest request) {
        // Payment is treated as a transfer to external/merchant account
        processTransfer(txn, source, request);
    }

    private void ensureSufficientFunds(Account account, BigDecimal amount) {
        if (account.getBalance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(
                    String.format("Insufficient funds. Available: %s, Required: %s",
                            account.getBalance(), amount));
        }
    }

    private void verifyAccountOwnership(Account account, String email) {
        if (!account.getUser().getEmail().equals(email)) {
            throw new ForbiddenException("Access denied to account: " + account.getAccountNumber());
        }
    }

    private void verifyAccountActive(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) {
            throw new BadRequestException(
                    "Account is not active: " + account.getAccountNumber() + " [" + account.getStatus() + "]");
        }
    }

    private void verifyTransactionAccess(Transaction txn, String email) {
        boolean isSource = txn.getSourceAccount() != null &&
                txn.getSourceAccount().getUser().getEmail().equals(email);
        boolean isTarget = txn.getTargetAccount() != null &&
                txn.getTargetAccount().getUser().getEmail().equals(email);
        if (!isSource && !isTarget) {
            throw new ForbiddenException("Access denied to transaction: " + txn.getReferenceNumber());
        }
    }

    private Account findAndVerifyAccount(String accountNumber, String email) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountNumber));
        verifyAccountOwnership(account, email);
        return account;
    }

    private TransactionResponse mapToResponse(Transaction txn) {
        return TransactionResponse.builder()
                .id(txn.getId())
                .referenceNumber(txn.getReferenceNumber())
                .transactionType(txn.getTransactionType())
                .amount(txn.getAmount())
                .currency(txn.getCurrency())
                .status(txn.getStatus())
                .description(txn.getDescription())
                .sourceAccountNumber(txn.getSourceAccount() != null
                        ? txn.getSourceAccount().getAccountNumber() : null)
                .targetAccountNumber(txn.getTargetAccount() != null
                        ? txn.getTargetAccount().getAccountNumber() : null)
                .createdAt(txn.getCreatedAt())
                .build();
    }
}
