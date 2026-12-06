package com.awesomepizza.domain;

import com.awesomepizza.exception.InvalidOrderStateTransitionException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "order_code", nullable = false, unique = true, length = 16)
    private String orderCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false, length = 30)
    private OrderStatus orderStatus;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @Column(name = "customer_note", length = 256)
    private String customerNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;

    protected Order() {
    }

    public Order(List<OrderItem> orderItems, OrderStatus orderStatus, String orderCode, String customerNote) {
        Objects.requireNonNull(orderCode, "orderCode must not be null");
        if (orderItems == null || orderItems.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        orderItems.forEach(this::addItem);
        this.orderStatus = orderStatus != null ? orderStatus : OrderStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
        this.orderCode = orderCode;
        this.customerNote = customerNote;
    }

    public UUID getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getOrderCode() {
        return orderCode;
    }

    public void setOrderCode(String orderCode) {
        this.orderCode = orderCode;
    }

    public OrderStatus getOrderStatus() {
        return orderStatus;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public String getCustomerNote() {
        return customerNote;
    }

    public void setCustomerNote(String customerNote) {
        this.customerNote = customerNote;
    }

    public void addItem(OrderItem item) {
        Objects.requireNonNull(item, "Order item must not be null");
        items.add(item);
        item.setOrder(this);
    }

    public BigDecimal getTotalAmount() {
        return items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void transitionTo(OrderStatus next) {
        if (next == null) {
            throw new IllegalArgumentException("Next status must not be null.");
        }

        if (!this.orderStatus.canTransitionTo(next)) {
            throw new InvalidOrderStateTransitionException(
                    String.format("Invalid order state transition from: %s to: %s, orderCode: %s",
                            orderStatus, next, orderCode));

        }

        this.orderStatus = next;
        this.updatedAt = Instant.now();
    }
}
