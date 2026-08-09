package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.NotificationEventPayload;
import com.yourcompany.kyc.document.dto.NotificationResponseDto;
import com.yourcompany.kyc.document.entity.Notification;
import com.yourcompany.kyc.document.mapper.NotificationDtoMapper;
import com.yourcompany.kyc.document.service.NotificationService;
import com.yourcompany.kyc.document.util.JsonUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("NotificationController Tests")
class NotificationControllerTest {

    @Mock
    private NotificationService notificationService;

    @Mock
    private NotificationDtoMapper notificationDtoMapper;

    @InjectMocks
    private NotificationController notificationController;

    private Notification notification;

    @BeforeEach
    void setUp() {
        notification = Notification.builder()
                .id(1L)
                .subject("Test Subject")
                .message("Test Message")
                .isRead(false)
                .build();
    }

    @Nested
    @DisplayName("Webhook Tests")
    class WebhookTests {

        @Test
        @DisplayName("Should consume Atropos event successfully")
        void shouldConsumeEventSuccessfully() {
            String eventPayload = "{\"userId\":\"1\",\"subject\":\"Test\",\"message\":\"Test message\"}";
            NotificationEventPayload payload = NotificationEventPayload.builder()
                    .userId("1")
                    .subject("Test")
                    .message("Test message")
                    .build();

            when(notificationService.sendNotification(any(NotificationEventPayload.class)))
                    .thenReturn(notification);

            ResponseEntity<String> result = notificationController.consumeEvent(eventPayload);

            assertEquals(200, result.getStatusCode().value());
            assertEquals("Notification sent successfully", result.getBody());
            verify(notificationService, times(1)).sendNotification(any(NotificationEventPayload.class));
        }

        @Test
        @DisplayName("Should handle invalid JSON payload")
        void shouldHandleInvalidJsonPayload() {
            String invalidPayload = "{invalid json}";

            ResponseEntity<String> result = notificationController.consumeEvent(invalidPayload);

            assertEquals(400, result.getStatusCode().value());
            assertTrue(result.getBody().contains("Failed to process event"));
        }

        @Test
        @DisplayName("Should send direct notification successfully")
        void shouldSendDirectNotificationSuccessfully() {
            NotificationEventPayload payload = new NotificationEventPayload();
            payload.setUserId("1");
            payload.setSubject("Test Subject");
            payload.setMessage("Test Message");

            Notification notification = Notification.builder()
                    .id(1L)
                    .subject("Test Notification")
                    .message("Test Message")
                    .build();

            NotificationResponseDto responseDto = NotificationResponseDto.builder()
                    .id(1L)
                    .subject("Test Notification")
                    .message("Test Message")
                    .build();

            when(notificationService.sendNotification(any(NotificationEventPayload.class)))
                    .thenReturn(notification);
            when(notificationDtoMapper.toNotificationResponseDto(any(Notification.class)))
                    .thenReturn(responseDto);

            ResponseEntity<ApiResponse<NotificationResponseDto>> result =
                    notificationController.directNotification(payload);

            assertNotNull(result);
            assertEquals(200, result.getStatusCode().value());
            assertNotNull(result.getBody());
            assertEquals(responseDto, result.getBody().getData());
            assertEquals("Notification sent successfully", result.getBody().getMessage());
            verify(notificationService, times(1)).sendNotification(payload);
        }

        @Test
        @DisplayName("Should handle direct notification with different payloads")
        void shouldHandleDifferentNotificationPayloads() {
            NotificationEventPayload payload1 = NotificationEventPayload.builder()
                    .userId("100")
                    .subject("Test 1")
                    .message("Message 1")
                    .build();

            NotificationEventPayload payload2 = NotificationEventPayload.builder()
                    .userId("200")
                    .subject("Test 2")
                    .message("Message 2")
                    .build();

            Notification notification1 = Notification.builder().id(1L).build();
            Notification notification2 = Notification.builder().id(2L).build();

            when(notificationService.sendNotification(any(NotificationEventPayload.class)))
                    .thenReturn(notification, notification);
            when(notificationDtoMapper.toNotificationResponseDto(any(Notification.class)))
                    .thenReturn(new NotificationResponseDto());

            ResponseEntity<ApiResponse<NotificationResponseDto>> result1 =
                    notificationController.directNotification(new NotificationEventPayload());
            ResponseEntity<ApiResponse<NotificationResponseDto>> result2 =
                    notificationController.directNotification(new NotificationEventPayload());

            assertEquals(200, result1.getStatusCode().value());
            assertEquals(200, result2.getStatusCode().value());
            verify(notificationService, times(2)).sendNotification(any());
        }
    }
}
