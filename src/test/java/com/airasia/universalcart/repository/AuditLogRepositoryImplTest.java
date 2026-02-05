package com.airasia.universalcart.repository;

import com.airasia.universalcart.enums.AuditAction;
import com.airasia.universalcart.enums.AuditStatus;
import com.airasia.universalcart.exceptions.SystemFailureException;
import com.airasia.universalcart.model.AuditLog;
import com.airasia.universalcart.repository.impl.AuditLogRepositoryImpl;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogRepositoryImplTest {

    @Mock
    private Firestore firestore;

    @Mock
    private CollectionReference collectionReference;

    @Mock
    private DocumentReference documentReference;

    @Mock
    private ApiFuture<WriteResult> writeResultFuture;

    @Mock
    private ApiFuture<QuerySnapshot> querySnapshotFuture;

    @Mock
    private QuerySnapshot querySnapshot;

    @Mock
    private Query query;

    @InjectMocks
    private AuditLogRepositoryImpl auditLogRepository;

    private AuditLog testAuditLog;
    private String cartId;
    private Instant now;

    @BeforeEach
    void setUp() {
        cartId = "test-cart-123";
        now = Instant.now();

        testAuditLog = AuditLog.builder()
                .auditId("audit-id-123")
                .cartId(cartId)
                .createdBy("hashed-user-id")
                .action(AuditAction.CREATE_CART)
                .status(AuditStatus.SUCCESS)
                .description("Cart creation successfully")
                .auditTimestamp(now)
                .expirationDate(now.plusSeconds(86400))
                .lastUpdatedDate(now)
                .cartCreationDate(now)
                .build();
    }

    @Test
    void testSaveAuditLog_Success() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.document(anyString())).thenReturn(documentReference);
        when(documentReference.set(any(AuditLog.class))).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenReturn(mock(WriteResult.class));

        auditLogRepository.saveAuditLog(testAuditLog);

        verify(firestore).collection("audit_logs");
        verify(collectionReference).document(testAuditLog.getAuditId());
        verify(documentReference).set(testAuditLog);
        verify(writeResultFuture).get();
    }

    @Test
    void testSaveAuditLog_WithAllFields() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.document(anyString())).thenReturn(documentReference);
        when(documentReference.set(any(AuditLog.class))).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenReturn(mock(WriteResult.class));

        auditLogRepository.saveAuditLog(testAuditLog);

        verify(documentReference).set(testAuditLog);
        assertThat(testAuditLog.getAuditId()).isNotNull();
        assertThat(testAuditLog.getCartId()).isEqualTo(cartId);
        assertThat(testAuditLog.getAction()).isEqualTo(AuditAction.CREATE_CART);
    }

    @Test
    void testSaveAuditLog_GeneratesAuditIdIfNull() throws ExecutionException, InterruptedException {
        AuditLog minimalLog = AuditLog.builder()
                .cartId(cartId)
                .createdBy("hashed-user")
                .action(AuditAction.DELETE_CART_BY_CARTID)
                .status(AuditStatus.SUCCESS)
                .description("Cart deleted")
                .auditTimestamp(now)
                .build();

        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.document(anyString())).thenReturn(documentReference);
        when(documentReference.set(any(AuditLog.class))).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenReturn(mock(WriteResult.class));

        assertThat(minimalLog.getAuditId()).isNull();

        auditLogRepository.saveAuditLog(minimalLog);

        assertThat(minimalLog.getAuditId()).isNotNull();
        verify(documentReference).set(minimalLog);
    }

    @Test
    void testSaveAuditLog_AllAuditActions() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.document(anyString())).thenReturn(documentReference);
        when(documentReference.set(any(AuditLog.class))).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenReturn(mock(WriteResult.class));

        AuditAction[] actions = {
                AuditAction.CREATE_CART,
                AuditAction.UPDATE_CART,
                AuditAction.DELETE_CART_BY_CARTID,
                AuditAction.UPDATE_CART_ITEM,
                AuditAction.DELETE_ITEM_BY_ITEM_ID
        };

        for (AuditAction action : actions) {
            AuditLog log = AuditLog.builder()
                    .auditId("audit-" + action.name())
                    .cartId(cartId)
                    .createdBy("user")
                    .action(action)
                    .status(AuditStatus.SUCCESS)
                    .description("Test")
                    .auditTimestamp(now)
                    .build();

            auditLogRepository.saveAuditLog(log);
        }

        verify(documentReference, times(5)).set(any(AuditLog.class));
    }

    @Test
    void testSaveAuditLog_BothStatuses() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.document(anyString())).thenReturn(documentReference);
        when(documentReference.set(any(AuditLog.class))).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenReturn(mock(WriteResult.class));

        AuditLog successLog = testAuditLog;
        AuditLog failureLog = AuditLog.builder()
                .auditId("audit-failure")
                .cartId(cartId)
                .createdBy("user")
                .action(AuditAction.CREATE_CART)
                .status(AuditStatus.FAILURE)
                .description("Failed")
                .auditTimestamp(now)
                .build();

        auditLogRepository.saveAuditLog(successLog);
        auditLogRepository.saveAuditLog(failureLog);

        verify(documentReference, times(2)).set(any(AuditLog.class));
    }

    @Test
    void testFindByCartId_Success() throws ExecutionException, InterruptedException {
        List<QueryDocumentSnapshot> documents = createMockDocuments(3);

        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(documents);

        List<AuditLog> result = auditLogRepository.findByCartId(cartId);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getCartId()).isEqualTo(cartId);
        assertThat(result.get(0).getAction()).isEqualTo(AuditAction.CREATE_CART);

        verify(collectionReference).whereEqualTo("cartId", cartId);
    }

    @Test
    void testFindByCartId_EmptyResult() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(new ArrayList<>());

        List<AuditLog> result = auditLogRepository.findByCartId(cartId);

        assertThat(result).isEmpty();
    }

    @Test
    void testFindByCartId_MultipleActions() throws ExecutionException, InterruptedException {
        List<QueryDocumentSnapshot> documents = new ArrayList<>();

        documents.add(createMockDocument("audit-1", AuditAction.CREATE_CART, AuditStatus.SUCCESS));
        documents.add(createMockDocument("audit-2", AuditAction.UPDATE_CART, AuditStatus.SUCCESS));
        documents.add(createMockDocument("audit-3", AuditAction.UPDATE_CART_ITEM, AuditStatus.SUCCESS));
        documents.add(createMockDocument("audit-4", AuditAction.DELETE_ITEM_BY_ITEM_ID, AuditStatus.SUCCESS));
        documents.add(createMockDocument("audit-5", AuditAction.DELETE_CART_BY_CARTID, AuditStatus.SUCCESS));

        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(documents);

        List<AuditLog> result = auditLogRepository.findByCartId(cartId);

        assertThat(result).hasSize(5);
        assertThat(result.get(0).getAction()).isEqualTo(AuditAction.CREATE_CART);
        assertThat(result.get(1).getAction()).isEqualTo(AuditAction.UPDATE_CART);
        assertThat(result.get(2).getAction()).isEqualTo(AuditAction.UPDATE_CART_ITEM);
        assertThat(result.get(3).getAction()).isEqualTo(AuditAction.DELETE_ITEM_BY_ITEM_ID);
        assertThat(result.get(4).getAction()).isEqualTo(AuditAction.DELETE_CART_BY_CARTID);
    }

    @Test
    void testFindByCartId_WithFailureStatus() throws ExecutionException, InterruptedException {
        List<QueryDocumentSnapshot> documents = new ArrayList<>();
        documents.add(createMockDocument("audit-1", AuditAction.CREATE_CART, AuditStatus.FAILURE));

        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(documents);

        List<AuditLog> result = auditLogRepository.findByCartId(cartId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getStatus()).isEqualTo(AuditStatus.FAILURE);
    }

    @Test
    void testSaveAuditLog_Exception_ThrowsSystemFailureException() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.document(anyString())).thenReturn(documentReference);
        when(documentReference.set(any(AuditLog.class))).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenThrow(new ExecutionException("Firestore error", new RuntimeException()));

        assertThrows(SystemFailureException.class, () -> auditLogRepository.saveAuditLog(testAuditLog));
    }

    @Test
    void testFindByCartId_Exception_ThrowsSystemFailureException() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenThrow(new ExecutionException("Firestore error", new RuntimeException()));

        assertThrows(SystemFailureException.class, () -> auditLogRepository.findByCartId(cartId));
    }

    @Test
    void testSaveAuditLog_InterruptedException_ThrowsSystemFailureException() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.document(anyString())).thenReturn(documentReference);
        when(documentReference.set(any(AuditLog.class))).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenThrow(new InterruptedException("Thread interrupted"));

        assertThrows(SystemFailureException.class, () -> auditLogRepository.saveAuditLog(testAuditLog));
    }

    @Test
    void testSaveAuditLog_FirestoreException_ThrowsSystemFailureException() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.document(anyString())).thenReturn(documentReference);
        when(documentReference.set(any(AuditLog.class))).thenReturn(writeResultFuture);
        when(writeResultFuture.get()).thenThrow(new ExecutionException("Firestore error", new RuntimeException()));

        assertThrows(SystemFailureException.class, () -> auditLogRepository.saveAuditLog(testAuditLog));
    }

    @Test
    void testFindByCartId_InterruptedException_ThrowsSystemFailureException() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenThrow(new InterruptedException("Thread interrupted"));

        assertThrows(SystemFailureException.class, () -> auditLogRepository.findByCartId(cartId));
    }

    @Test
    void testFindByCartId_FirestoreException_ThrowsSystemFailureException() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenThrow(new ExecutionException("Firestore error", new RuntimeException()));

        assertThrows(SystemFailureException.class, () -> auditLogRepository.findByCartId(cartId));
    }

    @Test
    void testFindByCartId_GenericException_ThrowsSystemFailureException() throws ExecutionException, InterruptedException {
        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenThrow(new RuntimeException("Generic error"));

        assertThrows(SystemFailureException.class, () -> auditLogRepository.findByCartId(cartId));
    }

    @Test
    void testFindByCartId_WithValidDocuments_ReturnsCorrectResults() throws ExecutionException, InterruptedException {
        List<QueryDocumentSnapshot> documents = createMockDocumentsWithTimestamps();

        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(documents);

        List<AuditLog> result = auditLogRepository.findByCartId(cartId);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).getAuditId()).isEqualTo("audit-1");
        assertThat(result.get(1).getAuditId()).isEqualTo("audit-2");
        assertThat(result.get(2).getAuditId()).isEqualTo("audit-3");
    }

    @Test
    void testFindByCartId_WithNonExistentDocuments_FiltersOut() throws ExecutionException, InterruptedException {
        List<QueryDocumentSnapshot> documents = new ArrayList<>();
        
        // Add existing document
        QueryDocumentSnapshot existingDoc = createMockDocument("audit-1", AuditAction.CREATE_CART, AuditStatus.SUCCESS);
        documents.add(existingDoc);
        
        // Add non-existent document
        QueryDocumentSnapshot nonExistentDoc = mock(QueryDocumentSnapshot.class);
        when(nonExistentDoc.exists()).thenReturn(false);
        documents.add(nonExistentDoc);
        
        // Add another existing document
        QueryDocumentSnapshot existingDoc2 = createMockDocument("audit-2", AuditAction.UPDATE_CART, AuditStatus.SUCCESS);
        documents.add(existingDoc2);

        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(documents);

        List<AuditLog> result = auditLogRepository.findByCartId(cartId);

        assertThat(result).hasSize(2); // Only existing documents should be included
        assertThat(result.get(0).getAuditId()).isEqualTo("audit-1");
        assertThat(result.get(1).getAuditId()).isEqualTo("audit-2");
    }

    @Test
    void testFindByCartId_WithNullAuditLogFromDocument_FiltersOut() throws ExecutionException, InterruptedException {
        List<QueryDocumentSnapshot> documents = new ArrayList<>();
        
        // Add document that returns valid audit log
        QueryDocumentSnapshot validDoc = createMockDocument("audit-1", AuditAction.CREATE_CART, AuditStatus.SUCCESS);
        documents.add(validDoc);
        
        // Add document that returns null audit log
        QueryDocumentSnapshot nullDoc = mock(QueryDocumentSnapshot.class);
        when(nullDoc.exists()).thenReturn(true);
        when(nullDoc.toObject(AuditLog.class)).thenReturn(null);
        documents.add(nullDoc);

        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenReturn(query);
        when(query.limit(anyInt())).thenReturn(query);
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(documents);

        List<AuditLog> result = auditLogRepository.findByCartId(cartId);

        assertThat(result).hasSize(1); // Only valid audit log should be included
        assertThat(result.get(0).getAuditId()).isEqualTo("audit-1");
    }

    @Test
    void testFindByCartId_InMemorySorting_WithNullTimestamps() throws ExecutionException, InterruptedException {
        List<QueryDocumentSnapshot> documents = new ArrayList<>();
        
        // Create documents with mixed null and valid timestamps
        documents.add(createMockDocumentWithTimestamp("audit-1", now));
        documents.add(createMockDocumentWithTimestamp("audit-2", null));
        documents.add(createMockDocumentWithTimestamp("audit-3", now.plusSeconds(60)));
        documents.add(createMockDocumentWithTimestamp("audit-4", null));

        when(firestore.collection(anyString())).thenReturn(collectionReference);
        when(collectionReference.whereEqualTo(eq("cartId"), eq(cartId))).thenReturn(query);
        when(query.orderBy(eq("auditTimestamp"), any(Query.Direction.class))).thenThrow(new RuntimeException("Index not available"));
        when(query.get()).thenReturn(querySnapshotFuture);
        when(querySnapshotFuture.get()).thenReturn(querySnapshot);
        when(querySnapshot.getDocuments()).thenReturn(documents);

        List<AuditLog> result = auditLogRepository.findByCartId(cartId);

        assertThat(result).hasSize(4);
        // Verify null timestamps are sorted to the end
        assertThat(result.get(0).getAuditTimestamp()).isNotNull();
        assertThat(result.get(1).getAuditTimestamp()).isNotNull();
        assertThat(result.get(2).getAuditTimestamp()).isNull();
        assertThat(result.get(3).getAuditTimestamp()).isNull();
    }

    private List<QueryDocumentSnapshot> createMockDocuments(int count) {
        List<QueryDocumentSnapshot> documents = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            documents.add(createMockDocument("audit-" + i, AuditAction.CREATE_CART, AuditStatus.SUCCESS));
        }
        return documents;
    }

    private QueryDocumentSnapshot createMockDocument(String auditId, AuditAction action, AuditStatus status) {
        QueryDocumentSnapshot doc = mock(QueryDocumentSnapshot.class);

        AuditLog auditLog = AuditLog.builder()
                .auditId(auditId)
                .cartId(cartId)
                .createdBy("hashed-user")
                .action(action)
                .status(status)
                .description("Test description")
                .auditTimestamp(now)
                .expirationDate(now.plusSeconds(86400))
                .lastUpdatedDate(now)
                .cartCreationDate(now)
                .build();

        when(doc.exists()).thenReturn(true);
        when(doc.toObject(AuditLog.class)).thenReturn(auditLog);

        return doc;
    }

    private List<QueryDocumentSnapshot> createMockDocumentsWithTimestamps() {
        List<QueryDocumentSnapshot> documents = new ArrayList<>();
        documents.add(createMockDocumentWithTimestamp("audit-1", now.minusSeconds(120)));
        documents.add(createMockDocumentWithTimestamp("audit-2", now.minusSeconds(60)));
        documents.add(createMockDocumentWithTimestamp("audit-3", now));
        return documents;
    }

    private QueryDocumentSnapshot createMockDocumentWithTimestamp(String auditId, Instant timestamp) {
        QueryDocumentSnapshot doc = mock(QueryDocumentSnapshot.class);

        AuditLog auditLog = AuditLog.builder()
                .auditId(auditId)
                .cartId(cartId)
                .createdBy("hashed-user")
                .action(AuditAction.CREATE_CART)
                .status(AuditStatus.SUCCESS)
                .description("Test description")
                .auditTimestamp(timestamp)
                .expirationDate(now.plusSeconds(86400))
                .lastUpdatedDate(now)
                .cartCreationDate(now)
                .build();

        when(doc.exists()).thenReturn(true);
        when(doc.toObject(AuditLog.class)).thenReturn(auditLog);

        return doc;
    }
}
