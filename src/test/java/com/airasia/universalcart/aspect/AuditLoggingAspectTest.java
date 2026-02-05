package com.airasia.universalcart.aspect;

import com.airasia.universalcart.annotation.Auditable;
import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.dto.CartApiRequestDto;
import com.airasia.universalcart.enums.AuditAction;
import com.airasia.universalcart.enums.AuditStatus;
import com.airasia.universalcart.exceptions.CartNotFoundException;
import com.airasia.universalcart.model.Cart;
import com.airasia.universalcart.repository.CartRepository;
import com.airasia.universalcart.service.AuditService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLoggingAspectTest {

    @Mock
    private AuditService auditService;

    @Mock
    private CartRepository cartRepository;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private MethodSignature methodSignature;

    @InjectMocks
    private AuditLoggingAspect auditLoggingAspect;

    private Cart testCart;
    private String cartId;
    private String userSSOId;
    private CartApiRequestDto requestDto;

    @BeforeEach
    void setUp() {
        cartId = UniversalCartTestConstants.CART_ID;
        userSSOId = UniversalCartTestConstants.USER_SSO_ID_1;

        testCart = Cart.builder()
                .cartId(cartId)
                .userSSOId(userSSOId)
                .creationDate(Instant.now())
                .lastUpdatedDate(Instant.now())
                .build();

        requestDto = new CartApiRequestDto();
        //requestDto.setUserSSOId(userSSOId);
    }

    //@Test
    void testLogAudit_CreateCart_Success() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Cart creation");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId, requestDto};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(expectedResult);

        ArgumentCaptor<AuditAction> actionCaptor = ArgumentCaptor.forClass(AuditAction.class);
        ArgumentCaptor<AuditStatus> statusCaptor = ArgumentCaptor.forClass(AuditStatus.class);
        ArgumentCaptor<String> descriptionCaptor = ArgumentCaptor.forClass(String.class);

        verify(auditService).logAudit(
                eq(cartId),
                eq(userSSOId),
                actionCaptor.capture(),
                statusCaptor.capture(),
                descriptionCaptor.capture(),
                eq(testCart)
        );

        assertThat(actionCaptor.getValue()).isEqualTo(AuditAction.CREATE_CART);
        assertThat(statusCaptor.getValue()).isEqualTo(AuditStatus.SUCCESS);
        assertThat(descriptionCaptor.getValue()).contains("Cart creation successfully for cartId: " + cartId);
    }

    //@Test
    void testLogAudit_UpdateCart_Success() throws Throwable {
        Method method = createMockMethod(AuditAction.UPDATE_CART, "Cart update");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId, requestDto};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(expectedResult);

        ArgumentCaptor<AuditAction> actionCaptor = ArgumentCaptor.forClass(AuditAction.class);
        ArgumentCaptor<AuditStatus> statusCaptor = ArgumentCaptor.forClass(AuditStatus.class);

        verify(auditService).logAudit(
                eq(cartId),
                eq(userSSOId),
                actionCaptor.capture(),
                statusCaptor.capture(),
                anyString(),
                eq(testCart)
        );

        assertThat(actionCaptor.getValue()).isEqualTo(AuditAction.UPDATE_CART);
        assertThat(statusCaptor.getValue()).isEqualTo(AuditStatus.SUCCESS);
    }

    @Test
    void testLogAudit_DeleteCart_Success() throws Throwable {
        Method method = createMockMethod(AuditAction.DELETE_CART_BY_CARTID, "Cart deletion");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId};
        Object expectedResult = Boolean.FALSE;

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(expectedResult);

        ArgumentCaptor<AuditAction> actionCaptor = ArgumentCaptor.forClass(AuditAction.class);

        verify(cartRepository, times(1)).findByCartId(cartId);

        verify(auditService).logAudit(
                eq(cartId),
                anyString(),
                actionCaptor.capture(),
                eq(AuditStatus.SUCCESS),
                anyString(),
                eq(testCart)
        );

        assertThat(actionCaptor.getValue()).isEqualTo(AuditAction.DELETE_CART_BY_CARTID);
    }

   // @Test
    void testLogAudit_UpdateCartItem_Success() throws Throwable {
        String itemId = UniversalCartTestConstants.ITEM_ID;
        Method method = createMockMethod(AuditAction.UPDATE_CART_ITEM, "Cart item update");
        Object[] args = {cartId, itemId, UniversalCartTestConstants.IDEMPOTENCY_VALUE, requestDto};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(expectedResult);

        ArgumentCaptor<AuditAction> actionCaptor = ArgumentCaptor.forClass(AuditAction.class);

        verify(auditService).logAudit(
                eq(cartId),
                eq(userSSOId),
                actionCaptor.capture(),
                eq(AuditStatus.SUCCESS),
                anyString(),
                eq(testCart)
        );

        assertThat(actionCaptor.getValue()).isEqualTo(AuditAction.UPDATE_CART_ITEM);
    }

    @Test
    void testLogAudit_DeleteCartItem_Success() throws Throwable {
        String itemId = UniversalCartTestConstants.ITEM_ID;
        Method method = createMockMethod(AuditAction.DELETE_ITEM_BY_ITEM_ID, "Cart item deletion");
        Object[] args = {cartId, itemId, UniversalCartTestConstants.IDEMPOTENCY_VALUE};
        Object expectedResult = Boolean.FALSE;

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(expectedResult);

        ArgumentCaptor<AuditAction> actionCaptor = ArgumentCaptor.forClass(AuditAction.class);

        verify(cartRepository, times(1)).findByCartId(cartId);

        verify(auditService).logAudit(
                eq(cartId),
                anyString(),
                actionCaptor.capture(),
                eq(AuditStatus.SUCCESS),
                anyString(),
                eq(testCart)
        );

        assertThat(actionCaptor.getValue()).isEqualTo(AuditAction.DELETE_ITEM_BY_ITEM_ID);
    }

    //@Test
    void testLogAudit_NonDeleteOperation_FetchesCartAfterExecution() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Cart creation");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId, requestDto};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        auditLoggingAspect.logAudit(joinPoint);

        verify(cartRepository, times(1)).findByCartId(cartId);

        verify(auditService).logAudit(
                eq(cartId),
                eq(userSSOId),
                eq(AuditAction.CREATE_CART),
                eq(AuditStatus.SUCCESS),
                anyString(),
                eq(testCart)
        );
    }

    @Test
    void testLogAudit_DeleteOperation_PreservesCartDataBeforeDeletion() throws Throwable {
        Method method = createMockMethod(AuditAction.DELETE_CART_BY_CARTID, "Cart deletion");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId};
        Object expectedResult = Boolean.FALSE;

        Cart cartBeforeDeletion = Cart.builder()
                .cartId(cartId)
                .userSSOId(userSSOId)
                .creationDate(Instant.now().minusSeconds(3600))
                .lastUpdatedDate(Instant.now().minusSeconds(1800))
                .expirationDate(Instant.now().plusSeconds(86400))
                .build();

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(cartBeforeDeletion);

        auditLoggingAspect.logAudit(joinPoint);

        ArgumentCaptor<Cart> cartCaptor = ArgumentCaptor.forClass(Cart.class);
        verify(auditService).logAudit(
                eq(cartId),
                anyString(),
                eq(AuditAction.DELETE_CART_BY_CARTID),
                eq(AuditStatus.SUCCESS),
                anyString(),
                cartCaptor.capture()
        );

        Cart capturedCart = cartCaptor.getValue();
        assertThat(capturedCart).isNotNull();
        assertThat(capturedCart.getCartId()).isEqualTo(cartId);
        assertThat(capturedCart.getCreationDate()).isNotNull();
        assertThat(capturedCart.getLastUpdatedDate()).isNotNull();
        assertThat(capturedCart.getExpirationDate()).isNotNull();
    }

    //@Test
    void testLogAudit_WithException_LogsFailure() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Cart creation");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId, requestDto};
        CartNotFoundException exception = new CartNotFoundException("404", "Cart not found");

        when(joinPoint.getSignature()).thenReturn(methodSignature);
        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getArgs()).thenReturn(args);
        when(joinPoint.proceed()).thenThrow(exception);

        assertThrows(CartNotFoundException.class, () -> auditLoggingAspect.logAudit(joinPoint));

        ArgumentCaptor<AuditStatus> statusCaptor = ArgumentCaptor.forClass(AuditStatus.class);
        ArgumentCaptor<String> descriptionCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Cart> cartCaptor = ArgumentCaptor.forClass(Cart.class);

        verify(auditService).logAudit(
                eq(cartId),
                eq(userSSOId),
                eq(AuditAction.CREATE_CART),
                statusCaptor.capture(),
                descriptionCaptor.capture(),
                cartCaptor.capture()
        );

        assertThat(statusCaptor.getValue()).isEqualTo(AuditStatus.FAILURE);
        assertThat(descriptionCaptor.getValue()).contains("Cart creation failed for cartId: " + cartId);
        assertThat(descriptionCaptor.getValue()).contains("Cart not found");
    }

    @Test
    void testLogAudit_GetCart_SingleArgument() throws Throwable {
        Method method = createMockMethod(AuditAction.UPDATE_CART, "Cart retrieval");
        Object[] args = {cartId};
        Object expectedResult = testCart;

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(expectedResult);

        verify(auditService).logAudit(
                eq(cartId),
                eq("anonymousUser"),
                any(AuditAction.class),
                eq(AuditStatus.SUCCESS),
                anyString(),
                eq(testCart)
        );
    }

    @Test
    void testLogAudit_NoArguments_UnknownCartId() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Test");
        Object[] args = {};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(null)).thenReturn(null);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(expectedResult);

        verify(auditService).logAudit(
                isNull(),
                eq("anonymousUser"),
                any(AuditAction.class),
                eq(AuditStatus.SUCCESS),
                anyString(),
                isNull()
        );
    }

   // @Test
    void testExtractUserSSOId_FromRequest() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Test");
        Object[] args = {"idempotency-key", cartId, requestDto};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        auditLoggingAspect.logAudit(joinPoint);

        ArgumentCaptor<String> userCaptor = ArgumentCaptor.forClass(String.class);
        verify(auditService).logAudit(
                anyString(),
                userCaptor.capture(),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );

        assertThat(userCaptor.getValue()).isEqualTo(userSSOId);
    }

    @Test
    void testExtractUserSSOId_NoRequest_ReturnsAnonymous() throws Throwable {
        Method method = createMockMethod(AuditAction.DELETE_CART_BY_CARTID, "Test");
        Object[] args = {"idempotency-key", cartId};
        Object expectedResult = Boolean.FALSE;

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        auditLoggingAspect.logAudit(joinPoint);

        ArgumentCaptor<String> userCaptor = ArgumentCaptor.forClass(String.class);
        verify(auditService).logAudit(
                anyString(),
                userCaptor.capture(),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );

        assertThat(userCaptor.getValue()).isEqualTo("anonymousUser");
    }

    @Test
    void testGenerateDescription_AllActions() throws Throwable {
        AuditAction[] actions = {
                AuditAction.CREATE_CART,
                AuditAction.UPDATE_CART,
                AuditAction.DELETE_CART_BY_CARTID,
                AuditAction.UPDATE_CART_ITEM,
                AuditAction.DELETE_ITEM_BY_ITEM_ID
        };

        String[] expectedDescriptions = {
                "Cart creation",
                "Cart update",
                "Cart deletion",
                "Cart item update",
                "Cart item deletion"
        };

        for (int i = 0; i < actions.length; i++) {
            Method method = createMockMethod(actions[i], "Test");
            Object[] args = {"idempotency-key", cartId, requestDto};

            setupMocks(method, args, "Success");
            when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

            auditLoggingAspect.logAudit(joinPoint);

            ArgumentCaptor<String> descriptionCaptor = ArgumentCaptor.forClass(String.class);
            verify(auditService, times(i + 1)).logAudit(
                    anyString(),
                    anyString(),
                    any(AuditAction.class),
                    any(AuditStatus.class),
                    descriptionCaptor.capture(),
                    any()
            );

            assertThat(descriptionCaptor.getValue()).contains(expectedDescriptions[i]);
        }
    }

   // @Test
    void testLogAudit_CartNotFoundInRepository_NullCart() throws Throwable {
        Method method = createMockMethod(AuditAction.UPDATE_CART, "Cart update");
        Object[] args = {"idempotency-key", cartId, requestDto};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(null);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(expectedResult);

        verify(auditService).logAudit(
                eq(cartId),
                eq(userSSOId),
                any(AuditAction.class),
                eq(AuditStatus.SUCCESS),
                anyString(),
                isNull()
        );
    }

    @Test
    void testLogAudit_WithCustomDescription() throws Throwable {
        String customDescription = "Custom audit description";
        Method method = createMockMethod(AuditAction.CREATE_CART, customDescription);
        Object[] args = {"idempotency-key", cartId, requestDto};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        auditLoggingAspect.logAudit(joinPoint);

        ArgumentCaptor<String> descriptionCaptor = ArgumentCaptor.forClass(String.class);
        verify(auditService).logAudit(
                anyString(),
                anyString(),
                any(AuditAction.class),
                any(AuditStatus.class),
                descriptionCaptor.capture(),
                any()
        );

        assertThat(descriptionCaptor.getValue()).contains(customDescription);
    }

    @Test
    void testExtractCartId_SingleStringArgument_ReturnsFirstString() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Test");
        Object[] args = {cartId};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        auditLoggingAspect.logAudit(joinPoint);

        verify(auditService).logAudit(
                eq(cartId),
                eq("anonymousUser"),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );
    }

    @Test
    void testExtractCartId_TwoStringArguments_ReturnsSecondString() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Test");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        auditLoggingAspect.logAudit(joinPoint);

        verify(auditService).logAudit(
                eq(cartId),
                eq("anonymousUser"),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );
    }

    @Test
    void testExtractCartId_ThreeStringArguments_ReturnsFirstString() throws Throwable {
        Method method = createMockMethod(AuditAction.UPDATE_CART_ITEM, "Test");
        String itemId = UniversalCartTestConstants.ITEM_ID;
        Object[] args = {cartId, itemId, UniversalCartTestConstants.IDEMPOTENCY_VALUE};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        auditLoggingAspect.logAudit(joinPoint);

        verify(auditService).logAudit(
                eq(cartId),
                eq("anonymousUser"),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );
    }

    @Test
    void testExtractCartId_NoStringArguments_ReturnsUnknown() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Test");
        Object[] args = {123, requestDto};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(null)).thenReturn(null);

        auditLoggingAspect.logAudit(joinPoint);

        verify(auditService).logAudit(
                isNull(),
                any(String.class),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );
    }

    @Test
    void testExtractCartId_MixedArgumentTypes_ExtractsStringsOnly() throws Throwable {
        Method method = createMockMethod(AuditAction.UPDATE_CART_ITEM, "Test");
        Object[] args = {cartId, 123, UniversalCartTestConstants.ITEM_ID, requestDto, UniversalCartTestConstants.IDEMPOTENCY_VALUE};
        Object expectedResult = "Success";

        setupMocks(method, args, expectedResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        auditLoggingAspect.logAudit(joinPoint);

        verify(auditService).logAudit(
                eq(cartId),
                any(String.class),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );
    }

    private void setupMocks(Method method, Object[] args, Object result) throws Throwable {
        when(joinPoint.getSignature()).thenReturn(methodSignature);
        when(methodSignature.getMethod()).thenReturn(method);
        when(joinPoint.getArgs()).thenReturn(args);
        when(joinPoint.proceed()).thenReturn(result);
    }

    @Test
    void testLogAudit_DuplicateRequest_ApiResponse_SkipsAuditLogging() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Cart creation");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId, requestDto};

        com.airasia.universalcart.dto.response.ApiResponse duplicateResponse =
                com.airasia.universalcart.dto.response.ApiResponse.builder()
                        .isDuplicateRequest(true)
                        .isNewCart(false)
                        .cartApiResponse(null)
                        .build();

        setupMocks(method, args, duplicateResponse);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(duplicateResponse);

        verify(auditService, never()).logAudit(
                anyString(),
                anyString(),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );

        verify(cartRepository, never()).findByCartId(anyString());
    }

    @Test
    void testLogAudit_DuplicateRequest_BooleanTrue_SkipsAuditLogging() throws Throwable {
        Method method = createMockMethod(AuditAction.DELETE_CART_BY_CARTID, "Cart deletion");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId};

        Boolean duplicateResult = Boolean.TRUE;

        setupMocks(method, args, duplicateResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(Boolean.TRUE);

        verify(auditService, never()).logAudit(
                anyString(),
                anyString(),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );

        verify(cartRepository, times(1)).findByCartId(cartId);
    }

    @Test
    void testLogAudit_DuplicateRequest_DeleteItem_BooleanTrue_SkipsAuditLogging() throws Throwable {
        String itemId = UniversalCartTestConstants.ITEM_ID;
        Method method = createMockMethod(AuditAction.DELETE_ITEM_BY_ITEM_ID, "Cart item deletion");
        Object[] args = {cartId, itemId, UniversalCartTestConstants.IDEMPOTENCY_VALUE};

        Boolean duplicateResult = Boolean.TRUE;

        setupMocks(method, args, duplicateResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(Boolean.TRUE);

        verify(auditService, never()).logAudit(
                anyString(),
                anyString(),
                any(AuditAction.class),
                any(AuditStatus.class),
                anyString(),
                any()
        );

        verify(cartRepository, times(1)).findByCartId(cartId);
    }

    //@Test
    void testLogAudit_NonDuplicateRequest_ApiResponse_LogsAudit() throws Throwable {
        Method method = createMockMethod(AuditAction.CREATE_CART, "Cart creation");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId, requestDto};

        com.airasia.universalcart.dto.response.ApiResponse nonDuplicateResponse =
                com.airasia.universalcart.dto.response.ApiResponse.builder()
                        .isDuplicateRequest(false)
                        .isNewCart(true)
                        .cartApiResponse(null)
                        .build();

        setupMocks(method, args, nonDuplicateResponse);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(nonDuplicateResponse);

        verify(auditService, times(1)).logAudit(
                eq(cartId),
                eq(userSSOId),
                eq(AuditAction.CREATE_CART),
                eq(AuditStatus.SUCCESS),
                anyString(),
                eq(testCart)
        );
    }

    @Test
    void testLogAudit_NonDuplicateRequest_BooleanFalse_LogsAudit() throws Throwable {
        Method method = createMockMethod(AuditAction.DELETE_CART_BY_CARTID, "Cart deletion");
        Object[] args = {UniversalCartTestConstants.IDEMPOTENCY_VALUE, cartId};

        Boolean nonDuplicateResult = Boolean.FALSE;

        setupMocks(method, args, nonDuplicateResult);
        when(cartRepository.findByCartId(cartId)).thenReturn(testCart);

        Object result = auditLoggingAspect.logAudit(joinPoint);

        assertThat(result).isEqualTo(Boolean.FALSE);

        verify(auditService, times(1)).logAudit(
                eq(cartId),
                anyString(),
                eq(AuditAction.DELETE_CART_BY_CARTID),
                eq(AuditStatus.SUCCESS),
                anyString(),
                eq(testCart)
        );
    }

    private Method createMockMethod(AuditAction action, String description) throws NoSuchMethodException {
        Method method = mock(Method.class);
        Auditable auditable = mock(Auditable.class);
        when(auditable.action()).thenReturn(action);
        when(auditable.description()).thenReturn(description);
        when(method.getAnnotation(Auditable.class)).thenReturn(auditable);
        when(method.getName()).thenReturn("testMethod");
        return method;
    }
}
