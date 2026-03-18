package com.taxi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taxi.dto.UserResponse;
import com.taxi.entity.Role;
import com.taxi.entity.User;
import com.taxi.exception.ResourceNotFoundException;
import com.taxi.repository.UserRepository;
import com.taxi.service.impl.UserServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private UserServiceImpl userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
            .id(1L).email("user@test.com").fullName("Test User")
            .phone("+79001234567").role(Role.ROLE_USER).enabled(true).build();
    }

    @Test
    @DisplayName("getUser: returns response for existing id")
    void getUser_existingId_returnsResponse() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponse response = userService.getUser(1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("user@test.com");
        assertThat(response.getRole()).isEqualTo("ROLE_USER");
    }

    @Test
    @DisplayName("getUser: throws ResourceNotFoundException for unknown id")
    void getUser_unknownId_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUser(99L))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("User");
    }

    @Test
    @DisplayName("getAllUsers: returns all users mapped to responses")
    void getAllUsers_returnsMappedList() {
        when(userRepository.findAll()).thenReturn(List.of(user));

        List<UserResponse> result = userService.getAllUsers();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEmail()).isEqualTo("user@test.com");
    }

    @Test
    @DisplayName("toggleEnabled: disables user and saves")
    void toggleEnabled_disablesUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = userService.toggleEnabled(1L, false);

        assertThat(response.isEnabled()).isFalse();
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("toggleEnabled: enables user and saves")
    void toggleEnabled_enablesUser() {
        user.setEnabled(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UserResponse response = userService.toggleEnabled(1L, true);

        assertThat(response.isEnabled()).isTrue();
    }

    @Test
    @DisplayName("toggleEnabled: throws ResourceNotFoundException when user not found")
    void toggleEnabled_userNotFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.toggleEnabled(99L, false))
            .isInstanceOf(ResourceNotFoundException.class);
    }
}
