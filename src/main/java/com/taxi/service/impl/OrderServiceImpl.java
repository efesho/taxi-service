package com.taxi.service.impl;

import com.taxi.dto.CreateOrderRequest;
import com.taxi.dto.OrderResponse;
import com.taxi.dto.TripEstimateResponse;
import com.taxi.entity.Driver;
import com.taxi.entity.Order;
import com.taxi.entity.OrderStatus;
import com.taxi.entity.User;
import com.taxi.exception.InvalidOrderStatusException;
import com.taxi.exception.ResourceNotFoundException;
import com.taxi.repository.DriverRepository;
import com.taxi.repository.OrderRepository;
import com.taxi.repository.UserRepository;
import com.taxi.service.OrderService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double COST_PER_KM = 0.8;
    private static final double BASE_FARE = 2.0;
    private static final double AVG_SPEED_KMH = 40.0;

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final DriverRepository driverRepository;

    @Override
    public TripEstimateResponse estimateTrip(Double pickupLat, Double pickupLng,
        Double destLat, Double destLng) {
        double distance = haversineDistance(pickupLat, pickupLng, destLat, destLng);
        int minutes = (int) Math.ceil((distance / AVG_SPEED_KMH) * 60);
        BigDecimal cost = BigDecimal.valueOf(BASE_FARE + distance * COST_PER_KM)
            .setScale(2, RoundingMode.HALF_UP);
        return TripEstimateResponse.builder()
            .distanceKm(Math.round(distance * 100.0) / 100.0)
            .estimatedMinutes(minutes)
            .estimatedCost(cost)
            .build();
    }

    @Override
    @Transactional
    public OrderResponse createOrder(Long passengerId, CreateOrderRequest request) {
        User passenger = userRepository.findById(passengerId)
            .orElseThrow(() -> new ResourceNotFoundException("User", passengerId));
        TripEstimateResponse estimate = estimateTrip(
            request.getPickupLat(), request.getPickupLng(),
            request.getDestinationLat(), request.getDestinationLng());
        Order order = Order.builder()
            .passenger(passenger)
            .pickupAddress(request.getPickupAddress())
            .pickupLat(request.getPickupLat())
            .pickupLng(request.getPickupLng())
            .destinationAddress(request.getDestinationAddress())
            .destinationLat(request.getDestinationLat())
            .destinationLng(request.getDestinationLng())
            .status(OrderStatus.PENDING)
            .estimatedCost(estimate.getEstimatedCost())
            .estimatedMinutes(estimate.getEstimatedMinutes())
            .build();
        return toResponse(orderRepository.save(order));
    }

    @Override
    public OrderResponse getOrder(Long orderId, String requesterEmail) {
        Order order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        return toResponse(order);
    }

    @Override
    public List<OrderResponse> getPassengerOrders(Long passengerId) {
        return orderRepository.findByPassengerIdOrderByCreatedAtDesc(passengerId)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<OrderResponse> getDriverOrders(Long driverId) {
        return orderRepository.findByDriverIdOrderByCreatedAtDesc(driverId)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    public List<OrderResponse> getPendingOrders() {
        return orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.PENDING)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public OrderResponse acceptOrder(Long orderId, Long driverId) {
        Order order = getOrderOrThrow(orderId);
        Driver driver = getDriverOrThrow(driverId);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new InvalidOrderStatusException("Order is not in PENDING status");
        }
        order.setDriver(driver);
        order.setStatus(OrderStatus.ACCEPTED);
        order.setAcceptedAt(LocalDateTime.now());
        driver.setAvailable(false);
        driverRepository.save(driver);
        return toResponse(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderResponse startTrip(Long orderId, Long driverId) {
        Order order = getOrderOrThrow(orderId);
        validateDriverOwnsOrder(order, driverId);
        if (order.getStatus() != OrderStatus.ACCEPTED) {
            throw new InvalidOrderStatusException("Order must be in ACCEPTED status to start");
        }
        order.setStatus(OrderStatus.IN_PROGRESS);
        return toResponse(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderResponse completeOrder(Long orderId, Long driverId) {
        Order order = getOrderOrThrow(orderId);
        validateDriverOwnsOrder(order, driverId);
        if (order.getStatus() != OrderStatus.IN_PROGRESS) {
            throw new InvalidOrderStatusException("Order must be IN_PROGRESS to complete");
        }
        order.setStatus(OrderStatus.COMPLETED);
        order.setActualCost(order.getEstimatedCost());
        order.setCompletedAt(LocalDateTime.now());
        Driver driver = order.getDriver();
        driver.setAvailable(true);
        driverRepository.save(driver);
        return toResponse(orderRepository.save(order));
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(Long orderId, String requesterEmail) {
        Order order = getOrderOrThrow(orderId);
        if (order.getStatus() == OrderStatus.COMPLETED
            || order.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderStatusException(
                "Cannot cancel a " + order.getStatus() + " order");
        }
        if (order.getDriver() != null) {
            Driver driver = order.getDriver();
            driver.setAvailable(true);
            driverRepository.save(driver);
        }
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        return toResponse(orderRepository.save(order));
    }

    private Order getOrderOrThrow(Long id) {
        return orderRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Order", id));
    }

    private Driver getDriverOrThrow(Long id) {
        return driverRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Driver", id));
    }

    private void validateDriverOwnsOrder(Order order, Long driverId) {
        if (order.getDriver() == null || !order.getDriver().getId().equals(driverId)) {
            throw new InvalidOrderStatusException("Driver is not assigned to this order");
        }
    }

    double haversineDistance(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return EARTH_RADIUS_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private OrderResponse toResponse(Order order) {
        return OrderResponse.builder()
            .id(order.getId())
            .passengerId(order.getPassenger().getId())
            .passengerName(order.getPassenger().getFullName())
            .driverId(order.getDriver() != null ? order.getDriver().getId() : null)
            .driverName(order.getDriver() != null ? order.getDriver().getFullName() : null)
            .driverPhone(order.getDriver() != null ? order.getDriver().getPhone() : null)
            .pickupAddress(order.getPickupAddress())
            .pickupLat(order.getPickupLat())
            .pickupLng(order.getPickupLng())
            .destinationAddress(order.getDestinationAddress())
            .destinationLat(order.getDestinationLat())
            .destinationLng(order.getDestinationLng())
            .status(order.getStatus())
            .estimatedCost(order.getEstimatedCost())
            .estimatedMinutes(order.getEstimatedMinutes())
            .actualCost(order.getActualCost())
            .createdAt(order.getCreatedAt())
            .acceptedAt(order.getAcceptedAt())
            .completedAt(order.getCompletedAt())
            .cancelledAt(order.getCancelledAt())
            .build();
    }
}
