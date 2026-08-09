package com.yourcompany.kyc.document.dto;

import lombok.*;

import java.util.Map;

/**
 * DTO for Atropos event payloads received via webhook.
 * 
 * This represents the "data" field from PubSubEvent structure
 * published by EventProducer to Kinesis via Atropos.
 * 
 * @author Raghav
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationEventPayload {
    
    /**
     * Target user ID for the notification
     */
    private String userId;
    
    /**
     * Notification subject/title
     */
    private String subject;
    
    /**
     * Notification message body
     */
    private String message;
    
    /**
     * Related verification request ID (optional)
     */
    private Long verificationId;
    
    /**
     * Type of event (e.g., VERIFICATION_APPROVED, VERIFICATION_REJECTED)
     */
    private String eventType;
    
    /**
     * Optional additional metadata
     */
    private Map<String, Object> metadata;
}
