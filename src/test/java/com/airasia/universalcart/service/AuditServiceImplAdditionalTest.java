package com.airasia.universalcart.service;

import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.enums.AuditAction;
import com.airasia.universalcart.enums.AuditStatus;
import com.airasia.universalcart.model.AuditLog;
import com.airasia.universalcart.model.Cart;
import com.airasia.universalcart.repository.AuditLogRepository;
import com.airasia.universalcart.service.impl.AuditServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Additional test cases for AuditServiceImpl covering edge cases and exception handling scenarios
 */
@ExtendWith(MockitoExtension.class)
class AuditServiceImplAdditionalTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditServiceImpl auditService;

    private String cartId;
    private String userSSOId;
    private Cart cart;

    @BeforeEach
    void setUp() {
        cartId = UniversalCartTestConstants.CART_ID;
        userSSOId = UniversalCartTestConstants.USER_SSO_ID_1;

        cart = Cart.builder()
                .cartId(cartId)
                .userSSOId(userSSOId)
                .creationDate(Instant.now().minusSeconds(3600))
                .lastUpdatedDate(Instant.now())
                .expirationDate(Instant.now().plusSeconds(86400))
                .build();
    }

    @Test
    void testLogAudit_WithNullUserId_HandlesGracefully() {
        // The service should handle null userId gracefully without throwing exception
        assertDoesNotThrow(() -> {
            auditService.logAudit(cartId, null, AuditAction.CREATE_CART,
                    AuditStatus.SUCCESS, "Test with null user", cart);
        });

        // Since the method is @Async and catches exceptions, the repository might not be called
        // if there's a NullPointerException in hashUserId method
        // We verify that the method doesn't throw an exception to the caller
    }

    @Test
    void testHashUserId_WithValidUserId_ProducesConsistentHash() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        String testUserId = UniversalCartTestConstants.USER_SSO_ID_2;
        
        // Call twice with same user ID
        auditService.logAudit(cartId, testUserId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "First call", cart);
        auditService.logAudit(cartId, testUserId, AuditAction.UPDATE_CART,
                AuditStatus.SUCCESS, "Second call", cart);

        verify(auditLogRepository, timeout(1000).times(2)).saveAuditLog(auditLogCaptor.capture());

        List<AuditLog> capturedLogs = auditLogCaptor.getAllValues();
        String hash1 = capturedLogs.get(0).getCreatedBy();
        String hash2 = capturedLogs.get(1).getCreatedBy();

        // Hashes should be identical for same input
        assertThat(hash1).isEqualTo(hash2);
        assertThat(hash1).hasSize(64);
        assertThat(hash1).matches("[0-9a-f]+"); // Should be hexadecimal
    }

    @Test
    void testLogAudit_ExceptionInRepository_LogsErrorButDoesNotThrow() {
        // Simulate repository throwing an exception
        doThrow(new RuntimeException("Database connection failed"))
                .when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        // Should not throw exception even if repository fails
        assertDoesNotThrow(() -> {
            auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                    AuditStatus.SUCCESS, "Test exception handling", cart);
        });

        // Verify repository was called despite the exception
        verify(auditLogRepository, timeout(1000)).saveAuditLog(any(AuditLog.class));
    }

    @Test
    void testLogAudit_WithVeryLongDescription_HandlesCorrectly() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        String longDescription = "Very long description: " + "x".repeat(1000);
        
        auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, longDescription, cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getDescription()).isEqualTo(longDescription);
        assertThat(capturedLog.getDescription()).hasSize(longDescription.length());
    }

    @Test
    void testBytesToHex_WithVariousInputs_ProducesCorrectHexOutput() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        // Test with different user IDs that will produce different byte patterns
        String[] testUserIds = {
            "a", // Single character
            "test@example.com", // Normal email
            "user123", // Alphanumeric
            "🚀@rocket.com" // Unicode characters
        };

        for (String userId : testUserIds) {
            auditService.logAudit(cartId, userId, AuditAction.CREATE_CART,
                    AuditStatus.SUCCESS, "Test hex conversion", cart);
        }

        verify(auditLogRepository, timeout(1000).times(4)).saveAuditLog(auditLogCaptor.capture());

        List<AuditLog> capturedLogs = auditLogCaptor.getAllValues();
        
        for (AuditLog log : capturedLogs) {
            String hash = log.getCreatedBy();
            assertThat(hash).hasSize(64); // SHA-256 produces 64 hex characters
            assertThat(hash).matches("[0-9a-f]+"); // Should only contain hex characters
            assertThat(hash).doesNotContain("g"); // Should not contain non-hex characters
        }
    }

    @Test
    void testLogAudit_WithCartHavingPartialNullFields_HandlesCorrectly() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        // Cart with some null fields
        Cart partialCart = Cart.builder()
                .cartId(cartId)
                .userSSOId(userSSOId)
                .creationDate(Instant.now())
                .lastUpdatedDate(null) // Null field
                .expirationDate(Instant.now().plusSeconds(86400))
                .build();

        auditService.logAudit(cartId, userSSOId, AuditAction.UPDATE_CART,
                AuditStatus.SUCCESS, "Test partial cart", partialCart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCartCreationDate()).isNotNull();
        assertThat(capturedLog.getLastUpdatedDate()).isNull(); // Should preserve null
        assertThat(capturedLog.getExpirationDate()).isNotNull();
    }

    @Test
    void testLogAudit_WithAnonymousUser_FallbackHandling() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        // Test with anonymous user scenario
        auditService.logAudit(cartId, "anonymousUser", AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Anonymous user action", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).hasSize(64); // Should still be hashed
        assertThat(capturedLog.getCreatedBy()).isNotEqualTo("anonymousUser"); // Should be hashed, not literal
    }

    @Test
    void testLogAudit_SHA256AlgorithmAvailable_ProducesValidHash() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test SHA-256 availability", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        String hashedUserId = capturedLog.getCreatedBy();
        
        // Verify it's a valid SHA-256 hash
        assertThat(hashedUserId).isNotNull();
        assertThat(hashedUserId).hasSize(64);
        assertThat(hashedUserId).matches("[0-9a-f]+");
        assertThat(hashedUserId).isNotEqualTo("anonymousUser"); // Should not fallback to anonymous
    }

    @Test
    void testLogAudit_WithEmptyStringUserId_HandlesCorrectly() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, "", AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test empty user ID", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).hasSize(64); // Empty string should still produce valid hash
        assertThat(capturedLog.getCreatedBy()).isNotEqualTo("");
    }

    @Test
    void testLogAudit_WithSpecialCharactersInCartId_HandlesCorrectly() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        String specialCartId = "cart-123!@#$%^&*()";
        
        auditService.logAudit(specialCartId, userSSOId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test special characters in cart ID", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCartId()).isEqualTo(specialCartId);
        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).hasSize(64);
    }

    @Test
    void testLogAudit_AsyncBehavior_CompletesEventually() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        long startTime = System.currentTimeMillis();
        
        auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test async behavior", cart);
        
        long callTime = System.currentTimeMillis() - startTime;
        
        // Method should return quickly due to @Async
        assertThat(callTime).isLessThan(100);
        
        // But audit should eventually be saved
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());
        
        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getDescription()).isEqualTo("Test async behavior");
    }

    @Test
    void testLogAudit_NoSuchAlgorithmException_FallsBackToAnonymousUser() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        // Use static mocking to force NoSuchAlgorithmException
        try (MockedStatic<MessageDigest> mockedMessageDigest = mockStatic(MessageDigest.class)) {
            mockedMessageDigest.when(() -> MessageDigest.getInstance("SHA-256"))
                    .thenThrow(new NoSuchAlgorithmException("SHA-256 algorithm not available"));

            auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                    AuditStatus.SUCCESS, "Test NoSuchAlgorithmException handling", cart);

            verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

            AuditLog capturedLog = auditLogCaptor.getValue();
            assertThat(capturedLog.getCreatedBy()).isEqualTo("anonymousUser");
            assertThat(capturedLog.getCartId()).isEqualTo(cartId);
            assertThat(capturedLog.getAction()).isEqualTo(AuditAction.CREATE_CART);
            assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
        }
    }
}
