package com.yourcompany.kyc.document.producer;

import com.google.gson.Gson;
import com.yourcompany.kyc.document.exception.NotificationPublishException;
import in.zeta.oms.atropos.client.AtroposPublisherClient;
import in.zeta.oms.atropos.model.PublishMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("EventProducer Tests")
class EventProducerTest {

    @Mock
    private AtroposPublisherClient atroposPublisherClient;

    private Gson gson;

    @BeforeEach
    void setUp() {
        gson = new Gson();
    }

    @Test
    @DisplayName("Should initialize with valid publish mode ASYNC")
    void shouldInitializeWithAsyncMode() {
        EventProducer eventProducer = new EventProducer(atroposPublisherClient, gson, "ASYNC");
        assertNotNull(eventProducer);
    }

    @Test
    @DisplayName("Should initialize with valid publish mode SYNC")
    void shouldInitializeWithSyncMode() {
        EventProducer eventProducer = new EventProducer(atroposPublisherClient, gson, "SYNC");
        assertNotNull(eventProducer);
    }

    @Test
    @DisplayName("Should initialize with lowercase publish mode")
    void shouldInitializeWithLowercaseMode() {
        EventProducer eventProducer = new EventProducer(atroposPublisherClient, gson, "async");
        assertNotNull(eventProducer);
    }

    @Test
    @DisplayName("Should throw IllegalArgumentException for invalid publish mode")
    void shouldThrowExceptionForInvalidMode() {
        assertThrows(IllegalArgumentException.class, () -> {
            new EventProducer(atroposPublisherClient, gson, "INVALID_MODE");
        });
    }

    @Test
    @DisplayName("Should throw NotificationPublishException for null publish mode")
    void shouldThrowExceptionForNullMode() {
        assertThrows(NotificationPublishException.class, () -> {
            new EventProducer(atroposPublisherClient, gson, null);
        });
    }
}
