package com.taxi.service.impl;

import com.taxi.dto.DriverResponse;
import com.taxi.dto.UpdateDriverLocationRequest;
import com.taxi.exception.ResourceNotFoundException;
import com.taxi.repository.DriverRepository;
import com.taxi.service.DriverService;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DriverServiceImpl implements DriverService {

    private final DriverRepository driverRepository;

    @Override
    public DriverResponse getDriver(Long id) {
        return driverRepository.findById(id)
            .map(this::toResponse)
            .orElseThrow(() -> new ResourceNotFoundException("Driver", id));
    }

    @Override
    public List<DriverResponse> getAllDrivers() {
        return driverRepository.findAll().stream().map(this::toResponse)
            .collect(Collectors.toList());
    }

    @Override
    public List<DriverResponse> getAvailableDrivers() {
        return driverRepository.findByAvailableTrueAndEnabledTrue()
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DriverResponse updateAvailability(Long driverId, boolean available) {
        return driverRepository.findById(driverId).map(driver -> {
            driver.setAvailable(available);
            return toResponse(driverRepository.save(driver));
        }).orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
    }

    @Override
    @Transactional
    public DriverResponse updateLocation(Long driverId, UpdateDriverLocationRequest request) {
        return driverRepository.findById(driverId).map(driver -> {
            driver.setCurrentLat(request.getLat());
            driver.setCurrentLng(request.getLng());
            return toResponse(driverRepository.save(driver));
        }).orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
    }

    @Override
    @Transactional
    public DriverResponse toggleEnabled(Long driverId, boolean enabled) {
        return driverRepository.findById(driverId).map(driver -> {
            driver.setEnabled(enabled);
            return toResponse(driverRepository.save(driver));
        }).orElseThrow(() -> new ResourceNotFoundException("Driver", driverId));
    }

    private DriverResponse toResponse(com.taxi.entity.Driver d) {
        return DriverResponse.builder()
            .id(d.getId())
            .email(d.getEmail())
            .fullName(d.getFullName())
            .phone(d.getPhone())
            .licenseNumber(d.getLicenseNumber())
            .carModel(d.getCarModel())
            .carPlate(d.getCarPlate())
            .available(d.isAvailable())
            .enabled(d.isEnabled())
            .currentLat(d.getCurrentLat())
            .currentLng(d.getCurrentLng())
            .createdAt(d.getCreatedAt())
            .build();
    }
}
