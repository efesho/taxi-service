package com.taxi.controller;

import com.taxi.dto.CreateOrderRequest;
import com.taxi.dto.OrderResponse;
import com.taxi.dto.TripEstimateResponse;
import com.taxi.repository.DriverRepository;
import com.taxi.repository.UserRepository;
import com.taxi.service.OrderService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final UserRepository userRepository;
    private final DriverRepository driverRepository;

    @GetMapping("/estimate")
    public ResponseEntity<TripEstimateResponse> estimate(
        @RequestParam Double pickupLat,
        @RequestParam Double pickupLng,
        @RequestParam Double destLat,
        @RequestParam Double destLng) {
        return ResponseEntity.ok(orderService.estimateTrip(pickupLat, pickupLng, destLat, destLng));
    }

    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<OrderResponse> createOrder(
        @AuthenticationPrincipal UserDetails userDetails,
        @Valid @RequestBody CreateOrderRequest request) {
        Long userId = userRepository.findByEmail(userDetails.getUsername())
            .orElseThrow().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(orderService.createOrder(userId, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrder(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(orderService.getOrder(id, userDetails.getUsername()));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<List<OrderResponse>> getMyOrders(
        @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = userRepository.findByEmail(userDetails.getUsername()).orElseThrow().getId();
        return ResponseEntity.ok(orderService.getPassengerOrders(userId));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('DRIVER', 'ADMIN')")
    public ResponseEntity<List<OrderResponse>> getPendingOrders() {
        return ResponseEntity.ok(orderService.getPendingOrders());
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<OrderResponse> acceptOrder(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails) {
        Long driverId = driverRepository.findByEmail(userDetails.getUsername()).orElseThrow()
            .getId();
        return ResponseEntity.ok(orderService.acceptOrder(id, driverId));
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<OrderResponse> startTrip(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails) {
        Long driverId = driverRepository.findByEmail(userDetails.getUsername()).orElseThrow()
            .getId();
        return ResponseEntity.ok(orderService.startTrip(id, driverId));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<OrderResponse> completeOrder(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails) {
        Long driverId = driverRepository.findByEmail(userDetails.getUsername()).orElseThrow()
            .getId();
        return ResponseEntity.ok(orderService.completeOrder(id, driverId));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
        @PathVariable Long id,
        @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(orderService.cancelOrder(id, userDetails.getUsername()));
    }
}
