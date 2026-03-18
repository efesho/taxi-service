package com.taxi.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.taxi.entity.Driver;
import com.taxi.entity.Order;
import com.taxi.entity.OrderStatus;
import com.taxi.entity.Role;
import com.taxi.entity.User;
import java.math.BigDecimal;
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
class OrderRepositoryTest {

    @Autowired
    private OrderRepository orderRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private DriverRepository driverRepository;

    private User passenger;
    private Driver driver;

    @BeforeEach
    void setUp() {
        passenger = userRepository.save(User.builder()
            .email("passenger@test.com").password("hash").fullName("Passenger")
            .phone("+79001234567").role(Role.ROLE_USER).enabled(true).build());

        driver = driverRepository.save(Driver.builder()
            .email("driver@test.com").password("hash").fullName("Driver")
            .phone("+79007654321").licenseNumber("LIC001")
            .carModel("Toyota").carPlate("A001BC")
            .role(Role.ROLE_DRIVER).available(true).enabled(true).build());

        Order pending = Order.builder().passenger(passenger)
            .pickupAddress("A").pickupLat(55.0).pickupLng(37.0)
            .destinationAddress("B").destinationLat(56.0).destinationLng(38.0)
            .status(OrderStatus.PENDING)
            .estimatedCost(new BigDecimal("5.00")).estimatedMinutes(10).build();

        Order completed = Order.builder().passenger(passenger).driver(driver)
            .pickupAddress("C").pickupLat(55.1).pickupLng(37.1)
            .destinationAddress("D").destinationLat(56.1).destinationLng(38.1)
            .status(OrderStatus.COMPLETED)
            .estimatedCost(new BigDecimal("8.00")).estimatedMinutes(15).build();

        orderRepository.saveAll(List.of(pending, completed));
    }

    @Test
    @DisplayName("findByPassengerIdOrderByCreatedAtDesc: returns orders for passenger")
    void findByPassengerId_returnsPassengerOrders() {
        List<Order> result = orderRepository.findByPassengerIdOrderByCreatedAtDesc(
            passenger.getId());

        assertThat(result).hasSize(2);
        result.forEach(o -> assertThat(o.getPassenger().getId()).isEqualTo(passenger.getId()));
    }

    @Test
    @DisplayName("findByDriverIdOrderByCreatedAtDesc: returns orders for driver")
    void findByDriverId_returnsDriverOrders() {
        List<Order> result = orderRepository.findByDriverIdOrderByCreatedAtDesc(driver.getId());

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    @DisplayName("findByStatusOrderByCreatedAtAsc: returns only PENDING orders")
    void findByStatus_pendingStatus_returnsPendingOrders() {
        List<Order> result = orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.PENDING);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("save: order gets auto-generated id and createdAt")
    void save_orderGetsIdAndTimestamp() {
        List<Order> all = orderRepository.findAll();
        all.forEach(o -> {
            assertThat(o.getId()).isNotNull();
            assertThat(o.getCreatedAt()).isNotNull();
        });
    }
}
