package com.airasia.universalcart.mapper;

import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.dto.response.AuditLogResponse;
import com.airasia.universalcart.enums.AuditAction;
import com.airasia.universalcart.enums.AuditStatus;
import com.airasia.universalcart.model.AuditLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuditLogMapperTest {

    private AuditLog testAuditLog;
    private Instant now;

    @BeforeEach
    void setUp() {
        now = Instant.now();
        testAuditLog = AuditLog.builder()
                .auditId("audit-" + UniversalCartTestConstants.CART_ID)
                .cartId(UniversalCartTestConstants.CART_ID)
                .createdBy(UniversalCartTestConstants.USER_SSO_ID_1)
                .expirationDate(now.plusSeconds(86400))
                .action(AuditAction.CREATE_CART)
                .status(AuditStatus.SUCCESS)
                .description("Cart creation successfully")
                .lastUpdatedDate(now)
                .cartCreationDate(now.minusSeconds(3600))
                .auditTimestamp(now)
                .build();
    }

    @Test
    void testToResponse_WithValidAuditLog_ReturnsCorrectResponse() {
        AuditLogResponse response = AuditLogMapper.toResponse(testAuditLog);

        assertThat(response).isNotNull();
        assertThat(response.getAuditId()).isEqualTo(testAuditLog.getAuditId());
        assertThat(response.getCartId()).isEqualTo(testAuditLog.getCartId());
        assertThat(response.getCreatedBy()).isEqualTo(testAuditLog.getCreatedBy());
        assertThat(response.getExpirationDate()).isEqualTo(testAuditLog.getExpirationDate());
        assertThat(response.getAction()).isEqualTo(testAuditLog.getAction());
        assertThat(response.getStatus()).isEqualTo(testAuditLog.getStatus());
        assertThat(response.getDescription()).isEqualTo(testAuditLog.getDescription());
        assertThat(response.getLastUpdatedDate()).isEqualTo(testAuditLog.getLastUpdatedDate());
        assertThat(response.getCartCreationDate()).isEqualTo(testAuditLog.getCartCreationDate());
        assertThat(response.getAuditTimestamp()).isEqualTo(testAuditLog.getAuditTimestamp());
    }

    @Test
    void testToResponse_WithNullAuditLog_ReturnsNull() {
        AuditLogResponse response = AuditLogMapper.toResponse(null);

        assertThat(response).isNull();
    }

    @Test
    void testToResponse_WithMinimalAuditLog_ReturnsResponseWithNullFields() {
        AuditLog minimalLog = AuditLog.builder()
                .auditId("audit-minimal-" + UniversalCartTestConstants.CART_ID)
                .cartId(UniversalCartTestConstants.CART_ID)
                .action(AuditAction.DELETE_CART_BY_CARTID)
                .status(AuditStatus.FAILURE)
                .build();

        AuditLogResponse response = AuditLogMapper.toResponse(minimalLog);

        assertThat(response).isNotNull();
        assertThat(response.getAuditId()).isEqualTo("audit-minimal-" + UniversalCartTestConstants.CART_ID);
        assertThat(response.getCartId()).isEqualTo(UniversalCartTestConstants.CART_ID);
        assertThat(response.getAction()).isEqualTo(AuditAction.DELETE_CART_BY_CARTID);
        assertThat(response.getStatus()).isEqualTo(AuditStatus.FAILURE);
        assertThat(response.getCreatedBy()).isNull();
        assertThat(response.getExpirationDate()).isNull();
        assertThat(response.getDescription()).isNull();
        assertThat(response.getLastUpdatedDate()).isNull();
        assertThat(response.getCartCreationDate()).isNull();
        assertThat(response.getAuditTimestamp()).isNull();
    }

    @Test
    void testToResponse_WithAllAuditActions_MapsCorrectly() {
        AuditAction[] actions = {
                AuditAction.CREATE_CART,
                AuditAction.UPDATE_CART,
                AuditAction.DELETE_CART_BY_CARTID,
                AuditAction.UPDATE_CART_ITEM,
                AuditAction.DELETE_ITEM_BY_ITEM_ID
        };

        for (AuditAction action : actions) {
            AuditLog log = AuditLog.builder()
                    .auditId("audit-" + action.name())
                    .cartId(UniversalCartTestConstants.CART_ID)
                    .action(action)
                    .status(AuditStatus.SUCCESS)
                    .build();

            AuditLogResponse response = AuditLogMapper.toResponse(log);

            assertThat(response).isNotNull();
            assertThat(response.getAction()).isEqualTo(action);
        }
    }

    @Test
    void testToResponse_WithAllAuditStatuses_MapsCorrectly() {
        AuditStatus[] statuses = {AuditStatus.SUCCESS, AuditStatus.FAILURE};

        for (AuditStatus status : statuses) {
            AuditLog log = AuditLog.builder()
                    .auditId("audit-" + status.name())
                    .cartId(UniversalCartTestConstants.CART_ID)
                    .action(AuditAction.CREATE_CART)
                    .status(status)
                    .build();

            AuditLogResponse response = AuditLogMapper.toResponse(log);

            assertThat(response).isNotNull();
            assertThat(response.getStatus()).isEqualTo(status);
        }
    }

    @Test
    void testToResponseList_WithValidList_ReturnsCorrectResponseList() {
        AuditLog log1 = AuditLog.builder()
                .auditId("audit-1")
                .cartId(UniversalCartTestConstants.CART_ID)
                .action(AuditAction.CREATE_CART)
                .status(AuditStatus.SUCCESS)
                .description("Created")
                .auditTimestamp(now)
                .build();

        AuditLog log2 = AuditLog.builder()
                .auditId("audit-2")
                .cartId(UniversalCartTestConstants.CART_ID)
                .action(AuditAction.UPDATE_CART)
                .status(AuditStatus.SUCCESS)
                .description("Updated")
                .auditTimestamp(now.plusSeconds(60))
                .build();

        List<AuditLog> auditLogs = Arrays.asList(log1, log2);

        List<AuditLogResponse> responses = AuditLogMapper.toResponseList(auditLogs);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getAuditId()).isEqualTo("audit-1");
        assertThat(responses.get(0).getAction()).isEqualTo(AuditAction.CREATE_CART);
        assertThat(responses.get(1).getAuditId()).isEqualTo("audit-2");
        assertThat(responses.get(1).getAction()).isEqualTo(AuditAction.UPDATE_CART);
    }

    @Test
    void testToResponseList_WithEmptyList_ReturnsEmptyList() {
        List<AuditLog> emptyList = List.of();

        List<AuditLogResponse> responses = AuditLogMapper.toResponseList(emptyList);

        assertThat(responses).isEmpty();
    }

    @Test
    void testToResponseList_WithNullList_ReturnsEmptyList() {
        List<AuditLogResponse> responses = AuditLogMapper.toResponseList(null);

        assertThat(responses).isEmpty();
    }

    @Test
    void testToResponseList_WithListContainingNullElements_HandlesGracefully() {
        List<AuditLog> logsWithNull = Arrays.asList(
                testAuditLog,
                null,
                AuditLog.builder()
                        .auditId("audit-2")
                        .cartId(UniversalCartTestConstants.CART_ID)
                        .action(AuditAction.UPDATE_CART)
                        .status(AuditStatus.SUCCESS)
                        .build()
        );

        List<AuditLogResponse> responses = AuditLogMapper.toResponseList(logsWithNull);

        assertThat(responses).hasSize(3);
        assertThat(responses.get(0)).isNotNull();
        assertThat(responses.get(1)).isNull();
        assertThat(responses.get(2)).isNotNull();
    }

    @Test
    void testToResponseList_WithLargeList_HandlesCorrectly() {
        List<AuditLog> largeLogs = Arrays.asList(
                createAuditLog("1", AuditAction.CREATE_CART, AuditStatus.SUCCESS),
                createAuditLog("2", AuditAction.UPDATE_CART, AuditStatus.SUCCESS),
                createAuditLog("3", AuditAction.UPDATE_CART_ITEM, AuditStatus.SUCCESS),
                createAuditLog("4", AuditAction.DELETE_ITEM_BY_ITEM_ID, AuditStatus.SUCCESS),
                createAuditLog("5", AuditAction.DELETE_CART_BY_CARTID, AuditStatus.FAILURE)
        );

        List<AuditLogResponse> responses = AuditLogMapper.toResponseList(largeLogs);

        assertThat(responses).hasSize(5);
        for (int i = 0; i < responses.size(); i++) {
            assertThat(responses.get(i).getAuditId()).isEqualTo("audit-" + (i + 1));
        }
    }

    private AuditLog createAuditLog(String id, AuditAction action, AuditStatus status) {
        return AuditLog.builder()
                .auditId("audit-" + id)
                .cartId(UniversalCartTestConstants.CART_ID)
                .action(action)
                .status(status)
                .description("Test description " + id)
                .auditTimestamp(now.plusSeconds(Long.parseLong(id) * 60))
                .build();
    }

    @Test
    void testAuditLogMapper_ClassInstantiation_ForCoverage() {
        AuditLogMapper mapper = new AuditLogMapper();
        assertThat(mapper).isNotNull();
    }
}
