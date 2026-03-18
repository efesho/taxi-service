package com.taxi.service;

import com.taxi.dto.DriverResponse;
import com.taxi.dto.UpdateDriverLocationRequest;
import java.util.List;

public interface DriverService {

    DriverResponse getDriver(Long id);

    List<DriverResponse> getAllDrivers();

    List<DriverResponse> getAvailableDrivers();

    DriverResponse updateAvailability(Long driverId, boolean available);

    DriverResponse updateLocation(Long driverId, UpdateDriverLocationRequest request);

    DriverResponse toggleEnabled(Long driverId, boolean enabled);
}
