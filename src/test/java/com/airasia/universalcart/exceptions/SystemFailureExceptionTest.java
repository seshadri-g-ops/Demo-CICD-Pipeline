package com.airasia.universalcart.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class SystemFailureExceptionTest {

    private static final String MESSAGE = "some message";
    private static final String CODE = "some error code";
    private SystemFailureException exception;

    @Test
    public void constructorWithString() {
        exception = new SystemFailureException(CODE, MESSAGE);
        assertNotNull(CODE, exception.getErrorCode());
        assertNotNull(MESSAGE, exception.getMessage());
    }

    @Test
    public void constructorWithStringAndException() {
        exception = new SystemFailureException(CODE, MESSAGE, new RuntimeException("Force a failure"));
        assertNotNull(CODE, exception.getErrorCode());
        assertNotNull(MESSAGE, exception.getMessage());
    }
}
