package com.awesomepizza.controller;

import com.awesomepizza.dto.PizzaRequest;
import com.awesomepizza.dto.PizzaResponse;
import com.awesomepizza.service.PizzaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/pizzas")
public class PizzaController {

    private final PizzaService pizzaService;

    public PizzaController(PizzaService pizzaService) {
        this.pizzaService = pizzaService;
    }

    @GetMapping
    public ResponseEntity<List<PizzaResponse>> getPizzas(@RequestParam(required = false) Boolean available) {
        List<PizzaResponse> pizzaResponses = pizzaService.getPizzas(available);
        return ResponseEntity.ok(pizzaResponses);
    }

    @PostMapping
    public ResponseEntity<PizzaResponse> addPizza(@RequestBody @Valid PizzaRequest request) {
        PizzaResponse response = pizzaService.addPizza(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
