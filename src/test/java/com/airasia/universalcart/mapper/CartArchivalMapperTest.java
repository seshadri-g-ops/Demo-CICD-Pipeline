package com.airasia.universalcart.mapper;

import com.airasia.universalcart.model.ArchivalCart;
import com.airasia.universalcart.model.Cart;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class CartArchivalMapperTest {

    private CartArchivalMapper cartArchivalMapper;

    @BeforeEach
    void setUp() {
        cartArchivalMapper = new CartArchivalMapper();
    }

    @Test
    void testToArchivedCartWithNullCart() {
        Instant archivedAt = Instant.now();
        ArchivalCart result = cartArchivalMapper.toArchivedCart(null, archivedAt);
        assertNull(result);
    }

    @Test
    void testToArchivedCartWithValidCart() {
        Instant creationDate = Instant.parse("2026-01-20T10:00:00Z");
        Instant lastUpdatedDate = Instant.parse("2026-01-25T15:30:00Z");
        Instant expirationDate = Instant.parse("2026-02-20T10:00:00Z");
        Instant archivedAt = Instant.parse("2026-01-28T12:00:00Z");

        List<Map<String, Object>> items = List.of(
                Map.of("itemId", "item-1", "itemName", "Flight Ticket"),
                Map.of("itemId", "item-2", "itemName", "Hotel Booking")
        );

        Cart cart = Cart.builder()
                .cartId("cart-123")
                .userSSOId("user-456")
                .tripPlannerId("trip-789")
                .expirationDate(expirationDate)
                .creationDate(creationDate)
                .lastUpdatedDate(lastUpdatedDate)
                .items(items)
                .build();

        ArchivalCart result = cartArchivalMapper.toArchivedCart(cart, archivedAt);

        assertNotNull(result);
        assertEquals("cart-123", result.getCartId());
        assertEquals("user-456", result.getUserSSOId());
        assertEquals("trip-789", result.getTripPlannerId());
        assertEquals(expirationDate, result.getExpirationDate());
        assertEquals(creationDate, result.getCreationDate());
        assertEquals(lastUpdatedDate, result.getLastUpdatedDate());
        assertEquals(items, result.getItems());
        assertEquals(archivedAt, result.getArchivedAt());
    }

    @Test
    void testToArchivedCartWithNullFields() {
        Cart cart = Cart.builder()
                .cartId("cart-123")
                .userSSOId(null)
                .tripPlannerId(null)
                .expirationDate(null)
                .creationDate(null)
                .lastUpdatedDate(null)
                .items(null)
                .build();

        Instant archivedAt = Instant.now();
        ArchivalCart result = cartArchivalMapper.toArchivedCart(cart, archivedAt);

        assertNotNull(result);
        assertEquals("cart-123", result.getCartId());
        assertNull(result.getUserSSOId());
        assertNull(result.getTripPlannerId());
        assertNull(result.getExpirationDate());
        assertNull(result.getCreationDate());
        assertNull(result.getLastUpdatedDate());
        assertNull(result.getItems());
        assertEquals(archivedAt, result.getArchivedAt());
    }

    @Test
    void testToArchivedCartWithEmptyItems() {
        Cart cart = Cart.builder()
                .cartId("cart-123")
                .userSSOId("user-456")
                .items(List.of())
                .build();

        Instant archivedAt = Instant.now();
        ArchivalCart result = cartArchivalMapper.toArchivedCart(cart, archivedAt);

        assertNotNull(result);
        assertEquals("cart-123", result.getCartId());
        assertNotNull(result.getItems());
        assertTrue(result.getItems().isEmpty());
        assertEquals(archivedAt, result.getArchivedAt());
    }
}
