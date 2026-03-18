package com.taxi.service.impl;

import com.taxi.dto.AuthResponse;
import com.taxi.dto.LoginRequest;
import com.taxi.dto.RegisterDriverRequest;
import com.taxi.dto.RegisterUserRequest;
import com.taxi.entity.Driver;
import com.taxi.entity.Role;
import com.taxi.entity.User;
import com.taxi.exception.DuplicateResourceException;
import com.taxi.repository.DriverRepository;
import com.taxi.repository.UserRepository;
import com.taxi.security.JwtTokenProvider;
import com.taxi.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final DriverRepository driverRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;

    @Override
    @Transactional
    public AuthResponse registerUser(RegisterUserRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }
        User user = User.builder()
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .fullName(request.getFullName())
            .phone(request.getPhone())
            .role(Role.ROLE_USER)
            .enabled(true)
            .build();
        user = userRepository.save(user);
        String token = tokenProvider.generateToken(user.getEmail());
        return AuthResponse.builder()
            .token(token)
            .tokenType("Bearer")
            .role(user.getRole().name())
            .userId(user.getId())
            .email(user.getEmail())
            .fullName(user.getFullName())
            .build();
    }

    @Override
    @Transactional
    public AuthResponse registerDriver(RegisterDriverRequest request) {
        if (driverRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }
        if (driverRepository.existsByLicenseNumber(request.getLicenseNumber())) {
            throw new DuplicateResourceException("License number already registered");
        }
        Driver driver = Driver.builder()
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .fullName(request.getFullName())
            .phone(request.getPhone())
            .licenseNumber(request.getLicenseNumber())
            .carModel(request.getCarModel())
            .carPlate(request.getCarPlate())
            .role(Role.ROLE_DRIVER)
            .available(false)
            .enabled(true)
            .build();
        driver = driverRepository.save(driver);
        String token = tokenProvider.generateToken(driver.getEmail());
        return AuthResponse.builder()
            .token(token)
            .tokenType("Bearer")
            .role(driver.getRole().name())
            .userId(driver.getId())
            .email(driver.getEmail())
            .fullName(driver.getFullName())
            .build();
    }

    @Override
    public AuthResponse loginUser(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        User user = userRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        String token = tokenProvider.generateToken(auth);
        return AuthResponse.builder()
            .token(token)
            .tokenType("Bearer")
            .role(user.getRole().name())
            .userId(user.getId())
            .email(user.getEmail())
            .fullName(user.getFullName())
            .build();
    }

    @Override
    public AuthResponse loginDriver(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));
        Driver driver = driverRepository.findByEmail(request.getEmail())
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        String token = tokenProvider.generateToken(auth);
        return AuthResponse.builder()
            .token(token)
            .tokenType("Bearer")
            .role(driver.getRole().name())
            .userId(driver.getId())
            .email(driver.getEmail())
            .fullName(driver.getFullName())
            .build();
    }
}
