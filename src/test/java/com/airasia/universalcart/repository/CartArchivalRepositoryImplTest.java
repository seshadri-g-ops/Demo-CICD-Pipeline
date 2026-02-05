package com.airasia.universalcart.repository;

import com.airasia.universalcart.exceptions.CartArchiveException;
import com.airasia.universalcart.exceptions.CartScanException;
import com.airasia.universalcart.model.ArchivalCart;
import com.airasia.universalcart.model.Cart;
import com.airasia.universalcart.repository.impl.CartArchivalRepositoryImpl;
import com.google.api.core.ApiFuture;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.*;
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
public class CartArchivalRepositoryImplTest {

    @Mock
    private Firestore firestore;

    @Mock
    private CollectionReference collectionReference;

    @Mock
    private DocumentReference documentReference;

    @Mock
    private Query query;

    @Mock
    private ApiFuture<QuerySnapshot> querySnapshotFuture;

    @Mock
    private QuerySnapshot querySnapshot;

    @Mock
    private QueryDocumentSnapshot queryDocumentSnapshot1;

    @Mock
    private QueryDocumentSnapshot queryDocumentSnapshot2;

    @Mock
    private ApiFuture<DocumentSnapshot> documentSnapshotFuture;

    @Mock
    private DocumentSnapshot documentSnapshot;

    @Mock
    private Transaction transaction;

    @InjectMocks
    private CartArchivalRepositoryImpl cartArchivalRepository;

    private Cart testCart;
    private ArchivalCart testArchivalCart;
    private Instant currentTime;

    @BeforeEach
    void setUp() {
        currentTime = Instant.parse("2026-01-28T12:00:00Z");
        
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
                .archivedAt(currentTime)
                .build();
    }

    @Nested
    class FindExpiredCartsTests {

        @Test
        void testFindExpiredCartsSuccess() throws Exception {
            int limit = 10;
            String cursor = null;

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.orderBy("expirationDate")).thenReturn(query);
            when(query.whereLessThanOrEqualTo(eq("expirationDate"), any(Timestamp.class))).thenReturn(query);
            when(query.limit(limit)).thenReturn(query);
            when(query.get()).thenReturn(querySnapshotFuture);
            when(querySnapshotFuture.get()).thenReturn(querySnapshot);

            Cart cart1 = Cart.builder().cartId("cart-1").build();
            Cart cart2 = Cart.builder().cartId("cart-2").build();

            when(queryDocumentSnapshot1.toObject(Cart.class)).thenReturn(cart1);
            when(queryDocumentSnapshot2.toObject(Cart.class)).thenReturn(cart2);
            when(querySnapshot.getDocuments()).thenReturn(List.of(queryDocumentSnapshot1, queryDocumentSnapshot2));

            CartArchivalRepository.ExpiredCartPage result = cartArchivalRepository.findExpiredCarts(currentTime, limit, cursor);

            assertNotNull(result);
            assertEquals(2, result.carts().size());
            assertEquals("cart-1", result.carts().get(0).getCartId());
            assertEquals("cart-2", result.carts().get(1).getCartId());
            assertEquals(queryDocumentSnapshot2, result.lastDocument());

            verify(query, never()).startAfter(any(DocumentSnapshot.class));
        }

        @Test
        void testFindExpiredCartsWithCursor() throws Exception {
            int limit = 10;
            String cursor = "cursor-doc-id";

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.orderBy("expirationDate")).thenReturn(query);
            when(query.whereLessThanOrEqualTo(eq("expirationDate"), any(Timestamp.class))).thenReturn(query);
            when(query.limit(limit)).thenReturn(query);

            when(collectionReference.document(cursor)).thenReturn(documentReference);
            when(documentReference.get()).thenReturn(documentSnapshotFuture);
            when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
            when(documentSnapshot.exists()).thenReturn(true);
            when(query.startAfter(documentSnapshot)).thenReturn(query);

            when(query.get()).thenReturn(querySnapshotFuture);
            when(querySnapshotFuture.get()).thenReturn(querySnapshot);
            when(querySnapshot.getDocuments()).thenReturn(List.of(queryDocumentSnapshot1));
            when(queryDocumentSnapshot1.toObject(Cart.class)).thenReturn(testCart);

            CartArchivalRepository.ExpiredCartPage result = cartArchivalRepository.findExpiredCarts(currentTime, limit, cursor);

            assertNotNull(result);
            assertEquals(1, result.carts().size());
            verify(query).startAfter(documentSnapshot);
        }

        @Test
        void testFindExpiredCartsWithNonExistentCursor() throws Exception {
            int limit = 10;
            String cursor = "non-existent-cursor";

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.orderBy("expirationDate")).thenReturn(query);
            when(query.whereLessThanOrEqualTo(eq("expirationDate"), any(Timestamp.class))).thenReturn(query);
            when(query.limit(limit)).thenReturn(query);

            when(collectionReference.document(cursor)).thenReturn(documentReference);
            when(documentReference.get()).thenReturn(documentSnapshotFuture);
            when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
            when(documentSnapshot.exists()).thenReturn(false);

            when(query.get()).thenReturn(querySnapshotFuture);
            when(querySnapshotFuture.get()).thenReturn(querySnapshot);
            when(querySnapshot.getDocuments()).thenReturn(List.of());

            CartArchivalRepository.ExpiredCartPage result = cartArchivalRepository.findExpiredCarts(currentTime, limit, cursor);

            assertNotNull(result);
            assertTrue(result.carts().isEmpty());
            verify(query, never()).startAfter(any(DocumentSnapshot.class));
        }

        @Test
        void testFindExpiredCartsEmptyResult() throws Exception {
            int limit = 10;

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.orderBy("expirationDate")).thenReturn(query);
            when(query.whereLessThanOrEqualTo(eq("expirationDate"), any(Timestamp.class))).thenReturn(query);
            when(query.limit(limit)).thenReturn(query);
            when(query.get()).thenReturn(querySnapshotFuture);
            when(querySnapshotFuture.get()).thenReturn(querySnapshot);
            when(querySnapshot.getDocuments()).thenReturn(List.of());

            CartArchivalRepository.ExpiredCartPage result = cartArchivalRepository.findExpiredCarts(currentTime, limit, null);

            assertNotNull(result);
            assertTrue(result.carts().isEmpty());
            assertNull(result.lastDocument());
        }

        @Test
        void testFindExpiredCartsInterruptedException() throws Exception {
            int limit = 10;

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.orderBy("expirationDate")).thenReturn(query);
            when(query.whereLessThanOrEqualTo(eq("expirationDate"), any(Timestamp.class))).thenReturn(query);
            when(query.limit(limit)).thenReturn(query);
            when(query.get()).thenReturn(querySnapshotFuture);
            when(querySnapshotFuture.get()).thenThrow(new InterruptedException("Thread interrupted"));

            assertThrows(CartScanException.class, () -> 
                cartArchivalRepository.findExpiredCarts(currentTime, limit, null)
            );

            assertTrue(Thread.interrupted());
        }

        @Test
        void testFindExpiredCartsExecutionException() throws Exception {
            int limit = 10;

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.orderBy("expirationDate")).thenReturn(query);
            when(query.whereLessThanOrEqualTo(eq("expirationDate"), any(Timestamp.class))).thenReturn(query);
            when(query.limit(limit)).thenReturn(query);
            when(query.get()).thenReturn(querySnapshotFuture);
            when(querySnapshotFuture.get()).thenThrow(new ExecutionException("Execution failed", new RuntimeException()));

            assertThrows(CartScanException.class, () -> 
                cartArchivalRepository.findExpiredCarts(currentTime, limit, null)
            );
        }

        @Test
        void testFindExpiredCartsLimitCappedAt500() throws Exception {
            int limit = 1000;

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.orderBy("expirationDate")).thenReturn(query);
            when(query.whereLessThanOrEqualTo(eq("expirationDate"), any(Timestamp.class))).thenReturn(query);
            when(query.limit(500)).thenReturn(query);
            when(query.get()).thenReturn(querySnapshotFuture);
            when(querySnapshotFuture.get()).thenReturn(querySnapshot);
            when(querySnapshot.getDocuments()).thenReturn(List.of());

            cartArchivalRepository.findExpiredCarts(currentTime, limit, null);

            verify(query).limit(500);
        }
    }

    @Nested
    class FindByIdTests {

        @Test
        void testFindByIdCartExists() throws Exception {
            String cartId = "cart-123";

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.document(cartId)).thenReturn(documentReference);
            when(transaction.get(documentReference)).thenReturn(documentSnapshotFuture);
            when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
            when(documentSnapshot.exists()).thenReturn(true);
            when(documentSnapshot.toObject(Cart.class)).thenReturn(testCart);

            Cart result = cartArchivalRepository.findById(transaction, cartId);

            assertNotNull(result);
            assertEquals(cartId, result.getCartId());
        }

        @Test
        void testFindByIdCartNotExists() throws Exception {
            String cartId = "non-existent-cart";

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.document(cartId)).thenReturn(documentReference);
            when(transaction.get(documentReference)).thenReturn(documentSnapshotFuture);
            when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
            when(documentSnapshot.exists()).thenReturn(false);

            Cart result = cartArchivalRepository.findById(transaction, cartId);

            assertNull(result);
        }

        @Test
        void testFindByIdInterruptedException() throws Exception {
            String cartId = "cart-123";

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.document(cartId)).thenReturn(documentReference);
            when(transaction.get(documentReference)).thenReturn(documentSnapshotFuture);
            when(documentSnapshotFuture.get()).thenThrow(new InterruptedException("Thread interrupted"));

            assertThrows(CartArchiveException.class, () -> 
                cartArchivalRepository.findById(transaction, cartId)
            );

            assertTrue(Thread.interrupted());
        }

        @Test
        void testFindByIdExecutionException() throws Exception {
            String cartId = "cart-123";

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.document(cartId)).thenReturn(documentReference);
            when(transaction.get(documentReference)).thenReturn(documentSnapshotFuture);
            when(documentSnapshotFuture.get()).thenThrow(new ExecutionException("Execution failed", new RuntimeException()));

            assertThrows(CartArchiveException.class, () -> 
                cartArchivalRepository.findById(transaction, cartId)
            );
        }

        @Test
        void testFindByIdGenericException() throws Exception {
            String cartId = "cart-123";

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.document(cartId)).thenReturn(documentReference);
            when(transaction.get(documentReference)).thenReturn(documentSnapshotFuture);
            when(documentSnapshotFuture.get()).thenThrow(new RuntimeException("Unexpected error"));

            assertThrows(CartArchiveException.class, () -> 
                cartArchivalRepository.findById(transaction, cartId)
            );
        }
    }

    @Nested
    class DeleteTests {

        @Test
        void testDeleteSuccess() {
            String cartId = "cart-123";

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.document(cartId)).thenReturn(documentReference);

            assertDoesNotThrow(() -> cartArchivalRepository.delete(transaction, cartId));

            verify(transaction).delete(documentReference);
        }

        @Test
        void testDeleteThrowsException() {
            String cartId = "cart-123";

            when(firestore.collection("cart")).thenReturn(collectionReference);
            when(collectionReference.document(cartId)).thenReturn(documentReference);
            doThrow(new RuntimeException("Delete failed")).when(transaction).delete(documentReference);

            assertThrows(CartArchiveException.class, () -> 
                cartArchivalRepository.delete(transaction, cartId)
            );
        }
    }

    @Nested
    class SaveArchiveTests {

        @Test
        void testSaveArchiveSuccess() {
            when(firestore.collection("cart_archive")).thenReturn(collectionReference);
            when(collectionReference.document(testArchivalCart.getCartId())).thenReturn(documentReference);

            assertDoesNotThrow(() -> cartArchivalRepository.saveArchive(transaction, testArchivalCart));

            verify(transaction).set(documentReference, testArchivalCart);
        }

        @Test
        void testSaveArchiveThrowsException() {
            when(firestore.collection("cart_archive")).thenReturn(collectionReference);
            when(collectionReference.document(testArchivalCart.getCartId())).thenReturn(documentReference);
            doThrow(new RuntimeException("Save failed")).when(transaction).set(documentReference, testArchivalCart);

            assertThrows(CartArchiveException.class, () -> 
                cartArchivalRepository.saveArchive(transaction, testArchivalCart)
            );
        }
    }
}
