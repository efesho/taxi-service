package com.taxi.service;

import com.taxi.dto.UserResponse;
import java.util.List;

public interface UserService {

    UserResponse getUser(Long id);

    List<UserResponse> getAllUsers();

    UserResponse toggleEnabled(Long userId, boolean enabled);
}
