package com.shivam.banking;

import com.shivam.banking.dto.request.TransactionRequest;
import com.shivam.banking.dto.response.TransactionResponse;
import com.shivam.banking.exception.ForbiddenException;
import com.shivam.banking.exception.InsufficientFundsException;
import com.shivam.banking.model.*;
import com.shivam.banking.repository.AccountRepository;
import com.shivam.banking.repository.TransactionRepository;
import com.shivam.banking.repository.UserRepository;
import com.shivam.banking.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private AccountRepository accountRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks
    private TransactionServiceImpl transactionService;

    private User user;
    private Account account;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L).email("user@bank.com").role(Role.CUSTOMER).isActive(true).build();

        account = Account.builder()
                .id(1L).accountNumber("BNK0000000001")
                .balance(new BigDecimal("1000.00"))
                .status(AccountStatus.ACTIVE)
                .currency("USD")
                .user(user)
                .build();
    }

    @Test
    @DisplayName("Should process DEPOSIT and increase balance")
    void processDeposit_success() {
        TransactionRequest request = new TransactionRequest();
        request.setTransactionType(TransactionType.DEPOSIT);
        request.setAmount(new BigDecimal("200.00"));
        request.setSourceAccountNumber("BNK0000000001");

        when(accountRepository.findByAccountNumber("BNK0000000001")).thenReturn(Optional.of(account));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = transactionService.processTransaction(request, "user@bank.com");

        assertThat(response.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(account.getBalance()).isEqualByComparingTo("1200.00");
    }

    @Test
    @DisplayName("Should throw InsufficientFundsException on overdraft")
    void processWithdrawal_insufficientFunds() {
        TransactionRequest request = new TransactionRequest();
        request.setTransactionType(TransactionType.WITHDRAWAL);
        request.setAmount(new BigDecimal("9999.00"));
        request.setSourceAccountNumber("BNK0000000001");

        when(accountRepository.findByAccountNumber("BNK0000000001")).thenReturn(Optional.of(account));
        when(transactionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() ->
                transactionService.processTransaction(request, "user@bank.com"))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    @DisplayName("Should throw ForbiddenException when user doesn't own account")
    void processTransaction_wrongOwner_throwsForbidden() {
        TransactionRequest request = new TransactionRequest();
        request.setTransactionType(TransactionType.DEPOSIT);
        request.setAmount(new BigDecimal("100.00"));
        request.setSourceAccountNumber("BNK0000000001");

        when(accountRepository.findByAccountNumber("BNK0000000001")).thenReturn(Optional.of(account));

        assertThatThrownBy(() ->
                transactionService.processTransaction(request, "other@bank.com"))
                .isInstanceOf(ForbiddenException.class);
    }
}
