package com.taxi.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
public class CreateOrderRequest {

    @NotBlank
    private String pickupAddress;
    @NotNull
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    private Double pickupLat;
    @NotNull
    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    private Double pickupLng;
    @NotBlank
    private String destinationAddress;
    @NotNull
    @DecimalMin("-90.0")
    @DecimalMax("90.0")
    private Double destinationLat;
    @NotNull
    @DecimalMin("-180.0")
    @DecimalMax("180.0")
    private Double destinationLng;
}
