package com.awesomepizza.service;

import com.awesomepizza.domain.Pizza;
import com.awesomepizza.dto.PizzaRequest;
import com.awesomepizza.dto.PizzaResponse;
import com.awesomepizza.exception.DuplicatePizzaException;
import com.awesomepizza.repository.PizzaRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PizzaServiceTest {
    @Mock
    private PizzaRepository pizzaRepository;

    @InjectMocks
    private PizzaService pizzaService;

    @Test
    void givenValidPizzaRequest_shouldAddPizza() {
        UUID pizzaId = UUID.randomUUID();
        PizzaRequest request = new PizzaRequest("Margherita", "test description", new BigDecimal("6.50"));

        when(pizzaRepository.findByNameIgnoreCase("Margherita")).thenReturn(Optional.empty());
        when(pizzaRepository.save(any(Pizza.class))).thenAnswer(invocation -> {
            Pizza saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", pizzaId);
            return saved;
        });

        PizzaResponse response = pizzaService.addPizza(request);
        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(pizzaId);
        assertThat(response.name()).isEqualTo("Margherita");
        assertThat(response.available()).isTrue();
        assertThat(response.price()).isEqualByComparingTo("6.50");
    }

    @Test
    void givenDuplicatePizzaName_shouldThrowDuplicatePizzaException() {
        Pizza pizza = createSamplePizza("Margherita", "test description", new BigDecimal("6.50"));
        PizzaRequest request = new PizzaRequest("Margherita", "test description", new BigDecimal("6.50"));

        when(pizzaRepository.findByNameIgnoreCase("Margherita")).thenReturn(Optional.of(pizza));

        Assertions.assertThrows(DuplicatePizzaException.class, () -> pizzaService.addPizza(request));
        verify(pizzaRepository, never()).save(any());
    }

    @Test
    void givenUnnormalizedPizzaName_shouldTrimBeforeCheckingAndSaving() {
        UUID pizzaId = UUID.randomUUID();
        PizzaRequest request = new PizzaRequest("        Margherita          ", "test description", new BigDecimal("6.50"));

        when(pizzaRepository.findByNameIgnoreCase("Margherita")).thenReturn(Optional.empty());
        when(pizzaRepository.save(any(Pizza.class))).thenAnswer(invocation -> {
            Pizza saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", pizzaId);
            return saved;
        });

        PizzaResponse response = pizzaService.addPizza(request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(pizzaId);
        assertThat(response.name()).isEqualTo("Margherita");
    }

    @Test
    void givenAvailablePizzasExistAndNoExplicitFilter_shouldReturnListOfAvailablePizzas() {
        Pizza pizza = createSamplePizza("Margherita", "test description", new BigDecimal("6.50"));

        when(pizzaRepository.findAllByAvailableTrue()).thenReturn(List.of(pizza));
        List<PizzaResponse> responses = pizzaService.getPizzas(null);
        assertThat(responses).isNotEmpty();
        assertThat(responses.getFirst().available()).isTrue();
    }

    @Test
    void givenUnavailablePizzasExistAndExplicitTrueFilter_shouldReturnExcludingUnavailablePizzas() {
        Pizza availablePizza = new Pizza("Tonno", "test description", new BigDecimal("7.50"), true);
        boolean available = true;
        when(pizzaRepository.findAllByAvailable(available)).thenReturn(List.of(availablePizza));
        List<PizzaResponse> responses = pizzaService.getPizzas(available);
        assertThat(responses).isNotEmpty();
        assertThat(responses.getFirst().available()).isTrue();
        verify(pizzaRepository, never()).findAllByAvailableTrue();
    }

    @Test
    void givenUnavailablePizzasExistAndFalseFilter_shouldReturnUnavailablePizzas() {
        Pizza unavailablePizza = new Pizza("Tonno", "test description", new BigDecimal("7.50"), false);
        when(pizzaRepository.findAllByAvailable(false)).thenReturn(List.of(unavailablePizza));

        List<PizzaResponse> responses = pizzaService.getPizzas(false);

        assertThat(responses).hasSize(1);
        assertThat(responses.getFirst().available()).isFalse();
        verify(pizzaRepository, never()).findAllByAvailableTrue();
    }


    @Test
    void givenNoAvailablePizzas_shouldReturnEmptyList() {
        when(pizzaRepository.findAllByAvailableTrue()).thenReturn(List.of());
        List<PizzaResponse> responses = pizzaService.getPizzas(null);
        assertThat(responses).isEmpty();
    }

    private Pizza createSamplePizza(String name, String description, BigDecimal price) {
        return new Pizza(name, description, price);
    }
}
