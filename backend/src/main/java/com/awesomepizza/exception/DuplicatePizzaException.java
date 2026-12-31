package com.awesomepizza.exception;

public class DuplicatePizzaException extends RuntimeException {
    public DuplicatePizzaException(String message) {
        super(message);
    }
}
