package com.shivam.banking.dto.response;

import com.shivam.banking.model.TransactionStatus;
import com.shivam.banking.model.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {
    private Long id;
    private String referenceNumber;
    private TransactionType transactionType;
    private BigDecimal amount;
    private String currency;
    private TransactionStatus status;
    private String description;
    private String sourceAccountNumber;
    private String targetAccountNumber;
    private LocalDateTime createdAt;
}
