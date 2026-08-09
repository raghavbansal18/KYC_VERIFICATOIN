package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.dto.NotificationEventPayload;
import com.yourcompany.kyc.document.entity.Notification;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.exception.NotFoundException;
import com.yourcompany.kyc.document.exception.ValidationException;
import com.yourcompany.kyc.document.repository.NotificationRepository;
import com.yourcompany.kyc.document.repository.UserRepository;
import com.yourcompany.kyc.document.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    
    @Mock
    private NotificationRepository notificationRepository;
    
    @Mock
    private UserRepository userRepository;
    
    @InjectMocks
    private NotificationServiceImpl notificationService;
    
    private User user;
    private Notification notification;
    private NotificationEventPayload payload;
    
    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .name("Test User")
                .email("test@example.com")
                .role(Role.CUSTOMER)
                .build();
        
        notification = Notification.builder()
                .id(100L)
                .user(user)
                .subject("Test Subject")
                .message("Test Message")
                .isRead(false)
                .sent(false)
                .build();
        
        payload = NotificationEventPayload.builder()
                .userId("1")
                .subject("Test Subject")
                .message("Test Message")
                .build();
    }
    
    @Nested
    @DisplayName("Send Notification Tests")
    class SendNotificationTests {
        
        @Test
        @DisplayName("Send notification successfully")
        void sendNotificationSuccessfully() {
            // Arrange
            when(userRepository.findById(1L)).thenReturn(Optional.of(user));
            when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
            
            // Act
            Notification result = notificationService.sendNotification(payload);
            
            // Assert
            assertNotNull(result);
            verify(notificationRepository, times(2)).save(any(Notification.class));
        }
        
        @Test
        @DisplayName("Send notification with null payload throws exception")
        void sendNotificationWithNullPayload() {
            // Act & Assert
            assertThrows(ValidationException.class, () -> 
                    notificationService.sendNotification(null));
        }
        
        @Test
        @DisplayName("Send notification with missing userId throws exception")
        void sendNotificationWithMissingUserId() {
            // Arrange
            payload.setUserId(null);
            
            // Act & Assert
            assertThrows(ValidationException.class, () -> 
                    notificationService.sendNotification(payload));
        }
        
        @Test
        @DisplayName("Send notification with blank message throws exception")
        void sendNotificationWithBlankMessage() {
            // Arrange
            payload.setMessage("   ");
            
            // Act & Assert
            assertThrows(ValidationException.class, () -> 
                    notificationService.sendNotification(payload));
        }
        
        @Test
        @DisplayName("Send notification with user not found throws exception")
        void sendNotificationWithUserNotFound() {
            // Arrange
            when(userRepository.findById(1L)).thenReturn(Optional.empty());
            
            // Act & Assert
            assertThrows(NotFoundException.class, () -> 
                    notificationService.sendNotification(payload));
        }
    }
    
    @Nested
    @DisplayName("Get Notifications Tests")
    class GetNotificationsTests {
        
        @Test
        @DisplayName("Get notifications by user ID successfully")
        void getNotificationsByUserIdSuccessfully() {
            // Arrange
            when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
            when(notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId()))
                    .thenReturn(List.of(notification));
            
            // Act
            List<Notification> result = notificationService.getNotificationsByUserId(user.getId());
            
            // Assert
            assertNotNull(result);
            assertEquals(1, result.size());
        }
        
        @Test
        @DisplayName("Get notifications for user successfully")
        void getNotificationsForUserSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId()))
                    .thenReturn(List.of(notification));
            
            // Act
            CompletableFuture<List<Notification>> result = 
                    notificationService.getNotificationsForUser(user.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Get unread notifications for user successfully")
        void getUnreadNotificationsForUserSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(user.getId()))
                    .thenReturn(List.of(notification));
            
            // Act
            CompletableFuture<List<Notification>> result = 
                    notificationService.getUnreadNotificationsForUser(user.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Get unread count for user successfully")
        void getUnreadCountForUserSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.countByUserIdAndIsReadFalse(user.getId())).thenReturn(5L);
            
            // Act
            CompletableFuture<Long> result = notificationService.getUnreadCountForUser(user.getId());
            
            // Assert
            assertEquals(5L, result.get());
        }
    }
    
    @Nested
    @DisplayName("Create Notification Tests")
    class CreateNotificationTests {
        
        @Test
        @DisplayName("Create notification successfully")
        void createNotificationSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
            
            // Act
            CompletableFuture<Notification> result = 
                    notificationService.createNotification(user, "Test message");
            
            // Assert
            assertNotNull(result.get());
            verify(notificationRepository, times(1)).save(any(Notification.class));
        }
    }
    
    @Nested
    @DisplayName("Mark as Read Tests")
    class MarkAsReadTests {
        
        @Test
        @DisplayName("Mark notification as read successfully")
        void markAsReadSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.findById(notification.getId()))
                    .thenReturn(Optional.of(notification));
            when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
            
            // Act
            CompletableFuture<Notification> result = 
                    notificationService.markAsRead(notification.getId());
            
            // Assert
            assertNotNull(result.get());
            verify(notificationRepository, times(1)).save(any(Notification.class));
        }
        
        @Test
        @DisplayName("Mark notification as read not found throws exception")
        void markAsReadNotFound() {
            // Arrange
            when(notificationRepository.findById(notification.getId()))
                    .thenReturn(Optional.empty());
            
            // Act & Assert
            assertThrows(NotFoundException.class, () -> 
                    notificationService.markAsRead(notification.getId()).get());
        }
        
        @Test
        @DisplayName("Mark all as read for user successfully")
        void markAllAsReadForUserSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.markAllAsReadForUser(user.getId())).thenReturn(5);
            
            // Act
            CompletableFuture<Integer> result = 
                    notificationService.markAllAsReadForUser(user.getId());
            
            // Assert
            assertEquals(5, result.get());
        }
    }
    
    @Nested
    @DisplayName("Notification Helper Methods Tests")
    class NotificationHelperTests {
        
        @Test
        @DisplayName("Notify officer assignment successfully")
        void notifyOfficerAssignmentSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
            
            // Act
            CompletableFuture<Void> result = 
                    notificationService.notifyOfficerAssignment(user, 100L);
            
            // Assert
            assertNull(result.get());
        }
        
        @Test
        @DisplayName("Notify status change successfully")
        void notifyStatusChangeSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
            
            // Act
            CompletableFuture<Void> result = 
                    notificationService.notifyStatusChange(user, 100L, "APPROVED");
            
            // Assert
            assertNull(result.get());
        }
        
        @Test
        @DisplayName("Notify pending approval successfully")
        void notifyPendingApprovalSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
            
            // Act
            CompletableFuture<Void> result = 
                    notificationService.notifyPendingApproval(user, 100L);
            
            // Assert
            assertNull(result.get());
        }
        
        @Test
        @DisplayName("Notify document uploaded successfully")
        void notifyDocumentUploadedSuccessfully() throws Exception {
            // Arrange
            when(notificationRepository.save(any(Notification.class))).thenReturn(notification);
            
            // Act
            CompletableFuture<Void> result = 
                    notificationService.notifyDocumentUploaded(user, 100L, 1L, "folder1");
            
            // Assert
            assertNull(result.get());
        }
    }
}

