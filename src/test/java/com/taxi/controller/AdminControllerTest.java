package com.taxi.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.taxi.config.TestSecurityConfig;
import com.taxi.dto.DriverResponse;
import com.taxi.dto.OrderResponse;
import com.taxi.dto.UserResponse;
import com.taxi.entity.OrderStatus;
import com.taxi.security.CustomUserDetailsService;
import com.taxi.security.JwtTokenProvider;
import com.taxi.service.DriverService;
import com.taxi.service.OrderService;
import com.taxi.service.UserService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminController.class)
@Import(TestSecurityConfig.class)
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;
    @MockBean
    private DriverService driverService;
    @MockBean
    private OrderService orderService;

    @Test
    @WithMockUser(roles = {"USER"})
    @DisplayName("GET /admin/users: USER role gets 403")
    void getUsers_asUser_returns403() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"DRIVER"})
    @DisplayName("GET /admin/drivers: DRIVER role gets 403")
    void getDrivers_asDriver_returns403() throws Exception {
        mockMvc.perform(get("/api/admin/drivers"))
            .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("GET /admin/users: unauthenticated gets 401")
    void getUsers_unauthenticated_returns401() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("GET /admin/users: ADMIN sees all users")
    void getAllUsers_asAdmin_returns200() throws Exception {
        UserResponse user = UserResponse.builder()
            .id(1L).email("u@test.com").fullName("User").role("ROLE_USER").enabled(true).build();
        when(userService.getAllUsers()).thenReturn(List.of(user));

        mockMvc.perform(get("/api/admin/users"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].email").value("u@test.com"))
            .andExpect(jsonPath("$[0].role").value("ROLE_USER"));
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("GET /admin/drivers: ADMIN sees all drivers")
    void getAllDrivers_asAdmin_returns200() throws Exception {
        DriverResponse driver = DriverResponse.builder()
            .id(1L).email("d@test.com").fullName("Driver")
            .licenseNumber("LIC001").available(true).enabled(true).build();
        when(driverService.getAllDrivers()).thenReturn(List.of(driver));

        mockMvc.perform(get("/api/admin/drivers"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].licenseNumber").value("LIC001"));
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("PATCH /admin/users/{id}/enable: ADMIN toggles user enabled status")
    void toggleUserEnabled_asAdmin_returns200() throws Exception {
        UserResponse response = UserResponse.builder().id(1L).enabled(false).build();
        when(userService.toggleEnabled(1L, false)).thenReturn(response);

        mockMvc.perform(patch("/api/admin/users/1/enable")
                .param("enabled", "false"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("PATCH /admin/drivers/{id}/enable: ADMIN toggles driver enabled status")
    void toggleDriverEnabled_asAdmin_returns200() throws Exception {
        DriverResponse response = DriverResponse.builder().id(1L).enabled(false).build();
        when(driverService.toggleEnabled(1L, false)).thenReturn(response);

        mockMvc.perform(patch("/api/admin/drivers/1/enable")
                .param("enabled", "false"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("GET /admin/orders: ADMIN sees pending orders")
    void getPendingOrders_asAdmin_returns200() throws Exception {
        OrderResponse order = OrderResponse.builder()
            .id(1L).status(OrderStatus.PENDING)
            .estimatedCost(new BigDecimal("5.00")).build();
        when(orderService.getPendingOrders()).thenReturn(List.of(order));

        mockMvc.perform(get("/api/admin/orders"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("GET /admin/orders/{id}: ADMIN gets specific order")
    void getOrder_asAdmin_returns200() throws Exception {
        OrderResponse order = OrderResponse.builder()
            .id(5L).status(OrderStatus.PENDING).build();
        when(orderService.getOrder(5L, "admin")).thenReturn(order);

        mockMvc.perform(get("/api/admin/orders/5"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("PATCH /admin/users/{id}/enable: user not found returns 404")
    void toggleUserEnabled_notFound_returns404() throws Exception {
        when(userService.toggleEnabled(99L, false))
            .thenThrow(new com.taxi.exception.ResourceNotFoundException("User", 99L));

        mockMvc.perform(patch("/api/admin/users/99/enable")
                .param("enabled", "false"))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = {"ADMIN"})
    @DisplayName("PATCH /admin/drivers/{id}/enable: driver not found returns 404")
    void toggleDriverEnabled_notFound_returns404() throws Exception {
        when(driverService.toggleEnabled(99L, false))
            .thenThrow(new com.taxi.exception.ResourceNotFoundException("Driver", 99L));

        mockMvc.perform(patch("/api/admin/drivers/99/enable")
                .param("enabled", "false"))
            .andExpect(status().isNotFound());
    }
}
