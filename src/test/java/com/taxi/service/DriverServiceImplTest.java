package com.taxi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taxi.dto.DriverResponse;
import com.taxi.dto.UpdateDriverLocationRequest;
import com.taxi.entity.Driver;
import com.taxi.exception.ResourceNotFoundException;
import com.taxi.repository.DriverRepository;
import com.taxi.service.impl.DriverServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DriverServiceImplTest {

    @Mock
    private DriverRepository driverRepository;
    @InjectMocks
    private DriverServiceImpl driverService;

    private Driver driver;

    @BeforeEach
    void setUp() {
        driver = Driver.builder()
            .id(1L).email("driver@test.com").fullName("Test Driver")
            .phone("+79001234567").licenseNumber("LIC001")
            .carModel("Toyota Camry").carPlate("A123BC")
            .available(true).enabled(true).build();
    }

    @Test
    @DisplayName("getDriver: returns driver response for existing id")
    void getDriver_existingId_returnsResponse() {
        when(driverRepository.findById(1L)).thenReturn(Optional.of(driver));

        DriverResponse response = driverService.getDriver(1L);

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getEmail()).isEqualTo("driver@test.com");
        assertThat(response.getCarModel()).isEqualTo("Toyota Camry");
    }

    @Test
    @DisplayName("getDriver: throws ResourceNotFoundException for unknown id")
    void getDriver_unknownId_throwsException() {
        when(driverRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> driverService.getDriver(99L))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Driver");
    }

    @Test
    @DisplayName("getAllDrivers: returns full list")
    void getAllDrivers_returnsAllDrivers() {
        when(driverRepository.findAll()).thenReturn(List.of(driver));

        List<DriverResponse> result = driverService.getAllDrivers();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getLicenseNumber()).isEqualTo("LIC001");
    }

    @Test
    @DisplayName("getAvailableDrivers: returns only available and enabled drivers")
    void getAvailableDrivers_returnsOnlyAvailableAndEnabled() {
        when(driverRepository.findByAvailableTrueAndEnabledTrue()).thenReturn(List.of(driver));

        List<DriverResponse> result = driverService.getAvailableDrivers();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).isAvailable()).isTrue();
    }

    @Test
    @DisplayName("updateAvailability: sets availability flag and saves")
    void updateAvailability_setsFlag() {
        driver.setAvailable(true);
        when(driverRepository.findById(1L)).thenReturn(Optional.of(driver));
        when(driverRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DriverResponse response = driverService.updateAvailability(1L, false);

        assertThat(response.isAvailable()).isFalse();
        verify(driverRepository).save(driver);
    }

    @Test
    @DisplayName("updateLocation: saves new lat/lng coordinates")
    void updateLocation_savesNewCoordinates() {
        when(driverRepository.findById(1L)).thenReturn(Optional.of(driver));
        when(driverRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        UpdateDriverLocationRequest req = new UpdateDriverLocationRequest(55.75, 37.61);
        DriverResponse response = driverService.updateLocation(1L, req);

        assertThat(response.getCurrentLat()).isEqualTo(55.75);
        assertThat(response.getCurrentLng()).isEqualTo(37.61);
    }

    @Test
    @DisplayName("toggleEnabled: enables or disables driver")
    void toggleEnabled_changesEnabledFlag() {
        driver.setEnabled(true);
        when(driverRepository.findById(1L)).thenReturn(Optional.of(driver));
        when(driverRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        DriverResponse response = driverService.toggleEnabled(1L, false);

        assertThat(response.isEnabled()).isFalse();
    }

    @Test
    @DisplayName("toggleEnabled: throws when driver not found")
    void toggleEnabled_driverNotFound_throwsException() {
        when(driverRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> driverService.toggleEnabled(99L, false))
            .isInstanceOf(ResourceNotFoundException.class);
    }
}
