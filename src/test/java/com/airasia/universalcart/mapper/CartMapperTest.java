package com.airasia.universalcart.mapper;

import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.dto.CartApiRequestDto;
import com.airasia.universalcart.dto.response.CartApiResponse;
import com.airasia.universalcart.dto.response.CartListResponse;
import com.airasia.universalcart.dto.response.PageInfo;
import com.airasia.universalcart.model.Cart;
import com.airasia.universalcart.model.CartPaginationResult;
import com.airasia.universalcart.util.CartUtils;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class CartMapperTest {

    @Test
    void testMapToCart() {
        List<Map<String, Object>> items = prepareTestItems();

        CartApiRequestDto request = CartApiRequestDto.builder()
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLAN_ID_1)
                .items(items)
                .build();

        Cart cart = CartMapper.mapToCart(request);

        assertNotNull(cart);
        assertEquals(UniversalCartTestConstants.TRIP_PLAN_ID_1, cart.getTripPlannerId());
        assertEquals(3, cart.getItems().size());

        Instant expectedEarliestExpiration = CartUtils.getEarliestExpirationItemDate(items);

        assertEquals(expectedEarliestExpiration, cart.getExpirationDate());
        cart.getItems().forEach(item -> {
            assertNotNull(item.get("itemId"));
            assertFalse(item.get("itemId").toString().isEmpty());
        });

    }


    @Test
    void testMapToCartWhenItemsAreNull() {

        CartApiRequestDto request = CartApiRequestDto.builder()
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLAN_ID_1)
                .items(null)
                .build();

        Cart cart = CartMapper.mapToCart(request);

        assertNotNull(cart);
        assertNull(cart.getItems());
        assertNull(cart.getExpirationDate());
    }

    @Test
    void testMapToCartResponseMapAllFields() {
        Instant now = Instant.now();
        List<Map<String, Object>> expectedItems = prepareTestItems();

        Cart cart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID_1)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLAN_ID_1)
                .items(expectedItems)
                .creationDate(now.minusSeconds(86400))
                .lastUpdatedDate(now)
                .expirationDate(now.plusSeconds(172800))
                .build();

        CartApiResponse response = CartMapper.mapToCartResponse(cart);

        assertNotNull(response);
        assertEquals(cart.getCartId(), response.getCartId());
        assertEquals(cart.getUserSSOId(), response.getUserSSOId());
        assertEquals(cart.getTripPlannerId(), response.getTripPlannerId());
        assertEquals(cart.getCreationDate(), response.getCreationDate());
        assertEquals(cart.getLastUpdatedDate(), response.getLastUpdatedDate());
        assertEquals(cart.getExpirationDate(), response.getExpirationDate());

        assertNotNull(response.getItems());
        assertEquals(expectedItems.size(), response.getItems().size());

        for (int i = 0; i < expectedItems.size(); i++) {
            Map<String, Object> expectedItem = expectedItems.get(i);
            Map<String, Object> actualItem = response.getItems().get(i);

            assertEquals(expectedItem.get("itemName"), actualItem.get("itemName"));
            assertEquals(expectedItem.get("description"), actualItem.get("description"));
            assertEquals(expectedItem.get("expirationDate"), actualItem.get("expirationDate"));
        }

        assertNotSame(cart.getItems(), response.getItems());
    }



    @Test
    void testMapToCartResponseWhenCartIsNull() {
        CartApiResponse response = CartMapper.mapToCartResponse(null);
        assertNull(response);
    }

    @Test
    void testMapToCartResponseWhenCartItemsAreEmpty() {
        Cart cart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .items(Collections.emptyList())
                .build();
        CartApiResponse response = CartMapper.mapToCartResponse(cart);
        assertNotNull(response);
        assertNull(response.getItems());
    }

    private List<Map<String, Object>> prepareTestItems(){
        return List.of(
                Map.of("itemName", "itemName-1","description","Bangalore to Kuala Lumpur flight ticket","expirationDate","2099-01-25T23:59:59Z"),
                Map.of("itemName", "itemName-2","description","3-night stay at AirAsia partner hotel", "expirationDate","2099-02-15T23:59:59Z"),
                Map.of("itemName", "itemName-3","description","Extra baggage 15kg", "expirationDate","2099-01-10T23:59:59Z")
        );
    }


    @Test
    void testMapToCartResponseWhenItemInsideListIsNull() {
        List<Map<String, Object>> items = new ArrayList<>();
        items.add(null);
        items.addAll(prepareTestItems().subList(0, 1));

        Cart cart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .items(items)
                .build();
        CartApiResponse response = CartMapper.mapToCartResponse(cart);

        assertNotNull(response);
        assertNotNull(response.getItems());
        assertEquals(1, response.getItems().size());
    }


    @Test
    void testMapToCartResponseWhenCartItemsAreNull() {
        Cart cart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .items(null)
                .build();

        CartApiResponse response = CartMapper.mapToCartResponse(cart);

        assertNotNull(response);
        assertNull(response.getItems());
    }

    @Test
    void testMapToCartListResponse_HappyPath() {
        Cart cart1 = new Cart();
        cart1.setCartId("cart-1");

        Cart cart2 = new Cart();
        cart2.setCartId("cart-2");

        CartPaginationResult pagination = CartPaginationResult.builder()
                .carts(List.of(cart1, cart2))
                .nextCursor("cursor-123")
                .hasNextPage(true)
                .build();

        CartListResponse response = CartMapper.mapToCartListResponse(pagination);

        assertNotNull(response);
        assertNotNull(response.getCartsList());
        assertEquals(2, response.getCartsList().size());
        assertEquals("cart-1", response.getCartsList().get(0).getCartId());
        assertEquals("cart-2", response.getCartsList().get(1).getCartId());

        PageInfo pageInfo = response.getPageInfo();
        assertNotNull(pageInfo);
        assertTrue(pageInfo.isHasNextPage());
        assertEquals("cursor-123", pageInfo.getNextCursor());
    }

    @Test
    void testMapToCartListResponse_EmptyCarts() {
        CartPaginationResult pagination = CartPaginationResult.builder()
                .carts(List.of())
                .nextCursor(null)
                .hasNextPage(false)
                .build();

        CartListResponse response = CartMapper.mapToCartListResponse(pagination);

        assertNotNull(response);
        assertNotNull(response.getCartsList());
        assertTrue(response.getCartsList().isEmpty());
        assertFalse(response.getPageInfo().isHasNextPage());
        assertNull(response.getPageInfo().getNextCursor());
    }

    @Test
    void testMapToCartListResponse_NullPagination() {
        CartListResponse response = CartMapper.mapToCartListResponse(null);

        assertNotNull(response);
        assertNotNull(response.getCartsList());
        assertTrue(response.getCartsList().isEmpty());

        PageInfo pageInfo = response.getPageInfo();
        assertNotNull(pageInfo);
        assertFalse(pageInfo.isHasNextPage());
        assertNull(pageInfo.getNextCursor());
    }

    @Test
    void testMapToCartResponses_FiltersNulls() {
        Cart cart = new Cart();
        cart.setCartId("cart-1");

        List<Cart> input = Arrays.asList(cart, null);

        List<CartApiResponse> result = CartMapper.mapToCartResponses(input);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("cart-1", result.get(0).getCartId());
    }
}
