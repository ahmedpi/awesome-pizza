package com.awesomepizza.integration;

import com.awesomepizza.domain.OrderStatus;
import com.awesomepizza.dto.OrderItemRequest;
import com.awesomepizza.dto.OrderRequest;
import com.awesomepizza.dto.OrderResponse;
import com.awesomepizza.dto.UpdateOrderStatusRequest;
import com.awesomepizza.repository.OrderRepository;
import com.awesomepizza.repository.PizzaRepository;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderWorkflowIntegrationTest {
    private static final String ORDER_BASE_ENDPOINT = "/api/v1/orders";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PizzaRepository pizzaRepository;

    private UUID seededPizzaId;

    @BeforeEach
    void init() {
        orderRepository.deleteAll();
        seededPizzaId = pizzaRepository.findAllByAvailableTrue()
                .getFirst().getId();
    }

    @Test
    void givenValidOrderRequest_shouldCompleteFullOrderLifecycle() throws Exception {
        String orderCode = createOrderAndGetCode();

        // GET /api/v1/orders/{orderCode}
        mockMvc.perform(MockMvcRequestBuilders.get(ORDER_BASE_ENDPOINT + "/{orderCode}", orderCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderCode").value(orderCode));

        //GET /api/v1/orders?status=PENDING
        mockMvc.perform(MockMvcRequestBuilders.get(ORDER_BASE_ENDPOINT)
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // PATCH - PENDING -> IN_PREPARATION
        patchOrderStatus(orderCode, OrderStatus.IN_PREPARATION)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PREPARATION"));

        // PATCH - IN_PREPARATION -> READY
        patchOrderStatus(orderCode, OrderStatus.READY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"));

        // PATCH - READY -> COMPLETED
        patchOrderStatus(orderCode, OrderStatus.COMPLETED)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void shouldAllowNextOrderOnlyAfterCurrentIsReady() throws Exception {
        String orderCode1 = createOrderAndGetCode();
        String orderCode2 = createOrderAndGetCode();

        // Move first order to IN_PREPARATION (200 OK)
        patchOrderStatus(orderCode1, OrderStatus.IN_PREPARATION)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PREPARATION"));

        // Try moving second order to IN_PREPARATION (409 Conflict)
        patchOrderStatus(orderCode2, OrderStatus.IN_PREPARATION)
                .andExpect(status().isConflict());

        // Move first order to READY (200 OK)
        patchOrderStatus(orderCode1, OrderStatus.READY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"));

        // Retry moving second order to IN_PREPARATION (200 OK)
        patchOrderStatus(orderCode2, OrderStatus.IN_PREPARATION)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PREPARATION"));
    }

    @Test
    void shouldRejectInvalidStateTransitions() throws Exception {
        String orderCode = createOrderAndGetCode();

        //PENDING -> READY
        patchOrderStatus(orderCode, OrderStatus.READY)
                .andExpect(status().isConflict());

        //PENDING -> IN_PREPARATION
        patchOrderStatus(orderCode, OrderStatus.IN_PREPARATION)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PREPARATION"));

        //IN_PREPARATION -> READY
        patchOrderStatus(orderCode, OrderStatus.READY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"));

        //READY -> IN_PREPARATION
        patchOrderStatus(orderCode, OrderStatus.IN_PREPARATION)
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnNotFoundForUnknownOrderCode() throws Exception {
        String orderCode = "ORD-UNKNOWN";
        patchOrderStatus(orderCode, OrderStatus.IN_PREPARATION)
                .andExpect(status().isNotFound());
    }

    @Test
    void givenMultipleOrders_shouldReturnPendingOrdersInFifoOrder() throws Exception {
        String orderCode1 = createOrderAndGetCode();
        String orderCode2 = createOrderAndGetCode();
        String orderCode3 = createOrderAndGetCode();

        patchOrderStatus(orderCode1, OrderStatus.IN_PREPARATION)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PREPARATION"));

        MvcResult result = mockMvc.perform(get(ORDER_BASE_ENDPOINT)
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andReturn();

        OrderResponse[] orderResponses = objectMapper.readValue(result.getResponse().getContentAsString(), OrderResponse[].class);

        Assertions.assertThat(orderResponses[0].orderCode()).isEqualTo(orderCode2);
        Assertions.assertThat(orderResponses[1].orderCode()).isEqualTo(orderCode3);
    }

    @Test
    void shouldAllowOnlyOneOrderInPreparationUnderConcurrentRequests() throws Exception {
        String orderCode1 = createOrderAndGetCode();
        String orderCode2 = createOrderAndGetCode();

        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> future1 = executor.submit(startPreparationTask(orderCode1, readyLatch, startLatch));
            Future<Integer> future2 = executor.submit(startPreparationTask(orderCode2, readyLatch, startLatch));

            // Synchronize both threads at the starting gate so they hit the DB lock simultaneously
            readyLatch.await(5, TimeUnit.SECONDS);
            startLatch.countDown();

            List<Integer> statuses = List.of(
                    future1.get(5, TimeUnit.SECONDS),
                    future2.get(5, TimeUnit.SECONDS)
            );

            Assertions.assertThat(statuses).containsExactlyInAnyOrder(200, 409);

            long inPreparationCount = orderRepository.findAll().stream()
                    .filter(order -> order.getOrderStatus() == OrderStatus.IN_PREPARATION)
                    .count();
            Assertions.assertThat(inPreparationCount).isEqualTo(1);
        } finally {
            executor.shutdown();
        }
    }

    private Callable<Integer> startPreparationTask(String orderCode, CountDownLatch readyLatch, CountDownLatch startLatch) {
        return () -> {
            readyLatch.countDown();
            startLatch.await(5, TimeUnit.SECONDS);
            return patchOrderStatus(orderCode, OrderStatus.IN_PREPARATION)
                    .andReturn()
                    .getResponse()
                    .getStatus();
        };
    }

    private OrderItemRequest createDefaultOrderItemRequest() {
        return new OrderItemRequest(seededPizzaId, 1);
    }

    private String createOrderAndGetCode() throws Exception {
        OrderRequest request = new OrderRequest(List.of(createDefaultOrderItemRequest()), "some note");

        MvcResult result = mockMvc.perform(post(ORDER_BASE_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderCode").isNotEmpty())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        return objectMapper.readValue(result.getResponse().getContentAsString(), OrderResponse.class)
                .orderCode();
    }

    private ResultActions patchOrderStatus(String orderCode, OrderStatus status) throws Exception {
        UpdateOrderStatusRequest request = new UpdateOrderStatusRequest(status);
        return mockMvc.perform(patch(ORDER_BASE_ENDPOINT + "/{orderCode}/status", orderCode)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));
    }
}
