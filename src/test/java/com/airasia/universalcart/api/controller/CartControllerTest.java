package com.airasia.universalcart.api.controller;

import com.airasia.universalcart.advice.UniversalCartExceptionHandler;
import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.dto.CartApiRequestDto;
import com.airasia.universalcart.dto.response.ApiResponse;
import com.airasia.universalcart.dto.response.CartApiResponse;
import com.airasia.universalcart.dto.response.CartListResponse;
import com.airasia.universalcart.dto.response.PageInfo;
import com.airasia.universalcart.exceptions.CartNotFoundException;
import com.airasia.universalcart.exceptions.ExceptionCodesAndMessages;
import com.airasia.universalcart.helper.TimeProvider;
import com.airasia.universalcart.service.CartService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@WebMvcTest(controllers = UniversalCartController.class)
@Import(UniversalCartExceptionHandler.class)
@ActiveProfiles("local")
public class CartControllerTest {

    private static final String CURSOR = "cursor-token";
    private static final String NEXT_CURSOR = "next-cursor";
    private static final String AUTHORIZATION_HEADER = UniversalCartTestConstants.AUTHORIZATION_HEADER;
    private static final String IDEMPOTENCY_HEADER = UniversalCartTestConstants.IDEMPOTENCY_KEY;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CartService cartService;

    @MockitoBean
    private TimeProvider timeProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @Mock
    private HttpServletRequest httpServletRequest;


    @Test
    void testCreateOrUpdateCart() throws Exception {
        CartApiRequestDto request = CartApiRequestDto.builder().build();

        CartApiResponse cartApiResponse = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .build();

        ApiResponse response = ApiResponse.builder()
                .isNewCart(Boolean.TRUE)
                .isDuplicateRequest(Boolean.FALSE)
                .cartApiResponse(cartApiResponse)
                .build();

        Mockito.doReturn(response)
                .when(cartService)
                .createOrUpdateCart(
                        eq(UniversalCartTestConstants.IDEMPOTENCY_VALUE),
                        eq(UniversalCartTestConstants.CART_ID),
                        any(CartApiRequestDto.class),
                        eq(UniversalCartTestConstants.ACCESS_TOKEN)
                );

        mockMvc.perform(post(UniversalCartTestConstants.CREATE_URL, UniversalCartTestConstants.CART_ID)
                        .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN)
                        .header(IDEMPOTENCY_HEADER, UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cartId", is(UniversalCartTestConstants.CART_ID)));

    }

    @Test
    void testCreateOrUpdateCartWhenCartExists() throws Exception {
        CartApiRequestDto request = CartApiRequestDto.builder().build();

        CartApiResponse cartApiResponse = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .build();

        ApiResponse response = ApiResponse.builder()
                .isNewCart(Boolean.FALSE)
                .cartApiResponse(cartApiResponse)
                .build();

        Mockito.when(cartService.createOrUpdateCart(
                        eq(UniversalCartTestConstants.IDEMPOTENCY_VALUE),
                        eq(UniversalCartTestConstants.CART_ID),
                        any(CartApiRequestDto.class),
                        eq(UniversalCartTestConstants.ACCESS_TOKEN)))

                .thenReturn(response);

        mockMvc.perform(post(UniversalCartTestConstants.CREATE_URL,
                        UniversalCartTestConstants.CART_ID)
                        .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN)
                        .header(IDEMPOTENCY_HEADER,
                                UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId",
                        is(UniversalCartTestConstants.CART_ID)));
    }

    @Test
    void testCreateOrUpdateCartWhenDuplicateRequest() throws Exception {
        CartApiRequestDto request = CartApiRequestDto.builder().build();

        ApiResponse response = ApiResponse.builder()
                .isDuplicateRequest(Boolean.TRUE)
                .cartApiResponse(null)
                .build();

        Mockito.when(cartService.createOrUpdateCart(
                        eq(UniversalCartTestConstants.IDEMPOTENCY_VALUE),
                        eq(UniversalCartTestConstants.CART_ID),
                        any(CartApiRequestDto.class),
                        eq(UniversalCartTestConstants.ACCESS_TOKEN)))
                .thenReturn(response);

        mockMvc.perform(post(UniversalCartTestConstants.CREATE_URL,
                        UniversalCartTestConstants.CART_ID)
                        .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN)
                        .header(IDEMPOTENCY_HEADER,
                                UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());
    }

    @Test
    void testGetCart() throws Exception {
        CartApiResponse response = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .build();

        Mockito.when(cartService.getCart(UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ACCESS_TOKEN))
                .thenReturn(response);

        mockMvc.perform(get(UniversalCartTestConstants.GET_URL +
                        UniversalCartTestConstants.CART_ID)
                .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId", is(UniversalCartTestConstants.CART_ID)));
    }

    @Test
    void testGetAllCartsSuccess() throws Exception {
        CartApiResponse cart1 = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .creationDate(Instant.parse("2026-01-20T10:15:30Z"))
                .build();
        CartApiResponse cart2 = CartApiResponse.builder()
                .cartId("cart-456")
                .creationDate(Instant.parse("2026-01-21T08:00:00Z"))
                .build();

        PageInfo pageInfo = PageInfo.builder()
                .nextCursor("next-cursor")
                .hasNextPage(true)
                .build();

        CartListResponse response = CartListResponse.builder()
                .cartsList(List.of(cart1, cart2))
                .pageInfo(pageInfo)
                .build();

        Mockito.when(cartService.getAllCarts(CURSOR))
                .thenReturn(response);

        mockMvc.perform(get("/v1/cart")
                        .param("cursor", CURSOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartsList").isArray())
                .andExpect(jsonPath("$.cartsList[0].cartId", is(UniversalCartTestConstants.CART_ID)))
                .andExpect(jsonPath("$.pageInfo.nextCursor", is(NEXT_CURSOR)))
                .andExpect(jsonPath("$.pageInfo.hasNextPage", is(true)));

        verify(cartService).getAllCarts(CURSOR);
    }

    @Test
    void testGetAllCartsWhenNoCartsFound() throws Exception {
        CartNotFoundException exception = new CartNotFoundException(
                ExceptionCodesAndMessages.NO_ACTIVE_CARTS_FOUND.getErrorCode(),
                ExceptionCodesAndMessages.NO_ACTIVE_CARTS_FOUND.getMessage());

        Mockito.when(cartService.getAllCarts(null)).thenThrow(exception);

        mockMvc.perform(get("/v1/cart"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode", is(ExceptionCodesAndMessages.NO_ACTIVE_CARTS_FOUND.getErrorCode())))
                .andExpect(jsonPath("$.message", is(ExceptionCodesAndMessages.NO_ACTIVE_CARTS_FOUND.getMessage())));

        verify(cartService).getAllCarts(null);
    }

    @Test
    void testDeleteCart() throws Exception {
        when(cartService.deleteCart(UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ACCESS_TOKEN))
                .thenReturn(Boolean.FALSE);

        mockMvc.perform(delete(UniversalCartTestConstants.DELETE_CART_URL + UniversalCartTestConstants.CART_ID)
                        .header(IDEMPOTENCY_HEADER, UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is(UniversalCartTestConstants.CART_DELETED)))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON));

        verify(cartService, times(1))
                .deleteCart(UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ACCESS_TOKEN);
    }

    @Test
    void testDeleteCartWhenDuplicateRequest() throws Exception {
        when(cartService.deleteCart(UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.ACCESS_TOKEN))
                .thenReturn(Boolean.TRUE);

        mockMvc.perform(delete(UniversalCartTestConstants.DELETE_CART_URL + UniversalCartTestConstants.CART_ID)
                        .header(IDEMPOTENCY_HEADER, UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN))
                .andExpect(status().isNoContent());

        verify(cartService, times(1))
                .deleteCart(UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                        UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.ACCESS_TOKEN);
    }

    @Test
    void testUpdateCartByCartId() throws Exception {
        CartApiRequestDto request = CartApiRequestDto.builder().build();
        CartApiResponse response = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .build();

        ApiResponse apiResponse = ApiResponse.builder()
                .isDuplicateRequest(false)
                .cartApiResponse(response)
                .build();

        Mockito.when(cartService.updateCartByCartId(
                        eq(UniversalCartTestConstants.IDEMPOTENCY_VALUE),
                        eq(UniversalCartTestConstants.CART_ID),
                        any(CartApiRequestDto.class),
                        eq(UniversalCartTestConstants.ACCESS_TOKEN)))
                .thenReturn(apiResponse);
        mockMvc.perform(patch(UniversalCartTestConstants.UPDATE_URL, UniversalCartTestConstants.CART_ID)
                        .header(IDEMPOTENCY_HEADER,
                                UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .header(AUTHORIZATION_HEADER,
                                UniversalCartTestConstants.ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cartId")
                        .value(UniversalCartTestConstants.CART_ID));
    }


    @Test
    void testDeleteCartItemByItemId() throws Exception {
        when(cartService.deleteItemByItemId(
                eq(UniversalCartTestConstants.CART_ID),
                eq(UniversalCartTestConstants.ITEM_ID),
                eq(UniversalCartTestConstants.IDEMPOTENCY_VALUE),
                eq(UniversalCartTestConstants.ACCESS_TOKEN)))
                .thenReturn(Boolean.FALSE);

        mockMvc.perform(delete(UniversalCartTestConstants.DELETE_CART_ITEM_URL,
                        UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.ITEM_ID)
                        .header(IDEMPOTENCY_HEADER,
                                UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is(UniversalCartTestConstants.CART_ITEM_DELETED)));

        verify(cartService, times(1)).deleteItemByItemId(
                UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                UniversalCartTestConstants.ACCESS_TOKEN);
    }

    @Test
    void testDeleteCartItemByItemIdWhenDuplicateRequest() throws Exception {
        when(cartService.deleteItemByItemId(
                eq(UniversalCartTestConstants.CART_ID),
                eq(UniversalCartTestConstants.ITEM_ID),
                eq(UniversalCartTestConstants.IDEMPOTENCY_VALUE),
                eq(UniversalCartTestConstants.ACCESS_TOKEN)))
                .thenReturn(Boolean.TRUE);

        mockMvc.perform(delete(UniversalCartTestConstants.DELETE_CART_ITEM_URL,
                        UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.ITEM_ID)
                        .header(IDEMPOTENCY_HEADER, UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN))
                .andExpect(status().isNoContent());

        verify(cartService, times(1)).deleteItemByItemId(
                UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                UniversalCartTestConstants.ACCESS_TOKEN);
    }

    @Test
    void testUpdateCartItem() throws Exception {
        Map<String, Object> testItem = new HashMap<>();
        testItem.put("itemId", "item-001");
        testItem.put("itemName", "itemName-1");
        testItem.put("description", "Bangalore to Kuala Lumpur flight ticket");
        testItem.put("expirationDate", "2099-01-25T23:59:59Z");
        testItem.put("isDuplicateReq", Boolean.FALSE);
        testItem.put("cartId", UniversalCartTestConstants.CART_ID);
        Mockito.when(cartService.updateCartItem(
                        eq(UniversalCartTestConstants.CART_ID),
                        eq(UniversalCartTestConstants.ITEM_ID),
                        eq(UniversalCartTestConstants.IDEMPOTENCY_VALUE),
                        anyMap(),
                        eq(UniversalCartTestConstants.ACCESS_TOKEN)))
                .thenReturn(testItem);
        mockMvc.perform(put(UniversalCartTestConstants.UPDATE_ITEM_URL,
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID)
                        .header(IDEMPOTENCY_HEADER,
                                UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testItem))
        ).andExpect(status().isOk())
                .andExpect(jsonPath("$.itemId", is("item-001")))
                .andExpect(jsonPath("$.itemName", is("itemName-1")));
    }

    @Test
    void testGetCartItem() throws Exception {
        Map<String, Object> response = Map.of(
                "itemId", UniversalCartTestConstants.ITEM_ID,
                "name", "ITEM1"
        );
        Mockito.when(cartService.getCartItem(UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.ACCESS_TOKEN)).thenReturn(response);
        mockMvc.perform(get(UniversalCartTestConstants.GET_ITEM_URL,
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID)
                .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemId").value(UniversalCartTestConstants.ITEM_ID))
                .andExpect(jsonPath("$.name").value("ITEM1"));
    }


    @Test
    void testUpdateCartItemDuplicateRequest() throws Exception {
        Map<String, Object> apiResponse = new HashMap<>();
        apiResponse.put("isDuplicateReq", Boolean.TRUE);

        Mockito.when(cartService.updateCartItem(
                        eq(UniversalCartTestConstants.CART_ID),
                        eq(UniversalCartTestConstants.ITEM_ID),
                        eq(UniversalCartTestConstants.IDEMPOTENCY_VALUE),
                        anyMap(),
                        eq(UniversalCartTestConstants.ACCESS_TOKEN)))
                .thenReturn(apiResponse);
        mockMvc.perform(put(UniversalCartTestConstants.UPDATE_ITEM_URL,
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID)
                        .header(IDEMPOTENCY_HEADER,
                                UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .header(AUTHORIZATION_HEADER, UniversalCartTestConstants.ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("itemId", UniversalCartTestConstants.ITEM_ID))))
                .andExpect(status().isNoContent());
    }

    @Test
    void testUpdateCartByCartIdDuplicateRequest() throws Exception {
        CartApiRequestDto request = CartApiRequestDto.builder().build();
        ApiResponse apiResponse = ApiResponse.builder()
                .isDuplicateRequest(true)
                .cartApiResponse(null)
                .build();
        Mockito.when(cartService.updateCartByCartId(
                        eq(UniversalCartTestConstants.IDEMPOTENCY_VALUE),
                        eq(UniversalCartTestConstants.CART_ID),
                        any(CartApiRequestDto.class),
                        eq(UniversalCartTestConstants.ACCESS_TOKEN)))
                .thenReturn(apiResponse);
        mockMvc.perform(patch(UniversalCartTestConstants.UPDATE_URL,
                        UniversalCartTestConstants.CART_ID)
                        .header(IDEMPOTENCY_HEADER,
                                UniversalCartTestConstants.IDEMPOTENCY_VALUE)
                        .header(AUTHORIZATION_HEADER,
                                UniversalCartTestConstants.ACCESS_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());
    }

}
