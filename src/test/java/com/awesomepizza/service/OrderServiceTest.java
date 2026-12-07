package com.awesomepizza.service;

import com.awesomepizza.domain.Order;
import com.awesomepizza.domain.OrderItem;
import com.awesomepizza.domain.OrderStatus;
import com.awesomepizza.domain.Pizza;
import com.awesomepizza.dto.OrderItemRequest;
import com.awesomepizza.dto.OrderRequest;
import com.awesomepizza.dto.OrderResponse;
import com.awesomepizza.dto.UpdateOrderStatusRequest;
import com.awesomepizza.exception.*;
import com.awesomepizza.repository.OrderRepository;
import com.awesomepizza.repository.PizzaRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PizzaRepository pizzaRepository;

    @InjectMocks
    private OrderService orderService;

    @Test
    void givenValidOrderRequest_shouldCreateOrder() {
        UUID pizzaId = UUID.randomUUID();
        OrderRequest request = createOrderRequest(pizzaId, 1);
        Pizza pizza = new Pizza("Margherita", "sample description", new BigDecimal("6.50"));
        ReflectionTestUtils.setField(pizza, "id", pizzaId);

        when(pizzaRepository.findAllById(Set.of(pizzaId))).thenReturn(List.of(pizza));
        when(orderRepository.save(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse response = orderService.createOrder(request);
        assertThat(response).isNotNull();
        assertThat(response.orderCode()).startsWith("ORD-").hasSize(12);
        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.customerNote()).isEqualTo("test customer note");
        assertThat(response.items()).hasSize(1);
        assertThat(response.totalAmount()).isEqualByComparingTo("6.50");
        verify(orderRepository).save(any(Order.class));
    }

    @Test
    void givenMultipleValidPizzas_shouldCreateOrderAndCalculateTotalAmount() {
        UUID pizzaId1 = UUID.randomUUID();
        UUID pizzaId2 = UUID.randomUUID();
        OrderItemRequest orderItemRequest = createDefaultOrderItemRequest(pizzaId1, 2);
        OrderItemRequest orderItemRequest2 = createDefaultOrderItemRequest(pizzaId2, 3);
        Pizza pizza1 = new Pizza("Margherita", "sample description", new BigDecimal("6.50"), true);
        Pizza pizza2 = new Pizza("Diavola", "sample description", new BigDecimal("10.00"));

        ReflectionTestUtils.setField(pizza1, "id", pizzaId1);
        ReflectionTestUtils.setField(pizza2, "id", pizzaId2);

        OrderRequest request = new OrderRequest(List.of(orderItemRequest, orderItemRequest2), "some note");

        when(pizzaRepository.findAllById(Set.of(pizzaId1, pizzaId2))).thenReturn(List.of(pizza1, pizza2));
        when(orderRepository.save(any(Order.class))).thenAnswer(
                invocation -> invocation.getArgument(0)
        );

        OrderResponse response = orderService.createOrder(request);
        assertThat(response).isNotNull();
        assertThat(response.items()).hasSize(2);
        assertThat(response.status()).isEqualTo(OrderStatus.PENDING);
        assertThat(response.totalAmount()).isEqualByComparingTo("43.00");
    }

    @ParameterizedTest
    @NullSource
    @MethodSource("invalidOrderRequests")
    void givenInvalidOrderRequest_shouldThrowIllegalArgumentException(OrderRequest invalidRequest) {
        Assertions.assertThrows(IllegalArgumentException.class, () -> orderService.createOrder(invalidRequest));
        verifyNoInteractions(pizzaRepository, orderRepository);
    }

    private static Stream<OrderRequest> invalidOrderRequests() {
        return Stream.of(
                new OrderRequest(null, "test customer note"),
                new OrderRequest(List.of(), "test customer note")
        );
    }

    @Test
    void givenDuplicatePizzaIds_shouldThrowIllegalArgumentException() {
        UUID pizzaId = UUID.randomUUID();
        OrderItemRequest orderItemRequest = createDefaultOrderItemRequest(pizzaId, 1);
        OrderItemRequest orderItemRequest2 = createDefaultOrderItemRequest(pizzaId, 1);

        OrderRequest orderRequest = new OrderRequest(List.of(orderItemRequest, orderItemRequest2), "some note");
        Assertions.assertThrows(IllegalArgumentException.class, () -> orderService.createOrder(orderRequest));
        verifyNoInteractions(pizzaRepository, orderRepository);
    }

    @Test
    void givenNonExistentPizzaId_shouldThrowPizzaNotFoundException() {
        UUID pizzaId = UUID.randomUUID();
        OrderItemRequest orderItemRequest = createDefaultOrderItemRequest(pizzaId, 1);
        when(pizzaRepository.findAllById(Set.of(pizzaId))).thenReturn(List.of());

        Assertions.assertThrows(PizzaNotFoundException.class, () -> orderService.createOrder(new OrderRequest(List.of(orderItemRequest), "xxxx")));
        verifyNoInteractions(orderRepository);
    }

    @Test
    void givenUnavailablePizza_shouldThrowPizzaUnavailableException() {
        UUID pizzaId = UUID.randomUUID();
        OrderItemRequest orderItemRequest = createDefaultOrderItemRequest(pizzaId, 1);
        Pizza pizza = new Pizza("Margherita", "sample description", new BigDecimal("6.50"), false);
        ReflectionTestUtils.setField(pizza, "id", pizzaId);

        when(pizzaRepository.findAllById(Set.of(pizzaId))).thenReturn(List.of(pizza));

        OrderRequest orderRequest = new OrderRequest(List.of(orderItemRequest), "some note");
        Assertions.assertThrows(PizzaUnavailableException.class, () -> orderService.createOrder(orderRequest));
        verifyNoInteractions(orderRepository);
    }

    @Test
    void givenNoOtherOrderInPreparation_shouldTransitionStatusAndSave() {
        String orderCode = "ORD-123";
        Order order = createSampleOrder(OrderStatus.PENDING, orderCode);

        when(orderRepository.findAllByOrderStatusInWithLock(List.of(OrderStatus.PENDING, OrderStatus.IN_PREPARATION)))
                .thenReturn(List.of(order));
        when(orderRepository.findByOrderCode(orderCode)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(OrderStatus.IN_PREPARATION);

        OrderResponse response = orderService.updateOrderStatus(orderCode, request);
        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo(OrderStatus.IN_PREPARATION);
    }

    @Test
    void givenNextStatusNotInPreparation_shouldTransitionWithoutCheckingActiveOrders() {
        String orderCode = "ORD-123";
        Order order = createSampleOrder(OrderStatus.IN_PREPARATION, orderCode);

        when(orderRepository.findByOrderCode(orderCode)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(OrderStatus.READY);

        OrderResponse response = orderService.updateOrderStatus(orderCode, request);
        assertThat(response).isNotNull();
        assertThat(response.status()).isEqualTo(OrderStatus.READY);
        verify(orderRepository, never()).findAllByOrderStatusInWithLock(any());
    }

    @Test
    void givenNonExistentOrderCode_shouldThrowOrderNotFoundException() {
        String orderCode = "INVALID-CODE";
        when(orderRepository.findByOrderCode(orderCode)).thenReturn(Optional.empty());

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(OrderStatus.READY);

        Assertions.assertThrows(OrderNotFoundException.class, () -> orderService.updateOrderStatus(orderCode, request));
        verify(orderRepository, never()).save(any());
    }

    @Test
    void givenAnotherOrderAlreadyInPreparation_shouldThrowAnotherOrderInPreparationException() {
        String orderCode = "ORD-123";
        Order order = createSampleOrder(OrderStatus.PENDING, orderCode);
        Order orderInPrep = createSampleOrder(OrderStatus.IN_PREPARATION, orderCode);

        when(orderRepository.findAllByOrderStatusInWithLock(List.of(OrderStatus.PENDING, OrderStatus.IN_PREPARATION)))
                .thenReturn(List.of(order, orderInPrep));

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(OrderStatus.IN_PREPARATION);

        Assertions.assertThrows(AnotherOrderInPreparationException.class, () -> orderService.updateOrderStatus(orderCode, request));
        verify(orderRepository, never()).save(order);
    }

    @Test
    void givenInvalidStatusTransition_shouldThrowInvalidOrderStateTransitionException() {
        String orderCode = "ORD-123";
        Order order = createSampleOrder(OrderStatus.READY, orderCode);

        when(orderRepository.findByOrderCode(orderCode)).thenReturn(Optional.of(order));

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(OrderStatus.READY);

        Assertions.assertThrows(InvalidOrderStateTransitionException.class, () -> orderService.updateOrderStatus(orderCode, request));
        verify(orderRepository, never()).save(order);
    }

    @Test
    void givenUnnormalizedOrderCode_shouldTrimAndUppercaseBeforeLookup() {
        String orderCode = "      orD-123              ";
        String normalizedCode = "ORD-123";
        Order order = createSampleOrder(OrderStatus.READY, normalizedCode);
        when(orderRepository.findByOrderCode(normalizedCode)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(OrderStatus.COMPLETED);
        OrderResponse response = orderService.updateOrderStatus(orderCode, request);

        assertThat(response).isNotNull();
        assertThat(response.orderCode()).isEqualTo("ORD-123");
        assertThat(response.status()).isEqualTo(OrderStatus.COMPLETED);
    }

    @Test
    void givenExistingOrderCode_shouldReturnOrderResponse() {
        String orderCode = "ORD-123";
        Order order = createSampleOrder(OrderStatus.READY, orderCode);
        when(orderRepository.findByOrderCode(orderCode)).thenReturn(Optional.of(order));

        OrderResponse response = orderService.getOrderByCode(orderCode);

        assertThat(response).isNotNull();
        assertThat(response.orderCode()).isEqualTo("ORD-123");
    }

    @Test
    void givenNonExistentOrderCodeOnGet_shouldThrowOrderNotFoundException() {
        String orderCode = "INVALID-CODE";
        when(orderRepository.findByOrderCode(orderCode)).thenReturn(Optional.empty());

        Assertions.assertThrows(OrderNotFoundException.class, () -> orderService.getOrderByCode(orderCode));
    }

    @Test
    void givenStatusFilter_shouldReturnFilteredOrdersSortedByCreatedAtAsc() {
        OrderStatus status = OrderStatus.PENDING;
        Order pendingOrder1 = createSampleOrder(OrderStatus.PENDING, "ORD-123");
        Order pendingOrder2 = createSampleOrder(OrderStatus.PENDING, "ORD-456");

        when(orderRepository.findAllByOrderStatusOrderByCreatedAtAsc(status)).thenReturn(List.of(pendingOrder1, pendingOrder2));

        List<OrderResponse> responses = orderService.getOrders(status);

        assertThat(responses).isNotEmpty().hasSize(2);
        assertThat(responses.get(0).orderCode()).isEqualTo("ORD-123");
        assertThat(responses.get(1).orderCode()).isEqualTo("ORD-456");
        verify(orderRepository, never()).findAllByOrderByCreatedAtAsc();
    }

    @Test
    void givenNullStatusFilter_shouldReturnAllOrdersSortedByCreatedAtAsc() {
        Order pendingOrder1 = createSampleOrder(OrderStatus.PENDING, "ORD-123");
        Order readyOrder = createSampleOrder(OrderStatus.READY, "ORD-456");
        Order completedOrder = createSampleOrder(OrderStatus.COMPLETED, "ORD-789");
        Order pendingOrder2 = createSampleOrder(OrderStatus.PENDING, "ORD-111");

        when(orderRepository.findAllByOrderByCreatedAtAsc()).thenReturn(List.of(pendingOrder1, readyOrder, completedOrder, pendingOrder2));

        List<OrderResponse> responses = orderService.getOrders(null);

        assertThat(responses).isNotEmpty().hasSize(4);
        assertThat(responses.get(0).orderCode()).isEqualTo("ORD-123");
        assertThat(responses.get(1).orderCode()).isEqualTo("ORD-456");
        assertThat(responses.get(2).orderCode()).isEqualTo("ORD-789");
        assertThat(responses.get(3).orderCode()).isEqualTo("ORD-111");
        verify(orderRepository, never()).findAllByOrderStatusOrderByCreatedAtAsc(any());
    }


    private OrderRequest createOrderRequest(UUID id, int quantity) {
        return new OrderRequest(List.of(createDefaultOrderItemRequest(id, quantity)), "test customer note");
    }

    private OrderItemRequest createDefaultOrderItemRequest(UUID id, int quantity) {
        return new OrderItemRequest(id, quantity);

    }

    private Order createSampleOrder(OrderStatus orderStatus, String orderCode) {
        Pizza pizza = new Pizza("Margherita", "sample description", new BigDecimal("6.50"));
        OrderItem item = new OrderItem(pizza, 1);
        return new Order(List.of(item), orderStatus, orderCode, "test customer note");
    }
}
