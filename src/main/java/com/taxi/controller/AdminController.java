package com.taxi.controller;

import com.taxi.dto.AuthResponse;
import com.taxi.dto.DriverResponse;
import com.taxi.dto.OrderResponse;
import com.taxi.dto.RegisterAdminRequest;
import com.taxi.dto.UserResponse;
import com.taxi.entity.Role;
import com.taxi.repository.UserRepository;
import com.taxi.security.JwtTokenProvider;
import com.taxi.service.DriverService;
import com.taxi.service.OrderService;
import com.taxi.service.UserService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final DriverService driverService;
    private final OrderService orderService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @PatchMapping("/users/{id}/enable")
    public ResponseEntity<UserResponse> toggleUserEnabled(@PathVariable Long id,
        @RequestParam boolean enabled) {
        return ResponseEntity.ok(userService.toggleEnabled(id, enabled));
    }


    @GetMapping("/drivers")
    public ResponseEntity<List<DriverResponse>> getAllDrivers() {
        return ResponseEntity.ok(driverService.getAllDrivers());
    }

    @PatchMapping("/drivers/{id}/enable")
    public ResponseEntity<DriverResponse> toggleDriverEnabled(@PathVariable Long id,
        @RequestParam boolean enabled) {
        return ResponseEntity.ok(driverService.toggleEnabled(id, enabled));
    }


    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> getPendingOrders() {
        return ResponseEntity.ok(orderService.getPendingOrders());
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.getOrder(id, "admin"));
    }


    @PatchMapping("/users/{id}/promote")
    public ResponseEntity<UserResponse> promoteToAdmin(@PathVariable Long id) {
        return userRepository.findById(id).map(user -> {
            user.setRole(Role.ROLE_ADMIN);
            userRepository.save(user);
            return ResponseEntity.ok(userService.getUser(id));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/seed")
    public ResponseEntity<?> seedAdmin(@RequestBody RegisterAdminRequest request) {
        boolean adminExists = userRepository.findAll()
            .stream().anyMatch(u -> u.getRole() == Role.ROLE_ADMIN);
        if (adminExists) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new com.taxi.exception.ErrorResponse(
                    409, "Admin already exists", java.time.LocalDateTime.now(), null));
        }
        com.taxi.entity.User admin = com.taxi.entity.User.builder()
            .email(request.getEmail())
            .password(passwordEncoder.encode(request.getPassword()))
            .fullName(request.getFullName())
            .phone(request.getPhone())
            .role(Role.ROLE_ADMIN)
            .enabled(true)
            .build();
        admin = userRepository.save(admin);
        String token = jwtTokenProvider.generateToken(admin.getEmail());
        return ResponseEntity.status(HttpStatus.CREATED).body(
            AuthResponse.builder()
                .token(token).tokenType("Bearer")
                .role(Role.ROLE_ADMIN.name())
                .userId(admin.getId())
                .email(admin.getEmail())
                .fullName(admin.getFullName())
                .build());
    }
}
