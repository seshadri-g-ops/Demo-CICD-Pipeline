package com.airasia.universalcart.util;

import com.airasia.sso.admin.SsoAdminManager;
import com.airasia.sso.models.DecodeResponse;
import com.airasia.universalcart.exceptions.ExceptionCodesAndMessages;
import com.airasia.universalcart.exceptions.ItemExpirationDateException;
import com.airasia.universalcart.exceptions.MissingItemExpirationDateException;
import com.airasia.universalcart.exceptions.UserAuthenticationException;
import io.telereso.kmp.core.Task;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CartUtilsTest {

    private String earliestExpiration;
    private String middleExpiration;
    private String latestExpiration;
    private Instant futureInstant;
    private Instant pastInstant;

    @BeforeEach
    void setUp() {
        earliestExpiration = "2029-12-31T23:59:59Z";
        middleExpiration = "2030-05-01T10:15:30Z";
        latestExpiration = "2031-01-01T00:00:00Z";
        futureInstant = Instant.parse("2099-01-01T00:00:00Z");
        pastInstant = Instant.parse("2025-01-01T00:00:00Z");
    }

    @Test
    void testGetEarliestExpirationItemDateReturnsEarliest() {
        List<Map<String, Object>> items = List.of(
                expirationDateItem(middleExpiration),
                expirationDateItem(earliestExpiration),
                expirationDateItem(latestExpiration)
        );
        Instant earliest = CartUtils.getEarliestExpirationItemDate(items);
        assertNotNull(earliest);
        assertEquals(Instant.parse(earliestExpiration), earliest);
    }

    @Test
    void testGetEarliestExpirationItemDateWhenItemsNull() {
        assertNull(CartUtils.getEarliestExpirationItemDate(null));
    }

    @Test
    void testGetEarliestExpirationItemDateWhenListWithoutExpirationThrows() {
        List<Map<String, Object>> items = List.of(Map.of("itemName", "flight"));
        assertThrows(MissingItemExpirationDateException.class,
                () -> CartUtils.getEarliestExpirationItemDate(items));
    }

    @Test
    void testGetEarliestExpirationItemDateWhenInvalidFormatThrows() {
        List<Map<String, Object>> items = List.of(expirationDateItem("invalid-date"));
        assertThrows(ItemExpirationDateException.class,
                () -> CartUtils.getEarliestExpirationItemDate(items));
    }

    @Test
    void testExtractItemExpirationDatesReturnsUtcInstants() {
        List<Map<String, Object>> items = List.of(
                expirationDateItem(middleExpiration),
                expirationDateItem(earliestExpiration)
        );
        List<Instant> instants = CartUtils.extractItemExpirationDates(items);
        assertEquals(2, instants.size());
        assertEquals(Instant.parse(middleExpiration), instants.get(0));
        assertEquals(Instant.parse(earliestExpiration), instants.get(1));
    }

    @Test
    void testExtractItemExpirationDatesWhenNullReturnsEmptyList() {
        List<Instant> instants = CartUtils.extractItemExpirationDates(null);
        assertNotNull(instants);
        assertTrue(instants.isEmpty());
    }

    @Test
    void testIsValidItemExpirationDateForFutureDate() {
        assertTrue(CartUtils.validateItemExpirationDate(futureInstant));
    }

    @Test
    void testIsValidItemExpirationDateForPastDate() {
        ItemExpirationDateException exception = assertThrows(ItemExpirationDateException.class,
                () -> CartUtils.validateItemExpirationDate(pastInstant));
        assertTrue(exception.getMessage().contains(pastInstant.toString()));
    }

    @Test
    void testIsValidItemExpirationDateWhenNullThrows() {
        assertThrows(ItemExpirationDateException.class,
                () -> CartUtils.validateItemExpirationDate(null));
    }

    @Test
    void testExtractUserSSOIdReturnsDecodedUserId() throws Exception {
        String token = "valid-token";
        DecodeResponse decodeResponse = Mockito.mock(DecodeResponse.class);
        Mockito.when(decodeResponse.getUserId()).thenReturn("user-123");

        SsoAdminManager manager = Mockito.mock(SsoAdminManager.class);
        @SuppressWarnings("unchecked")
        Task<DecodeResponse> task = Mockito.mock(Task.class);
        Mockito.when(task.get()).thenReturn(decodeResponse);
        Mockito.when(manager.verifyTokenWithPublicKey(token)).thenReturn(task);

        try (MockedStatic<SsoAdminManager> mockedStatic = Mockito.mockStatic(SsoAdminManager.class)) {
            mockedStatic.when(SsoAdminManager::getInstance).thenReturn(manager);

            String actual = CartUtils.extractUserSSOId(token);

            assertEquals("user-123", actual);
        }
    }

    @Test
    void testExtractUserSSOIdWhenDecodedUserBlankThrows() throws Exception {
        String token = "blank-user-token";
        DecodeResponse decodeResponse = Mockito.mock(DecodeResponse.class);
        Mockito.when(decodeResponse.getUserId()).thenReturn(" ");

        SsoAdminManager manager = Mockito.mock(SsoAdminManager.class);
        @SuppressWarnings("unchecked")
        Task<DecodeResponse> task = Mockito.mock(Task.class);
        Mockito.when(task.get()).thenReturn(decodeResponse);
        Mockito.when(manager.verifyTokenWithPublicKey(token)).thenReturn(task);

        try (MockedStatic<SsoAdminManager> mockedStatic = Mockito.mockStatic(SsoAdminManager.class)) {
            mockedStatic.when(SsoAdminManager::getInstance).thenReturn(manager);

            UserAuthenticationException exception = assertThrows(UserAuthenticationException.class,
                    () -> CartUtils.extractUserSSOId(token));

            assertEquals(ExceptionCodesAndMessages.INVALID_AUTHORIZATION_TOKEN.getMessage(), exception.getMessage());
        }
    }

    @Test
    void testExtractUserSSOIdWhenVerificationFailsThrowsInvalidAuthorization() throws Exception {
        String token = "error-token";
        SsoAdminManager manager = Mockito.mock(SsoAdminManager.class);
        @SuppressWarnings("unchecked")
        Task<DecodeResponse> task = Mockito.mock(Task.class);
        Mockito.when(task.get()).thenThrow(new RuntimeException("boom"));
        Mockito.when(manager.verifyTokenWithPublicKey(token)).thenReturn(task);

        try (MockedStatic<SsoAdminManager> mockedStatic = Mockito.mockStatic(SsoAdminManager.class)) {
            mockedStatic.when(SsoAdminManager::getInstance).thenReturn(manager);

            UserAuthenticationException exception = assertThrows(UserAuthenticationException.class,
                    () -> CartUtils.extractUserSSOId(token));

            assertEquals(ExceptionCodesAndMessages.INVALID_AUTHORIZATION_TOKEN.getMessage(), exception.getMessage());
        }
    }

    private Map<String, Object> expirationDateItem(String expirationDate) {
        return Map.of("expirationDate", expirationDate);
    }



}
