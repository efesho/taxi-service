package com.taxi.controller;

import com.taxi.dto.DriverResponse;
import com.taxi.dto.UpdateDriverLocationRequest;
import com.taxi.repository.DriverRepository;
import com.taxi.service.DriverService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/drivers")
@RequiredArgsConstructor
public class DriverController {

    private final DriverService driverService;
    private final DriverRepository driverRepository;

    @GetMapping("/me")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<DriverResponse> getMyProfile(
        @AuthenticationPrincipal UserDetails userDetails) {
        Long driverId = driverRepository.findByEmail(userDetails.getUsername()).orElseThrow()
            .getId();
        return ResponseEntity.ok(driverService.getDriver(driverId));
    }

    @PatchMapping("/me/availability")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<DriverResponse> updateAvailability(
        @AuthenticationPrincipal UserDetails userDetails,
        @RequestParam boolean available) {
        Long driverId = driverRepository.findByEmail(userDetails.getUsername()).orElseThrow()
            .getId();
        return ResponseEntity.ok(driverService.updateAvailability(driverId, available));
    }

    @PatchMapping("/me/location")
    @PreAuthorize("hasRole('DRIVER')")
    public ResponseEntity<DriverResponse> updateLocation(
        @AuthenticationPrincipal UserDetails userDetails,
        @Valid @RequestBody UpdateDriverLocationRequest request) {
        Long driverId = driverRepository.findByEmail(userDetails.getUsername()).orElseThrow()
            .getId();
        return ResponseEntity.ok(driverService.updateLocation(driverId, request));
    }
}
