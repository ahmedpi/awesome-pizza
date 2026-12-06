package com.awesomepizza.domain;

import com.awesomepizza.exception.InvalidOrderStateTransitionException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderTest {

    @ParameterizedTest(name = "{0} -> {1} should succeed")
    @CsvSource({
            "PENDING, IN_PREPARATION",
            "IN_PREPARATION, READY",
            "READY, COMPLETED"
    })
    void givenValidStateTransition_shouldUpdateOrderStatus(OrderStatus initialStatus, OrderStatus targetStatus) {
        Order order = createOrder(initialStatus, List.of(defaultOrderItem()));

        order.transitionTo(targetStatus);

        assertEquals(targetStatus, order.getOrderStatus());
    }

    @ParameterizedTest(name = "{0} -> {1} should not succeed")
    @CsvSource({
            "PENDING, READY",
            "PENDING, COMPLETED",
            "IN_PREPARATION, PENDING",
            "READY, IN_PREPARATION",
            "COMPLETED, PENDING",
            "PENDING, PENDING",
            "IN_PREPARATION, IN_PREPARATION",
            "READY, READY",
            "COMPLETED, COMPLETED"
    })
    void givenInvalidStateTransition_shouldThrowInvalidOrderStateTransitionException(OrderStatus initialStatus, OrderStatus targetStatus) {
        Order order = createOrder(initialStatus, List.of(defaultOrderItem()));

        assertThrows(InvalidOrderStateTransitionException.class, () -> order.transitionTo(targetStatus));
        assertEquals(initialStatus, order.getOrderStatus());
    }

    @Test
    void givenAnOrderInAnyStatus_shouldThrowIllegalArgumentExceptionWhenGivenNullStatus() {
        Order order = createOrder(OrderStatus.READY, List.of(defaultOrderItem()));

        assertThrows(IllegalArgumentException.class, () -> order.transitionTo(null));
        assertEquals(OrderStatus.READY, order.getOrderStatus());
    }

    @Test
    void givenOrderWithSingleItem_shouldReturnItemUnitPriceAsTotalAmount() {
        Order order = createOrder(OrderStatus.READY, List.of(defaultOrderItem()));

        BigDecimal totalAmount = order.getTotalAmount();
        assertThat(totalAmount).isEqualByComparingTo("10.00");
    }

    @Test
    void givenOrderWithSingleItemAndMultipleQuantity_shouldReturnSubtotalAsTotalAmount() {
        Pizza pizza = new Pizza("test-pizza", "test-description", new BigDecimal(10));
        OrderItem orderItem = new OrderItem(pizza, 4);
        Order order = new Order(List.of(orderItem), OrderStatus.READY, "xxx", "some note");

        BigDecimal totalAmount = order.getTotalAmount();
        assertThat(totalAmount).isEqualByComparingTo("40.00");
    }

    @Test
    void givenOrderWithMultipleItems_shouldReturnSumOfAllSubtotals() {
        Pizza margherita = new Pizza("Margherita", "Margherita test-description", new BigDecimal("7.50"));
        Pizza tonno = new Pizza("Tonno", "Tonno test-description", new BigDecimal("8"));
        OrderItem orderItem1 = new OrderItem(margherita, 2);
        OrderItem orderItem2 = new OrderItem(tonno, 3);
        List<OrderItem> items = List.of(orderItem1, orderItem2);
        Order order = new Order(items, OrderStatus.READY, "xxx", "some note");

        BigDecimal totalAmount = order.getTotalAmount();
        assertThat(totalAmount).isEqualByComparingTo("39.0");
    }

    @Test
    void givenOrderWithDecimalPrices_shouldCalculateExactTotalAmount() {
        Pizza margherita = new Pizza("Margherita", "Margherita test-description", new BigDecimal("3.25"));
        Pizza tonno = new Pizza("Tonno", "Tonno test-description", new BigDecimal("6.05"));
        OrderItem orderItem1 = new OrderItem(margherita, 3); // subtotal = 9.75
        OrderItem orderItem2 = new OrderItem(tonno, 2); //subtotal = 12.10
        List<OrderItem> items = List.of(orderItem1, orderItem2);
        Order order = new Order(items, OrderStatus.READY, "xxx", "some note");

        BigDecimal totalAmount = order.getTotalAmount();
        assertThat(totalAmount).isEqualByComparingTo("21.85");
    }

    @Test
    void givenOrderWithExistingItems_whenAddingNewItem_shouldIncludeNewItemInTotalAmount() {
        Pizza margherita = new Pizza("Margherita", "Margherita test-description", new BigDecimal("5.50"));
        Pizza tonno = new Pizza("Tonno", "Tonno test-description", new BigDecimal("6.00"));
        Pizza additionalPizza = new Pizza("New Pizza", "some description", new BigDecimal("10"));
        OrderItem orderItem1 = new OrderItem(margherita, 1);
        OrderItem orderItem2 = new OrderItem(tonno, 2);
        List<OrderItem> items = List.of(orderItem1, orderItem2);
        Order order = new Order(items, OrderStatus.READY, "xxx", "some note");

        OrderItem newItem = new OrderItem(additionalPizza, 2);

        order.addItem(newItem);
        BigDecimal totalAmount = order.getTotalAmount();
        assertThat(totalAmount).isEqualByComparingTo("37.50");
    }

    @Test
    void givenEmptyOrderItems_whenCreatingOrder_shouldThrowIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new Order(List.of(), OrderStatus.PENDING, "xxx", "some note"));
    }

    @Test
    void givenNullOrderItems_whenCreatingOrder_shouldThrowIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new Order(null, OrderStatus.PENDING, "xxx", "some note"));
    }

    private OrderItem defaultOrderItem() {
        Pizza pizza = new Pizza("test-pizza", "test-description", new BigDecimal("10"));
        return new OrderItem(pizza, 1);
    }

    private Order createOrder(OrderStatus status, List<OrderItem> items) {
        return new Order(items, status, "xxx", "some note");
    }
}
