package com.taxi.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.taxi.entity.Role;
import com.taxi.entity.User;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User savedUser;

    @BeforeEach
    void setUp() {
        User user = User.builder()
            .email("test@example.com").password("hashed_pass")
            .fullName("Test User").phone("+79001234567")
            .role(Role.ROLE_USER).enabled(true).build();
        savedUser = userRepository.save(user);
    }

    @Test
    @DisplayName("findByEmail: returns user for existing email")
    void findByEmail_existingEmail_returnsUser() {
        Optional<User> result = userRepository.findByEmail("test@example.com");

        assertThat(result).isPresent();
        assertThat(result.get().getFullName()).isEqualTo("Test User");
        assertThat(result.get().getRole()).isEqualTo(Role.ROLE_USER);
    }

    @Test
    @DisplayName("findByEmail: returns empty for unknown email")
    void findByEmail_unknownEmail_returnsEmpty() {
        assertThat(userRepository.findByEmail("no@such.email")).isEmpty();
    }

    @Test
    @DisplayName("existsByEmail: returns true for existing email")
    void existsByEmail_existingEmail_returnsTrue() {
        assertThat(userRepository.existsByEmail("test@example.com")).isTrue();
    }

    @Test
    @DisplayName("existsByEmail: returns false for unknown email")
    void existsByEmail_unknownEmail_returnsFalse() {
        assertThat(userRepository.existsByEmail("unknown@test.com")).isFalse();
    }

    @Test
    @DisplayName("save: user gets auto-generated id and createdAt timestamp")
    void save_userGetsIdAndTimestamp() {
        assertThat(savedUser.getId()).isNotNull().isPositive();
        assertThat(savedUser.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("save: unique email constraint prevents duplicate")
    void save_duplicateEmail_throwsException() {
        User duplicate = User.builder()
            .email("test@example.com").password("other_pass")
            .fullName("Other User").phone("+79009999999")
            .role(Role.ROLE_USER).enabled(true).build();

        assertThatThrownBy(() -> userRepository.saveAndFlush(duplicate))
            .isInstanceOf(Exception.class);
    }
}
