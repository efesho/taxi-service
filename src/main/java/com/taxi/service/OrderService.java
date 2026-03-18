package com.taxi.service;

import com.taxi.dto.CreateOrderRequest;
import com.taxi.dto.OrderResponse;
import com.taxi.dto.TripEstimateResponse;
import java.util.List;

public interface OrderService {

    TripEstimateResponse estimateTrip(Double pickupLat, Double pickupLng,
        Double destLat, Double destLng);

    OrderResponse createOrder(Long passengerId, CreateOrderRequest request);

    OrderResponse getOrder(Long orderId, String requesterEmail);

    List<OrderResponse> getPassengerOrders(Long passengerId);

    List<OrderResponse> getDriverOrders(Long driverId);

    List<OrderResponse> getPendingOrders();

    OrderResponse acceptOrder(Long orderId, Long driverId);

    OrderResponse startTrip(Long orderId, Long driverId);

    OrderResponse completeOrder(Long orderId, Long driverId);

    OrderResponse cancelOrder(Long orderId, String requesterEmail);
}
