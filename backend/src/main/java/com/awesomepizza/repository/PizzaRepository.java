package com.awesomepizza.repository;

import com.awesomepizza.domain.Pizza;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PizzaRepository extends JpaRepository<Pizza, UUID> {
    Optional<Pizza> findByNameIgnoreCase(String name);

    List<Pizza> findAllByAvailableTrue();

    List<Pizza> findAllByAvailable(boolean available);
}
