package com.shivam.banking.service.impl;

import com.shivam.banking.dto.request.CreateAccountRequest;
import com.shivam.banking.dto.response.AccountResponse;
import com.shivam.banking.exception.BadRequestException;
import com.shivam.banking.exception.ForbiddenException;
import com.shivam.banking.exception.ResourceNotFoundException;
import com.shivam.banking.model.*;
import com.shivam.banking.repository.AccountRepository;
import com.shivam.banking.repository.UserRepository;
import com.shivam.banking.service.AccountService;
import com.shivam.banking.util.AccountNumberGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final AccountNumberGenerator accountNumberGenerator;

    @Override
    @Transactional
    @CacheEvict(value = "accounts", key = "#email")
    public AccountResponse createAccount(CreateAccountRequest request, String email) {
        User user = findUserByEmail(email);

        String accountNumber = accountNumberGenerator.generate();

        Account account = Account.builder()
                .accountNumber(accountNumber)
                .accountType(request.getAccountType())
                .currency(request.getCurrency())
                .status(AccountStatus.ACTIVE)
                .user(user)
                .build();

        accountRepository.save(account);
        log.info("Account created: {} for user: {}", accountNumber, email);
        return mapToResponse(account);
    }

    @Override
    @Cacheable(value = "accounts", key = "#accountNumber")
    public AccountResponse getAccountByNumber(String accountNumber, String email) {
        Account account = findAccountByNumber(accountNumber);
        verifyOwnership(account, email);
        return mapToResponse(account);
    }

    @Override
    @Cacheable(value = "accounts", key = "#email")
    public List<AccountResponse> getAccountsByUser(String email) {
        User user = findUserByEmail(email);
        return accountRepository.findActiveAccountsByUserId(user.getId())
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    @CacheEvict(value = "accounts", allEntries = true)
    public AccountResponse updateAccountStatus(String accountNumber, AccountStatus status, String adminEmail) {
        Account account = findAccountByNumber(accountNumber);
        account.setStatus(status);
        accountRepository.save(account);
        log.info("Account {} status updated to {} by admin {}", accountNumber, status, adminEmail);
        return mapToResponse(account);
    }

    @Override
    @Transactional
    @CacheEvict(value = "accounts", allEntries = true)
    public void closeAccount(String accountNumber, String email) {
        Account account = findAccountByNumber(accountNumber);
        verifyOwnership(account, email);

        if (account.getBalance().compareTo(java.math.BigDecimal.ZERO) != 0) {
            throw new BadRequestException("Cannot close account with non-zero balance. Current balance: " + account.getBalance());
        }

        account.setStatus(AccountStatus.CLOSED);
        accountRepository.save(account);
        log.info("Account {} closed by user {}", accountNumber, email);
    }

    private void verifyOwnership(Account account, String email) {
        if (!account.getUser().getEmail().equals(email)) {
            throw new ForbiddenException("Access denied to account: " + account.getAccountNumber());
        }
    }

    private Account findAccountByNumber(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account not found: " + accountNumber));
    }

    private User findUserByEmail(String email) {
        return userRepository.findActiveByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private AccountResponse mapToResponse(Account account) {
        return AccountResponse.builder()
                .id(account.getId())
                .accountNumber(account.getAccountNumber())
                .accountType(account.getAccountType())
                .balance(account.getBalance())
                .currency(account.getCurrency())
                .status(account.getStatus())
                .userId(account.getUser().getId())
                .createdAt(account.getCreatedAt())
                .build();
    }
}
