package com.taxi.service.impl;

import com.taxi.dto.UserResponse;
import com.taxi.exception.ResourceNotFoundException;
import com.taxi.repository.UserRepository;
import com.taxi.service.UserService;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Override
    public UserResponse getUser(Long id) {
        return userRepository.findById(id)
            .map(this::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    @Override
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public UserResponse toggleEnabled(Long userId, boolean enabled) {
        return userRepository.findById(userId).map(user -> {
            user.setEnabled(enabled);
            return toResponse(userRepository.save(user));
        }).orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }

    private UserResponse toResponse(com.taxi.entity.User u) {
        return UserResponse.builder()
            .id(u.getId())
            .email(u.getEmail())
            .fullName(u.getFullName())
            .phone(u.getPhone())
            .role(u.getRole().name())
            .enabled(u.isEnabled())
            .createdAt(u.getCreatedAt())
            .build();
    }
}
