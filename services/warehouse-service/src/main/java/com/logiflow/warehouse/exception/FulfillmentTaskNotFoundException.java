package com.logiflow.warehouse.exception;

public class FulfillmentTaskNotFoundException extends RuntimeException {
    public FulfillmentTaskNotFoundException(String message) {
        super(message);
    }
}
