package com.awesomepizza.domain;

public enum OrderStatus {
    PENDING,
    IN_PREPARATION,
    READY,
    COMPLETED;

    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case PENDING -> next == IN_PREPARATION;
            case IN_PREPARATION -> next == READY;
            case READY -> next == COMPLETED;
            default -> false;
        };
    }

}
