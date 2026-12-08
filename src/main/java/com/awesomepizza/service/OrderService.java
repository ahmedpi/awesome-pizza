package com.awesomepizza.service;

import com.awesomepizza.domain.Order;
import com.awesomepizza.domain.OrderItem;
import com.awesomepizza.domain.OrderStatus;
import com.awesomepizza.domain.Pizza;
import com.awesomepizza.dto.OrderItemRequest;
import com.awesomepizza.dto.OrderRequest;
import com.awesomepizza.dto.OrderResponse;
import com.awesomepizza.dto.UpdateOrderStatusRequest;
import com.awesomepizza.exception.AnotherOrderInPreparationException;
import com.awesomepizza.exception.OrderNotFoundException;
import com.awesomepizza.exception.PizzaNotFoundException;
import com.awesomepizza.exception.PizzaUnavailableException;
import com.awesomepizza.repository.OrderRepository;
import com.awesomepizza.repository.PizzaRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrderService {
    private static final String ORDER_CODE_PREFIX = "ORD-";
    private static final List<OrderStatus> LOCKABLE_STATUSES =
            List.of(OrderStatus.PENDING, OrderStatus.IN_PREPARATION);

    private final OrderRepository orderRepository;
    private final PizzaRepository pizzaRepository;

    public OrderService(OrderRepository orderRepository, PizzaRepository pizzaRepository) {
        this.orderRepository = orderRepository;
        this.pizzaRepository = pizzaRepository;
    }

    @Transactional
    public OrderResponse createOrder(OrderRequest orderRequest) {
        validateRequest(orderRequest);

        Set<UUID> uniqueIds = orderRequest.items().stream()
                .map(OrderItemRequest::pizzaId)
                .collect(Collectors.toSet());

        checkDuplicateRequestItems(orderRequest, uniqueIds);

        List<OrderItem> orderItems = prepareOrderItems(orderRequest, uniqueIds);

        String orderCode = generateOrderCode();
        Order order = new Order(orderItems, OrderStatus.PENDING, orderCode, orderRequest.customerNote());

        Order savedOrder = orderRepository.save(order);
        return OrderResponse.from(savedOrder);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getOrders(OrderStatus status) {
        List<Order> orders;

        if (status != null) {
            orders = orderRepository.findAllByOrderStatusOrderByCreatedAtAsc(status);
        } else {
            orders = orderRepository.findAllByOrderByCreatedAtAsc();
        }

        return orders.stream()
                .map(OrderResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrderByCode(String orderCode) {
        return orderRepository.findByOrderCode(normalizeOrderCode(orderCode))
                .map(OrderResponse::from)
                .orElseThrow(() -> new OrderNotFoundException("Order Not Found, orderCode: " + orderCode));
    }

    @Transactional
    public OrderResponse updateOrderStatus(String orderCode, UpdateOrderStatusRequest request) {
        OrderStatus nextStatus = request.status();
        String normalizedCode = normalizeOrderCode(orderCode);

        Order order = nextStatus == OrderStatus.IN_PREPARATION
                ? findAndLockOrderForPreparation(orderCode, normalizedCode)
                : findOrderOrThrow(orderCode, normalizedCode);

        order.transitionTo(nextStatus);

        Order savedOrder = orderRepository.save(order);
        return OrderResponse.from(savedOrder);
    }

    private Order findOrderOrThrow(String originalOrderCode, String normalizedCode) {
        return orderRepository.findByOrderCode(normalizedCode)
                .orElseThrow(() -> new OrderNotFoundException("Order Not Found, orderCode: " + originalOrderCode));
    }

    private Order findAndLockOrderForPreparation(String originalOrderCode, String normalizedOrderCode) {
        List<Order> activeAndPendingOrders = orderRepository.findAllByOrderStatusInWithLock(LOCKABLE_STATUSES);

        Order targetOrder = null;
        for (Order order : activeAndPendingOrders) {
            if (order.getOrderStatus() == OrderStatus.IN_PREPARATION) {
                throw new AnotherOrderInPreparationException("Another order is in preparation, orderCode: " + originalOrderCode);
            }
            if (normalizedOrderCode.equals(order.getOrderCode())) {
                targetOrder = order;
            }
        }

        return targetOrder != null
                ? targetOrder
                : findOrderOrThrow(originalOrderCode, normalizedOrderCode);
    }

    private List<OrderItem> prepareOrderItems(OrderRequest orderRequest, Set<UUID> uniqueIds) {
        Map<UUID, Pizza> pizzaMap = pizzaRepository.findAllById(uniqueIds)
                .stream()
                .collect(Collectors.toMap(Pizza::getId, pizza -> pizza));

        return orderRequest.items().stream()
                .map(item -> toOrderItem(item, pizzaMap))
                .toList();
    }

    private OrderItem toOrderItem(@NotNull @Valid OrderItemRequest item, Map<UUID, Pizza> pizzaMap) {
        Pizza pizza = pizzaMap.get(item.pizzaId());
        if (pizza == null) {
            throw new PizzaNotFoundException(String.format("Pizza not found, pizzaId: %s", item.pizzaId()));
        }

        if (!pizza.isAvailable()) {
            throw new PizzaUnavailableException(String.format("Pizza unavailable, pizzaId: %s", pizza.getId()));
        }

        return new OrderItem(pizza, item.quantity());
    }

    private String generateOrderCode() {
        return ORDER_CODE_PREFIX + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
    }

    private String normalizeOrderCode(String orderCode) {
        if (orderCode == null || orderCode.isBlank()) {
            throw new IllegalArgumentException("Order code must not be null or blank");
        }
        return orderCode.trim().toUpperCase(Locale.ROOT);
    }

    private void checkDuplicateRequestItems(OrderRequest orderRequest, Set<UUID> uniqueIds) {
        if (uniqueIds.size() != orderRequest.items().size()) {
            throw new IllegalArgumentException("Duplicate pizzaIds found");
        }
    }

    private void validateRequest(OrderRequest orderRequest) {
        if (orderRequest == null || orderRequest.items() == null || orderRequest.items().isEmpty()) {
            throw new IllegalArgumentException("Order Request must not be null");
        }
    }
}
