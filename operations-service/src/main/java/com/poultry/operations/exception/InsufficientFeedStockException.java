package com.poultry.operations.exception;

public class InsufficientFeedStockException extends RuntimeException {
    public InsufficientFeedStockException(String message) {
        super(message);
    }
}
