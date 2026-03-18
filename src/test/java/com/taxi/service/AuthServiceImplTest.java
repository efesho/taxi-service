package com.taxi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.taxi.service.impl.AuthServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private DriverRepository driverRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider tokenProvider;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterUserRequest userRequest;
    private RegisterDriverRequest driverRequest;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        userRequest = RegisterUserRequest.builder()
            .email("newuser@test.com").password("password123")
            .fullName("New User").phone("+79001234567").build();

        driverRequest = RegisterDriverRequest.builder()
            .email("newdriver@test.com").password("password123")
            .fullName("New Driver").phone("+79007654321")
            .licenseNumber("LIC123").carModel("Kia Rio").carPlate("B456CD").build();

        loginRequest = LoginRequest.builder()
            .email("user@test.com").password("password123").build();
    }


    @Test
    @DisplayName("registerUser: should register successfully and return JWT token")
    void registerUser_newEmail_returnsAuthResponse() {
        when(userRepository.existsByEmail(userRequest.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed_password");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        when(tokenProvider.generateToken(userRequest.getEmail())).thenReturn("jwt.token.here");

        AuthResponse response = authService.registerUser(userRequest);

        assertThat(response.getToken()).isEqualTo("jwt.token.here");
        assertThat(response.getEmail()).isEqualTo(userRequest.getEmail());
        assertThat(response.getRole()).isEqualTo(Role.ROLE_USER.name());
        assertThat(response.getUserId()).isEqualTo(1L);
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("registerUser: duplicate email throws DuplicateResourceException")
    void registerUser_duplicateEmail_throwsException() {
        when(userRepository.existsByEmail(userRequest.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> authService.registerUser(userRequest))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessageContaining(userRequest.getEmail());

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("registerUser: password must be encoded before saving")
    void registerUser_passwordIsEncoded() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("BCrypt$hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(2L);
            return u;
        });
        when(tokenProvider.generateToken(anyString())).thenReturn("token");

        authService.registerUser(userRequest);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPassword()).isEqualTo("BCrypt$hashed");
        assertThat(captor.getValue().getPassword()).doesNotContain("password123");
    }


    @Test
    @DisplayName("registerDriver: should register successfully with ROLE_DRIVER")
    void registerDriver_newEmailAndLicense_returnsAuthResponse() {
        when(driverRepository.existsByEmail(driverRequest.getEmail())).thenReturn(false);
        when(driverRepository.existsByLicenseNumber(driverRequest.getLicenseNumber())).thenReturn(
            false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");
        when(driverRepository.save(any(Driver.class))).thenAnswer(inv -> {
            Driver d = inv.getArgument(0);
            d.setId(5L);
            return d;
        });
        when(tokenProvider.generateToken(driverRequest.getEmail())).thenReturn("driver.jwt");

        AuthResponse response = authService.registerDriver(driverRequest);

        assertThat(response.getRole()).isEqualTo(Role.ROLE_DRIVER.name());
        assertThat(response.getToken()).isEqualTo("driver.jwt");
        assertThat(response.getUserId()).isEqualTo(5L);
    }

    @Test
    @DisplayName("registerDriver: duplicate email throws DuplicateResourceException")
    void registerDriver_duplicateEmail_throwsException() {
        when(driverRepository.existsByEmail(driverRequest.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> authService.registerDriver(driverRequest))
            .isInstanceOf(DuplicateResourceException.class);
        verify(driverRepository, never()).save(any());
    }

    @Test
    @DisplayName("registerDriver: duplicate license throws DuplicateResourceException")
    void registerDriver_duplicateLicense_throwsException() {
        when(driverRepository.existsByEmail(driverRequest.getEmail())).thenReturn(false);
        when(driverRepository.existsByLicenseNumber(driverRequest.getLicenseNumber())).thenReturn(
            true);

        assertThatThrownBy(() -> authService.registerDriver(driverRequest))
            .isInstanceOf(DuplicateResourceException.class)
            .hasMessageContaining("License");
    }


    @Test
    @DisplayName("loginUser: valid credentials return JWT token")
    void loginUser_validCredentials_returnsToken() {
        Authentication auth = mock(Authentication.class);
        User user = User.builder().id(1L).email("user@test.com")
            .fullName("Test User").role(Role.ROLE_USER).build();
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(tokenProvider.generateToken(auth)).thenReturn("login.token");

        AuthResponse response = authService.loginUser(loginRequest);

        assertThat(response.getToken()).isEqualTo("login.token");
        assertThat(response.getEmail()).isEqualTo("user@test.com");
        assertThat(response.getRole()).isEqualTo(Role.ROLE_USER.name());
    }

    @Test
    @DisplayName("loginUser: bad credentials throw BadCredentialsException")
    void loginUser_badCredentials_throwsException() {
        when(authenticationManager.authenticate(any()))
            .thenThrow(new BadCredentialsException("bad credentials"));

        assertThatThrownBy(() -> authService.loginUser(loginRequest))
            .isInstanceOf(BadCredentialsException.class);
    }


    @Test
    @DisplayName("loginDriver: valid credentials return JWT with ROLE_DRIVER")
    void loginDriver_validCredentials_returnsToken() {
        Authentication auth = mock(Authentication.class);
        Driver driver = Driver.builder().id(2L).email("driver@test.com")
            .fullName("Test Driver").role(Role.ROLE_DRIVER).build();
        LoginRequest driverLogin = LoginRequest.builder()
            .email("driver@test.com").password("pass").build();
        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(driverRepository.findByEmail("driver@test.com")).thenReturn(Optional.of(driver));
        when(tokenProvider.generateToken(auth)).thenReturn("driver.login.token");

        AuthResponse response = authService.loginDriver(driverLogin);

        assertThat(response.getRole()).isEqualTo(Role.ROLE_DRIVER.name());
        assertThat(response.getToken()).isEqualTo("driver.login.token");
    }
}
