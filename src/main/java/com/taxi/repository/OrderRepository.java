package com.taxi.repository;

import com.taxi.entity.Order;
import com.taxi.entity.OrderStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByPassengerIdOrderByCreatedAtDesc(Long passengerId);

    List<Order> findByDriverIdOrderByCreatedAtDesc(Long driverId);

    List<Order> findByStatusOrderByCreatedAtAsc(OrderStatus status);

    List<Order> findByDriverIdAndStatus(Long driverId, OrderStatus status);
}
