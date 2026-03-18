package com.taxi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.taxi.dto.CreateOrderRequest;
import com.taxi.dto.OrderResponse;
import com.taxi.dto.TripEstimateResponse;
import com.taxi.entity.Driver;
import com.taxi.entity.Order;
import com.taxi.entity.OrderStatus;
import com.taxi.entity.Role;
import com.taxi.entity.User;
import com.taxi.exception.InvalidOrderStatusException;
import com.taxi.exception.ResourceNotFoundException;
import com.taxi.repository.DriverRepository;
import com.taxi.repository.OrderRepository;
import com.taxi.repository.UserRepository;
import com.taxi.service.impl.OrderServiceImpl;
import java.math.BigDecimal;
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
class OrderServiceImplTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DriverRepository driverRepository;

    @InjectMocks
    private OrderServiceImpl orderService;

    private User passenger;
    private Driver driver;
    private Order pendingOrder;

    @BeforeEach
    void setUp() {
        passenger = User.builder()
            .id(1L).email("user@test.com").fullName("Test User")
            .phone("+79001234567").role(Role.ROLE_USER).enabled(true).build();

        driver = Driver.builder()
            .id(1L).email("driver@test.com").fullName("Test Driver")
            .phone("+79007654321").licenseNumber("LIC001")
            .carModel("Toyota Camry").carPlate("A123BC").available(true).enabled(true).build();

        pendingOrder = Order.builder()
            .id(1L).passenger(passenger)
            .pickupAddress("Pickup St 1").pickupLat(55.75).pickupLng(37.61)
            .destinationAddress("Dest Ave 2").destinationLat(55.76).destinationLng(37.62)
            .status(OrderStatus.PENDING)
            .estimatedCost(new BigDecimal("5.50")).estimatedMinutes(10)
            .build();
    }


    @Test
    @DisplayName("estimateTrip: should return non-zero distance and cost for different coordinates")
    void estimateTrip_differentCoords_returnsPositiveEstimate() {
        TripEstimateResponse result = orderService.estimateTrip(55.75, 37.61, 55.80, 37.70);

        assertThat(result.getDistanceKm()).isPositive();
        assertThat(result.getEstimatedMinutes()).isPositive();
        assertThat(result.getEstimatedCost()).isGreaterThan(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("estimateTrip: same coordinates should return near-zero distance")
    void estimateTrip_sameCoords_returnsNearZero() {
        TripEstimateResponse result = orderService.estimateTrip(55.75, 37.61, 55.75, 37.61);

        assertThat(result.getDistanceKm()).isLessThan(0.01);
    }

    @Test
    @DisplayName("estimateTrip: longer distance should produce higher cost")
    void estimateTrip_longerDistance_higherCost() {
        TripEstimateResponse short1 = orderService.estimateTrip(55.75, 37.61, 55.76, 37.62);
        TripEstimateResponse long1 = orderService.estimateTrip(55.75, 37.61, 55.95, 37.80);

        assertThat(long1.getEstimatedCost()).isGreaterThan(short1.getEstimatedCost());
        assertThat(long1.getEstimatedMinutes()).isGreaterThan(short1.getEstimatedMinutes());
    }

    @Test
    @DisplayName("estimateTrip: distance is symmetric — A→B equals B→A")
    void estimateTrip_distanceIsSymmetric() {
        TripEstimateResponse ab = orderService.estimateTrip(55.75, 37.61, 55.80, 37.70);
        TripEstimateResponse ba = orderService.estimateTrip(55.80, 37.70, 55.75, 37.61);

        assertThat(ab.getDistanceKm()).isCloseTo(ba.getDistanceKm(), within(0.001));
        assertThat(ab.getEstimatedCost()).isEqualByComparingTo(ba.getEstimatedCost());
    }


    @Test
    @DisplayName("createOrder: should persist and return order for valid passenger")
    void createOrder_validRequest_returnsOrderResponse() {
        CreateOrderRequest req = new CreateOrderRequest(
            "Pickup St 1", 55.75, 37.61, "Dest Ave 2", 55.76, 37.62);
        when(userRepository.findById(1L)).thenReturn(Optional.of(passenger));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(10L);
            return o;
        });

        OrderResponse response = orderService.createOrder(1L, req);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.getPassengerId()).isEqualTo(1L);
        assertThat(response.getEstimatedCost()).isNotNull();
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    @DisplayName("createOrder: should throw if passenger not found")
    void createOrder_passengerNotFound_throwsException() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.createOrder(99L,
            new CreateOrderRequest("A", 1.0, 1.0, "B", 2.0, 2.0)))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("User");
    }


    @Test
    @DisplayName("acceptOrder: PENDING order should become ACCEPTED and driver set as unavailable")
    void acceptOrder_pendingOrder_setsAcceptedAndDriverUnavailable() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(driverRepository.findById(1L)).thenReturn(Optional.of(driver));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.acceptOrder(1L, 1L);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.ACCEPTED);
        assertThat(response.getDriverId()).isEqualTo(1L);
        assertThat(driver.isAvailable()).isFalse();
        verify(driverRepository).save(driver);
    }

    @Test
    @DisplayName("acceptOrder: non-PENDING order throws InvalidOrderStatusException")
    void acceptOrder_notPendingOrder_throwsException() {
        pendingOrder.setStatus(OrderStatus.ACCEPTED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(driverRepository.findById(1L)).thenReturn(Optional.of(driver));

        assertThatThrownBy(() -> orderService.acceptOrder(1L, 1L))
            .isInstanceOf(InvalidOrderStatusException.class)
            .hasMessageContaining("PENDING");
    }

    @Test
    @DisplayName("acceptOrder: non-existent order throws ResourceNotFoundException")
    void acceptOrder_orderNotFound_throwsException() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.acceptOrder(99L, 1L))
            .isInstanceOf(ResourceNotFoundException.class);
    }


    @Test
    @DisplayName("startTrip: ACCEPTED order with correct driver transitions to IN_PROGRESS")
    void startTrip_acceptedOrder_transitionsToInProgress() {
        pendingOrder.setStatus(OrderStatus.ACCEPTED);
        pendingOrder.setDriver(driver);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.startTrip(1L, 1L);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.IN_PROGRESS);
    }

    @Test
    @DisplayName("startTrip: PENDING order throws exception")
    void startTrip_pendingOrder_throwsException() {
        pendingOrder.setDriver(driver);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> orderService.startTrip(1L, 1L))
            .isInstanceOf(InvalidOrderStatusException.class)
            .hasMessageContaining("ACCEPTED");
    }

    @Test
    @DisplayName("startTrip: wrong driver throws exception")
    void startTrip_wrongDriver_throwsException() {
        Driver otherDriver = Driver.builder().id(99L).build();
        pendingOrder.setStatus(OrderStatus.ACCEPTED);
        pendingOrder.setDriver(otherDriver);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> orderService.startTrip(1L, 1L))
            .isInstanceOf(InvalidOrderStatusException.class);
    }


    @Test
    @DisplayName("completeOrder: IN_PROGRESS order completes and driver becomes available")
    void completeOrder_inProgressOrder_completesAndFreesDriver() {
        pendingOrder.setStatus(OrderStatus.IN_PROGRESS);
        pendingOrder.setDriver(driver);
        driver.setAvailable(false);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.completeOrder(1L, 1L);

        assertThat(response.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(response.getActualCost()).isNotNull();
        assertThat(driver.isAvailable()).isTrue();
        verify(driverRepository).save(driver);
    }

    @Test
    @DisplayName("completeOrder: non IN_PROGRESS order throws exception")
    void completeOrder_wrongStatus_throwsException() {
        pendingOrder.setDriver(driver);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> orderService.completeOrder(1L, 1L))
            .isInstanceOf(InvalidOrderStatusException.class);
    }

    @Test
    @DisplayName("cancelOrder: PENDING order can be cancelled")
    void cancelOrder_pendingOrder_cancelledSuccessfully() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OrderResponse response = orderService.cancelOrder(1L, "user@test.com");

        assertThat(response.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(response.getCancelledAt()).isNotNull();
    }

    @Test
    @DisplayName("cancelOrder: cancelling frees the driver if assigned")
    void cancelOrder_withDriver_freesDriver() {
        pendingOrder.setStatus(OrderStatus.ACCEPTED);
        pendingOrder.setDriver(driver);
        driver.setAvailable(false);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        orderService.cancelOrder(1L, "user@test.com");

        assertThat(driver.isAvailable()).isTrue();
        verify(driverRepository).save(driver);
    }

    @Test
    @DisplayName("cancelOrder: already COMPLETED order throws exception")
    void cancelOrder_completedOrder_throwsException() {
        pendingOrder.setStatus(OrderStatus.COMPLETED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> orderService.cancelOrder(1L, "user@test.com"))
            .isInstanceOf(InvalidOrderStatusException.class)
            .hasMessageContaining("COMPLETED");
    }

    @Test
    @DisplayName("cancelOrder: already CANCELLED order throws exception")
    void cancelOrder_alreadyCancelled_throwsException() {
        pendingOrder.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> orderService.cancelOrder(1L, "user@test.com"))
            .isInstanceOf(InvalidOrderStatusException.class);
    }


    @Test
    @DisplayName("getPassengerOrders: returns mapped list of orders")
    void getPassengerOrders_returnsOrderedList() {
        when(orderRepository.findByPassengerIdOrderByCreatedAtDesc(1L))
            .thenReturn(List.of(pendingOrder));

        List<OrderResponse> result = orderService.getPassengerOrders(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPassengerId()).isEqualTo(1L);
    }


    @Test
    @DisplayName("getPendingOrders: returns only PENDING orders")
    void getPendingOrders_returnsPendingList() {
        when(orderRepository.findByStatusOrderByCreatedAtAsc(OrderStatus.PENDING))
            .thenReturn(List.of(pendingOrder));

        List<OrderResponse> result = orderService.getPendingOrders();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(OrderStatus.PENDING);
    }


    @Test
    @DisplayName("getDriverOrders: returns orders for given driver")
    void getDriverOrders_returnsDriverOrders() {
        pendingOrder.setDriver(driver);
        when(orderRepository.findByDriverIdOrderByCreatedAtDesc(1L))
            .thenReturn(List.of(pendingOrder));

        List<OrderResponse> result = orderService.getDriverOrders(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDriverId()).isEqualTo(1L);
    }


    @Test
    @DisplayName("getOrder: returns order response for existing id")
    void getOrder_existingId_returnsResponse() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        OrderResponse result = orderService.getOrder(1L, "user@test.com");

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    @DisplayName("getOrder: throws ResourceNotFoundException for unknown id")
    void getOrder_unknownId_throwsException() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.getOrder(99L, "user@test.com"))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Order");
    }


    @Test
    @DisplayName("completeOrder: wrong driver throws InvalidOrderStatusException")
    void completeOrder_wrongDriver_throwsException() {
        Driver otherDriver = Driver.builder().id(99L).build();
        pendingOrder.setStatus(OrderStatus.IN_PROGRESS);
        pendingOrder.setDriver(otherDriver);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(pendingOrder));

        assertThatThrownBy(() -> orderService.completeOrder(1L, 1L))
            .isInstanceOf(InvalidOrderStatusException.class)
            .hasMessageContaining("not assigned");
    }
}
