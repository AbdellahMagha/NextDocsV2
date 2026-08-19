package com.nextdocs.backend.auth.service;

import com.nextdocs.backend.auth.dto.LoginRequest;
import com.nextdocs.backend.auth.dto.LoginResponse;
import com.nextdocs.backend.auth.dto.RegisterRequest;

public interface AuthService {

    LoginResponse login(LoginRequest request);

    void register(RegisterRequest request);

}