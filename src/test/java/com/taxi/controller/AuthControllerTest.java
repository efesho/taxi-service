package com.taxi.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taxi.config.TestSecurityConfig;
import com.taxi.dto.AuthResponse;
import com.taxi.dto.LoginRequest;
import com.taxi.dto.RegisterDriverRequest;
import com.taxi.dto.RegisterUserRequest;
import com.taxi.exception.DuplicateResourceException;
import com.taxi.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import(TestSecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    private AuthResponse successResponse;

    @BeforeEach
    void setUp() {
        successResponse = AuthResponse.builder()
            .token("jwt.token").tokenType("Bearer")
            .role("ROLE_USER").userId(1L)
            .email("user@test.com").fullName("Test User").build();
    }

    @Test
    @DisplayName("POST /register: valid request returns 201 with token")
    void register_validRequest_returns201() throws Exception {
        RegisterUserRequest request = RegisterUserRequest.builder()
            .email("user@test.com").password("password123")
            .fullName("Test User").phone("+79001234567").build();
        when(authService.registerUser(any())).thenReturn(successResponse);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.token").value("jwt.token"))
            .andExpect(jsonPath("$.role").value("ROLE_USER"))
            .andExpect(jsonPath("$.email").value("user@test.com"));
    }

    @Test
    @DisplayName("POST /register: invalid email returns 400")
    void register_invalidEmail_returns400() throws Exception {
        RegisterUserRequest request = RegisterUserRequest.builder()
            .email("not-an-email").password("password123")
            .fullName("Test User").phone("+79001234567").build();

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /register: short password returns 400")
    void register_shortPassword_returns400() throws Exception {
        RegisterUserRequest request = RegisterUserRequest.builder()
            .email("user@test.com").password("short")
            .fullName("Test User").phone("+79001234567").build();

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /register: duplicate email returns 409")
    void register_duplicateEmail_returns409() throws Exception {
        RegisterUserRequest request = RegisterUserRequest.builder()
            .email("user@test.com").password("password123")
            .fullName("Test User").phone("+79001234567").build();
        when(authService.registerUser(any()))
            .thenThrow(new DuplicateResourceException("Email already registered"));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST /login: valid credentials return 200 with token")
    void login_validCredentials_returns200() throws Exception {
        LoginRequest request = LoginRequest.builder()
            .email("user@test.com").password("password123").build();
        when(authService.loginUser(any())).thenReturn(successResponse);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").value("jwt.token"))
            .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    @DisplayName("POST /login: wrong credentials return 401")
    void login_wrongCredentials_returns401() throws Exception {
        LoginRequest request = LoginRequest.builder()
            .email("user@test.com").password("wrongpass").build();
        when(authService.loginUser(any()))
            .thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("POST /login: missing email field returns 400")
    void login_missingEmail_returns400() throws Exception {
        String json = "{\"password\":\"password123\"}";

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
            .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /register/driver: valid request returns 201")
    void registerDriver_validRequest_returns201() throws Exception {
        RegisterDriverRequest request = RegisterDriverRequest.builder()
            .email("driver@test.com").password("password123")
            .fullName("Driver Name").phone("+79007654321")
            .licenseNumber("LIC001").carModel("Toyota").carPlate("A001BC").build();
        AuthResponse driverResponse = AuthResponse.builder()
            .token("driver.token").role("ROLE_DRIVER")
            .userId(2L).email("driver@test.com").fullName("Driver Name").build();
        when(authService.registerDriver(any())).thenReturn(driverResponse);

        mockMvc.perform(post("/api/auth/register/driver")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("ROLE_DRIVER"))
            .andExpect(jsonPath("$.token").value("driver.token"));
    }
}
