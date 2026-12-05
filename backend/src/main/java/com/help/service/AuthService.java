package com.help.service;

import com.help.dto.auth.LoginRequest;
import com.help.dto.auth.RegisterRequest;
import com.help.dto.auth.TokenResponse;
import com.help.dto.auth.UserSummary;

public interface AuthService {

    TokenResponse register(RegisterRequest request);

    TokenResponse login(LoginRequest request);

    TokenResponse refresh(String refreshToken);

    UserSummary currentUser();
}
