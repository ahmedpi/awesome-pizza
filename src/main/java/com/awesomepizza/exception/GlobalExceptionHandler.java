package com.awesomepizza.exception;

import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler
    public ProblemDetail handleOrderNotFoundException(OrderNotFoundException ex) {
        return buildProblemDetail(HttpStatus.NOT_FOUND, "Order Not Found", ex.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handleInvalidOrderStateTransitionException(InvalidOrderStateTransitionException ex) {
        return buildProblemDetail(HttpStatus.CONFLICT, "Invalid Order State Transition", ex.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handleIllegalArgumentException(IllegalArgumentException ex) {
        return buildProblemDetail(HttpStatus.BAD_REQUEST, "Bad Request", ex.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handlePizzaNotFoundException(PizzaNotFoundException ex) {
        return buildProblemDetail(HttpStatus.NOT_FOUND, "Pizza Not Found", ex.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handleAnotherOrderInPreparationException(AnotherOrderInPreparationException ex) {
        return buildProblemDetail(HttpStatus.CONFLICT, "Another Order In Preparation", ex.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handleDuplicatePizzaException(DuplicatePizzaException ex) {
        return buildProblemDetail(HttpStatus.CONFLICT, "Duplicate Pizza", ex.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handlePizzaUnavailableException(PizzaUnavailableException ex) {
        return buildProblemDetail(HttpStatus.UNPROCESSABLE_CONTENT, "Pizza Unavailable", ex.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handleMethodArgumentNotValidException(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        error -> error.getDefaultMessage() != null ? error.getDefaultMessage() : "Invalid value",
                        (existing, replacement) -> existing + "; " + replacement
                ));

        ProblemDetail problem = buildProblemDetail(HttpStatus.BAD_REQUEST, "Method Argument Not Valid", "Validation failed for one or more fields");
        problem.setProperty("errors", fieldErrors);
        return problem;
    }

    @ExceptionHandler
    public ProblemDetail handleHttpMessageNotReadableException(HttpMessageNotReadableException ex) {
        return buildProblemDetail(HttpStatus.BAD_REQUEST, "Message Not Readable", "Malformed JSON request or invalid field value");
    }

    @ExceptionHandler
    public ProblemDetail handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException ex) {
        String detail = String.format("Invalid value '%s' for parameter '%s'", ex.getValue(), ex.getName());
        return buildProblemDetail(HttpStatus.BAD_REQUEST, "Method Argument Type Mismatch", detail);
    }

    @ExceptionHandler
    public ProblemDetail handleConcurrencyFailureException(ConcurrencyFailureException ex) {
        return buildProblemDetail(HttpStatus.CONFLICT, "Concurrent Order Modification", "Order was updated or locked by another request");
    }

    private ProblemDetail buildProblemDetail(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}
