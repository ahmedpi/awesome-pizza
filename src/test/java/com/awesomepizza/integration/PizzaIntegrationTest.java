package com.awesomepizza.integration;

import com.awesomepizza.domain.Pizza;
import com.awesomepizza.repository.OrderRepository;
import com.awesomepizza.repository.PizzaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PizzaIntegrationTest {
    private static final String PIZZA_BASE_ENDPOINT = "/api/v1/pizzas";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PizzaRepository pizzaRepository;

    @Autowired
    private OrderRepository orderRepository;

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        pizzaRepository.deleteAll();
    }

    @Test
    void getPizzas_withoutFilter_returnsOnlyAvailablePizzasByDefault() throws Exception {
        Pizza margherita = new Pizza("Margherita", "Tomato, mozzarella, basil", new BigDecimal("8.50"));
        Pizza unavailable = new Pizza("Tartufo", "Truffle cream, mushrooms", new BigDecimal("13.00"));
        ReflectionTestUtils.setField(unavailable, "available", false);

        pizzaRepository.saveAll(List.of(margherita, unavailable));

        mockMvc.perform(get(PIZZA_BASE_ENDPOINT)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Margherita")))
                .andExpect(jsonPath("$[0].available", is(true)));
    }

    @Test
    void getPizzas_withAvailableFalse_returnsOnlyUnavailablePizzas() throws Exception {
        Pizza margherita = new Pizza("Margherita", "Tomato, mozzarella, basil", new BigDecimal("8.50"));
        Pizza unavailable = new Pizza("Tartufo", "Truffle cream, mushrooms", new BigDecimal("13.00"));
        ReflectionTestUtils.setField(unavailable, "available", false);

        pizzaRepository.saveAll(List.of(margherita, unavailable));

        mockMvc.perform(get(PIZZA_BASE_ENDPOINT)
                        .param("available", "false")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name", is("Tartufo")))
                .andExpect(jsonPath("$[0].available", is(false)));
    }

    @Test
    void addPizza_withValidRequest_createsAndReturnsPizza() throws Exception {
        String requestBody = """
                {
                  "name": "  Diavola  ",
                  "description": "Tomato, mozzarella, spicy salami",
                  "price": 10.50
                }
                """;

        mockMvc.perform(post(PIZZA_BASE_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", is("Diavola")))
                .andExpect(jsonPath("$.description", is("Tomato, mozzarella, spicy salami")))
                .andExpect(jsonPath("$.price", is(10.50)))
                .andExpect(jsonPath("$.available", is(true)));
    }

    @Test
    void addPizza_whenDuplicateNameCaseInsensitive_returnsConflict() throws Exception {
        pizzaRepository.save(new Pizza("Margherita", "Classic pizza", new BigDecimal("8.50")));

        String duplicateRequest = """
                {
                  "name": "  mArGhErItA ",
                  "description": "Another description",
                  "price": 9.00
                }
                """;

        mockMvc.perform(post(PIZZA_BASE_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateRequest))
                .andExpect(status().isConflict());
    }

    @Test
    void addPizza_withInvalidRequest_returnsBadRequest() throws Exception {
        String invalidRequest = """
                {
                  "name": "",
                  "description": "Missing name and negative price",
                  "price": -5.00
                }
                """;

        mockMvc.perform(post(PIZZA_BASE_ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest());
    }
}

