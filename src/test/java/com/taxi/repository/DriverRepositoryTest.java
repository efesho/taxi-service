package com.taxi.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.taxi.entity.Driver;
import com.taxi.entity.Role;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
class DriverRepositoryTest {

    @Autowired
    private DriverRepository driverRepository;

    @BeforeEach
    void setUp() {
        Driver available = Driver.builder()
            .email("available@driver.com").password("hash")
            .fullName("Available Driver").phone("+79001111111")
            .licenseNumber("LIC001").carModel("Toyota").carPlate("A001BC")
            .role(Role.ROLE_DRIVER).available(true).enabled(true).build();

        Driver unavailable = Driver.builder()
            .email("busy@driver.com").password("hash")
            .fullName("Busy Driver").phone("+79002222222")
            .licenseNumber("LIC002").carModel("Kia").carPlate("B002DE")
            .role(Role.ROLE_DRIVER).available(false).enabled(true).build();

        Driver disabled = Driver.builder()
            .email("disabled@driver.com").password("hash")
            .fullName("Disabled Driver").phone("+79003333333")
            .licenseNumber("LIC003").carModel("Lada").carPlate("C003FG")
            .role(Role.ROLE_DRIVER).available(true).enabled(false).build();

        driverRepository.saveAll(List.of(available, unavailable, disabled));
    }

    @Test
    @DisplayName("findByEmail: returns driver for existing email")
    void findByEmail_existingEmail_returnsDriver() {
        assertThat(driverRepository.findByEmail("available@driver.com")).isPresent();
    }

    @Test
    @DisplayName("existsByEmail: true for existing email")
    void existsByEmail_existingEmail_returnsTrue() {
        assertThat(driverRepository.existsByEmail("busy@driver.com")).isTrue();
    }

    @Test
    @DisplayName("existsByLicenseNumber: true for existing license")
    void existsByLicenseNumber_existingLicense_returnsTrue() {
        assertThat(driverRepository.existsByLicenseNumber("LIC001")).isTrue();
    }

    @Test
    @DisplayName("existsByLicenseNumber: false for unknown license")
    void existsByLicenseNumber_unknownLicense_returnsFalse() {
        assertThat(driverRepository.existsByLicenseNumber("LIC999")).isFalse();
    }

    @Test
    @DisplayName("findByAvailableTrueAndEnabledTrue: returns only available and enabled")
    void findByAvailableTrueAndEnabledTrue_returnsCorrectSubset() {
        List<Driver> result = driverRepository.findByAvailableTrueAndEnabledTrue();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getEmail()).isEqualTo("available@driver.com");
        assertThat(result.get(0).isAvailable()).isTrue();
        assertThat(result.get(0).isEnabled()).isTrue();
    }

    @Test
    @DisplayName("save: driver gets auto-generated id and createdAt")
    void save_driverGetsIdAndTimestamp() {
        Driver d = driverRepository.findByEmail("available@driver.com").get();
        assertThat(d.getId()).isNotNull();
        assertThat(d.getCreatedAt()).isNotNull();
    }
}
