/*
package com.airasia.universalcart.audit;

import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.dto.CartApiRequestDto;
import com.airasia.universalcart.dto.response.ApiResponse;
import com.airasia.universalcart.dto.response.CartApiResponse;
import com.airasia.universalcart.enums.AuditAction;
import com.airasia.universalcart.enums.AuditStatus;
import com.airasia.universalcart.exceptions.CartNotFoundException;
import com.airasia.universalcart.exceptions.InvalidIdempotencyKeyException;
import com.airasia.universalcart.model.AuditLog;
import com.airasia.universalcart.model.Cart;
import com.airasia.universalcart.repository.AuditLogRepository;
import com.airasia.universalcart.repository.CartRepository;
import com.airasia.universalcart.service.AuditService;
import com.airasia.universalcart.service.CartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("local")
@TestPropertySource(properties = {
        "universal-cart.idempotency-key-ttl-in-minutes=60",
        "cart.pagination.pageSize=10"
})
@DisplayName("Audit Logging - Success and Failure Scenarios")
public class AuditLoggingSuccessFailureTest {

    @Autowired
    private CartService cartService;

    @Autowired
    private AuditService auditService;

    @MockitoBean
    private CartRepository cartRepository;

    @MockitoBean
    private AuditLogRepository auditLogRepository;

    private String cartId;
    private String userSSOId;
    private String idempotencyKey;
    private CartApiRequestDto requestDto;
    private Cart testCart;

    @BeforeEach
    void setUp() {
        cartId = "test-cart-" + UUID.randomUUID();
        userSSOId = "test-user@example.com";
        idempotencyKey = "idempotency-" + UUID.randomUUID();

        requestDto = new CartApiRequestDto();
        requestDto.setUserSSOId(userSSOId);

        Map<String, Object> item = new HashMap<>();
        item.put("itemId", "item-1");
        item.put("name", "Test Product");
        item.put("price", 99.99);
        item.put("quantity", 2);
        item.put("expirationDate", Instant.now().plusSeconds(86400).toString());

        requestDto.setItems(List.of(item));

        testCart = Cart.builder()
                .cartId(cartId)
                .userSSOId(userSSOId)
                .items(List.of(item))
                .creationDate(Instant.now())
                .lastUpdatedDate(Instant.now())
                .expirationDate(Instant.now().plusSeconds(86400))
                .build();
    }

    @Test
    @DisplayName("SUCCESS: Create Cart - Should log SUCCESS audit")
    void testCreateCart_Success_LogsSuccessAudit() {
        when(cartRepository.findByCartId(cartId)).thenReturn(null, testCart);
        when(cartRepository.saveCart(any(Cart.class))).thenReturn(testCart);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        ApiResponse response = cartService.createOrUpdateCart(idempotencyKey, cartId, requestDto);

        assertThat(response).isNotNull();
        assertThat(response.isNewCart()).isTrue();

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();

        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.CREATE_CART);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(capturedLog.getCartId()).isEqualTo(cartId);
        assertThat(capturedLog.getDescription()).contains("successfully");
        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).isNotEqualTo(userSSOId);
    }

    @Test
    @DisplayName("SUCCESS: Update Cart - Should log SUCCESS audit")
    void testUpdateCart_Success_LogsSuccessAudit() {
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);
        when(cartRepository.saveCart(any(Cart.class))).thenReturn(testCart);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        ApiResponse response = cartService.updateCartByCartId(idempotencyKey, cartId, requestDto);

        assertThat(response).isNotNull();

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();

        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.UPDATE_CART);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(capturedLog.getDescription()).contains("successfully");
    }

    @Test
    @DisplayName("SUCCESS: Delete Cart - Should log SUCCESS audit")
    void testDeleteCart_Success_LogsSuccessAudit() {
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);
        when(cartRepository.deleteCartByCartId(cartId, UniversalCartTestConstants.USER_SSO_ID)).thenReturn(true);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        Boolean result = cartService.deleteCart(idempotencyKey, cartId, UniversalCartTestConstants.USER_SSO_ID);

        assertThat(result).isFalse();

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();

        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.DELETE_CART_BY_CARTID);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(capturedLog.getDescription()).contains("successfully");
    }

    @Test
    @DisplayName("FAILURE: Update Cart - Cart Not Found - Should log FAILURE audit")
    void testUpdateCart_CartNotFound_LogsFailureAudit() {
        when(cartRepository.findByCartId(cartId)).thenReturn(null);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        assertThrows(CartNotFoundException.class, () ->
                cartService.updateCartByCartId(idempotencyKey, cartId, requestDto)
        );

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();

        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.UPDATE_CART);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.FAILURE);
        assertThat(capturedLog.getCartId()).isEqualTo(cartId);
        assertThat(capturedLog.getDescription()).contains("failed");
        assertThat(capturedLog.getDescription()).contains("Cart not found");
    }

    @Test
    @DisplayName("FAILURE: Delete Cart - Cart Not Found - Should log FAILURE audit")
    void testDeleteCart_CartNotFound_LogsFailureAudit() {
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);
        when(cartRepository.deleteCartByCartId(cartId, userSSOId)).thenReturn(false);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        assertThrows(CartNotFoundException.class, () ->
                cartService.deleteCart(idempotencyKey, cartId, UniversalCartTestConstants.USER_SSO_ID)
        );

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();

        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.DELETE_CART_BY_CARTID);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.FAILURE);
        assertThat(capturedLog.getDescription()).contains("failed");
    }

    @Test
    @DisplayName("FAILURE: Update Cart - Invalid Idempotency Key - Should log FAILURE audit")
    void testUpdateCart_InvalidIdempotencyKey_LogsFailureAudit() {
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        assertThrows(InvalidIdempotencyKeyException.class, () ->
                cartService.updateCartByCartId("", cartId, requestDto)
        );

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();

        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.UPDATE_CART);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.FAILURE);
        assertThat(capturedLog.getDescription()).contains("failed");
    }

    @Test
    @DisplayName("SUCCESS: Update Cart Item - Should log SUCCESS audit")
    void testUpdateCartItem_Success_LogsSuccessAudit() {
        String itemId = "item-1";
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);
        when(cartRepository.saveCart(any(Cart.class))).thenReturn(testCart);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        ApiResponse response = cartService.updateCartItem(cartId, itemId, idempotencyKey, requestDto);

        assertThat(response).isNotNull();

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();

        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.UPDATE_CART_ITEM);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(capturedLog.getDescription()).contains("successfully");
    }

    @Test
    @DisplayName("SUCCESS: Delete Cart Item - Should log SUCCESS audit")
    void testDeleteCartItem_Success_LogsSuccessAudit() {
        String itemId = "item-1";

        Map<String, Object> item = new HashMap<>();
        item.put("itemId", "item-1");
        item.put("name", "Test Product");
        item.put("price", 99.99);

        List<Map<String, Object>> mutableItems = new ArrayList<>();
        mutableItems.add(item);

        Cart cartWithMutableItems = Cart.builder()
                .cartId(cartId)
                .userSSOId(userSSOId)
                .items(mutableItems)
                .creationDate(Instant.now())
                .lastUpdatedDate(Instant.now())
                .expirationDate(Instant.now().plusSeconds(86400))
                .build();

        when(cartRepository.findByCartId(cartId)).thenReturn(cartWithMutableItems);
        when(cartRepository.saveCart(any(Cart.class))).thenReturn(cartWithMutableItems);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        Boolean result = cartService.deleteItemByItemId(cartId, itemId, idempotencyKey, userSSOId);

        assertThat(result).isFalse();

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();

        assertThat(capturedLog.getAction()).isEqualTo(AuditAction.DELETE_ITEM_BY_ITEM_ID);
        assertThat(capturedLog.getStatus()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(capturedLog.getDescription()).contains("successfully");
    }

    @Test
    @DisplayName("VERIFY: All 5 Audit Actions Work Correctly")
    void testAllAuditActions_VerifyCorrectLogging() {
        when(cartRepository.findByCartId(cartId)).thenReturn(null, testCart, testCart, testCart, testCart);
        when(cartRepository.saveCart(any(Cart.class))).thenReturn(testCart);
        when(cartRepository.deleteCartByCartId(cartId, userSSOId)).thenReturn(true);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        cartService.createOrUpdateCart(idempotencyKey + "-1", cartId, requestDto);
        cartService.updateCartByCartId(idempotencyKey + "-2", cartId, requestDto);
        cartService.updateCartItem(cartId, "item-1", idempotencyKey + "-3", requestDto);
        cartService.deleteItemByItemId(cartId, "item-1", idempotencyKey + "-4", userSSOId);
        cartService.deleteCart(idempotencyKey + "-5", cartId, userSSOId);

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(3000).atLeast(5)).saveAuditLog(auditLogCaptor.capture());

        List<AuditLog> capturedLogs = auditLogCaptor.getAllValues();

        Map<AuditAction, Long> actionCounts = new HashMap<>();
        for (AuditLog log : capturedLogs) {
            actionCounts.put(log.getAction(), actionCounts.getOrDefault(log.getAction(), 0L) + 1);
        }

        assertThat(actionCounts.keySet()).contains(
                AuditAction.CREATE_CART,
                AuditAction.UPDATE_CART,
                AuditAction.UPDATE_CART_ITEM,
                AuditAction.DELETE_ITEM_BY_ITEM_ID,
                AuditAction.DELETE_CART_BY_CARTID
        );
    }

    @Test
    @DisplayName("VERIFY: User ID Hashing Works Correctly")
    void testUserIdHashing_VerifyPrivacy() {
        when(cartRepository.findByCartId(cartId)).thenReturn(null, testCart);
        when(cartRepository.saveCart(any(Cart.class))).thenReturn(testCart);
        doNothing().when(auditLogRepository).saveAuditLog(any(AuditLog.class));

        cartService.createOrUpdateCart(idempotencyKey, cartId, requestDto);

        ArgumentCaptor<AuditLog> auditLogCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository, timeout(2000)).saveAuditLog(auditLogCaptor.capture());

        AuditLog capturedLog = auditLogCaptor.getValue();

        assertThat(capturedLog.getCreatedBy()).isNotNull();
        assertThat(capturedLog.getCreatedBy()).isNotEqualTo(userSSOId);
        assertThat(capturedLog.getCreatedBy()).hasSize(64);
    }
}
*/
