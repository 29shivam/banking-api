package com.shivam.banking.util;

import com.shivam.banking.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
@RequiredArgsConstructor
public class AccountNumberGenerator {

    private static final String PREFIX = "BNK";
    private static final SecureRandom RANDOM = new SecureRandom();
    private final AccountRepository accountRepository;

    /**
     * Generates a unique account number in format: BNK-XXXXXXXXXX
     * Retries if collision detected (extremely rare in practice).
     */
    public String generate() {
        String accountNumber;
        int attempts = 0;
        do {
            accountNumber = PREFIX + String.format("%010d", Math.abs(RANDOM.nextLong() % 10_000_000_000L));
            if (++attempts > 5) {
                throw new IllegalStateException("Failed to generate unique account number after 5 attempts");
            }
        } while (accountRepository.existsByAccountNumber(accountNumber));

        return accountNumber;
    }
}
