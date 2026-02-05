package com.airasia.universalcart.api.controller;

import com.airasia.universalcart.dto.response.AuditLogResponse;
import com.airasia.universalcart.enums.AuditAction;
import com.airasia.universalcart.enums.AuditStatus;
import com.airasia.universalcart.model.AuditLog;
import com.airasia.universalcart.service.AuditService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InternalAuditControllerTest {

    @Mock
    private AuditService auditService;

    @InjectMocks
    private InternalAuditController internalAuditController;

    private String cartId;
    private List<AuditLog> testAuditLogs;
    private Instant now;

    @BeforeEach
    void setUp() {
        cartId = "test-cart-123";
        now = Instant.now();

        AuditLog log1 = AuditLog.builder()
                .auditId("audit-1")
                .cartId(cartId)
                .createdBy("hashed-user-1")
                .action(AuditAction.CREATE_CART)
                .status(AuditStatus.SUCCESS)
                .description("Cart creation successfully")
                .auditTimestamp(now.minusSeconds(3600))
                .build();

        AuditLog log2 = AuditLog.builder()
                .auditId("audit-2")
                .cartId(cartId)
                .createdBy("hashed-user-2")
                .action(AuditAction.UPDATE_CART)
                .status(AuditStatus.SUCCESS)
                .description("Cart update successfully")
                .auditTimestamp(now.minusSeconds(1800))
                .build();

        testAuditLogs = Arrays.asList(log1, log2);
    }

    @Test
    void testGetAuditLogs_Success_ReturnsAuditLogsList() {
        when(auditService.getAuditLogsByCartId(cartId)).thenReturn(testAuditLogs);

        ResponseEntity<List<AuditLogResponse>> response = internalAuditController.getAuditLogs(cartId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).hasSize(2);

        verify(auditService).getAuditLogsByCartId(cartId);
    }

    @Test
    void testGetAuditLogs_EmptyResult_ReturnsEmptyList() {
        when(auditService.getAuditLogsByCartId(cartId)).thenReturn(List.of());

        ResponseEntity<List<AuditLogResponse>> response = internalAuditController.getAuditLogs(cartId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).isEmpty();

        verify(auditService).getAuditLogsByCartId(cartId);
    }

    @Test
    void testGetAuditLogs_WithDifferentCartId_CallsServiceWithCorrectParameter() {
        String differentCartId = "different-cart-456";
        when(auditService.getAuditLogsByCartId(differentCartId)).thenReturn(List.of());

        internalAuditController.getAuditLogs(differentCartId);

        verify(auditService).getAuditLogsByCartId(differentCartId);
    }

    @Test
    void testGetAuditLogs_WithSpecialCharactersInCartId_HandlesCorrectly() {
        String specialCartId = "cart-with-special-chars-@#$%";
        when(auditService.getAuditLogsByCartId(specialCartId)).thenReturn(List.of());

        ResponseEntity<List<AuditLogResponse>> response = internalAuditController.getAuditLogs(specialCartId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        verify(auditService).getAuditLogsByCartId(specialCartId);
    }

    @Test
    void testGetAuditLogs_AllAuditActions_ReturnsCorrectMappedResponses() {
        List<AuditLog> allActionLogs = Arrays.asList(
                createAuditLog("1", AuditAction.CREATE_CART, AuditStatus.SUCCESS),
                createAuditLog("2", AuditAction.UPDATE_CART, AuditStatus.SUCCESS),
                createAuditLog("3", AuditAction.DELETE_CART_BY_CARTID, AuditStatus.SUCCESS),
                createAuditLog("4", AuditAction.UPDATE_CART_ITEM, AuditStatus.SUCCESS),
                createAuditLog("5", AuditAction.DELETE_ITEM_BY_ITEM_ID, AuditStatus.SUCCESS)
        );

        when(auditService.getAuditLogsByCartId(cartId)).thenReturn(allActionLogs);

        ResponseEntity<List<AuditLogResponse>> response = internalAuditController.getAuditLogs(cartId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(5);
        verify(auditService).getAuditLogsByCartId(cartId);
    }

    @Test
    void testGetAuditLogs_WithNullFields_HandlesGracefully() {
        AuditLog logWithNulls = AuditLog.builder()
                .auditId("audit-with-nulls")
                .cartId(cartId)
                .action(AuditAction.CREATE_CART)
                .status(AuditStatus.SUCCESS)
                .build();

        when(auditService.getAuditLogsByCartId(cartId)).thenReturn(List.of(logWithNulls));

        ResponseEntity<List<AuditLogResponse>> response = internalAuditController.getAuditLogs(cartId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        verify(auditService).getAuditLogsByCartId(cartId);
    }

    @Test
    void testGetAuditLogs_VerifyResponseStructure_ContainsAllFields() {
        AuditLog completeLog = AuditLog.builder()
                .auditId("complete-audit")
                .cartId(cartId)
                .createdBy("hashed-user")
                .expirationDate(now.plusSeconds(86400))
                .action(AuditAction.CREATE_CART)
                .status(AuditStatus.SUCCESS)
                .description("Complete audit log")
                .lastUpdatedDate(now)
                .cartCreationDate(now.minusSeconds(3600))
                .auditTimestamp(now)
                .build();

        when(auditService.getAuditLogsByCartId(cartId)).thenReturn(List.of(completeLog));

        ResponseEntity<List<AuditLogResponse>> response = internalAuditController.getAuditLogs(cartId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        
        AuditLogResponse auditResponse = response.getBody().get(0);
        assertThat(auditResponse.getAuditId()).isEqualTo("complete-audit");
        assertThat(auditResponse.getCartId()).isEqualTo(cartId);
        assertThat(auditResponse.getCreatedBy()).isEqualTo("hashed-user");
        assertThat(auditResponse.getAction()).isEqualTo(AuditAction.CREATE_CART);
        assertThat(auditResponse.getStatus()).isEqualTo(AuditStatus.SUCCESS);
        
        verify(auditService).getAuditLogsByCartId(cartId);
    }

    @Test
    void testGetAuditLogs_AllAuditStatuses_ReturnsCorrectStatuses() {
        List<AuditLog> allStatusLogs = Arrays.asList(
                createAuditLog("1", AuditAction.CREATE_CART, AuditStatus.SUCCESS),
                createAuditLog("2", AuditAction.UPDATE_CART, AuditStatus.FAILURE)
        );

        when(auditService.getAuditLogsByCartId(cartId)).thenReturn(allStatusLogs);

        ResponseEntity<List<AuditLogResponse>> response = internalAuditController.getAuditLogs(cartId);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(2);
        assertThat(response.getBody().get(0).getStatus()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(response.getBody().get(1).getStatus()).isEqualTo(AuditStatus.FAILURE);
        
        verify(auditService).getAuditLogsByCartId(cartId);
    }

    @Test
    void testGetAuditLogs_ServiceMethodCalled_WithCorrectParameter() {
        when(auditService.getAuditLogsByCartId(cartId)).thenReturn(List.of());

        internalAuditController.getAuditLogs(cartId);

        verify(auditService).getAuditLogsByCartId(cartId);
    }

    private AuditLog createAuditLog(String id, AuditAction action, AuditStatus status) {
        return AuditLog.builder()
                .auditId("audit-" + id)
                .cartId(cartId)
                .createdBy("hashed-user-" + id)
                .action(action)
                .status(status)
                .description("Test description " + id)
                .auditTimestamp(now.minusSeconds(Long.parseLong(id) * 300))
                .build();
    }
}
