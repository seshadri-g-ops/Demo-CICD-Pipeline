package com.airasia.universalcart.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class CartArchiveExceptionTest {

    private static final String MESSAGE = "Cart archive failed";
    private static final String CODE = "CART_ARCHIVE_ERROR";
    private CartArchiveException exception;

    @Test
    public void constructorWithString() {
        exception = new CartArchiveException(CODE, MESSAGE);
        assertNotNull(exception);
        assertEquals(CODE, exception.getErrorCode());
        assertEquals(MESSAGE, exception.getMessage());
    }

    @Test
    public void constructorWithStringAndException() {
        RuntimeException cause = new RuntimeException("Force a failure");
        exception = new CartArchiveException(CODE, MESSAGE, cause);
        assertNotNull(exception);
        assertEquals(CODE, exception.getErrorCode());
        assertEquals(MESSAGE, exception.getMessage());
        assertEquals(cause, exception.getCause());
    }
}
