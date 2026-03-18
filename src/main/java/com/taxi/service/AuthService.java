package com.taxi.service;

import com.taxi.dto.AuthResponse;
import com.taxi.dto.LoginRequest;
import com.taxi.dto.RegisterDriverRequest;
import com.taxi.dto.RegisterUserRequest;

public interface AuthService {

    AuthResponse registerUser(RegisterUserRequest request);

    AuthResponse registerDriver(RegisterDriverRequest request);

    AuthResponse loginUser(LoginRequest request);

    AuthResponse loginDriver(LoginRequest request);
}
