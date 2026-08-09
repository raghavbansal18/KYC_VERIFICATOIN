package com.yourcompany.kyc.document.mapper;

import com.yourcompany.kyc.document.dto.NotificationResponseDto;
import com.yourcompany.kyc.document.entity.Notification;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Mapper for converting Notification entity to DTOs.
 * 
 * @author Raghav
 */
@Component
public class NotificationDtoMapper {
    
    /**
     * Convert a single Notification entity to NotificationResponseDto.
     * 
     * @param notification Notification entity
     * @return NotificationResponseDto
     */
    public NotificationResponseDto toNotificationResponseDto(Notification notification) {
        if (notification == null) {
            return null;
        }
        
        return NotificationResponseDto.builder()
                .id(notification.getId())
                .userId(notification.getUser() != null ? notification.getUser().getId() : null)
                .subject(notification.getSubject())
                .message(notification.getMessage())
                .verificationId(notification.getVerificationRequest() != null 
                        ? notification.getVerificationRequest().getId() : null)
                .isRead(notification.isRead())
                .sent(notification.isSent())
                .createdAt(notification.getCreatedAt())
                .build();
    }
    
    /**
     * Convert a list of Notification entities to NotificationResponseDto list.
     * 
     * @param notifications List of Notification entities
     * @return List of NotificationResponseDto
     */
    public List<NotificationResponseDto> toNotificationResponseDtos(List<Notification> notifications) {
        if (notifications == null) {
            return List.of();
        }
        
        return notifications.stream()
                .map(this::toNotificationResponseDto)
                .collect(Collectors.toList());
    }
}
