package com.airasia.universalcart.advice;

import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.dto.response.ErrorResponse;
import com.airasia.universalcart.exceptions.*;
import com.airasia.universalcart.helper.TimeProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.json.MappingJacksonInputMessage;
import org.springframework.http.MediaType;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;

import java.util.Collections;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.InjectMocks;

import static org.mockito.Mockito.mock;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Method;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UniversalCartExceptionHandlerTest {

    @Mock
    private TimeProvider timeProvider;

    @InjectMocks
    private UniversalCartExceptionHandler handler;

    @BeforeEach
    void setUp() {
        when(timeProvider.getUtcTimeNow()).thenReturn(Instant.now());
    }

    @Test
    void testHandleCartNotFoundException() {
        String message = ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.CART_ID);
        CartNotFoundException ex = new CartNotFoundException(
                ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getErrorCode(),
                message);
        ResponseEntity<ErrorResponse> response = handler.handleCartNotFoundException(ex);
        assertErrorResponse(response, HttpStatus.NOT_FOUND,
                ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getErrorCode(), message);
    }

    @Test
    void testHandleItemNotFoundException() {
        String message = ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.ITEM_ID);
        ItemNotFoundException ex = new ItemNotFoundException(
                ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getErrorCode(),
                message);
        ResponseEntity<ErrorResponse> response = handler.handleItemNotFoundException(ex);
        assertErrorResponse(response, HttpStatus.NOT_FOUND,
                ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getErrorCode(), message);
    }

    @Test
    void testHandleItemExpirationDateException() {
        String message = ExceptionCodesAndMessages.ITEM_EXPIRATION_DATE_EXCEPTION.getMessage(Instant.now());
        ItemExpirationDateException ex = new ItemExpirationDateException(
                ExceptionCodesAndMessages.ITEM_EXPIRATION_DATE_EXCEPTION.getErrorCode(),
                message);
        ResponseEntity<ErrorResponse> response = handler.handleItemExpirationDateException(ex);
        assertErrorResponse(response, HttpStatus.BAD_REQUEST,
                ExceptionCodesAndMessages.ITEM_EXPIRATION_DATE_EXCEPTION.getErrorCode(), message);
    }

    @Test
    void testHandleCartCreateException() {
        String message = ExceptionCodesAndMessages.CART_SAVE_FAILED.getMessage(UniversalCartTestConstants.CART_ID);
        CartCreateException ex = new CartCreateException(
                ExceptionCodesAndMessages.CART_SAVE_FAILED.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleCartCreateException(ex);
        assertErrorResponse(response, HttpStatus.INTERNAL_SERVER_ERROR,
                ExceptionCodesAndMessages.CART_SAVE_FAILED.getErrorCode(), message);
    }

    @Test
    void testHandleCartReadException() {
        String message = ExceptionCodesAndMessages.CART_FETCH_FAILED.getMessage(UniversalCartTestConstants.CART_ID);
        CartReadException ex = new CartReadException(
                ExceptionCodesAndMessages.CART_FETCH_FAILED.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleCartReadException(ex);
        assertErrorResponse(response, HttpStatus.INTERNAL_SERVER_ERROR,
                ExceptionCodesAndMessages.CART_FETCH_FAILED.getErrorCode(), message);
    }

    @Test
    void testHandleCartDeleteException() {
        String message = ExceptionCodesAndMessages.CART_DELETE_FAILED.getMessage(UniversalCartTestConstants.CART_ID);
        CartDeleteException ex = new CartDeleteException(
                ExceptionCodesAndMessages.CART_DELETE_FAILED.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleCartDeleteException(ex);
        assertErrorResponse(response, HttpStatus.INTERNAL_SERVER_ERROR,
                ExceptionCodesAndMessages.CART_DELETE_FAILED.getErrorCode(), message);
    }

    @Test
    void testHandleUserAuthenticationException() {
        String message = ExceptionCodesAndMessages.USER_AUTHENTICATION_EXCEPTION.getMessage(UniversalCartTestConstants.USER_SSO_ID);
        UserAuthenticationException ex = new UserAuthenticationException(
                ExceptionCodesAndMessages.USER_AUTHENTICATION_EXCEPTION.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleUserAuthenticationException(ex);
        assertErrorResponse(response, HttpStatus.UNAUTHORIZED,
                ExceptionCodesAndMessages.USER_AUTHENTICATION_EXCEPTION.getErrorCode(), message);
    }

    @Test
    void testHandleSystemFailureException() {
        String message = ExceptionCodesAndMessages.INTERNAL_SERVER_ERROR.getMessage(UniversalCartTestConstants.CART_ID);
        SystemFailureException ex = new SystemFailureException(
                ExceptionCodesAndMessages.INTERNAL_SERVER_ERROR.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleSystemFailureException(ex);
        assertErrorResponse(response, HttpStatus.INTERNAL_SERVER_ERROR,
                ExceptionCodesAndMessages.INTERNAL_SERVER_ERROR.getErrorCode(), message);
    }

    @Test
    void testHandleInvalidIdempotencyKeyException() {
        String message = ExceptionCodesAndMessages.INVALID_IDEMPOTENCY_KEY_EXCEPTION.getMessage();
        InvalidIdempotencyKeyException ex = new InvalidIdempotencyKeyException(
                ExceptionCodesAndMessages.INVALID_IDEMPOTENCY_KEY_EXCEPTION.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleInvalidIdempotencyKeyException(ex);
        assertErrorResponse(response, HttpStatus.BAD_REQUEST,
                ExceptionCodesAndMessages.INVALID_IDEMPOTENCY_KEY_EXCEPTION.getErrorCode(), message);
    }

    @Test
    void testHandleMissingItemExpirationDateException() {
        String message = ExceptionCodesAndMessages.MISSING_ITEM_EXPIRATION_DATE_EXCEPTION.getMessage();
        MissingItemExpirationDateException ex = new MissingItemExpirationDateException(
                ExceptionCodesAndMessages.MISSING_ITEM_EXPIRATION_DATE_EXCEPTION.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleMissingItemExpirationDateException(ex);
        assertErrorResponse(response, HttpStatus.BAD_REQUEST,
                ExceptionCodesAndMessages.MISSING_ITEM_EXPIRATION_DATE_EXCEPTION.getErrorCode(), message);
    }

    @Test
    void testHandleMissingCartItemException() {
        String message = ExceptionCodesAndMessages.MISSING_CART_ITEMS_EXCEPTION.getMessage();
        MissingCartItemException ex = new MissingCartItemException(
                ExceptionCodesAndMessages.MISSING_CART_ITEMS_EXCEPTION.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleMissingCartItemException(ex);
        assertErrorResponse(response, HttpStatus.BAD_REQUEST,
                ExceptionCodesAndMessages.MISSING_CART_ITEMS_EXCEPTION.getErrorCode(), message);
    }

    @Test
    void testHandleMissingRequestHeaderException() throws Exception {
        Method method = UniversalCartExceptionHandlerTest.class
                .getDeclaredMethod("sampleMethod", String.class);
        MethodParameter parameter = new MethodParameter(method, 0);
        MissingRequestHeaderException ex = new MissingRequestHeaderException(
                UniversalCartTestConstants.IDEMPOTENCY_KEY, parameter);
        ResponseEntity<ErrorResponse> response = handler.handleMissingRequestHeaderException(ex);
        String expectedMessage = ExceptionCodesAndMessages.MISSING_REQUEST_HEADERS.getMessage() +
                " : " + ex.getMessage();
        assertErrorResponse(response, HttpStatus.BAD_REQUEST,
                ExceptionCodesAndMessages.MISSING_REQUEST_HEADERS.getErrorCode(), expectedMessage);
    }

    @Test
    void testHandleHttpMessageNotReadableException() {
        HttpInputMessage httpInputMessage =
                new MappingJacksonInputMessage(new ByteArrayInputStream(new byte[0]), new HttpHeaders());
        HttpMessageNotReadableException ex =
                new HttpMessageNotReadableException(UniversalCartTestConstants.INVALID_JSON_PAYLOAD, httpInputMessage);
        ResponseEntity<ErrorResponse> response = handler.handleHttpMessageNotReadableException(ex);
        String expectedMessage = ExceptionCodesAndMessages.MISSING_REQUEST_BODY.getMessage() +
                " : " + UniversalCartTestConstants.INVALID_JSON_PAYLOAD;
        assertErrorResponse(response, HttpStatus.BAD_REQUEST,
                ExceptionCodesAndMessages.MISSING_REQUEST_BODY.getErrorCode(), expectedMessage);
    }

    @Test
    void testHandleGenericException() {
        Exception ex = new Exception(UniversalCartTestConstants.EXCEPTION_MESSAGE);
        ResponseEntity<ErrorResponse> response = handler.handleGenericException(ex);
        String expectedMessage = ExceptionCodesAndMessages.INTERNAL_SERVER_ERROR.getMessage() +
                " : " + UniversalCartTestConstants.EXCEPTION_MESSAGE;
        assertErrorResponse(response, HttpStatus.INTERNAL_SERVER_ERROR,
                ExceptionCodesAndMessages.INTERNAL_SERVER_ERROR.getErrorCode(), expectedMessage);
    }

    @Test
    void testHandleCartArchiveException() {
        String message = ExceptionCodesAndMessages.CART_ARCHIVE_FAILED.getMessage("cart-123");
        CartArchiveException ex = new CartArchiveException(
                ExceptionCodesAndMessages.CART_ARCHIVE_FAILED.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleCartArchiveException(ex);
        assertErrorResponse(response, HttpStatus.INTERNAL_SERVER_ERROR,
                ExceptionCodesAndMessages.CART_ARCHIVE_FAILED.getErrorCode(), message);
    }

    @Test
    void testHandleCartTaskEnqueueException() {
        String message = ExceptionCodesAndMessages.CART_TASK_ENQUEUE_FAILED.getMessage("cart-123");
        CartTaskEnqueueException ex = new CartTaskEnqueueException(
                ExceptionCodesAndMessages.CART_TASK_ENQUEUE_FAILED.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleCartTaskEnqueueException(ex);
        assertErrorResponse(response, HttpStatus.INTERNAL_SERVER_ERROR,
                ExceptionCodesAndMessages.CART_TASK_ENQUEUE_FAILED.getErrorCode(), message);
    }

    @Test
    void testHandleCartScanException() {
        String message = ExceptionCodesAndMessages.CART_FETCH_FAILED.getMessage("expired cart scan");
        CartScanException ex = new CartScanException(
                ExceptionCodesAndMessages.CART_FETCH_FAILED.getErrorCode(), message);
        ResponseEntity<ErrorResponse> response = handler.handleCartScanException(ex);
        assertErrorResponse(response, HttpStatus.INTERNAL_SERVER_ERROR,
                ExceptionCodesAndMessages.CART_FETCH_FAILED.getErrorCode(), message);
    }

    @Test
    void testHandleMethodArgumentNotValidException() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("archiveCartRequest", "cartId", "must not be blank");
        
        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(Collections.singletonList(fieldError));
        
        ResponseEntity<ErrorResponse> response = handler.handleMethodArgumentNotValidException(ex);
        
        assertNotNull(response);
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        ErrorResponse errorResponse = response.getBody();
        assertNotNull(errorResponse);
        assertEquals(HttpStatus.BAD_REQUEST.value(), errorResponse.getStatus());
        assertEquals("VALIDATION_ERROR", errorResponse.getErrorCode());
        assertTrue(errorResponse.getMessage().contains("Validation failed"));
        assertTrue(errorResponse.getMessage().contains("must not be blank"));
    }

    @Test
    void testHandleHttpMediaTypeNotSupportedException() {
        HttpMediaTypeNotSupportedException ex = new HttpMediaTypeNotSupportedException(
                MediaType.TEXT_PLAIN, Collections.singletonList(MediaType.APPLICATION_JSON));
        
        ResponseEntity<ErrorResponse> response = handler.handleHttpMediaTypeNotSupportedException(ex);
        
        assertNotNull(response);
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, response.getStatusCode());
        ErrorResponse errorResponse = response.getBody();
        assertNotNull(errorResponse);
        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(), errorResponse.getStatus());
        assertEquals("UNSUPPORTED_MEDIA_TYPE", errorResponse.getErrorCode());
        assertTrue(errorResponse.getMessage().contains("Unsupported media type"));
    }

    private void assertErrorResponse(ResponseEntity<ErrorResponse> response,
                                     HttpStatus expectedStatus,
                                     String expectedErrorCode,
                                     String expectedMessage) {
        assertNotNull(response);
        assertEquals(expectedStatus, response.getStatusCode());

        ErrorResponse actualErrorResponse = response.getBody();
        assertNotNull(actualErrorResponse);
        assertEquals(expectedStatus.value(), actualErrorResponse.getStatus());
        assertEquals(expectedErrorCode, actualErrorResponse.getErrorCode());
        assertEquals(expectedMessage, actualErrorResponse.getMessage());
        assertNotNull(actualErrorResponse.getTimestamp());
        assertInstanceOf(Instant.class, actualErrorResponse.getTimestamp());
    }

    @SuppressWarnings("unused")
    private void sampleMethod(String header) {
        // Used only for constructing MethodParameter in tests
    }
}
