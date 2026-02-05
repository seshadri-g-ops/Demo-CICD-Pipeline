package com.airasia.universalcart.service;

import com.airasia.universalcart.cache.IdempotencyRecord;
import com.airasia.universalcart.cache.IdempotencyStore;
import com.airasia.universalcart.constants.UniversalCartConstants;
import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.dto.CartApiRequestDto;
import com.airasia.universalcart.dto.response.ApiResponse;
import com.airasia.universalcart.dto.response.CartApiResponse;
import com.airasia.universalcart.exceptions.*;
import com.airasia.universalcart.helper.TimeProvider;
import com.airasia.universalcart.mapper.CartMapper;
import com.airasia.universalcart.model.Cart;
import com.airasia.universalcart.model.CartPaginationResult;
import com.airasia.universalcart.repository.CartRepository;
import com.airasia.universalcart.service.impl.CartServiceImpl;
import com.airasia.universalcart.util.CartUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.Optional;


import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CartServiceImplTest {

    private static final String ITEM_ID = "itemId";

    private static final String NAME = "name";

    @Mock
    private CartRepository cartRepository;

    @Mock
    private TimeProvider timeProvider;

    @Mock
    private IdempotencyStore idempotencyStore;

    @InjectMocks
    private CartServiceImpl cartService;

    private CartApiRequestDto requestDto;

    private Cart cart;

    private Instant now;

    private MockedStatic<CartUtils> cartUtilsMock;

    @BeforeEach
    void setUp() {
        cartUtilsMock = Mockito.mockStatic(CartUtils.class);
        cartUtilsMock.when(() -> CartUtils.extractUserSSOId(any(String.class)))
                .thenReturn(UniversalCartTestConstants.USER_SSO_ID);
        cartUtilsMock.when(() -> CartUtils.validateUser(any(String.class), any(String.class)))
                .thenCallRealMethod();

        requestDto = new CartApiRequestDto();
        requestDto.setTripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID);
        requestDto.setItems(testItems());
        cart = new Cart();
        cart.setCartId(UniversalCartTestConstants.CART_ID);
        cart.setUserSSOId(UniversalCartTestConstants.USER_SSO_ID);
        cart.setTripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID);
        cart.setItems(testItems());
        now = Instant.now();
    }

    @AfterEach
    void tearDown() {
        if (cartUtilsMock != null) {
            cartUtilsMock.close();
        }
    }

    @Test
    void testCreateOrUpdateCartWhenIdempotencyKeyIsBlank() {
        InvalidIdempotencyKeyException exception = assertThrows(InvalidIdempotencyKeyException.class,
                () -> cartService.createOrUpdateCart(" ", UniversalCartTestConstants.CART_ID, requestDto,UniversalCartTestConstants.ACCESS_TOKEN));
        assertThat(exception.getMessage()).isEqualTo(ExceptionCodesAndMessages.INVALID_IDEMPOTENCY_KEY_EXCEPTION.getMessage());
    }

    @Test
    void testCreateOrUpdateCartWhenCartItemsNull() {
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(null);
        when(timeProvider.getUtcTimeNow()).thenReturn(now);
        requestDto.setItems(null);

        Cart cartWithNullItems = new Cart();
        cartWithNullItems.setItems(null);

        CartApiResponse expectedResponse = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .items(null)
                .creationDate(now)
                .lastUpdatedDate(now)
                .build();

        ApiResponse expectedApiResponse = ApiResponse.builder()
                .isNewCart(Boolean.TRUE)
                .cartApiResponse(expectedResponse)
                .build();

        try (MockedStatic<CartMapper> mapper = mockStatic(CartMapper.class)) {
            mapper.when(() -> CartMapper.mapToCart(requestDto)).thenReturn(cartWithNullItems);
            mapper.when(() -> CartMapper.mapToCartResponse(cartWithNullItems)).thenReturn(expectedResponse);
            when(cartRepository.saveCart(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

            ApiResponse response = cartService.createOrUpdateCart(UniversalCartTestConstants.IDEMPOTENCY_KEY,
                    UniversalCartTestConstants.CART_ID, requestDto,UniversalCartTestConstants.ACCESS_TOKEN);

            assertThat(response).isEqualTo(expectedApiResponse);
        }

        verify(cartRepository).findByCartId(UniversalCartTestConstants.CART_ID);
        verify(cartRepository).saveCart(any(Cart.class));
    }

    @Test
    void testCreateOrUpdateCartWhenCartItemsEmpty() {
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(null);
        when(timeProvider.getUtcTimeNow()).thenReturn(now);
        requestDto.setItems(List.of());
        Cart cartWithNoItems = new Cart();
        cartWithNoItems.setItems(null);

        CartApiResponse expectedResponse = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .items(null)
                .creationDate(now)
                .lastUpdatedDate(now)
                .build();

        ApiResponse expectedApiResponse = ApiResponse.builder()
                .isNewCart(Boolean.TRUE)
                .cartApiResponse(expectedResponse)
                .build();

        try (MockedStatic<CartMapper> mapper = mockStatic(CartMapper.class)) {
            mapper.when(() -> CartMapper.mapToCart(requestDto)).thenReturn(cartWithNoItems);
            mapper.when(() -> CartMapper.mapToCartResponse(cartWithNoItems)).thenReturn(expectedResponse);
            when(cartRepository.saveCart(any(Cart.class))).thenAnswer(invocation -> invocation.getArgument(0));

            ApiResponse response = cartService.createOrUpdateCart(UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                    UniversalCartTestConstants.CART_ID, requestDto,UniversalCartTestConstants.ACCESS_TOKEN);

            assertThat(response).isEqualTo(expectedApiResponse);
        }

        verify(cartRepository).findByCartId(UniversalCartTestConstants.CART_ID);
        verify(cartRepository).saveCart(any(Cart.class));
    }

    @Test
    void testCreateOrUpdateCartWithNewCart() {
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(null);
        Instant cartExpiryDate = CartUtils.getEarliestExpirationItemDate(requestDto.getItems());
        CartApiResponse expectedResponse = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .items(testItems())
                .expirationDate(cartExpiryDate)
                .creationDate(now)
                .lastUpdatedDate(now)
                .build();

        ApiResponse expectedApiResponse = ApiResponse.builder()
                .isNewCart(Boolean.TRUE)
                .cartApiResponse(expectedResponse)
                .build();

        when(timeProvider.getUtcTimeNow()).thenReturn(now);

        try (MockedStatic<CartMapper> mapper = mockStatic(CartMapper.class)) {
            cart.setExpirationDate(cartExpiryDate);
            mapper.when(() -> CartMapper.mapToCart(requestDto)).thenReturn(cart);
            when(cartRepository.saveCart(any(Cart.class))).thenReturn(cart);
            mapper.when(() -> CartMapper.mapToCartResponse(cart)).thenReturn(expectedResponse);

            ApiResponse response = cartService.createOrUpdateCart(UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                    UniversalCartTestConstants.CART_ID, requestDto,UniversalCartTestConstants.ACCESS_TOKEN);

            assertThat(response).isEqualTo(expectedApiResponse);
            assertThat(response.getCartApiResponse().getCartId()).isEqualTo(expectedResponse.getCartId());
            assertThat(response.getCartApiResponse().getCreationDate()).isEqualTo(expectedResponse.getCreationDate());
            assertThat(response.getCartApiResponse().getLastUpdatedDate()).isEqualTo(expectedResponse.getLastUpdatedDate());
            assertThat(response.getCartApiResponse().getExpirationDate()).isEqualTo(expectedResponse.getExpirationDate());
            verify(cartRepository, times(1)).findByCartId(UniversalCartTestConstants.CART_ID);
            verify(cartRepository, times(1)).saveCart(cart);
        }
    }

    @Test
    void testCreateOrUpdateCartWhenDuplicateRequest() {
        // Mock idempotency store to return existing record (duplicate request)
        IdempotencyRecord existingRecord = new IdempotencyRecord("test-key", Instant.now().plusSeconds(300));
        when(idempotencyStore.get(UniversalCartTestConstants.EXIST_IDEMPOTENCY_KEY, "cart-post"))
                .thenReturn(Optional.of(existingRecord));

        ApiResponse expectedApiResponse = ApiResponse.builder()
                .isNewCart(Boolean.FALSE)
                .isDuplicateRequest(Boolean.TRUE)
                .cartApiResponse(null)
                .build();

        ApiResponse response = cartService.createOrUpdateCart(UniversalCartTestConstants.EXIST_IDEMPOTENCY_KEY,
                UniversalCartTestConstants.CART_ID, requestDto,UniversalCartTestConstants.ACCESS_TOKEN);

        assertThat(response).isEqualTo(expectedApiResponse);
        verify(cartRepository, never()).findByCartId(any());
        verify(cartRepository, never()).saveCart(any(Cart.class));
    }

    @Test
    void createOrUpdateCartWhenThrowsUserAuthenticationException() {
        Cart existingCart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID + " new")
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .lastUpdatedDate(Instant.now().minus(2, ChronoUnit.MINUTES))
                .build();
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(existingCart);

        UserAuthenticationException exception = assertThrows(UserAuthenticationException.class,
                () -> cartService.createOrUpdateCart(UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        UniversalCartTestConstants.CART_ID, requestDto,UniversalCartTestConstants.ACCESS_TOKEN));
        assertThat(exception.getMessage()).isEqualTo(
                ExceptionCodesAndMessages.USER_AUTHENTICATION_EXCEPTION.getMessage(UniversalCartTestConstants.USER_SSO_ID));
        verify(cartRepository, never()).saveCart(any(Cart.class));
    }


    @Test
    void testCreateOrUpdateCartWhenExistCartUpdate() {

        Map<String, Object> newItem = Map.of("itemName", "itemName-4",
                "description", "Bangalore to Kuala Lumpur flight ticket",
                "expirationDate", "2099-01-28T23:59:59Z");
        requestDto.setItems(List.of(newItem));

        Cart existingCart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .items(testItems())
                .build();

        List<Map<String, Object>> allItems = new ArrayList<>();
        allItems.add(newItem);
        allItems.addAll(testItems());
        Instant cartExpiryDate = CartUtils.getEarliestExpirationItemDate(allItems);
        CartApiResponse expectedResponse = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .items(allItems)
                .expirationDate(cartExpiryDate)
                .build();

        ApiResponse expectedApiResponse = ApiResponse.builder()
                .isNewCart(Boolean.FALSE)
                .cartApiResponse(expectedResponse)
                .build();

        when(timeProvider.getUtcTimeNow()).thenReturn(now);
        cartUtilsMock.when(() -> CartUtils.getEarliestExpirationItemDate(any())).thenReturn(cartExpiryDate);

        try (MockedStatic<CartMapper> mapper = mockStatic(CartMapper.class)) {
            when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(existingCart);
            when(cartRepository.saveCart(any(Cart.class))).thenReturn(existingCart);
            mapper.when(() -> CartMapper.mapToCartResponse(existingCart)).thenReturn(expectedResponse);
            ApiResponse response = cartService.createOrUpdateCart(UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                    UniversalCartTestConstants.CART_ID, requestDto,UniversalCartTestConstants.ACCESS_TOKEN);

            assertThat(response).isNotNull();
            assertThat(response.getCartApiResponse().getCartId()).isEqualTo(expectedResponse.getCartId());
            assertThat(response.getCartApiResponse().getTripPlannerId()).isEqualTo(expectedResponse.getTripPlannerId());
            assertThat(response.getCartApiResponse().getUserSSOId()).isEqualTo(expectedResponse.getUserSSOId());
            assertThat(response.getCartApiResponse().getExpirationDate()).isEqualTo(expectedResponse.getExpirationDate());
            assertThat(response.getCartApiResponse().getItems()).isEqualTo(expectedResponse.getItems());
            assertThat(response.getCartApiResponse().getItems().size()).isEqualTo(expectedResponse.getItems().size());
        }
    }

    @Test
    void testCreateOrUpdateCartWithExistCartUpdateWhenTripPlannerIdNull() {

        Map<String, Object> newItem = Map.of("itemName", "itemName-4",
                "description", "Bangalore to Kuala Lumpur flight ticket",
                "expirationDate", "2099-01-28T23:59:59Z");
        requestDto.setItems(List.of(newItem));
        requestDto.setTripPlannerId(null);

        Cart existingCart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .items(testItems())
                .build();

        List<Map<String, Object>> allItems = new ArrayList<>();
        allItems.add(newItem);
        allItems.addAll(testItems());
        Instant cartExpiryDate = CartUtils.getEarliestExpirationItemDate(allItems);
        CartApiResponse expectedResponse = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .items(allItems)
                .expirationDate(cartExpiryDate)
                .build();

        ApiResponse expectedApiResponse = ApiResponse.builder()
                .isNewCart(Boolean.FALSE)
                .cartApiResponse(expectedResponse)
                .build();

        when(timeProvider.getUtcTimeNow()).thenReturn(now);
        cartUtilsMock.when(() -> CartUtils.getEarliestExpirationItemDate(any())).thenReturn(cartExpiryDate);

        try (MockedStatic<CartMapper> mapper = mockStatic(CartMapper.class)) {
            when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(existingCart);
            when(cartRepository.saveCart(any(Cart.class))).thenReturn(existingCart);
            mapper.when(() -> CartMapper.mapToCartResponse(existingCart)).thenReturn(expectedResponse);
            ApiResponse response = cartService.createOrUpdateCart(UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                    UniversalCartTestConstants.CART_ID, requestDto,UniversalCartTestConstants.ACCESS_TOKEN);

            assertThat(response).isNotNull();
            assertThat(response.getCartApiResponse().getCartId()).isEqualTo(expectedResponse.getCartId());
            assertThat(response.getCartApiResponse().getTripPlannerId()).isEqualTo(expectedResponse.getTripPlannerId());
            assertThat(response.getCartApiResponse().getUserSSOId()).isEqualTo(expectedResponse.getUserSSOId());
            assertThat(response.getCartApiResponse().getExpirationDate()).isEqualTo(expectedResponse.getExpirationDate());
            assertThat(response.getCartApiResponse().getItems()).isEqualTo(expectedResponse.getItems());
            assertThat(response.getCartApiResponse().getItems().size()).isEqualTo(expectedResponse.getItems().size());
        }
    }


    @Test
    void testCreateOrUpdateCartWithMissingCartItemException() {
        Cart existingCart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .items(testItems())
                .build();

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(existingCart);
        requestDto.setItems(List.of());
        MissingCartItemException exception = assertThrows(MissingCartItemException.class,
                () -> cartService.createOrUpdateCart(UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        UniversalCartTestConstants.CART_ID, requestDto,UniversalCartTestConstants.ACCESS_TOKEN));
        assertThat(exception.getMessage()).isEqualTo(ExceptionCodesAndMessages.MISSING_CART_ITEMS_EXCEPTION.getMessage());

    }

    @Test
    void testGetCart() {
        CartApiResponse expectedResponse = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .tripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .items(testItems())
                .build();
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(cart);

        try (MockedStatic<CartMapper> mapper = mockStatic(CartMapper.class)) {
            mapper.when(() -> CartMapper.mapToCartResponse(cart)).thenReturn(expectedResponse);
            CartApiResponse response = cartService.getCart(UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID);
            assertThat(response).isEqualTo(expectedResponse);
        }
    }

    @Test
    void testGetCartWhenCartNotFound() {
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(null);
        CartNotFoundException exception = assertThrows(CartNotFoundException.class,
                () -> cartService.getCart(UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID));
        assertThat(exception.getMessage()).isEqualTo(ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.CART_ID));
    }


    @Test
    void testDeleteCart() {
        when(cartRepository.deleteCartByCartId(UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID)).thenReturn(true);
        cartService.deleteCart(UniversalCartTestConstants.IDEMPOTENCY_VALUE, UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID);
        verify(cartRepository, times(1)).deleteCartByCartId(UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID);
    }


    @Test
    void testDeleteCartWhenCartNotFound() {
        when(cartRepository.deleteCartByCartId(UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID)).thenReturn(false);
        CartNotFoundException exception = assertThrows(CartNotFoundException.class,
                () -> cartService.deleteCart(UniversalCartTestConstants.IDEMPOTENCY_VALUE, UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID));
        assertThat(exception.getMessage()).isEqualTo(ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.CART_ID));
    }

    @Test
    void testDeleteCartWhenDuplicateRequest() {
        // Mock idempotency store to return existing record (duplicate request)
        IdempotencyRecord existingRecord = new IdempotencyRecord("test-key", Instant.now().plusSeconds(300));
        when(idempotencyStore.get(UniversalCartTestConstants.IDEMPOTENCY_VALUE, UniversalCartConstants.SUFFIX_IDEMPOTENCY_KEY_CART_DELETE))
                .thenReturn(Optional.of(existingRecord));

        Boolean result = cartService.deleteCart(UniversalCartTestConstants.IDEMPOTENCY_VALUE, UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID);

        assertThat(result).isTrue();
        verify(cartRepository, never()).deleteCartByCartId(any(), any());
        verify(idempotencyStore, times(1)).get(UniversalCartTestConstants.IDEMPOTENCY_VALUE, UniversalCartConstants.SUFFIX_IDEMPOTENCY_KEY_CART_DELETE);
    }

    @Test
    void testDeleteItemByItemId_BlankIdempotencyKey() {
        InvalidIdempotencyKeyException exception = assertThrows(InvalidIdempotencyKeyException.class,
                () -> cartService.deleteItemByItemId(UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID, "", UniversalCartTestConstants.USER_SSO_ID));
        assertThat(exception.getMessage()).isEqualTo(ExceptionCodesAndMessages.INVALID_IDEMPOTENCY_KEY_EXCEPTION.getMessage());
    }

    @Test
    void testDeleteItemByItemId_CartNotFound() {
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(null);

        CartNotFoundException exception = assertThrows(CartNotFoundException.class,
                () -> cartService.deleteItemByItemId(UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                        UniversalCartTestConstants.USER_SSO_ID));
        assertThat(exception.getMessage()).isEqualTo(
                ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.CART_ID));
    }

    @Test
    void testDeleteItemByItemId_DuplicateRequest() {
        // Mock idempotency store to return existing record (duplicate request)
        IdempotencyRecord existingRecord = new IdempotencyRecord("test-key", Instant.now().plusSeconds(300));
        when(idempotencyStore.get(UniversalCartTestConstants.IDEMPOTENCY_VALUE, "cart-delete-item"))
                .thenReturn(Optional.of(existingRecord));

        Boolean result = cartService.deleteItemByItemId(UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                UniversalCartTestConstants.USER_SSO_ID);

        assertThat(result).isTrue();
        verify(cartRepository, never()).findByCartId(any());
        verify(cartRepository, never()).saveCart(any(Cart.class));
    }

    @Test
    void testDeleteItemByItemId_ItemNotFound() {
        Cart existingCart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .lastUpdatedDate(Instant.now().minus(70, ChronoUnit.MINUTES)) // Expired idempotency key
                .items(new ArrayList<>(testItems()))
                .build();

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(existingCart);

        ItemNotFoundException exception = assertThrows(ItemNotFoundException.class,
                () -> cartService.deleteItemByItemId(UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.NON_EXISTS_ITEM,
                        UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                        UniversalCartTestConstants.USER_SSO_ID));
        assertThat(exception.getMessage()).isEqualTo(
                ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.NON_EXISTS_ITEM));
    }

    @Test
    void testDeleteItemByItemId_SuccessfulDeletion() {
        List<Map<String, Object>> itemsWithId = testItems();
        Cart existingCart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .lastUpdatedDate(Instant.now().minus(10, ChronoUnit.MINUTES))
                .items(new ArrayList<>(itemsWithId))
                .build();

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(existingCart);
        when(timeProvider.getUtcTimeNow()).thenReturn(now);
        cartUtilsMock.when(() -> CartUtils.getEarliestExpirationItemDate(any())).thenReturn(now);

        Boolean result = cartService.deleteItemByItemId(UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                UniversalCartTestConstants.USER_SSO_ID);

        assertThat(result).isFalse();
        verify(cartRepository, times(1)).saveCart(existingCart);
        verify(timeProvider, times(1)).getUtcTimeNow();
    }

    @Test
    void testDeleteItemByItemId_LastItemDeletion() {
        List<Map<String, Object>> singleItem = List.of(
                Map.of("itemId", UniversalCartTestConstants.ITEM_ID,
                        "itemName", "itemName-1",
                        "description", "Single item",
                        "expirationDate", "2099-01-25T23:59:59Z")
        );

        Cart existingCart = Cart.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .userSSOId(UniversalCartTestConstants.USER_SSO_ID)
                .lastUpdatedDate(Instant.now().minus(10, ChronoUnit.MINUTES))
                .items(new ArrayList<>(singleItem))
                .build();

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(existingCart);
        when(timeProvider.getUtcTimeNow()).thenReturn(now);

        Boolean result = cartService.deleteItemByItemId(UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                UniversalCartTestConstants.USER_SSO_ID);


        assertThat(result).isFalse();
        assertThat(existingCart.getItems()).isNull();
        assertThat(existingCart.getExpirationDate()).isNull();
        verify(cartRepository, times(1)).saveCart(existingCart);
    }

    private List<Map<String, Object>> testItems() {
        return List.of(
                Map.of("itemId", "item-001",
                        "itemName", "itemName-1",
                        "description", "Bangalore to Kuala Lumpur flight ticket",
                        "expirationDate", "2099-01-25T23:59:59Z"),
                Map.of("itemId", "item-002",
                        "itemName", "itemName-2",
                        "description", "3-night stay at AirAsia partner hotel",
                        "expirationDate", "2099-02-15T23:59:59Z"),
                Map.of("itemId", "item-003",
                        "itemName", "itemName-3",
                        "description", "Extra baggage 15kg",
                        "expirationDate", "2099-01-10T23:59:59Z")
        );
    }


    @Test
    void testUpdateCartByCartIdWhenIdempotencyKeyIsBlank() {
        CartApiRequestDto request = new CartApiRequestDto();

        InvalidIdempotencyKeyException ex = assertThrows(
                InvalidIdempotencyKeyException.class,
                () -> cartService.updateCartByCartId("", UniversalCartTestConstants.CART_ID, request,UniversalCartTestConstants.ACCESS_TOKEN)
        );

        assertEquals(
                ExceptionCodesAndMessages.INVALID_IDEMPOTENCY_KEY_EXCEPTION.getErrorCode(),
                ex.getErrorCode()
        );

        assertEquals(
                ExceptionCodesAndMessages.INVALID_IDEMPOTENCY_KEY_EXCEPTION.getMessage(),
                ex.getMessage()
        );
    }


    @Test
    void testUpdateCartByCartIdWhenCartDoesNotExist() {
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(null);

        CartApiRequestDto request = new CartApiRequestDto();

        CartNotFoundException ex = assertThrows(
                CartNotFoundException.class,
                () -> cartService.updateCartByCartId(UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                        UniversalCartTestConstants.CART_ID, request,UniversalCartTestConstants.ACCESS_TOKEN)
        );

        assertEquals(
                ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getErrorCode(),
                ex.getErrorCode()
        );

        assertEquals(
                ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.CART_ID),
                ex.getMessage()
        );
    }


    @Test
    void testUpdateCartByCartIdWhenUserSSOIdMismatch() {
        Cart dbCart = new Cart();
        dbCart.setUserSSOId(UniversalCartTestConstants.USER_SSO_ID_1);
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(dbCart);
        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(List.of(Map.of(ITEM_ID, UniversalCartTestConstants.ITEM_ID)));
        UserAuthenticationException ex = assertThrows(
                UserAuthenticationException.class,
                () -> cartService.updateCartByCartId(UniversalCartTestConstants.IDEMPOTENCY_VALUE,
                        UniversalCartTestConstants.CART_ID, request,UniversalCartTestConstants.ACCESS_TOKEN)
        );
        assertEquals(
                ExceptionCodesAndMessages.USER_AUTHENTICATION_EXCEPTION.getErrorCode(),
                ex.getErrorCode()
        );
        assertEquals(
                ExceptionCodesAndMessages.USER_AUTHENTICATION_EXCEPTION.getMessage(UniversalCartTestConstants.USER_SSO_ID),
                ex.getMessage()
        );
        verify(cartRepository, never()).saveCart(any());
    }


    @Test
    void testUpdateCartByCartIdWhenDifferentIdempotencyKeyUsedWithinTTL() {
        Instant now = Instant.now();
        Cart dbCart = new Cart();
        dbCart.setUserSSOId(UniversalCartTestConstants.USER_SSO_ID_1);
        dbCart.setLastUpdatedDate(now.minus(2, ChronoUnit.MINUTES));
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(dbCart);
        CartApiRequestDto request = new CartApiRequestDto();
        RuntimeException ex = assertThrows(
                RuntimeException.class,
                () -> cartService.updateCartByCartId(UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        UniversalCartTestConstants.CART_ID, request,UniversalCartTestConstants.ACCESS_TOKEN)
        );
    }


    @Test
    void testUpdateCartByCartIdWhenValidRequest() {
        Cart dbCart = new Cart();
        dbCart.setCartId(UniversalCartTestConstants.CART_ID);
        dbCart.setUserSSOId(UniversalCartTestConstants.USER_SSO_ID);
        dbCart.setItems(List.of(
                Map.of(
                        "itemId", "ITEM1",
                        "expirationDate", Instant.now().plus(1, ChronoUnit.DAYS).toString()
                )
        ));
        dbCart.setLastUpdatedDate(Instant.now().minus(15, ChronoUnit.MINUTES));
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(dbCart);
        when(cartRepository.saveCart(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(List.of(
                Map.of(
                        "itemId", "ITEM2",
                        "expirationDate", Instant.now().plus(2, ChronoUnit.DAYS).toString()
                )
        ));
        ApiResponse response =
                cartService.updateCartByCartId(UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        UniversalCartTestConstants.CART_ID, request,UniversalCartTestConstants.ACCESS_TOKEN);
        assertNotNull(response);
        assertEquals(UniversalCartTestConstants.CART_ID, response.getCartApiResponse().getCartId());
        verify(cartRepository).saveCart(any(Cart.class));
    }


    @Test
    void testUpdateCartByCartIdNewIdempotencyKeyWhenTTLExpired() {
        Cart dbCart = new Cart();
        dbCart.setUserSSOId(UniversalCartTestConstants.USER_SSO_ID);
        dbCart.setLastUpdatedDate(Instant.now().minus(30, ChronoUnit.MINUTES));
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(dbCart);
        when(cartRepository.saveCart(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CartApiRequestDto request = new CartApiRequestDto();
        List<Map<String, Object>> items = new ArrayList<>();
        Map<String, Object> item = new HashMap<>();
        item.put("itemId", "ITEM_1");
        item.put(
                "expirationDate",
                Instant.now().plus(1, ChronoUnit.DAYS).toString()
        );
        items.add(item);
        request.setItems(items);
        assertDoesNotThrow(() ->
                cartService.updateCartByCartId(UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        UniversalCartTestConstants.CART_ID, request,UniversalCartTestConstants.ACCESS_TOKEN)
        );
    }

    private Cart buildCart(List<Map<String, Object>> items) {
        Cart cart = new Cart();
        cart.setCartId(UniversalCartTestConstants.CART_ID);
        cart.setUserSSOId(UniversalCartTestConstants.USER_SSO_ID);
        cart.setItems(items);
        return cart;
    }

    private Map<String, Object> buildItem(String itemId, String name, String expirationDate) {
        Map<String, Object> item = new HashMap<>();
        if (itemId != null) item.put("itemId", itemId);
        if (name != null) item.put("name", name);
        if (expirationDate != null) item.put("expirationDate", expirationDate);
        return item;
    }

    private CartApiRequestDto buildRequest(List<Map<String, Object>> items) {
        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(items);
        return request;
    }


    @Test
    void updateCartItemWhenIdempotencyKeyBlank() {
        Map<String, Object> testItem = Map.of(
                "itemId", "item-001",
                "itemName", "itemName-1",
                "description", "Bangalore to Kuala Lumpur flight ticket",
                "expirationDate", "2099-01-25T23:59:59Z"
        );
        //CartApiRequestDto request = buildRequest(List.of());
        InvalidIdempotencyKeyException ex = assertThrows(
                InvalidIdempotencyKeyException.class,
                () -> cartService.updateCartItem(
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        " ",testItem,UniversalCartTestConstants.ACCESS_TOKEN
                )
        );

        assertEquals(
                ExceptionCodesAndMessages.INVALID_IDEMPOTENCY_KEY_EXCEPTION.getErrorCode(),
                ex.getErrorCode()
        );
    }

    @Test
    void updateCartItemWhenCartNotFound() {
        Map<String, Object> testItem = Map.of(
                "itemId", "item-001",
                "itemName", "itemName-1",
                "description", "Bangalore to Kuala Lumpur flight ticket",
                "expirationDate", "2099-01-25T23:59:59Z"
        );
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID))
                .thenReturn(null);
        CartApiRequestDto request = buildRequest(List.of());
        CartNotFoundException ex = assertThrows(
                CartNotFoundException.class,
                () -> cartService.updateCartItem(
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.IDEMPOTENCY_KEY,
                        testItem,
                        UniversalCartTestConstants.ACCESS_TOKEN
                )
        );

        assertEquals(
                ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getMessage(
                        UniversalCartTestConstants.CART_ID),
                ex.getMessage()
        );
    }

    @Test
    void updateCartItemWhenItemNotFound() {
        Map<String, Object> testItem = Map.of(
                "itemId", "item-001",
                "itemName", "itemName-1",
                "description", "Bangalore to Kuala Lumpur flight ticket",
                "expirationDate", "2099-01-25T23:59:59Z"
        );
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.addHeader("User-SSO-Id", UniversalCartTestConstants.USER_SSO_ID);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(servletRequest));

        Cart cart = buildCart(List.of(
                buildItem(UniversalCartTestConstants.ITEM_ID, "OLD", "2099-01-25T23:59:59Z")
        ));
        cart.setUserSSOId(UniversalCartTestConstants.USER_SSO_ID);

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID))
                .thenReturn(cart);

        CartApiRequestDto request = buildRequest(
                List.of(buildItem(null, "New Item", "2099-02-01T23:59:59Z"))
        );

        ItemNotFoundException ex = assertThrows(
                ItemNotFoundException.class,
                () -> cartService.updateCartItem(
                        UniversalCartTestConstants.CART_ID,
                        "item-999",
                        UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        testItem,
                        UniversalCartTestConstants.ACCESS_TOKEN
                )
        );

        assertEquals(
                ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getMessage("item-999"),
                ex.getMessage()
        );

        RequestContextHolder.resetRequestAttributes();
    }



    @Test
    void updateCartItemSuccessfullyUpdatesItem() {
        Map<String, Object> requestItem = new HashMap<>();
        requestItem.put("itemId", UniversalCartTestConstants.ITEM_ID);
        requestItem.put("itemName", "itemName-updated");
        requestItem.put("description", "Bangalore to Kuala Lumpur flight ticket");
        requestItem.put("expirationDate", "2099-01-25T23:59:59Z");
        Instant now = Instant.now();
        Cart cart = buildCart(List.of(
                buildItem(UniversalCartTestConstants.ITEM_ID, "OLD", "2099-01-25T23:59:59Z")
        ));
        cart.setLastUpdatedDate(now.minus(30, ChronoUnit.MINUTES));

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID))
                .thenReturn(cart);
        when(cartRepository.saveCart(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CartApiRequestDto request = buildRequest(
                List.of(requestItem)
        );

        when(timeProvider.getUtcTimeNow()).thenReturn(now);

        cartUtilsMock.when(() -> CartUtils.getEarliestExpirationItemDate(any()))
                .thenReturn(now.plus(10, ChronoUnit.DAYS));

        Map<String, Object> response = cartService.updateCartItem(
                UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                requestItem,
                UniversalCartTestConstants.ACCESS_TOKEN
        );

        assertNotNull(response);
        assertFalse((Boolean) response.get("isDuplicateReq"));
        assertEquals(UniversalCartTestConstants.ITEM_ID, response.get("itemId"));
        assertEquals("itemName-updated", response.get("itemName"));
        verify(cartRepository).saveCart(any(Cart.class));
    }


    @Test
    void testUpdateCartItemWhenRequestItemsInvalid() {
        Map<String, Object> testItem = new HashMap<>();
        testItem.put("itemName", "itemName-1");
        testItem.put("description", "Bangalore to Kuala Lumpur flight ticket");
        testItem.put("expirationDate", "2099-01-25T23:59:59Z");
        Cart dbCart = new Cart();
        dbCart.setItems(List.of(Map.of("itemId", UniversalCartTestConstants.ITEM_ID)));

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID))
                .thenReturn(dbCart);

        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(List.of());

        ItemNotFoundException ex = assertThrows(
                ItemNotFoundException.class,
                () -> cartService.updateCartItem(
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        testItem,
                        UniversalCartTestConstants.ACCESS_TOKEN
                )
        );

        assertEquals(
                ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.ITEM_ID),
                ex.getMessage()
        );
    }


    @Test
    void testUpdateCartItemWhenItemNotFound() {
        Map<String, Object> testItem = Map.of(
                "itemId", "item-001",
                "itemName", "itemName-1",
                "description", "Bangalore to Kuala Lumpur flight ticket",
                "expirationDate", "2099-01-25T23:59:59Z"
        );
        Cart dbCart = new Cart();
        dbCart.setItems(List.of(
                Map.of("itemId", UniversalCartTestConstants.ITEM_ID)
        ));

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID))
                .thenReturn(dbCart);

        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(List.of(
                Map.of("itemName", "New Item")
        ));

        ItemNotFoundException ex = assertThrows(
                ItemNotFoundException.class,
                () -> cartService.updateCartItem(
                        UniversalCartTestConstants.CART_ID,
                        "item-999",
                        UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        testItem,
                        UniversalCartTestConstants.ACCESS_TOKEN
                )
        );

        assertEquals(
                ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getMessage("item-999"),
                ex.getMessage()
        );
    }

    @Test
    void testUpdateCartItemWhenAuthorizationTokenBlankThrows() {
        Map<String, Object> testItem = Map.of("itemId", UniversalCartTestConstants.ITEM_ID);

        UserAuthenticationException exception = assertThrows(
                UserAuthenticationException.class,
                () -> cartService.updateCartItem(
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        testItem,
                        " "
                )
        );

        assertEquals(ExceptionCodesAndMessages.EMPTY_AUTHORIZATION_TOKEN.getErrorCode(), exception.getErrorCode());
        assertEquals(ExceptionCodesAndMessages.EMPTY_AUTHORIZATION_TOKEN.getMessage(), exception.getMessage());
    }

    @Test
    void testUpdateCartItemWhenCartItemsNullInDbThrows() {
        Cart dbCart = new Cart();
        dbCart.setCartId(UniversalCartTestConstants.CART_ID);
        dbCart.setUserSSOId(UniversalCartTestConstants.USER_SSO_ID);
        dbCart.setItems(null);

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID))
                .thenReturn(dbCart);

        Map<String, Object> requestItem = new HashMap<>();
        requestItem.put("itemId", UniversalCartTestConstants.ITEM_ID);
        requestItem.put("itemName", "Updated Item");
        requestItem.put("expirationDate", "2099-01-25T23:59:59Z");

        ItemNotFoundException exception = assertThrows(
                ItemNotFoundException.class,
                () -> cartService.updateCartItem(
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        requestItem,
                        UniversalCartTestConstants.ACCESS_TOKEN
                )
        );

        assertEquals(
                ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.ITEM_ID),
                exception.getMessage()
        );
        verify(cartRepository, never()).saveCart(any());
    }

    @Test
    void testUpdateCartItemWhenItemIdMismatchThrows() {
        Cart dbCart = new Cart();
        dbCart.setCartId(UniversalCartTestConstants.CART_ID);
        dbCart.setUserSSOId(UniversalCartTestConstants.USER_SSO_ID);
        dbCart.setItems(List.of(Map.of("itemId", UniversalCartTestConstants.ITEM_ID)));

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID))
                .thenReturn(dbCart);

        Map<String, Object> requestItem = new HashMap<>();
        requestItem.put("itemId", "different-item");
        requestItem.put("itemName", "Updated Item");
        requestItem.put("expirationDate", "2099-01-25T23:59:59Z");

        ItemNotFoundException exception = assertThrows(
                ItemNotFoundException.class,
                () -> cartService.updateCartItem(
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                        requestItem,
                        UniversalCartTestConstants.ACCESS_TOKEN
                )
        );

        assertEquals(
                ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getMessage(UniversalCartTestConstants.ITEM_ID),
                exception.getMessage()
        );
        verify(cartRepository, never()).saveCart(any());
    }

    @Test
    void testUpdateCartItem() {
        Map<String, Object> testItem = new HashMap<>();
        testItem.put("itemId", UniversalCartTestConstants.ITEM_ID);
        testItem.put("itemName", "itemName-1");
        testItem.put("description", "Bangalore to Kuala Lumpur flight ticket");
        testItem.put("expirationDate", "2099-01-25T23:59:59Z");
        Instant now = Instant.now();

        Map<String, Object> existingItem = new HashMap<>();
        existingItem.put("itemId", UniversalCartTestConstants.ITEM_ID);
        existingItem.put("expirationDate", "2099-01-25T23:59:59Z");

        Cart dbCart = new Cart();
        dbCart.setCartId(UniversalCartTestConstants.CART_ID);
        dbCart.setItems(List.of(existingItem));
        dbCart.setLastUpdatedDate(now.minus(30, ChronoUnit.MINUTES));

        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID))
                .thenReturn(dbCart);

        when(cartRepository.saveCart(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(List.of(Map.of("itemId", UniversalCartTestConstants.ITEM_ID)));

        when(timeProvider.getUtcTimeNow()).thenReturn(now);

        cartUtilsMock.when(() -> CartUtils.getEarliestExpirationItemDate(any()))
                .thenReturn(now.plus(10, ChronoUnit.DAYS));

        Map<String, Object> response = cartService.updateCartItem(
                UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.IDEMPOTENCY_KEY_NEW,
                testItem,
                UniversalCartTestConstants.ACCESS_TOKEN
        );
        assertNotNull(response);
        assertFalse((Boolean) response.get("isDuplicateReq"));
        assertEquals(UniversalCartTestConstants.ITEM_ID, response.get("itemId"));
        assertEquals("itemName-1", response.get("itemName"));
        verify(cartRepository).saveCart(any(Cart.class));
    }

    private static Map<String, Object> item(String name) {
        Map<String, Object> item = new HashMap<>();
        item.put(ITEM_ID, "ITEM1");
        item.put(NAME, name);
        return item;
    }

    @Test
    void testGetCartItem() {
        Map<String, Object> item = new HashMap<>();
        item.put(ITEM_ID, UniversalCartTestConstants.ITEM_ID);
        item.put(NAME, "ITEM1");
        cart.setItems(List.of(item));
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(cart);

        Map<String, Object> response = cartService.getCartItem(
                UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.ACCESS_TOKEN
        );
        assertNotNull(response);
        assertEquals(UniversalCartTestConstants.ITEM_ID, response.get(ITEM_ID));
        assertEquals("ITEM1", response.get(NAME));
    }


    @Test
    void testGetCartItemCartNotFound() {
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(null);

        CartNotFoundException exception = assertThrows(
                CartNotFoundException.class,
                () -> cartService.getCartItem(UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.ACCESS_TOKEN));
        assertEquals(ExceptionCodesAndMessages.CART_NOT_FOUND_EXCEPTION.getErrorCode(),
                exception.getErrorCode());
    }


    @Test
    void testGetCartItemItemsNull() {
        cart.setItems(null);
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(cart);

        ItemNotFoundException exception = assertThrows(
                ItemNotFoundException.class,
                () -> cartService.getCartItem(UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.ACCESS_TOKEN));
        assertEquals(ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getErrorCode(),
                exception.getErrorCode());
    }

    @Test
    void testGetCartItemItemsEmpty() {
        cart.setItems(Collections.emptyList());
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(cart);

        ItemNotFoundException exception = assertThrows(
                ItemNotFoundException.class,
                () -> cartService.getCartItem(
                        UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.ACCESS_TOKEN));
        assertEquals(ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getErrorCode(),
                exception.getErrorCode());
    }


    @Test
    void testGetCartItemItemNotPresentInCart() {
        Map<String, Object> item = new HashMap<>();
        item.put(ITEM_ID, "DIFFERENT_ITEM");
        cart.setItems(List.of(item));
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(cart);

        ItemNotFoundException exception = assertThrows(
                ItemNotFoundException.class,
                () -> cartService.getCartItem(UniversalCartTestConstants.CART_ID,
                        UniversalCartTestConstants.ITEM_ID,
                        UniversalCartTestConstants.ACCESS_TOKEN));
        assertEquals(ExceptionCodesAndMessages.ITEM_NOT_FOUND_EXCEPTION.getErrorCode(),
                exception.getErrorCode());
    }

    @Test
    void testGetAllCartsReturnsResponseSuccessfully() {

        ReflectionTestUtils.setField(cartService, "pageSize", 20);

        Cart cart = new Cart();
        cart.setCartId(UniversalCartTestConstants.CART_ID);

        CartPaginationResult paginationResult = CartPaginationResult.builder()
                .carts(List.of(cart))
                .nextCursor("CURSOR-123")
                .hasNextPage(true)
                .build();

        when(cartRepository.findActiveCarts("CURSOR-XYZ")).thenReturn(paginationResult);
        var response = cartService.getAllCarts("CURSOR-XYZ");
        assertNotNull(response);
        assertEquals(1, response.getCartsList().size());
        assertEquals(UniversalCartTestConstants.CART_ID, response.getCartsList().get(0).getCartId());
        assertEquals("CURSOR-123", response.getPageInfo().getNextCursor());
        assertTrue(response.getPageInfo().isHasNextPage());

        verify(cartRepository, times(1)).findActiveCarts("CURSOR-XYZ");
    }

    @Test
    void testGetAllCartsWhenNoCartsFoundThrowsException() {

        ReflectionTestUtils.setField(cartService, "pageSize", 20);

        CartPaginationResult paginationResult = CartPaginationResult.builder()
                .carts(Collections.emptyList())
                .nextCursor(null)
                .hasNextPage(false)
                .build();

        when(cartRepository.findActiveCarts(null)).thenReturn(paginationResult);
        CartNotFoundException exception = assertThrows(
                CartNotFoundException.class,
                () -> cartService.getAllCarts(null)
        );
        assertEquals(ExceptionCodesAndMessages.NO_ACTIVE_CARTS_FOUND.getErrorCode(), exception.getErrorCode());
        assertEquals(ExceptionCodesAndMessages.NO_ACTIVE_CARTS_FOUND.getMessage(), exception.getMessage());

        verify(cartRepository, times(1)).findActiveCarts(null);
    }

    @Test
    void testGetAllCartsPropagatesCursor() {
        ReflectionTestUtils.setField(cartService, "pageSize", 20);

        Cart cart = new Cart();
        cart.setCartId(UniversalCartTestConstants.CART_ID);

        CartPaginationResult result = CartPaginationResult.builder()
                .carts(List.of(cart))
                .nextCursor(null)
                .hasNextPage(false)
                .build();

        when(cartRepository.findActiveCarts("C-456")).thenReturn(result);
        cartService.getAllCarts("C-456");

        verify(cartRepository, times(1)).findActiveCarts("C-456");
    }

    @Test
    void updateCartItemDuplicateIdempotencyKeyReturnDuplicateResponse() {
        Map<String, Object> testItem = Map.of(
                "itemId", "item-001",
                "itemName", "itemName-1",
                "description", "Bangalore to Kuala Lumpur flight ticket",
                "expirationDate", "2099-01-25T23:59:59Z"
        );
        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(List.of(Map.of(ITEM_ID, "ITEM1")));

        CartApiResponse cachedCartResponse = CartApiResponse.builder()
                .cartId(UniversalCartTestConstants.CART_ID)
                .items(List.of(Map.of(ITEM_ID, "ITEM1")))
                .build();

        ApiResponse cachedApiResponse = ApiResponse.builder()
                .isDuplicateRequest(true)
                .isNewCart(false)
                .cartApiResponse(cachedCartResponse)
                .build();

        IdempotencyRecord cachedRecord = new IdempotencyRecord(
                UniversalCartTestConstants.IDEMPOTENCY_KEY,
                Instant.now().plusSeconds(60));

        Mockito.when(idempotencyStore.get(
                UniversalCartTestConstants.IDEMPOTENCY_KEY,
                UniversalCartConstants.SUFFIX_IDEMPOTENCY_KEY_CART_PUT
        )).thenReturn(Optional.of(cachedRecord));

        Map<String, Object> response = cartService.updateCartItem(
                UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.IDEMPOTENCY_KEY,
                testItem,UniversalCartTestConstants.ACCESS_TOKEN);

        assertNotNull(response);
        assertTrue((Boolean) response.get("isDuplicateReq"));
        assertEquals(Collections.singleton("isDuplicateReq"), response.keySet());
        verify(cartRepository, never()).findByCartId(any());
    }

    @Test
    void cartPartialUpdateOverrideDbItemWithRequestItem() {
        Map<String, Object> testItem = Map.of(
                "itemId", "item-001",
                "itemName", "itemName-1",
                "description", "Bangalore to Kuala Lumpur flight ticket",
                "expirationDate", "2099-01-25T23:59:59Z"
        );
        Cart cartFromDb = new Cart();
        cartFromDb.setCartId(UniversalCartTestConstants.CART_ID);
        cartFromDb.setItems(testItems());
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID))
                .thenReturn(cartFromDb);
        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(List.of(
                Map.of(
                        ITEM_ID, UniversalCartTestConstants.ITEM_ID,
                        "itemName", "itemName-1-updated",
                        "description", "Bangalore to Kuala Lumpur flight ticket",
                        "expirationDate", "2099-01-25T23:59:59Z"
                )
        ));

        when(idempotencyStore.get(
                eq(UniversalCartTestConstants.IDEMPOTENCY_KEY),
                eq(UniversalCartConstants.SUFFIX_IDEMPOTENCY_KEY_CART_PUT))).thenReturn(Optional.empty());

        when(cartRepository.saveCart(any())).thenReturn(cartFromDb);
        Map<String, Object> response = cartService.updateCartItem(
                UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.ITEM_ID,
                UniversalCartTestConstants.IDEMPOTENCY_KEY,
                testItem,
                UniversalCartTestConstants.ACCESS_TOKEN
        );

    }


    @Test
    void cartPartialUpdateSetTripPlannerIdValid() {
        Cart cartFromDb = new Cart();
        cartFromDb.setCartId(UniversalCartTestConstants.CART_ID);
        List<Map<String, Object>> dbItems = testItems().stream()
                .map(item -> Map.of(
                        ITEM_ID, item.get("itemId"),
                        NAME, item.get("itemName"),
                        "expirationDate", item.get("expirationDate")
                ))
                .toList();
        cartFromDb.setItems(dbItems);
        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(dbItems);
        request.setTripPlannerId(UniversalCartTestConstants.TRIP_PLANNER_ID);
        when(cartRepository.saveCart(any())).thenReturn(cartFromDb);
        cartService.cartPartialUpdate(
                cartFromDb,
                UniversalCartTestConstants.IDEMPOTENCY_KEY,
                request
        );
        assertEquals(UniversalCartTestConstants.TRIP_PLANNER_ID, cartFromDb.getTripPlannerId());
    }

    @Test
    void processItemUpdateThrowExceptionDbItemsNull() {
        Map<String, Object> testItem = Map.of(
                "itemId", "item-001",
                "itemName", "itemName-1",
                "description", "Bangalore to Kuala Lumpur flight ticket",
                "expirationDate", "2099-01-25T23:59:59Z"
        );
        Cart cartFromDb = new Cart();
        cartFromDb.setCartId(UniversalCartTestConstants.CART_ID);
        cartFromDb.setItems(null);
        when(cartRepository.findByCartId(UniversalCartTestConstants.CART_ID)).thenReturn(cartFromDb);
        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(List.of(Map.of(ITEM_ID, "ITEM1")));
        assertThrows(ItemNotFoundException.class, () ->
                cartService.updateCartItem(
                        UniversalCartTestConstants.CART_ID,
                        "ITEM1",
                        UniversalCartTestConstants.IDEMPOTENCY_KEY,
                        testItem,
                        UniversalCartTestConstants.ACCESS_TOKEN
                )
        );
    }

    @Test
    void updateCartByCartIdReturnDuplicateIdempotencyKeyExists() {
        CartApiRequestDto request = new CartApiRequestDto();
        request.setItems(List.of(Map.of(ITEM_ID, UniversalCartTestConstants.ITEM_ID)));
        when(idempotencyStore.get(
                eq(UniversalCartTestConstants.IDEMPOTENCY_KEY.strip()),
                eq(UniversalCartConstants.SUFFIX_IDEMPOTENCY_KEY_CART_PATCH)
        )).thenReturn(Optional.of(new IdempotencyRecord(UniversalCartTestConstants.IDEMPOTENCY_KEY, Instant.now())));
        ApiResponse response = cartService.updateCartByCartId(UniversalCartTestConstants.IDEMPOTENCY_KEY,
                UniversalCartTestConstants.CART_ID, request,UniversalCartTestConstants.ACCESS_TOKEN);
        assertFalse(response.isNewCart());
        assertTrue(response.isDuplicateRequest());
    }


}
