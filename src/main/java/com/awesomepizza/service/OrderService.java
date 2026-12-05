package com.awesomepizza.service;

import com.awesomepizza.domain.Order;
import com.awesomepizza.domain.OrderItem;
import com.awesomepizza.domain.OrderStatus;
import com.awesomepizza.domain.Pizza;
import com.awesomepizza.dto.OrderItemRequest;
import com.awesomepizza.dto.OrderRequest;
import com.awesomepizza.dto.OrderResponse;
import com.awesomepizza.exception.PizzaNotFoundException;
import com.awesomepizza.exception.PizzaUnavailableException;
import com.awesomepizza.repository.OrderRepository;
import com.awesomepizza.repository.PizzaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrderService {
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

        List<OrderItem> orderItems = prepareOrder(orderRequest, uniqueIds);
        String orderCode = generateOrderCode();
        Order order = new Order(orderItems, OrderStatus.PENDING, orderCode, orderRequest.customerNote());
        Order savedOrder = orderRepository.save(order);
        return OrderResponse.from(savedOrder);
    }

    private List<OrderItem> prepareOrder(OrderRequest orderRequest, Set<UUID> uniqueIds) {
        Map<UUID, Pizza> pizzaMap = pizzaRepository.findAllById(uniqueIds)
                .stream()
                .collect(Collectors.toMap(Pizza::getId, pizza -> pizza));

        List<OrderItem> orderItems = new ArrayList<>();
        orderRequest.items().forEach(orderItemRequest -> {
            Pizza pizza = pizzaMap.get(orderItemRequest.pizzaId());
            if (pizza == null) {
                throw new PizzaNotFoundException(String.format("Pizza not found, pizzaId: %s", orderItemRequest.pizzaId()));
            }

            if (!pizza.isAvailable()) {
                throw new PizzaUnavailableException(String.format("Pizza unavailable, pizzaId: %s", pizza.getId()));
            }

            OrderItem orderItem = new OrderItem(pizza, orderItemRequest.quantity());
            orderItems.add(orderItem);
        });

        return orderItems;
    }

    private String generateOrderCode() {
        return "ORD-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase(Locale.ROOT);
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
