package com.airasia.universalcart.cache;

import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.helper.TimeProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InMemoryIdempotencyCacheTest {

    private static final int IDEMPOTENCY_KEY_TTL_MINUTES = 60;
    private static final int EXPIRY_BUFFER_MINUTES = 70;
    private static final String OPERATION_TYPE_DELETE = "cart-delete";
    private static final String OPERATION_TYPE_POST = "cart-post";

    @Mock
    private TimeProvider timeProvider;

    @InjectMocks
    private InMemoryIdempotencyCache idempotencyCache;

    private Instant now;
    private String idempotencyKey;
    private String operationType;

    @BeforeEach
    void setUp() {
        now = Instant.now();
        idempotencyKey = UniversalCartTestConstants.IDEMPOTENCY_VALUE;
        operationType = OPERATION_TYPE_POST;
        ReflectionTestUtils.setField(idempotencyCache, "idempotencyKeyTTL", IDEMPOTENCY_KEY_TTL_MINUTES);
    }

    @Test
    void testPutAndGetValidKey() {
        mockCurrentTime(now);
        idempotencyCache.put(idempotencyKey, operationType);
        Optional<IdempotencyRecord> result = idempotencyCache.get(idempotencyKey, operationType);
        assertThat(result).isPresent();
        assertThat(result.get().idempotencyKey()).isEqualTo(idempotencyKey);
        assertThat(result.get().expiresAt()).isEqualTo(calculateExpiryTime(now));
    }

    @Test
    void testGetNonExistentKey() {
        String nonExistentKey = createTestKey("non-existent");
        Optional<IdempotencyRecord> result = idempotencyCache.get(nonExistentKey, operationType);
        assertThat(result).isEmpty();
    }

    @Test
    void testGetExpiredKey() {
        mockCurrentTime(now);
        idempotencyCache.put(idempotencyKey, operationType);
        Instant expiredTime = now.plusSeconds((IDEMPOTENCY_KEY_TTL_MINUTES + 1) * 60);
        mockCurrentTime(expiredTime);
        Optional<IdempotencyRecord> result = idempotencyCache.get(idempotencyKey, operationType);
        assertThat(result).isEmpty();
    }

    @Test
    void testPutWithDifferentOperationTypes() {
        mockCurrentTime(now);

        idempotencyCache.put(idempotencyKey, OPERATION_TYPE_POST);
        idempotencyCache.put(idempotencyKey, OPERATION_TYPE_DELETE);
        Optional<IdempotencyRecord> postResult = idempotencyCache.get(idempotencyKey, OPERATION_TYPE_POST);
        Optional<IdempotencyRecord> deleteResult = idempotencyCache.get(idempotencyKey, OPERATION_TYPE_DELETE);
        assertThat(postResult).isPresent();
        assertThat(deleteResult).isPresent();
        assertThat(postResult.get().idempotencyKey()).isEqualTo(idempotencyKey);
        assertThat(deleteResult.get().idempotencyKey()).isEqualTo(idempotencyKey);
    }

    @Test
    void testGetRemovesExpiredKeyFromCache() {
        mockCurrentTime(now);
        idempotencyCache.put(idempotencyKey, operationType);
        Instant expiredTime = now.plusSeconds((IDEMPOTENCY_KEY_TTL_MINUTES + 1) * 60);
        mockCurrentTime(expiredTime);
        Optional<IdempotencyRecord> firstResult = idempotencyCache.get(idempotencyKey, operationType);
        Optional<IdempotencyRecord> secondResult = idempotencyCache.get(idempotencyKey, operationType);
        assertThat(firstResult).isEmpty();
        assertThat(secondResult).isEmpty();
    }

    @Test
    void testCleanupExpiredKeys_WithMixedKeys_RemovesExpiredKeysOnly() {
        String validKey = createTestKey("valid");
        String expiredKey = createTestKey("expired");
        mockCurrentTime(now);
        idempotencyCache.put(validKey, operationType);
        addExpiredKey(expiredKey, OPERATION_TYPE_DELETE);
        mockCurrentTime(now);
        assertCacheSize(2);
        idempotencyCache.cleanupExpiredKeys();
        assertCacheSize(1);
        assertKeyExists(validKey, operationType);
        assertKeyNotExists(expiredKey, OPERATION_TYPE_DELETE);
    }

    @Test
    void testCleanupExpiredKeys_WithEmptyCache_DoesNotThrowException() {
        mockCurrentTime(now);
        assertCacheSize(0);
        idempotencyCache.cleanupExpiredKeys();
        assertCacheSize(0);
    }

    @Test
    void testCleanupExpiredKeys_WithAllExpiredKeys_RemovesAllKeys() {
        addMultipleExpiredKeys(3);
        mockCurrentTime(now);
        assertCacheSize(3);
        idempotencyCache.cleanupExpiredKeys();
        assertCacheSize(0);
    }

    private void mockCurrentTime(Instant time) {
        when(timeProvider.getUtcTimeNow()).thenReturn(time);
    }
    
    private String createTestKey(String suffix) {
        return UniversalCartTestConstants.IDEMPOTENCY_VALUE + "-" + suffix;
    }
    
    private Instant calculateExpiryTime(Instant baseTime) {
        return baseTime.plusSeconds(IDEMPOTENCY_KEY_TTL_MINUTES * 60);
    }
    
    private void addExpiredKey(String key, String opType) {
        Instant pastTime = now.minusSeconds(EXPIRY_BUFFER_MINUTES * 60);
        mockCurrentTime(pastTime);
        idempotencyCache.put(key, opType);
    }
    
    private void addMultipleExpiredKeys(int count) {
        Instant pastTime = now.minusSeconds(EXPIRY_BUFFER_MINUTES * 60);
        mockCurrentTime(pastTime);
        for (int i = 0; i < count; i++) {
            String key = createTestKey(String.valueOf(i));
            idempotencyCache.put(key, operationType);
        }
    }
    
    private void assertCacheSize(int expectedSize) {
        ConcurrentHashMap<String, IdempotencyRecord> cache = getCacheField();
        assertThat(cache.size()).isEqualTo(expectedSize);
    }
    
    private void assertKeyExists(String key, String opType) {
        assertThat(idempotencyCache.get(key, opType)).isPresent();
    }
    
    private void assertKeyNotExists(String key, String opType) {
        assertThat(idempotencyCache.get(key, opType)).isEmpty();
    }

    @SuppressWarnings("unchecked")
    private ConcurrentHashMap<String, IdempotencyRecord> getCacheField() {
        return (ConcurrentHashMap<String, IdempotencyRecord>) ReflectionTestUtils.getField(idempotencyCache, "cache");
    }

}
