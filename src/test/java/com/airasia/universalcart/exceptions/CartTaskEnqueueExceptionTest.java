package com.airasia.universalcart.exceptions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class CartTaskEnqueueExceptionTest {

    private static final String MESSAGE = "Failed to enqueue cart task";
    private static final String CODE = "CART_TASK_ENQUEUE_ERROR";
    private CartTaskEnqueueException exception;

    @Test
    public void constructorWithString() {
        exception = new CartTaskEnqueueException(CODE, MESSAGE);
        assertNotNull(exception);
        assertEquals(CODE, exception.getErrorCode());
        assertEquals(MESSAGE, exception.getMessage());
    }

    @Test
    public void constructorWithStringAndException() {
        RuntimeException cause = new RuntimeException("Force a failure");
        exception = new CartTaskEnqueueException(CODE, MESSAGE, cause);
        assertNotNull(exception);
        assertEquals(CODE, exception.getErrorCode());
        assertEquals(MESSAGE, exception.getMessage());
        assertEquals(cause, exception.getCause());
    }
}
