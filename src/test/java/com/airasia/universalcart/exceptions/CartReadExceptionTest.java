package com.airasia.universalcart.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class CartReadExceptionTest {

    private static final String MESSAGE = "some message";
    private static final String CODE = "some error code";
    private CartReadException exception;

    @Test
    public void constructorWithString() {
        exception = new CartReadException(CODE, MESSAGE);
        assertNotNull(CODE, exception.getErrorCode());
        assertNotNull(MESSAGE, exception.getMessage());
    }

    @Test
    public void constructorWithStringAndException() {
        exception = new CartReadException(CODE, MESSAGE, new RuntimeException("Force a failure"));
        assertNotNull(CODE, exception.getErrorCode());
        assertNotNull(MESSAGE, exception.getMessage());
    }
}
