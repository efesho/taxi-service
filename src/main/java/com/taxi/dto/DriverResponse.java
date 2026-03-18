package com.taxi.dto;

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
public class DriverResponse {

    private Long id;
    private String email;
    private String fullName;
    private String phone;
    private String licenseNumber;
    private String carModel;
    private String carPlate;
    private boolean available;
    private boolean enabled;
    private Double currentLat;
    private Double currentLng;
    private LocalDateTime createdAt;
}
