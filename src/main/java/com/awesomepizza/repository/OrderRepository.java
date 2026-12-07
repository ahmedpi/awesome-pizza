package com.awesomepizza.repository;

import com.awesomepizza.domain.Order;
import com.awesomepizza.domain.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrderRepository extends JpaRepository<Order, UUID> {
    Optional<Order> findByOrderCode(String orderCode);

    List<Order> findAllByOrderByCreatedAtAsc();

    List<Order> findAllByOrderStatusOrderByCreatedAtAsc(OrderStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.orderStatus IN :statuses ORDER BY o.id ASC")
    List<Order> findAllByOrderStatusInWithLock(@Param("statuses") Collection<OrderStatus> statuses);
}
