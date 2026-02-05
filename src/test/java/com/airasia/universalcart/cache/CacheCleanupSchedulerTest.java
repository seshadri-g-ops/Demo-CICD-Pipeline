package com.airasia.universalcart.cache;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CacheCleanupSchedulerTest {

    @Mock
    private IdempotencyStore idempotencyStore;

    @InjectMocks
    private CacheCleanupScheduler cacheCleanupScheduler;

    @Test
    void testCleanup_Success_CallsIdempotencyStoreCleanup() {
        doNothing().when(idempotencyStore).cleanupExpiredKeys();
        cacheCleanupScheduler.cleanup();
        verify(idempotencyStore).cleanupExpiredKeys();
        verifyNoMoreInteractions(idempotencyStore);
    }

    @Test
    void testCleanup_WithException_HandlesGracefully() {
        doThrow(new RuntimeException("Cleanup failed")).when(idempotencyStore).cleanupExpiredKeys();
        assertDoesNotThrow(() -> cacheCleanupScheduler.cleanup());
        verify(idempotencyStore).cleanupExpiredKeys();
    }

    @Test
    void testCleanup_MultipleCallsWithMixedResults_HandlesCorrectly() {
        doNothing()
                .doThrow(new RuntimeException("Temporary failure"))
                .doNothing()
                .when(idempotencyStore).cleanupExpiredKeys();

        assertDoesNotThrow(() -> cacheCleanupScheduler.cleanup()); // Success
        assertDoesNotThrow(() -> cacheCleanupScheduler.cleanup()); // Failure
        assertDoesNotThrow(() -> cacheCleanupScheduler.cleanup()); // Success

        verify(idempotencyStore, times(3)).cleanupExpiredKeys();
    }
}
