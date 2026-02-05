package com.airasia.universalcart.config;

import com.google.cloud.firestore.Firestore;
import com.google.cloud.tasks.v2.CloudTasksClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("local")
class FirebaseConfigTest {

    @Autowired
    private Firestore firestore;

    @MockitoBean
    private CloudTasksClient cloudTasksClient;

    @Test
    void firestoreBeanShouldBeCreated() {
        assertNotNull(firestore, "Firestore bean should be created");
    }
}
