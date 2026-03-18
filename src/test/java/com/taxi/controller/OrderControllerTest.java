package com.taxi.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taxi.config.TestSecurityConfig;
import com.taxi.dto.CreateOrderRequest;
import com.taxi.dto.OrderResponse;
import com.taxi.dto.TripEstimateResponse;
import com.taxi.entity.Driver;
import com.taxi.entity.OrderStatus;
import com.taxi.entity.User;
import com.taxi.exception.InvalidOrderStatusException;
import com.taxi.exception.ResourceNotFoundException;
import com.taxi.repository.DriverRepository;
import com.taxi.repository.UserRepository;
import com.taxi.security.CustomUserDetailsService;
import com.taxi.security.JwtTokenProvider;
import com.taxi.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
@Import(TestSecurityConfig.class)
class OrderControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private OrderService orderService;
    @MockBean
    private UserRepository userRepository;
    @MockBean
    private DriverRepository driverRepository;
    @MockBean
    private JwtTokenProvider jwtTokenProvider;
    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private OrderResponse pendingOrderResponse;
    private TripEstimateResponse estimateResponse;

    @BeforeEach
    void setUp() {
        pendingOrderResponse = OrderResponse.builder()
            .id(1L).passengerId(1L).passengerName("Test User")
            .pickupAddress("Pickup St").pickupLat(55.75).pickupLng(37.61)
            .destinationAddress("Dest Ave").destinationLat(55.76).destinationLng(37.62)
            .status(OrderStatus.PENDING)
            .estimatedCost(new BigDecimal("5.50")).estimatedMinutes(10)
            .build();

        estimateResponse = TripEstimateResponse.builder()
            .distanceKm(3.5).estimatedMinutes(7)
            .estimatedCost(new BigDecimal("4.80")).build();
    }

    @Test
    @DisplayName("GET /estimate: returns estimate without authentication")
    void estimate_noAuth_returns200() throws Exception {
        when(orderService.estimateTrip(55.75, 37.61, 55.76, 37.62))
            .thenReturn(estimateResponse);

        mockMvc.perform(get("/api/orders/estimate")
                .param("pickupLat", "55.75").param("pickupLng", "37.61")
                .param("destLat", "55.76").param("destLng", "37.62"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.distanceKm").value(3.5))
            .andExpect(jsonPath("$.estimatedMinutes").value(7))
            .andExpect(jsonPath("$.estimatedCost").value(4.80));
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = {"USER"})
    @DisplayName("POST /orders: USER creates order returns 201")
    void createOrder_asUser_returns201() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
            "Pickup St", 55.75, 37.61, "Dest Ave", 55.76, 37.62);
        User user = User.builder().id(1L).email("user@test.com").build();
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(orderService.createOrder(eq(1L), any())).thenReturn(pendingOrderResponse);

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.estimatedCost").value(5.50));
    }

    @Test
    @DisplayName("POST /orders: unauthenticated returns 401")
    void createOrder_unauthenticated_returns401() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
            "Pickup St", 55.75, 37.61, "Dest Ave", 55.76, 37.62);

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "driver@test.com", roles = {"DRIVER"})
    @DisplayName("POST /orders: DRIVER role cannot create order (403)")
    void createOrder_asDriver_returns403() throws Exception {
        CreateOrderRequest request = new CreateOrderRequest(
            "Pickup St", 55.75, 37.61, "Dest Ave", 55.76, 37.62);

        mockMvc.perform(post("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"DRIVER"})
    @DisplayName("GET /orders/pending: DRIVER sees pending orders")
    void getPendingOrders_asDriver_returns200() throws Exception {
        when(orderService.getPendingOrders()).thenReturn(List.of(pendingOrderResponse));

        mockMvc.perform(get("/api/orders/pending"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    @Test
    @WithMockUser(roles = {"USER"})
    @DisplayName("GET /orders/pending: USER role gets 403")
    void getPendingOrders_asUser_returns403() throws Exception {
        mockMvc.perform(get("/api/orders/pending"))
            .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "driver@test.com", roles = {"DRIVER"})
    @DisplayName("POST /orders/{id}/accept: DRIVER accepts order")
    void acceptOrder_asDriver_returns200() throws Exception {
        OrderResponse accepted = OrderResponse.builder()
            .id(1L).status(OrderStatus.ACCEPTED)
            .driverId(1L).driverName("Driver").build();
        Driver driver = Driver.builder().id(1L).email("driver@test.com").build();
        when(driverRepository.findByEmail("driver@test.com")).thenReturn(Optional.of(driver));
        when(orderService.acceptOrder(1L, 1L)).thenReturn(accepted);

        mockMvc.perform(post("/api/orders/1/accept"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACCEPTED"))
            .andExpect(jsonPath("$.driverId").value(1));
    }

    @Test
    @WithMockUser(username = "driver@test.com", roles = {"DRIVER"})
    @DisplayName("POST /orders/{id}/accept: already accepted order returns 400")
    void acceptOrder_alreadyAccepted_returns400() throws Exception {
        Driver driver = Driver.builder().id(1L).email("driver@test.com").build();
        when(driverRepository.findByEmail("driver@test.com")).thenReturn(Optional.of(driver));
        when(orderService.acceptOrder(1L, 1L))
            .thenThrow(new InvalidOrderStatusException("Order is not in PENDING status"));

        mockMvc.perform(post("/api/orders/1/accept"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = {"USER"})
    @DisplayName("GET /orders/{id}: returns order for authenticated user")
    void getOrder_asUser_returns200() throws Exception {
        when(orderService.getOrder(1L, "user@test.com")).thenReturn(pendingOrderResponse);

        mockMvc.perform(get("/api/orders/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = {"USER"})
    @DisplayName("GET /orders/{id}: not found returns 404")
    void getOrder_notFound_returns404() throws Exception {
        when(orderService.getOrder(99L, "user@test.com"))
            .thenThrow(new ResourceNotFoundException("Order", 99L));

        mockMvc.perform(get("/api/orders/99"))
            .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = {"USER"})
    @DisplayName("POST /orders/{id}/cancel: USER cancels own pending order")
    void cancelOrder_asUser_returns200() throws Exception {
        OrderResponse cancelled = OrderResponse.builder()
            .id(1L).status(OrderStatus.CANCELLED).build();
        when(orderService.cancelOrder(1L, "user@test.com")).thenReturn(cancelled);

        mockMvc.perform(post("/api/orders/1/cancel"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = {"USER"})
    @DisplayName("GET /orders/my: USER sees own orders")
    void getMyOrders_asUser_returns200() throws Exception {
        User user = User.builder().id(1L).email("user@test.com").build();
        when(userRepository.findByEmail("user@test.com")).thenReturn(Optional.of(user));
        when(orderService.getPassengerOrders(1L)).thenReturn(List.of(pendingOrderResponse));

        mockMvc.perform(get("/api/orders/my"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].passengerId").value(1));
    }

    @Test
    @WithMockUser(username = "driver@test.com", roles = {"DRIVER"})
    @DisplayName("POST /orders/{id}/start: DRIVER starts trip")
    void startTrip_asDriver_returns200() throws Exception {
        OrderResponse inProgress = OrderResponse.builder()
            .id(1L).status(OrderStatus.IN_PROGRESS).driverId(1L).build();
        Driver driver = Driver.builder().id(1L).email("driver@test.com").build();
        when(driverRepository.findByEmail("driver@test.com")).thenReturn(Optional.of(driver));
        when(orderService.startTrip(1L, 1L)).thenReturn(inProgress);

        mockMvc.perform(post("/api/orders/1/start"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
    }

    @Test
    @WithMockUser(username = "user@test.com", roles = {"USER"})
    @DisplayName("POST /orders/{id}/cancel: COMPLETED order returns 400")
    void cancelOrder_completedOrder_returns400() throws Exception {
        when(orderService.cancelOrder(1L, "user@test.com"))
            .thenThrow(new com.taxi.exception.InvalidOrderStatusException(
                "Cannot cancel a COMPLETED order"));

        mockMvc.perform(post("/api/orders/1/cancel"))
            .andExpect(status().isBadRequest());
    }
}
