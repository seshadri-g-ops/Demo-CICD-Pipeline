package com.airasia.universalcart.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class ItemNotFoundExceptionTest {

    private static final String MESSAGE = "some message";
    private static final String CODE = "some error code";
    private ItemNotFoundException exception;

    @Test
    public void constructorWithString() {
        exception = new ItemNotFoundException(CODE, MESSAGE);
        assertNotNull(CODE, exception.getErrorCode());
        assertNotNull(MESSAGE, exception.getMessage());
    }

    @Test
    public void constructorWithStringAndException() {
        exception = new ItemNotFoundException(CODE, MESSAGE, new RuntimeException("Force a failure"));
        assertNotNull(CODE, exception.getErrorCode());
        assertNotNull(MESSAGE, exception.getMessage());
    }
}
