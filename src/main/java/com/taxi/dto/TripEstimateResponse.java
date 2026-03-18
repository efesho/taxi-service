package com.taxi.dto;

import java.math.BigDecimal;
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
public class TripEstimateResponse {

    private Double distanceKm;
    private Integer estimatedMinutes;
    private BigDecimal estimatedCost;
}
