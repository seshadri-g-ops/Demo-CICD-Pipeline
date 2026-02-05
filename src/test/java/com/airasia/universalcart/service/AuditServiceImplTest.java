package com.airasia.universalcart.service;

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
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditServiceImplTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditServiceImpl auditService;

    private String cartId;
    private String userSSOId;
    private Cart cart;
    private Instant now;

    @BeforeEach
    void setUp() {
        cartId = "test-cart-123";
        userSSOId = "user@example.com";
        now = Instant.now();

        cart = Cart.builder()
                .cartId(cartId)
                .userSSOId(userSSOId)
                .creationDate(now.minusSeconds(3600))
                .lastUpdatedDate(now)
                .expirationDate(now.plusSeconds(86400))
                .build();
    }

    @Test
    void testLogAudit_CreateCart_Success() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Cart creation successfully", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCartId()).isEqualTo(cartId);
        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.CREATE_CART);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(capturedLog.getDescription()).isEqualTo("Cart creation successfully");
        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).isNotEqualTo(userSSOId);
        assertThat(capturedLog.getExpirationDate()).isEqualTo(cart.getExpirationDate());
        assertThat(capturedLog.getLastUpdatedDate()).isEqualTo(cart.getLastUpdatedDate());
        assertThat(capturedLog.getCartCreationDate()).isEqualTo(cart.getCreationDate());
        assertThat(capturedLog.getAuditTimestamp()).isNotNull();
    }

    @Test
    void testLogAudit_UpdateCart_Success() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, userSSOId, AuditAction.UPDATE_CART,
                AuditStatus.SUCCESS, "Cart update successfully", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.UPDATE_CART);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
    }

    @Test
    void testLogAudit_DeleteCart_Success() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, userSSOId, AuditAction.DELETE_CART_BY_CARTID,
                AuditStatus.SUCCESS, "Cart deletion successfully", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.DELETE_CART_BY_CARTID);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
    }

    @Test
    void testLogAudit_UpdateCartItem_Success() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, userSSOId, AuditAction.UPDATE_CART_ITEM,
                AuditStatus.SUCCESS, "Cart item update successfully", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.UPDATE_CART_ITEM);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
    }

    @Test
    void testLogAudit_DeleteCartItem_Success() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, userSSOId, AuditAction.DELETE_ITEM_BY_ITEM_ID,
                AuditStatus.SUCCESS, "Cart item deletion successfully", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.DELETE_ITEM_BY_ITEM_ID);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
    }

    @Test
    void testLogAudit_WithFailureStatus() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                AuditStatus.FAILURE, "Cart creation failed - Error: Invalid data", null);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.FAILURE);
        assertThat(capturedLog.getDescription()).contains("failed");
        assertThat(capturedLog.getExpirationDate()).isNull();
        assertThat(capturedLog.getLastUpdatedDate()).isNull();
        assertThat(capturedLog.getCartCreationDate()).isNull();
    }

    @Test
    void testLogAudit_WithNullCart() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, userSSOId, AuditAction.DELETE_CART_BY_CARTID,
                AuditStatus.SUCCESS, "Cart deleted", null);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCartId()).isEqualTo(cartId);
        assertThat(capturedLog.getExpirationDate()).isNull();
        assertThat(capturedLog.getLastUpdatedDate()).isNull();
        assertThat(capturedLog.getCartCreationDate()).isNull();
    }

    @Test
    void testLogAudit_UserIdHashing() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        String userId1 = "user1@example.com";
        String userId2 = "user2@example.com";

        auditService.logAudit(cartId, userId1, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test", cart);
        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());
        String hashedUser1 = auditLogCaptor.getValue().getCreatedBy();

        auditService.logAudit(cartId, userId2, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test", cart);
        verify(auditLogRepository, timeout(1000).times(2)).saveAuditLog(auditLogCaptor.capture());
        String hashedUser2 = auditLogCaptor.getValue().getCreatedBy();

        assertThat(hashedUser1).isNotEqualTo(userId1);
        assertThat(hashedUser2).isNotEqualTo(userId2);
        assertThat(hashedUser1).isNotEqualTo(hashedUser2);
        assertThat(hashedUser1).hasSize(64);
    }

    @Test
    void testLogAudit_RepositoryException_DoesNotThrow() {
        doThrow(new RuntimeException("Database error"))
                .when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        assertDoesNotThrow(() ->
                auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                        AuditStatus.SUCCESS, "Test", cart)
        );

        verify(auditLogRepository, timeout(1000)).saveAuditLog(any(AuditLog.class));
    }

    @Test
    void testGetAuditLogsByCartId_Success() {
        List<AuditLog> expectedLogs = Arrays.asList(
                AuditLog.builder()
                        .auditId("audit-1")
                        .cartId(cartId)
                        .action(AuditAction.CREATE_CART)
                        .status(AuditStatus.SUCCESS)
                        .build(),
                AuditLog.builder()
                        .auditId("audit-2")
                        .cartId(cartId)
                        .action(AuditAction.UPDATE_CART)
                        .status(AuditStatus.SUCCESS)
                        .build()
        );

        when(auditLogRepository.findByCartId(cartId)).thenReturn(expectedLogs);

        List<AuditLog> actualLogs = auditService.getAuditLogsByCartId(cartId);

        assertThat(actualLogs).hasSize(2);
        assertThat(actualLogs).isEqualTo(expectedLogs);
        verify(auditLogRepository).findByCartId(cartId);
    }

    @Test
    void testGetAuditLogsByCartId_EmptyList() {
        when(auditLogRepository.findByCartId(cartId)).thenReturn(List.of());

        List<AuditLog> actualLogs = auditService.getAuditLogsByCartId(cartId);

        assertThat(actualLogs).isEmpty();
        verify(auditLogRepository).findByCartId(cartId);
    }

    @Test
    void testLogAudit_AllAuditActions() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        AuditAction[] actions = {
                AuditAction.CREATE_CART,
                AuditAction.UPDATE_CART,
                AuditAction.DELETE_CART_BY_CARTID,
                AuditAction.UPDATE_CART_ITEM,
                AuditAction.DELETE_ITEM_BY_ITEM_ID
        };

        for (AuditAction action : actions) {
            auditService.logAudit(cartId, userSSOId, action,
                    AuditStatus.SUCCESS, "Test " + action, cart);
        }

        verify(auditLogRepository, timeout(1000).times(5)).saveAuditLog(auditLogCaptor.capture());

        List<AuditLog> capturedLogs = auditLogCaptor.getAllValues();
        assertThat(capturedLogs).hasSize(5);

        for (int i = 0; i < actions.length; i++) {
            assertThat(capturedLogs.get(i).getAction()).isEqualTo(actions[i]);
        }
    }

    @Test
    void testLogAudit_ConsistentHashingForSameUser() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test 1", cart);
        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());
        String hash1 = auditLogCaptor.getValue().getCreatedBy();

        auditService.logAudit(cartId, userSSOId, AuditAction.UPDATE_CART,
                AuditStatus.SUCCESS, "Test 2", cart);
        verify(auditLogRepository, timeout(1000).times(2)).saveAuditLog(auditLogCaptor.capture());
        String hash2 = auditLogCaptor.getAllValues().get(1).getCreatedBy();

        assertThat(hash1).isEqualTo(hash2);
    }

    @Test
    void testLogAudit_WithEmptyUserId_HashesCorrectly() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        auditService.logAudit(cartId, "", AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test with empty user", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).hasSize(64);
        assertThat(capturedLog.getCreatedBy()).isNotEqualTo("");
    }

    @Test
    void testLogAudit_WithSpecialCharactersInUserId_HashesCorrectly() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        String specialUserId = "user@domain.com!@#$%^&*()";
        auditService.logAudit(cartId, specialUserId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test with special chars", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).hasSize(64);
        assertThat(capturedLog.getCreatedBy()).isNotEqualTo(specialUserId);
    }

    @Test
    void testLogAudit_WithUnicodeUserId_HashesCorrectly() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        String unicodeUserId = "用户@测试.com";
        auditService.logAudit(cartId, unicodeUserId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test with unicode", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).hasSize(64);
        assertThat(capturedLog.getCreatedBy()).isNotEqualTo(unicodeUserId);
    }

    @Test
    void testLogAudit_WithLongUserId_HashesCorrectly() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        String longUserId = "very-long-user-id-" + "x".repeat(1000) + "@example.com";
        auditService.logAudit(cartId, longUserId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test with long user ID", cart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).hasSize(64);
        assertThat(capturedLog.getCreatedBy()).isNotEqualTo(longUserId);
    }

    @Test
    void testLogAudit_WithCartHavingAllNullFields_HandlesGracefully() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        Cart emptyCart = Cart.builder().build();

        auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Test with empty cart", emptyCart);

        verify(auditLogRepository, timeout(1000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();
        assertThat(capturedLog.getCartId()).isEqualTo(cartId);
        assertThat(capturedLog.getExpirationDate()).isNull();
        assertThat(capturedLog.getLastUpdatedDate()).isNull();
        assertThat(capturedLog.getCartCreationDate()).isNull();
    }

    @Test
    void testLogAudit_AsyncExecution_DoesNotBlockCaller() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        long startTime = System.currentTimeMillis();

        auditService.logAudit(cartId, userSSOId, AuditAction.CREATE_CART,
                AuditStatus.SUCCESS, "Async test", cart);

        long endTime = System.currentTimeMillis();
        long executionTime = endTime - startTime;

        assertThat(executionTime).isLessThan(100);

        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());
        assertThat(auditLogCaptor.getValue().getDescription()).isEqualTo("Async test");
    }

    @Test
    void testLogAudit_MultipleCallsInParallel_AllProcessed() {
        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        for (int i = 0; i < 5; i++) {
            auditService.logAudit(cartId + "-" + i, userSSOId, AuditAction.CREATE_CART,
                    AuditStatus.SUCCESS, "Parallel test " + i, cart);
        }

        verify(auditLogRepository, timeout(3000).times(5)).saveAuditLog(auditLogCaptor.capture());

        List<AuditLog> capturedLogs = auditLogCaptor.getAllValues();
        assertThat(capturedLogs).hasSize(5);

        for (int i = 0; i < 5; i++) {
            final int index = i;
            boolean found = capturedLogs.stream()
                    .anyMatch(log -> log.getCartId().equals(cartId + "-" + index));
            assertThat(found).isTrue();
        }
    }
}