package com.airasia.universalcart.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class CartScanExceptionTest {

    private static final String MESSAGE = "Cart scan failed";
    private static final String CODE = "CART_SCAN_ERROR";
    private CartScanException exception;

    @Test
    public void constructorWithString() {
        exception = new CartScanException(CODE, MESSAGE);
        assertNotNull(exception);
        assertEquals(CODE, exception.getErrorCode());
        assertEquals(MESSAGE, exception.getMessage());
    }

    @Test
    public void constructorWithStringAndException() {
        RuntimeException cause = new RuntimeException("Force a failure");
        exception = new CartScanException(CODE, MESSAGE, cause);
        assertNotNull(exception);
        assertEquals(CODE, exception.getErrorCode());
        assertEquals(MESSAGE, exception.getMessage());
        assertEquals(cause, exception.getCause());
    }
}
