package com.awesomepizza.repository;

import com.awesomepizza.domain.Order;
import com.awesomepizza.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    Optional<Order> findByOrderCode(String orderCode);
    List<Order> findAllByOrderByCreatedAtAsc();
    List<Order> findAllByOrderStatusOrderByCreatedAtAsc(OrderStatus status);
    boolean existsByOrderStatus(OrderStatus status);
}
