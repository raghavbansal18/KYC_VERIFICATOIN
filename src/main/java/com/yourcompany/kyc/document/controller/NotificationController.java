package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.NotificationEventPayload;
import com.yourcompany.kyc.document.dto.NotificationResponseDto;
import com.yourcompany.kyc.document.entity.Notification;
import com.yourcompany.kyc.document.mapper.NotificationDtoMapper;
import com.yourcompany.kyc.document.service.NotificationService;
import com.yourcompany.kyc.document.util.JsonUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Notifications", description = "Notification management and Atropos webhook endpoints")
public class NotificationController {
    
    private final NotificationService notificationService;
    private final NotificationDtoMapper notificationDtoMapper;
    
    @PostMapping("/events/webhook")
    @Operation(summary = "Receive Atropos event")
    public ResponseEntity<String> consumeEvent(@RequestBody String eventPayload) {
        log.info("Received Atropos event webhook");
        log.debug("Event payload: {}", eventPayload);
        
        try {
            NotificationEventPayload data = JsonUtil.parseNotificationPayload(eventPayload);
            return handleNotification(data);
        } catch (Exception e) {
            log.error("Failed to process Atropos event: {}", e.getMessage(), e);
            return ResponseEntity.badRequest().body("Failed to process event: " + e.getMessage());
        }
    }
    
    private ResponseEntity<String> handleNotification(NotificationEventPayload data) {
        log.info("Processing notification for userId: {}, subject: {}", data.getUserId(), data.getSubject());
        notificationService.sendNotification(data);
        log.info("Notification sent successfully for user: {}", data.getUserId());
        return ResponseEntity.ok("Notification sent successfully");
    }
    
    @GetMapping("/user/{userId}")
    @Operation(summary = "Get notifications for user")
    public ResponseEntity<ApiResponse<List<NotificationResponseDto>>> getNotificationsForUser(
            @PathVariable("userId") Long userId) {
        
        log.info("Fetching notifications for user: {}", userId);
        
        List<Notification> notifications = notificationService.getNotificationsByUserId(userId);
        List<NotificationResponseDto> response = notificationDtoMapper.toNotificationResponseDtos(notifications);
        
        return ResponseEntity.ok(ApiResponse.success(response, "Notifications retrieved successfully"));
    }
    
    @PostMapping("/notify/direct")
    @Operation(summary = "Send direct notification (test)")
    public ResponseEntity<ApiResponse<NotificationResponseDto>> directNotification(
            @RequestBody NotificationEventPayload payload) {
        
        log.info("Received direct notification request for userId: {}", payload.getUserId());
        
        Notification notification = notificationService.sendNotification(payload);
        NotificationResponseDto response = notificationDtoMapper.toNotificationResponseDto(notification);
        
        return ResponseEntity.ok(ApiResponse.success(response, "Notification sent successfully"));
    }
    
    @PutMapping("/{notificationId}/read")
    @Operation(summary = "Mark notification as read")
    public ResponseEntity<ApiResponse<NotificationResponseDto>> markAsRead(
            @PathVariable("notificationId") Long notificationId) {
        
        log.info("Marking notification {} as read", notificationId);
        
        Notification notification = notificationService.markAsRead(notificationId).join();
        NotificationResponseDto response = notificationDtoMapper.toNotificationResponseDto(notification);
        
        return ResponseEntity.ok(ApiResponse.success(response, "Notification marked as read"));
    }
    
    @PutMapping("/user/{userId}/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<ApiResponse<Integer>> markAllAsRead(
            @PathVariable("userId") Long userId) {
        
        log.info("Marking all notifications as read for user {}", userId);
        
        Integer count = notificationService.markAllAsReadForUser(userId).join();
        
        return ResponseEntity.ok(ApiResponse.success(count, "Marked " + count + " notifications as read"));
    }
    
    @GetMapping("/user/{userId}/unread-count")
    @Operation(summary = "Get unread notification count")
    public ResponseEntity<ApiResponse<Long>> getUnreadCount(
            @PathVariable("userId") Long userId) {
        
        log.info("Getting unread count for user {}", userId);
        
        Long count = notificationService.getUnreadCountForUser(userId).join();
        
        return ResponseEntity.ok(ApiResponse.success(count, "Unread count retrieved successfully"));
    }
}