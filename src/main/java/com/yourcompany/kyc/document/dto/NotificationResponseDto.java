package com.yourcompany.kyc.document.dto;

import lombok.*;

import java.time.LocalDateTime;

/**
 * Response DTO for notification API endpoints.
 * 
 * Used by NotificationController to return notification data to clients.
 * 
 * @author Raghav
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponseDto {
    
    /**
     * Unique notification ID
     */
    private Long id;
    
    /**
     * User ID of the recipient
     */
    private Long userId;
    
    /**
     * Notification subject/title
     */
    private String subject;
    
    /**
     * Notification message body
     */
    private String message;
    
    /**
     * Related verification request ID (if applicable)
     */
    private Long verificationId;
    
    /**
     * Whether the notification has been read
     */
    private boolean isRead;
    
    /**
     * Whether the notification email was sent
     */
    private boolean sent;
    
    /**
     * When the notification was created
     */
    private LocalDateTime createdAt;
}
