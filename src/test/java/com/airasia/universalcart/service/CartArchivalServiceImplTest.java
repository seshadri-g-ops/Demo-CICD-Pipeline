package com.airasia.universalcart.service;

import com.airasia.universalcart.config.CartJobsPropertiesConfig;
import com.airasia.universalcart.dto.request.ArchiveCartRequest;
import com.airasia.universalcart.exceptions.CartArchiveException;
import com.airasia.universalcart.mapper.CartArchivalMapper;
import com.airasia.universalcart.model.ArchivalCart;
import com.airasia.universalcart.model.Cart;
import com.airasia.universalcart.repository.CartArchivalRepository;
import com.airasia.universalcart.service.impl.CartArchivalServiceImpl;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.Transaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CartArchivalServiceImplTest {

    @Mock
    private CartArchivalRepository cartArchivalRepository;

    @Mock
    private Firestore firestore;

    @Mock
    private CartJobsPropertiesConfig cartJobsPropertiesConfig;

    @Mock
    private CartArchivalMapper cartArchivalMapper;

    @Mock
    private DocumentSnapshot documentSnapshot;

    @Mock
    private Transaction transaction;

    @Mock
    private ApiFuture<Void> transactionFuture;

    @InjectMocks
    private CartArchivalServiceImpl cartArchivalService;

    private CartArchivalServiceImpl cartArchivalServiceSpy;

    private Cart testCart;
    private ArchivalCart testArchivalCart;
    private CartJobsPropertiesConfig.ScanProperties scanProperties;

    @BeforeEach
    void setUp() {
        testCart = Cart.builder()
                .cartId("cart-123")
                .userSSOId("user-456")
                .tripPlannerId("trip-789")
                .expirationDate(Instant.parse("2026-01-20T10:00:00Z"))
                .creationDate(Instant.parse("2026-01-15T10:00:00Z"))
                .lastUpdatedDate(Instant.parse("2026-01-18T10:00:00Z"))
                .build();

        testArchivalCart = ArchivalCart.builder()
                .cartId("cart-123")
                .userSSOId("user-456")
                .tripPlannerId("trip-789")
                .archivedAt(Instant.now())
                .build();

        scanProperties = new CartJobsPropertiesConfig.ScanProperties();
        scanProperties.setPageSize(20);

        lenient().when(cartJobsPropertiesConfig.getScan()).thenReturn(scanProperties);
        
        // Create spy for tests that need to mock archiveCartAsync
        cartArchivalServiceSpy = spy(cartArchivalService);
    }

    @Nested
    class ScanExpiredCartsTests {

        @Test
        void testScanExpiredCartsSinglePage() {
            Cart cart1 = Cart.builder().cartId("cart-1").build();
            Cart cart2 = Cart.builder().cartId("cart-2").build();
            List<Cart> expiredCarts = List.of(cart1, cart2);

            CartArchivalRepository.ExpiredCartPage page = new CartArchivalRepository.ExpiredCartPage(expiredCarts, null);

            when(cartArchivalRepository.findExpiredCarts(any(Instant.class), eq(20), isNull()))
                    .thenReturn(page);

            cartArchivalService.scanExpiredCarts();

            verify(cartArchivalRepository, times(1)).findExpiredCarts(any(Instant.class), eq(20), isNull());
        }

        @Test
        void testScanExpiredCartsMultiplePages() {
            Cart cart1 = Cart.builder().cartId("cart-1").build();
            Cart cart2 = Cart.builder().cartId("cart-2").build();
            Cart cart3 = Cart.builder().cartId("cart-3").build();

            when(documentSnapshot.getId()).thenReturn("cursor-1", "cursor-2");

            CartArchivalRepository.ExpiredCartPage page1 = new CartArchivalRepository.ExpiredCartPage(
                    List.of(cart1, cart2), documentSnapshot);
            CartArchivalRepository.ExpiredCartPage page2 = new CartArchivalRepository.ExpiredCartPage(
                    List.of(cart3), documentSnapshot);
            CartArchivalRepository.ExpiredCartPage page3 = new CartArchivalRepository.ExpiredCartPage(
                    List.of(), null);

            when(cartArchivalRepository.findExpiredCarts(any(Instant.class), eq(20), isNull()))
                    .thenReturn(page1);
            when(cartArchivalRepository.findExpiredCarts(any(Instant.class), eq(20), eq("cursor-1")))
                    .thenReturn(page2);
            when(cartArchivalRepository.findExpiredCarts(any(Instant.class), eq(20), eq("cursor-2")))
                    .thenReturn(page3);

            cartArchivalService.scanExpiredCarts();

            verify(cartArchivalRepository, times(3)).findExpiredCarts(any(Instant.class), eq(20), any());
        }

        @Test
        void testScanExpiredCartsEmptyFirstPage() {
            CartArchivalRepository.ExpiredCartPage emptyPage = new CartArchivalRepository.ExpiredCartPage(List.of(), null);

            when(cartArchivalRepository.findExpiredCarts(any(Instant.class), eq(20), isNull()))
                    .thenReturn(emptyPage);

            cartArchivalService.scanExpiredCarts();

            verify(cartArchivalRepository, times(1)).findExpiredCarts(any(Instant.class), eq(20), isNull());
        }

        @Test
        void testScanExpiredCartsThrowsCartScanException() {
            when(cartArchivalRepository.findExpiredCarts(any(Instant.class), eq(20), isNull()))
                    .thenThrow(new RuntimeException("Database connection failed"));

            assertThrows(com.airasia.universalcart.exceptions.CartScanException.class, 
                    () -> cartArchivalService.scanExpiredCarts());

            verify(cartArchivalRepository, times(1)).findExpiredCarts(any(Instant.class), eq(20), isNull());
        }

        @Test
        void testScanExpiredCartsWithSubmissionFailures() throws Exception {
            Cart cart1 = Cart.builder().cartId("cart-1").expirationDate(Instant.now().minusSeconds(3600)).build();
            Cart cart2 = Cart.builder().cartId("cart-2").expirationDate(Instant.now().minusSeconds(3600)).build();
            List<Cart> expiredCarts = List.of(cart1, cart2);

            CartArchivalRepository.ExpiredCartPage page = new CartArchivalRepository.ExpiredCartPage(expiredCarts, null);

            when(cartArchivalRepository.findExpiredCarts(any(Instant.class), eq(20), isNull()))
                    .thenReturn(page);
            
            // Use spy to make archiveCartAsync throw exception for the first cart
            // This will trigger the catch block in the lambda forEach
            doThrow(new RuntimeException("Failed to submit cart for archival"))
                    .doCallRealMethod()
                    .when(cartArchivalServiceSpy).archiveCartAsync(anyString());
            
            // Mock the real method calls for the second cart
            when(firestore.runTransaction(any(Transaction.Function.class))).thenAnswer(invocation -> {
                Transaction.Function<Void> function = invocation.getArgument(0);
                function.updateCallback(transaction);
                return transactionFuture;
            });
            when(transactionFuture.get()).thenReturn(null);
            when(cartArchivalRepository.findById(any(Transaction.class), anyString())).thenReturn(testCart);
            when(cartArchivalMapper.toArchivedCart(any(Cart.class), any(Instant.class))).thenReturn(testArchivalCart);

            // Execute scan with spy
            cartArchivalServiceSpy.scanExpiredCarts();

            verify(cartArchivalRepository, times(1)).findExpiredCarts(any(Instant.class), eq(20), isNull());
            // Verify archiveCartAsync was called for both carts (one failed, one succeeded)
            verify(cartArchivalServiceSpy, times(2)).archiveCartAsync(anyString());
        }
    }

    @Nested
    class ArchiveCartAsyncTests {

        @Test
        void testArchiveCartAsyncSuccess() throws Exception {
            String cartId = "cart-async-123";
            
            when(firestore.runTransaction(any(Transaction.Function.class))).thenAnswer(invocation -> {
                Transaction.Function<Void> function = invocation.getArgument(0);
                function.updateCallback(transaction);
                return transactionFuture;
            });
            when(transactionFuture.get()).thenReturn(null);
            when(cartArchivalRepository.findById(any(Transaction.class), eq(cartId))).thenReturn(testCart);
            when(cartArchivalMapper.toArchivedCart(any(Cart.class), any(Instant.class))).thenReturn(testArchivalCart);

            var result = cartArchivalService.archiveCartAsync(cartId);

            assertNotNull(result);
            // Wait for async completion
            result.get();
            
            verify(cartArchivalRepository).findById(any(Transaction.class), eq(cartId));
        }

        @Test
        void testArchiveCartAsyncFailure() throws Exception {
            String cartId = "cart-async-fail";
            
            when(firestore.runTransaction(any(Transaction.Function.class)))
                    .thenThrow(new RuntimeException("Async archival failed"));

            var result = cartArchivalService.archiveCartAsync(cartId);

            assertNotNull(result);
            assertTrue(result.isCompletedExceptionally());
        }
    }

    @Nested
    class ArchiveExpiredCartTests {

        @Test
        void testArchiveExpiredCartSuccess() throws Exception {
            ArchiveCartRequest request = ArchiveCartRequest.builder().cartId("cart-123").build();

            when(firestore.runTransaction(any(Transaction.Function.class))).thenAnswer(invocation -> {
                Transaction.Function<Void> function = invocation.getArgument(0);
                function.updateCallback(transaction);
                return transactionFuture;
            });
            when(transactionFuture.get()).thenReturn(null);
            when(cartArchivalRepository.findById(any(Transaction.class), eq("cart-123"))).thenReturn(testCart);
            when(cartArchivalMapper.toArchivedCart(any(Cart.class), any(Instant.class))).thenReturn(testArchivalCart);

            cartArchivalService.archiveExpiredCart(request);

            verify(cartArchivalRepository).findById(any(Transaction.class), eq("cart-123"));
            verify(cartArchivalMapper).toArchivedCart(any(Cart.class), any(Instant.class));
            verify(cartArchivalRepository).saveArchive(any(Transaction.class), any(ArchivalCart.class));
            verify(cartArchivalRepository).delete(any(Transaction.class), eq("cart-123"));
        }

        @Test
        void testArchiveExpiredCartNotFound() throws Exception {
            ArchiveCartRequest request = ArchiveCartRequest.builder().cartId("non-existent-cart").build();

            when(firestore.runTransaction(any(Transaction.Function.class))).thenAnswer(invocation -> {
                Transaction.Function<Void> function = invocation.getArgument(0);
                function.updateCallback(transaction);
                return transactionFuture;
            });
            when(transactionFuture.get()).thenReturn(null);
            when(cartArchivalRepository.findById(any(Transaction.class), eq("non-existent-cart"))).thenReturn(null);

            cartArchivalService.archiveExpiredCart(request);

            verify(cartArchivalRepository).findById(any(Transaction.class), eq("non-existent-cart"));
            verify(cartArchivalMapper, never()).toArchivedCart(any(), any());
            verify(cartArchivalRepository, never()).saveArchive(any(), any());
            verify(cartArchivalRepository, never()).delete(any(), any());
        }

        @Test
        void testArchiveExpiredCartNotExpired() throws Exception {
            ArchiveCartRequest request = ArchiveCartRequest.builder().cartId("cart-123").build();
            Cart futureCart = Cart.builder()
                    .cartId("cart-123")
                    .expirationDate(Instant.now().plusSeconds(86400))
                    .build();

            when(firestore.runTransaction(any(Transaction.Function.class))).thenAnswer(invocation -> {
                Transaction.Function<Void> function = invocation.getArgument(0);
                function.updateCallback(transaction);
                return transactionFuture;
            });
            when(transactionFuture.get()).thenReturn(null);
            when(cartArchivalRepository.findById(any(Transaction.class), eq("cart-123"))).thenReturn(futureCart);

            cartArchivalService.archiveExpiredCart(request);

            verify(cartArchivalRepository).findById(any(Transaction.class), eq("cart-123"));
            verify(cartArchivalMapper, never()).toArchivedCart(any(), any());
            verify(cartArchivalRepository, never()).saveArchive(any(), any());
            verify(cartArchivalRepository, never()).delete(any(), any());
        }

        @Test
        void testArchiveExpiredCartNullExpirationDate() throws Exception {
            ArchiveCartRequest request = ArchiveCartRequest.builder().cartId("cart-123").build();
            Cart cartWithoutExpiration = Cart.builder()
                    .cartId("cart-123")
                    .expirationDate(null)
                    .build();

            when(firestore.runTransaction(any(Transaction.Function.class))).thenAnswer(invocation -> {
                Transaction.Function<Void> function = invocation.getArgument(0);
                function.updateCallback(transaction);
                return transactionFuture;
            });
            when(transactionFuture.get()).thenReturn(null);
            when(cartArchivalRepository.findById(any(Transaction.class), eq("cart-123"))).thenReturn(cartWithoutExpiration);

            cartArchivalService.archiveExpiredCart(request);

            verify(cartArchivalRepository).findById(any(Transaction.class), eq("cart-123"));
            verify(cartArchivalMapper, never()).toArchivedCart(any(), any());
        }

        @Test
        void testArchiveExpiredCartInterruptedException() throws Exception {
            ArchiveCartRequest request = ArchiveCartRequest.builder().cartId("cart-123").build();

            when(firestore.runTransaction(any(Transaction.Function.class))).thenReturn(transactionFuture);
            when(transactionFuture.get()).thenThrow(new InterruptedException("Thread interrupted"));

            assertThrows(CartArchiveException.class, () -> cartArchivalService.archiveExpiredCart(request));

            assertTrue(Thread.interrupted());
        }

        @Test
        void testArchiveExpiredCartExecutionException() throws Exception {
            ArchiveCartRequest request = ArchiveCartRequest.builder().cartId("cart-123").build();

            when(firestore.runTransaction(any(Transaction.Function.class))).thenReturn(transactionFuture);
            when(transactionFuture.get()).thenThrow(new ExecutionException("Execution failed", new RuntimeException()));

            assertThrows(CartArchiveException.class, () -> cartArchivalService.archiveExpiredCart(request));
        }
    }
}
