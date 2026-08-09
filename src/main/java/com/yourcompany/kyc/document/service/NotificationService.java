package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.dto.NotificationEventPayload;
import com.yourcompany.kyc.document.entity.Notification;
import com.yourcompany.kyc.document.entity.User;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface NotificationService {
    
    /**
     * Send notification based on Atropos event payload.
     * Creates notification, saves to DB, and optionally sends email.
     * 
     * @param payload Notification event payload from Atropos webhook
     * @return Created notification entity
     */
    Notification sendNotification(NotificationEventPayload payload);
    
    /**
     * Get all notifications for a user (sync method for REST API).
     * 
     * @param userId User ID
     * @return List of notifications
     */
    List<Notification> getNotificationsByUserId(Long userId);
    
    CompletableFuture<Notification> createNotification(User user, String message);
    
    CompletableFuture<List<Notification>> getNotificationsForUser(Long userId);
    
    CompletableFuture<List<Notification>> getUnreadNotificationsForUser(Long userId);
    
    CompletableFuture<Long> getUnreadCountForUser(Long userId);
    
    CompletableFuture<Notification> markAsRead(Long notificationId);
    
    CompletableFuture<Integer> markAllAsReadForUser(Long userId);
    
    // Notify officer about new assignment
    CompletableFuture<Void> notifyOfficerAssignment(User officer, Long verificationId);
    
    // Notify customer about status change
    CompletableFuture<Void> notifyStatusChange(User customer, Long verificationId, String newStatus);
    
    // Notify about pending approval
    CompletableFuture<Void> notifyPendingApproval(User officer, Long verificationId);
    
    // Notify officer about document upload
    CompletableFuture<Void> notifyDocumentUploaded(User officer, Long verificationId, Long customerId, String folderName);
}
