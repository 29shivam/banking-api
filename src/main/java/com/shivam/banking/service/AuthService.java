package com.shivam.banking.service;

import com.shivam.banking.dto.request.LoginRequest;
import com.shivam.banking.dto.request.RefreshTokenRequest;
import com.shivam.banking.dto.request.RegisterRequest;
import com.shivam.banking.dto.response.AuthResponse;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse refreshToken(RefreshTokenRequest request);
    void logout(String token);
}
