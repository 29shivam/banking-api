package com.shivam.banking.service;

import com.shivam.banking.dto.request.TransactionRequest;
import com.shivam.banking.dto.response.TransactionResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

public interface TransactionService {
    TransactionResponse processTransaction(TransactionRequest request, String email);
    TransactionResponse getByReferenceNumber(String referenceNumber, String email);
    Page<TransactionResponse> getTransactionHistory(String accountNumber, String email, Pageable pageable);
    Page<TransactionResponse> getTransactionsByDateRange(
            String accountNumber, LocalDateTime from, LocalDateTime to, String email, Pageable pageable);
}
