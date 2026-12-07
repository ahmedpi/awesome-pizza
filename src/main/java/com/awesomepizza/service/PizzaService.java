package com.awesomepizza.service;

import com.awesomepizza.domain.Pizza;
import com.awesomepizza.dto.PizzaRequest;
import com.awesomepizza.dto.PizzaResponse;
import com.awesomepizza.exception.DuplicatePizzaException;
import com.awesomepizza.repository.PizzaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PizzaService {
    private final PizzaRepository pizzaRepository;

    public PizzaService(PizzaRepository pizzaRepository) {
        this.pizzaRepository = pizzaRepository;
    }

    @Transactional(readOnly = true)
    public List<PizzaResponse> getPizzas(Boolean available) {
        List<Pizza> pizzas;

        //return only available pizzas by default
        if (available == null) {
            pizzas = pizzaRepository.findAllByAvailableTrue();
        } else {
            pizzas = pizzaRepository.findAllByAvailable(available);
        }

        return pizzas.stream()
                .map(PizzaResponse::from)
                .toList();
    }

    @Transactional
    public PizzaResponse addPizza(PizzaRequest request) {
        String normalizedName = request.name().trim();
        pizzaRepository.findByNameIgnoreCase(normalizedName)
                .ifPresent(existing -> {
                    throw new DuplicatePizzaException("Pizza already exists, name: " + request.name());
                });

        Pizza pizza = new Pizza(normalizedName, request.description(), request.price());
        return PizzaResponse.from(pizzaRepository.save(pizza));
    }
}
