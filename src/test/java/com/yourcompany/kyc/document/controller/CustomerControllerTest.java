package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.ApprovalChainDTO;
import com.yourcompany.kyc.document.dto.VerificationRequestResponseDTO;
import com.yourcompany.kyc.document.entity.Notification;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import com.yourcompany.kyc.document.mapper.VerificationRequestMapper;
import com.yourcompany.kyc.document.service.NotificationService;
import com.yourcompany.kyc.document.service.VerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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
@DisplayName("CustomerController Tests")
class CustomerControllerTest {

    @Mock
    private VerificationService verificationService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private VerificationRequestMapper mapper;

    @InjectMocks
    private CustomerController customerController;

    private VerificationRequest verificationRequest;
    private VerificationRequestResponseDTO responseDTO;
    private Notification notification;
    private ApprovalChainDTO approvalChainDTO;

    @BeforeEach
    void setUp() {
        verificationRequest = VerificationRequest.builder()
                .id(1L)
                .status(VerificationStatus.PENDING)
                .build();

        responseDTO = VerificationRequestResponseDTO.builder()
                .id(1L)
                .status(VerificationStatus.PENDING.name())
                .build();

        notification = Notification.builder()
                .id(1L)
                .subject("Test Notification")
                .message("Test Message")
                .isRead(false)
                .build();

        approvalChainDTO = ApprovalChainDTO.builder()
                .verificationId(1L)
                .build();
    }

    @Nested
    @DisplayName("Verification Retrieval Tests")
    class VerificationRetrievalTests {

        @Test
        @DisplayName("Should get customer's verifications successfully")
        void shouldGetCustomerVerificationsSuccessfully() throws Exception {
            List<VerificationRequest> requests = Arrays.asList(verificationRequest);
            when(verificationService.getVerificationsByCustomer(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(requests));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(responseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result =
                    customerController.getMyVerifications(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(verificationService, times(1)).getVerificationsByCustomer(1L);
            verify(mapper, times(1)).toResponseDTO(any(VerificationRequest.class));
        }

        @Test
        @DisplayName("Should get verification details successfully")
        void shouldGetVerificationDetailsSuccessfully() throws Exception {
            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(verificationRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(responseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    customerController.getVerificationDetails(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(responseDTO, result.get().getBody().getData());
            verify(verificationService, times(1)).getVerificationById(1L);
        }

        @Test
        @DisplayName("Should get approval chain successfully")
        void shouldGetApprovalChainSuccessfully() throws Exception {
            when(verificationService.getApprovalChain(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(approvalChainDTO));

            CompletableFuture<ResponseEntity<ApiResponse<ApprovalChainDTO>>> result =
                    customerController.getApprovalChain(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(approvalChainDTO, result.get().getBody().getData());
            verify(verificationService, times(1)).getApprovalChain(1L);
        }

        @Test
        @DisplayName("Should handle empty verification list")
        void shouldHandleEmptyVerificationList() throws Exception {
            when(verificationService.getVerificationsByCustomer(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(Arrays.asList()));

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result =
                    customerController.getMyVerifications(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertTrue(result.get().getBody().getData().isEmpty());
        }
    }

    @Nested
    @DisplayName("Notification Tests")
    class NotificationTests {

        @Test
        @DisplayName("Should get notifications successfully")
        void shouldGetNotificationsSuccessfully() throws Exception {
            List<Notification> notifications = Arrays.asList(notification);
            when(notificationService.getNotificationsForUser(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(notifications));

            CompletableFuture<ResponseEntity<ApiResponse<List<Notification>>>> result =
                    customerController.getNotifications(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(notificationService, times(1)).getNotificationsForUser(1L);
        }

        @Test
        @DisplayName("Should get unread notifications successfully")
        void shouldGetUnreadNotificationsSuccessfully() throws Exception {
            List<Notification> notifications = Arrays.asList(notification);
            when(notificationService.getUnreadNotificationsForUser(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(notifications));

            CompletableFuture<ResponseEntity<ApiResponse<List<Notification>>>> result =
                    customerController.getUnreadNotifications(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(notificationService, times(1)).getUnreadNotificationsForUser(1L);
        }

        @Test
        @DisplayName("Should get unread count successfully")
        void shouldGetUnreadCountSuccessfully() throws Exception {
            when(notificationService.getUnreadCountForUser(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(5L));

            CompletableFuture<ResponseEntity<ApiResponse<Long>>> result =
                    customerController.getUnreadCount(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(5L, result.get().getBody().getData());
            verify(notificationService, times(1)).getUnreadCountForUser(1L);
        }

        @Test
        @DisplayName("Should mark notification as read successfully")
        void shouldMarkNotificationAsReadSuccessfully() throws Exception {
            notification.setRead(true);
            when(notificationService.markAsRead(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(notification));

            CompletableFuture<ResponseEntity<ApiResponse<Notification>>> result =
                    customerController.markAsRead(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(notification, result.get().getBody().getData());
            assertEquals("Notification marked as read", result.get().getBody().getMessage());
            verify(notificationService, times(1)).markAsRead(1L);
        }

        @Test
        @DisplayName("Should mark all notifications as read successfully")
        void shouldMarkAllNotificationsAsReadSuccessfully() throws Exception {
            when(notificationService.markAllAsReadForUser(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(3));

            CompletableFuture<ResponseEntity<ApiResponse<Integer>>> result =
                    customerController.markAllAsRead(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(3, result.get().getBody().getData());
            assertTrue(result.get().getBody().getMessage().contains("3 notifications marked as read"));
            verify(notificationService, times(1)).markAllAsReadForUser(1L);
        }

        @Test
        @DisplayName("Should handle zero unread notifications")
        void shouldHandleZeroUnreadNotifications() throws Exception {
            when(notificationService.getUnreadCountForUser(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(0L));

            CompletableFuture<ResponseEntity<ApiResponse<Long>>> result =
                    customerController.getUnreadCount(1L);

            assertNotNull(result.get());
            assertEquals(0L, result.get().getBody().getData());
        }

        @Test
        @DisplayName("Should handle empty notification list")
        void shouldHandleEmptyNotificationList() throws Exception {
            when(notificationService.getNotificationsForUser(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(Arrays.asList()));

            CompletableFuture<ResponseEntity<ApiResponse<List<Notification>>>> result =
                    customerController.getNotifications(1L);

            assertNotNull(result.get());
            assertTrue(result.get().getBody().getData().isEmpty());
        }
    }
}
