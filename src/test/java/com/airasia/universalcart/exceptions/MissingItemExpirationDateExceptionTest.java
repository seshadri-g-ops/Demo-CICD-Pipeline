package com.airasia.universalcart.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class MissingItemExpirationDateExceptionTest {

    private static final String MESSAGE = "some message";
    private static final String CODE = "some error code";
    private MissingItemExpirationDateException exception;

    @Test
    public void constructorWithString() {
        exception = new MissingItemExpirationDateException(CODE, MESSAGE);
        assertNotNull(CODE, exception.getErrorCode());
        assertNotNull(MESSAGE, exception.getMessage());
    }

    @Test
    public void constructorWithStringAndException() {
        exception = new MissingItemExpirationDateException(CODE, MESSAGE, new RuntimeException("Force a failure"));
        assertNotNull(CODE, exception.getErrorCode());
        assertNotNull(MESSAGE, exception.getMessage());
    }
}
