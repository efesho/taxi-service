package com.taxi.dto;

import com.taxi.entity.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderResponse {

    private Long id;
    private Long passengerId;
    private String passengerName;
    private Long driverId;
    private String driverName;
    private String driverPhone;
    private String pickupAddress;
    private Double pickupLat;
    private Double pickupLng;
    private String destinationAddress;
    private Double destinationLat;
    private Double destinationLng;
    private OrderStatus status;
    private BigDecimal estimatedCost;
    private Integer estimatedMinutes;
    private BigDecimal actualCost;
    private LocalDateTime createdAt;
    private LocalDateTime acceptedAt;
    private LocalDateTime completedAt;
    private LocalDateTime cancelledAt;
}
