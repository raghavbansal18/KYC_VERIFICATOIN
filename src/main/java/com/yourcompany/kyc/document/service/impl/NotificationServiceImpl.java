package com.yourcompany.kyc.document.service.impl;

import com.yourcompany.kyc.document.dto.NotificationEventPayload;
import com.yourcompany.kyc.document.entity.Notification;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.exception.NotFoundException;
import com.yourcompany.kyc.document.exception.NotificationPublishException;
import com.yourcompany.kyc.document.exception.ValidationException;
import com.yourcompany.kyc.document.repository.NotificationRepository;
import com.yourcompany.kyc.document.repository.UserRepository;
import com.yourcompany.kyc.document.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class NotificationServiceImpl implements NotificationService {
    
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    
    // ==================== Atropos Webhook Methods ====================
    
    @Override
    public Notification sendNotification(NotificationEventPayload payload) {
        log.info("Service:sendNotification - start, userId: {}", 
                payload != null ? payload.getUserId() : null);
        
        // Validate payload
        if (payload == null) {
            throw new ValidationException("Notification payload cannot be null");
        }
        if (payload.getUserId() == null || payload.getUserId().isBlank()) {
            throw new ValidationException("Notification payload userId is missing");
        }
        if (payload.getMessage() == null || payload.getMessage().isBlank()) {
            throw new ValidationException("Notification message is blank");
        }
        
        // Find recipient user
        User recipient = userRepository.findById(Long.valueOf(payload.getUserId()))
                .orElseThrow(() -> new NotFoundException(
                        "Recipient user not found with id: " + payload.getUserId()));
        
        // Create notification
        Notification notification = Notification.builder()
                .user(recipient)
                .subject(payload.getSubject())
                .message(payload.getMessage())
                .isRead(false)
                .sent(false)
                .build();
        
        Notification saved = notificationRepository.save(notification);
        
        // TODO: Add email sending logic here when EmailService is available
        // For now, just mark as sent (simulated)
        try {
            log.info("Sending notification email to userId: {}", payload.getUserId());
            // emailService.sendEmail(recipient.getEmail(), payload.getSubject(), payload.getMessage());
            saved.setSent(true);
            notificationRepository.save(saved);
            log.info("Service:sendNotification - success, notificationId: {}, userId: {}", 
                    saved.getId(), payload.getUserId());
        } catch (Exception e) {
            log.error("Failed to send notification email to userId: {}", payload.getUserId(), e);
            saved.setSent(false);
            notificationRepository.save(saved);
            throw new NotificationPublishException("Failed to send notification email", e);
        }
        
        return saved;
    }
    
    @Override
    @Transactional(readOnly = true)
    public List<Notification> getNotificationsByUserId(Long userId) {
        log.info("Service:getNotificationsByUserId - start, userId: {}", userId);
        
        // Verify user exists
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with id: " + userId));
        
        List<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        
        log.info("Service:getNotificationsByUserId - success, userId: {}, count: {}", 
                userId, notifications.size());
        
        return notifications;
    }
    
    // ==================== Existing Async Methods ====================
    
    @Override
    @Async
    public CompletableFuture<Notification> createNotification(User user, String message) {
        log.info("Creating notification for user ID: {}", user.getId());
        
        Notification notification = Notification.builder()
                .user(user)
                .message(message)
                .isRead(false)
                .build();
        
        Notification savedNotification = notificationRepository.save(notification);
        log.debug("Notification created with ID: {}", savedNotification.getId());
        
        return CompletableFuture.completedFuture(savedNotification);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<Notification>> getNotificationsForUser(Long userId) {
        log.debug("Fetching notifications for user ID: {}", userId);
        List<Notification> notifications = notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return CompletableFuture.completedFuture(notifications);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<Notification>> getUnreadNotificationsForUser(Long userId) {
        log.debug("Fetching unread notifications for user ID: {}", userId);
        List<Notification> notifications = notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId);
        return CompletableFuture.completedFuture(notifications);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<Long> getUnreadCountForUser(Long userId) {
        log.debug("Counting unread notifications for user ID: {}", userId);
        long count = notificationRepository.countByUserIdAndIsReadFalse(userId);
        return CompletableFuture.completedFuture(count);
    }
    
    @Override
    @Async
    public CompletableFuture<Notification> markAsRead(Long notificationId) {
        log.info("Marking notification as read: {}", notificationId);
        
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotFoundException("Notification not found with ID: " + notificationId));
        
        notification.setRead(true);
        Notification updatedNotification = notificationRepository.save(notification);
        
        return CompletableFuture.completedFuture(updatedNotification);
    }
    
    @Override
    @Async
    public CompletableFuture<Integer> markAllAsReadForUser(Long userId) {
        log.info("Marking all notifications as read for user ID: {}", userId);
        int count = notificationRepository.markAllAsReadForUser(userId);
        log.debug("Marked {} notifications as read", count);
        return CompletableFuture.completedFuture(count);
    }
    
    @Override
    @Async
    public CompletableFuture<Void> notifyOfficerAssignment(User officer, Long verificationId) {
        log.info("Notifying officer {} about assignment for verification {}", officer.getId(), verificationId);
        String message = String.format("You have been assigned as a verification officer for request #%d", verificationId);
        createNotification(officer, message);
        return CompletableFuture.completedFuture(null);
    }
    
    @Override
    @Async
    public CompletableFuture<Void> notifyStatusChange(User customer, Long verificationId, String newStatus) {
        log.info("Notifying customer {} about status change for verification {}", customer.getId(), verificationId);
        String message = String.format("Your verification request #%d status has been updated to: %s", verificationId, newStatus);
        createNotification(customer, message);
        return CompletableFuture.completedFuture(null);
    }
    
    @Override
    @Async
    public CompletableFuture<Void> notifyPendingApproval(User officer, Long verificationId) {
        log.info("Notifying officer {} about pending approval for verification {}", officer.getId(), verificationId);
        String message = String.format("Verification request #%d is pending your approval", verificationId);
        createNotification(officer, message);
        return CompletableFuture.completedFuture(null);
    }
    
    @Override
    @Async
    public CompletableFuture<Void> notifyDocumentUploaded(User officer, Long verificationId, Long customerId, String folderName) {
        log.info("Notifying officer {} about document upload for verification {}", officer.getId(), verificationId);
        String message = String.format(
                "A new document has been uploaded for Verification ID: %d by Customer ID: %d. Folder Name: %s. Please review the document.",
                verificationId, customerId, folderName);
        createNotification(officer, message);
        return CompletableFuture.completedFuture(null);
    }
}
