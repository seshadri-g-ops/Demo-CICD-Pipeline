package com.airasia.universalcart.repository;


import com.airasia.universalcart.constants.UniversalCartTestConstants;
import com.airasia.universalcart.exceptions.*;
import com.airasia.universalcart.model.Cart;
import com.airasia.universalcart.model.CartPaginationResult;
import com.airasia.universalcart.repository.impl.CartRepositoryImpl;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CartRepositoryImplTest {

    @Mock
    private Firestore firestore;

    @Mock
    private CollectionReference collectionReference;

    @Mock
    private DocumentReference documentReference;

    @Mock
    private ApiFuture<WriteResult> writeResultFuture;

    @Mock
    private ApiFuture<DocumentSnapshot> documentSnapshotFuture;

    @Mock
    private DocumentSnapshot documentSnapshot;

    @Mock
    private Query query;

    @Mock
    private ApiFuture<QuerySnapshot> querySnapshotFuture;

    @Mock
    private QuerySnapshot querySnapshot;

    @Mock
    private QueryDocumentSnapshot queryDocumentSnapshot;

    @InjectMocks
    private CartRepositoryImpl cartRepositoryImpl;

    private Cart cart;

    @BeforeEach
    void setUp() {
        cart = new Cart();
        cart.setCartId(UniversalCartTestConstants.CART_ID);
    }


    @Test
    void testSaveCartSuccess() {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.set(cart)).thenReturn(writeResultFuture);
        Cart savedCart = cartRepositoryImpl.saveCart(cart);
        assertNotNull(savedCart);
        assertEquals(UniversalCartTestConstants.CART_ID, savedCart.getCartId());
        verify(documentReference, times(1)).set(cart);
    }


    @Test
    void testFindByCartIdCartExists() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
        when(documentSnapshot.exists()).thenReturn(true);
        when(documentSnapshot.toObject(Cart.class)).thenReturn(cart);
        Cart result = cartRepositoryImpl.findByCartId(UniversalCartTestConstants.CART_ID);
        assertNotNull(result);
        assertEquals(UniversalCartTestConstants.CART_ID, result.getCartId());
    }

    @Test
    void testFindByCartIdCartNotExists() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
        when(documentSnapshot.exists()).thenReturn(false);
        Cart result = cartRepositoryImpl.findByCartId(UniversalCartTestConstants.CART_ID);
        assertNull(result);
    }


    @Test
    void testSaveCartWithInterruptedException() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.set(cart)).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenThrow(new InterruptedException("interrupted exception"));
        assertThrows(CartCreateException.class, () -> cartRepositoryImpl.saveCart(cart));
        assertTrue(Thread.currentThread().isInterrupted());
        Thread.currentThread().interrupt();
    }

    @Test
    void testSaveCartWithExecutionException() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.set(cart)).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenThrow(new ExecutionException("execution exception", new RuntimeException()));
        assertThrows(CartCreateException.class, () -> cartRepositoryImpl.saveCart(cart));
    }

    @Test
    void testSaveCartWithUnexpectedException() {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.set(cart)).thenThrow(new RuntimeException("unexpected exception"));
        assertThrows(SystemFailureException.class, () -> cartRepositoryImpl.saveCart(cart));
    }

    @Test
    void testFindByCartIdWithInterruptedException() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenThrow(new InterruptedException("interrupted exception"));
        assertThrows(CartReadException.class, () -> cartRepositoryImpl.findByCartId(UniversalCartTestConstants.CART_ID));
        assertTrue(Thread.currentThread().isInterrupted());
        Thread.currentThread().interrupt();
    }

    @Test
    void testFindByCartIdWithExecutionException() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenThrow(new ExecutionException("execution exception", new RuntimeException()));
        assertThrows(CartReadException.class, () -> cartRepositoryImpl.findByCartId(UniversalCartTestConstants.CART_ID));
    }

    @Test
    void testFindByCartIdWithUnexpectedException() {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenThrow(new RuntimeException("unexpected exception"));
        assertThrows(SystemFailureException.class, () -> cartRepositoryImpl.findByCartId(UniversalCartTestConstants.CART_ID));
    }

    @Test
    void testDeleteCartByCartIdCartExists() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
        when(documentSnapshot.exists()).thenReturn(true);
        when(documentReference.delete()).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenReturn(null);
        Cart cart = mock(Cart.class);
        when(cart.getUserSSOId()).thenReturn(UniversalCartTestConstants.USER_SSO_ID);
        when(documentSnapshot.toObject(Cart.class)).thenReturn(cart);
        boolean deleted = cartRepositoryImpl.deleteCartByCartId(UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID);
        assertTrue(deleted);
        verify(documentReference, times(1)).delete();
    }

    @Test
    void testDeleteCartByCartIdCartNotExists() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
        when(documentSnapshot.exists()).thenReturn(false);
        boolean deleted = cartRepositoryImpl.deleteCartByCartId(UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID);
        assertFalse(deleted);
        verify(documentReference, never()).delete();
    }

    @Test
    void testDeleteCartByCartIdWithInterruptedException() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenThrow(new InterruptedException("interrupted exception"));
        assertThrows(CartDeleteException.class, () -> cartRepositoryImpl.deleteCartByCartId(UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID));
        assertTrue(Thread.currentThread().isInterrupted());
        Thread.currentThread().interrupt();
    }

    @Test
    void testDeleteCartByCartIdWithExecutionException() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenThrow(new ExecutionException("execution exception", new RuntimeException()));
        assertThrows(CartDeleteException.class, () -> cartRepositoryImpl.deleteCartByCartId(UniversalCartTestConstants.CART_ID, UniversalCartTestConstants.USER_SSO_ID));
    }

    @Test
    void testDeleteCartByCartIdWithUnexpectedException() throws Exception {
        when(firestore.collection(UniversalCartTestConstants.COLLECTION)).thenReturn(collectionReference);
        when(collectionReference.document(UniversalCartTestConstants.CART_ID)).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
        when(documentSnapshot.exists()).thenReturn(true);
        Cart cart = mock(Cart.class);
        when(cart.getUserSSOId()).thenReturn(UniversalCartTestConstants.USER_SSO_ID);
        when(documentSnapshot.toObject(Cart.class)).thenReturn(cart);
        when(documentReference.delete()).thenThrow(new RuntimeException("unexpected exception"));
        assertThrows(SystemFailureException.class, () -> cartRepositoryImpl.deleteCartByCartId(UniversalCartTestConstants.CART_ID,
                UniversalCartTestConstants.USER_SSO_ID));
    }
    @Test
    void testFindActiveCartsReturnsPagedResults() throws Exception {
        ReflectionTestUtils.setField(cartRepositoryImpl, "pageSize", 2);

        QueryDocumentSnapshot doc1 = mock(QueryDocumentSnapshot.class);
        QueryDocumentSnapshot doc2 = mock(QueryDocumentSnapshot.class);
        QueryDocumentSnapshot doc3 = mock(QueryDocumentSnapshot.class);

        Cart cart1 = new Cart();
        cart1.setCartId("cart-1");
        Cart cart2 = new Cart();
        cart2.setCartId("cart-2");
        when(firestore.collection("cart")).thenReturn(collectionReference);
        when(collectionReference.orderBy(eq("creationDate"), eq(Query.Direction.DESCENDING))).thenReturn(query);
        when(query.limit(3)).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(List.of(doc1, doc2, doc3));

        when(doc1.toObject(Cart.class)).thenReturn(cart1);
        when(doc2.toObject(Cart.class)).thenReturn(cart2);
        when(doc2.getId()).thenReturn("cart-2");

        CartPaginationResult result = cartRepositoryImpl.findActiveCarts(null);

        assertNotNull(result);
        assertEquals(List.of(cart1, cart2), result.getCarts());
        assertTrue(result.isHasNextPage());
        assertEquals("cart-2", result.getNextCursor());
    }

    @Test
    void testFindActiveCartsWithCursorUsesStartAfter() throws Exception {
        ReflectionTestUtils.setField(cartRepositoryImpl, "pageSize", 1);

        QueryDocumentSnapshot doc = mock(QueryDocumentSnapshot.class);
        Cart cartObj = new Cart();
        cartObj.setCartId("cart-1");

        when(firestore.collection("cart")).thenReturn(collectionReference);
        when(collectionReference.orderBy(eq("creationDate"), eq(Query.Direction.DESCENDING))).thenReturn(query);
        when(query.limit(2)).thenReturn(query);

        when(collectionReference.document("cursor-123")).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
        when(documentSnapshot.exists()).thenReturn(true);

        Query startAfterQuery = mock(Query.class);
        when(query.startAfter(documentSnapshot)).thenReturn(startAfterQuery);
        when(startAfterQuery.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(List.of(doc));
        when(doc.toObject(Cart.class)).thenReturn(cartObj);

        CartPaginationResult result = cartRepositoryImpl.findActiveCarts("cursor-123");

        assertNotNull(result);
        assertEquals(List.of(cartObj), result.getCarts());
        assertFalse(result.isHasNextPage());
        assertNull(result.getNextCursor());
        verify(query).startAfter(documentSnapshot);
    }

    @Test
    void testFindActiveCartsWhenCursorMissingFallsBackToFirstPage() throws Exception {
        ReflectionTestUtils.setField(cartRepositoryImpl, "pageSize", 1);

        QueryDocumentSnapshot doc = mock(QueryDocumentSnapshot.class);
        Cart cartObj = new Cart();
        cartObj.setCartId("cart-1");

        when(firestore.collection("cart")).thenReturn(collectionReference);
        when(collectionReference.orderBy(eq("creationDate"), eq(Query.Direction.DESCENDING))).thenReturn(query);
        when(query.limit(2)).thenReturn(query);

        when(collectionReference.document("missing-cursor")).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
        when(documentSnapshot.exists()).thenReturn(false);

        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(List.of(doc));
        when(doc.toObject(Cart.class)).thenReturn(cartObj);

        CartPaginationResult result = cartRepositoryImpl.findActiveCarts("missing-cursor");

        assertNotNull(result);
        assertEquals(List.of(cartObj), result.getCarts());
        assertFalse(result.isHasNextPage());
        assertNull(result.getNextCursor());
        verify(query, never()).startAfter(any(DocumentSnapshot.class));
    }

    @Test
    void testFindActiveCartsWhenQueryInterruptedThrowsCartReadException() throws Exception {
        ReflectionTestUtils.setField(cartRepositoryImpl, "pageSize", 1);

        when(firestore.collection("cart")).thenReturn(collectionReference);
        when(collectionReference.orderBy(eq("creationDate"), eq(Query.Direction.DESCENDING))).thenReturn(query);
        when(query.limit(2)).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenThrow(new InterruptedException("interrupted"));

        CartReadException exception =
                assertThrows(CartReadException.class, () -> cartRepositoryImpl.findActiveCarts(null));
        assertEquals(ExceptionCodesAndMessages.THREAD_INTERRUPTED_EXCEPTION.getErrorCode(), exception.getErrorCode());
        assertTrue(Thread.currentThread().isInterrupted());
        Thread.currentThread().interrupt();
    }

    @Test
    void testFindActiveCartsWhenExecutionExceptionThrowsCartReadException() throws Exception {
        ReflectionTestUtils.setField(cartRepositoryImpl, "pageSize", 1);

        when(firestore.collection("cart")).thenReturn(collectionReference);
        when(collectionReference.orderBy(eq("creationDate"), eq(Query.Direction.DESCENDING))).thenReturn(query);
        when(query.limit(2)).thenReturn(query);

        when(collectionReference.document("cursor")).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(documentSnapshotFuture);
        when(documentSnapshotFuture.get()).thenReturn(documentSnapshot);
        when(documentSnapshot.exists()).thenReturn(false);

        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenThrow(new ExecutionException("execution", new RuntimeException()));

        CartReadException exception =
                assertThrows(CartReadException.class, () -> cartRepositoryImpl.findActiveCarts("cursor"));
        assertEquals(ExceptionCodesAndMessages.CART_FETCH_FAILED.getErrorCode(), exception.getErrorCode());
    }

    @Test
    void testFindActiveCartsWhenUnexpectedExceptionThrowsSystemFailureException() {
        ReflectionTestUtils.setField(cartRepositoryImpl, "pageSize", 1);

        when(firestore.collection("cart")).thenReturn(collectionReference);
        when(collectionReference.orderBy(eq("creationDate"), eq(Query.Direction.DESCENDING))).thenReturn(query);
        when(query.limit(2)).thenReturn(query);
        when(query.get()).thenThrow(new RuntimeException("unexpected"));

        SystemFailureException exception =
                assertThrows(SystemFailureException.class, () -> cartRepositoryImpl.findActiveCarts(null));
        assertEquals(ExceptionCodesAndMessages.INTERNAL_SERVER_ERROR.getErrorCode(), exception.getErrorCode());
    }
}
