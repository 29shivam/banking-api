package com.shivam.banking.service;

import com.shivam.banking.dto.request.CreateAccountRequest;
import com.shivam.banking.dto.response.AccountResponse;
import com.shivam.banking.model.AccountStatus;

import java.util.List;

public interface AccountService {
    AccountResponse createAccount(CreateAccountRequest request, String email);
    AccountResponse getAccountByNumber(String accountNumber, String email);
    List<AccountResponse> getAccountsByUser(String email);
    AccountResponse updateAccountStatus(String accountNumber, AccountStatus status, String adminEmail);
    void closeAccount(String accountNumber, String email);
}
