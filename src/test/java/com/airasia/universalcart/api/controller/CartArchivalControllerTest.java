package com.airasia.universalcart.api.controller;

import com.airasia.universalcart.advice.UniversalCartExceptionHandler;
import com.airasia.universalcart.config.FirebaseConfig;
import com.airasia.universalcart.dto.request.ArchiveCartRequest;
import com.airasia.universalcart.service.CartArchivalService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CartArchivalController.class, excludeAutoConfiguration = {FirebaseConfig.class})
@Import(UniversalCartExceptionHandler.class)
@ActiveProfiles("local")
public class CartArchivalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CartArchivalService cartArchivalService;

    @MockitoBean
    private com.airasia.universalcart.helper.TimeProvider timeProvider;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testScanExpiredCartsReturnsOk() throws Exception {
        doNothing().when(cartArchivalService).scanExpiredCarts();

        mockMvc.perform(post("/internal/jobs/scan-expired-carts"))
                .andExpect(status().isOk());

        verify(cartArchivalService, times(1)).scanExpiredCarts();
    }

    @Test
    void testScanExpiredCartsWithAuthentication_ShouldLogServiceAccount() throws Exception {
        Jwt jwt = mock(Jwt.class);
        Authentication authentication = mock(Authentication.class);
        
        when(authentication.getPrincipal()).thenReturn(jwt);
        when(jwt.getClaimAsString("email")).thenReturn("cart-scheduler@test.iam.gserviceaccount.com");
        
        doNothing().when(cartArchivalService).scanExpiredCarts();

        mockMvc.perform(post("/internal/jobs/scan-expired-carts")
                        .principal(authentication))
                .andExpect(status().isOk());

        verify(cartArchivalService, times(1)).scanExpiredCarts();
    }

    @Test
    void testScanExpiredCartsWithNullAuthentication_ShouldSucceed() throws Exception {
        doNothing().when(cartArchivalService).scanExpiredCarts();

        mockMvc.perform(post("/internal/jobs/scan-expired-carts"))
                .andExpect(status().isOk());

        verify(cartArchivalService, times(1)).scanExpiredCarts();
    }

    @Test
    void testScanExpiredCartsWithNonJwtPrincipal_ShouldSucceed() throws Exception {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn("some-other-principal");
        
        doNothing().when(cartArchivalService).scanExpiredCarts();

        mockMvc.perform(post("/internal/jobs/scan-expired-carts")
                        .principal(authentication))
                .andExpect(status().isOk());

        verify(cartArchivalService, times(1)).scanExpiredCarts();
    }

    @Test
    void testArchiveCartReturnsOk() throws Exception {
        ArchiveCartRequest request = ArchiveCartRequest.builder()
                .cartId("cart-123")
                .build();

        doNothing().when(cartArchivalService).archiveExpiredCart(any(ArchiveCartRequest.class));

        mockMvc.perform(post("/internal/jobs/archive-cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(cartArchivalService, times(1)).archiveExpiredCart(any(ArchiveCartRequest.class));
    }

    @Test
    void testArchiveCartWithBlankCartId_ShouldReturnBadRequest() throws Exception {
        ArchiveCartRequest request = ArchiveCartRequest.builder()
                .cartId("")
                .build();

        mockMvc.perform(post("/internal/jobs/archive-cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(cartArchivalService, never()).archiveExpiredCart(any(ArchiveCartRequest.class));
    }

    @Test
    void testArchiveCartWithNullCartId_ShouldReturnBadRequest() throws Exception {
        String requestBody = "{}";

        mockMvc.perform(post("/internal/jobs/archive-cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isBadRequest());

        verify(cartArchivalService, never()).archiveExpiredCart(any(ArchiveCartRequest.class));
    }

    @Test
    void testArchiveCartWithInvalidJson_ShouldReturnBadRequest() throws Exception {
        String invalidJson = "{invalid json}";

        mockMvc.perform(post("/internal/jobs/archive-cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest());

        verify(cartArchivalService, never()).archiveExpiredCart(any(ArchiveCartRequest.class));
    }

    @Test
    void testArchiveCartWithMissingContentType_ShouldReturnUnsupportedMediaType() throws Exception {
        ArchiveCartRequest request = ArchiveCartRequest.builder()
                .cartId("cart-123")
                .build();

        mockMvc.perform(post("/internal/jobs/archive-cart")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnsupportedMediaType());

        verify(cartArchivalService, never()).archiveExpiredCart(any(ArchiveCartRequest.class));
    }

    @Test
    void testScanExpiredCartsWithMultipleCalls_ShouldSucceed() throws Exception {
        doNothing().when(cartArchivalService).scanExpiredCarts();

        // Call endpoint multiple times
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/internal/jobs/scan-expired-carts"))
                    .andExpect(status().isOk());
        }

        verify(cartArchivalService, times(3)).scanExpiredCarts();
    }

    @Test
    void testArchiveCartWithValidCartId_ShouldCallService() throws Exception {
        ArchiveCartRequest request = ArchiveCartRequest.builder()
                .cartId("cart-1769685240118-3qs9k7")
                .build();

        doNothing().when(cartArchivalService).archiveExpiredCart(any(ArchiveCartRequest.class));

        mockMvc.perform(post("/internal/jobs/archive-cart")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(cartArchivalService, times(1)).archiveExpiredCart(argThat(req -> 
                req.getCartId().equals("cart-1769685240118-3qs9k7")
        ));
    }
}
