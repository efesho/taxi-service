package com.taxi.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.taxi.TaxiServiceApplication;
import com.taxi.entity.Role;
import com.taxi.entity.User;
import com.taxi.repository.UserRepository;
import com.taxi.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(classes = TaxiServiceApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private JwtTokenProvider jwtTokenProvider;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private static String userToken;
    private static String adminToken;

    @BeforeEach
    void setUp() {
        // Create regular user
        if (userRepository.findByEmail("user@sectest.com").isEmpty()) {
            User user = User.builder()
                .email("user@sectest.com").password(passwordEncoder.encode("pass"))
                .fullName("User").phone("+70001111111")
                .role(Role.ROLE_USER).enabled(true).build();
            userRepository.save(user);
        }
        userToken = jwtTokenProvider.generateToken("user@sectest.com");

        // Create admin user
        if (userRepository.findByEmail("admin@sectest.com").isEmpty()) {
            User admin = User.builder()
                .email("admin@sectest.com").password(passwordEncoder.encode("pass"))
                .fullName("Admin").phone("+70002222222")
                .role(Role.ROLE_ADMIN).enabled(true).build();
            userRepository.save(admin);
        }
        adminToken = jwtTokenProvider.generateToken("admin@sectest.com");
    }

    @Test
    @DisplayName("GET /api/admin/users — no token → 401")
    void adminUsers_noToken_returns401() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
            .andDo(print())
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("GET /api/admin/users — ROLE_USER token → 403")
    void adminUsers_userToken_returns403() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + userToken))
            .andDo(print())
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /api/admin/users — ROLE_ADMIN token → 200")
    void adminUsers_adminToken_returns200() throws Exception {
        mockMvc.perform(get("/api/admin/users")
                .header("Authorization", "Bearer " + adminToken))
            .andDo(print())
            .andExpect(status().isOk());
    }
}
