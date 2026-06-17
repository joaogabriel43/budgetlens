package com.budgetlens.application.service;

import com.budgetlens.application.dto.AuthResponse;
import com.budgetlens.application.dto.LoginRequest;
import com.budgetlens.application.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);
}
