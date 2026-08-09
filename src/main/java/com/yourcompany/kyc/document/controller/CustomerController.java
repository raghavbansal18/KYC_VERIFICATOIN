package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.ApprovalChainDTO;
import com.yourcompany.kyc.document.dto.VerificationRequestResponseDTO;
import com.yourcompany.kyc.document.entity.Notification;
import com.yourcompany.kyc.document.mapper.VerificationRequestMapper;
import com.yourcompany.kyc.document.service.NotificationService;
import com.yourcompany.kyc.document.service.VerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/customer")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Customer", description = "APIs for Customers to view their KYC verification status")
public class CustomerController {
    
    private final VerificationService verificationService;
    private final NotificationService notificationService;
    private final VerificationRequestMapper mapper;
    
    @GetMapping("/verifications")
    @Operation(summary = "Get my verifications")
    public CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> getMyVerifications(
            @RequestHeader("X-Customer-Id") Long customerId) {
        
        log.info("Getting verifications for customer ID: {}", customerId);
        
        return verificationService.getVerificationsByCustomer(customerId)
                .thenApply(requests -> {
                    List<VerificationRequestResponseDTO> dtos = requests.stream()
                            .map(mapper::toResponseDTO)
                            .collect(Collectors.toList());
                    return ResponseEntity.ok(ApiResponse.success(dtos));
                });
    }
    
    @GetMapping("/verification/{id}")
    @Operation(summary = "Get verification details")
    public CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> getVerificationDetails(
            @PathVariable Long id) {
        
        log.info("Getting verification details for ID: {}", id);
        
        return verificationService.getVerificationById(id)
                .thenApply(request -> ResponseEntity.ok(ApiResponse.success(mapper.toResponseDTO(request))));
    }
    
    @GetMapping("/verification/{id}/approval-chain")
    @Operation(summary = "Get approval chain")
    public CompletableFuture<ResponseEntity<ApiResponse<ApprovalChainDTO>>> getApprovalChain(
            @PathVariable Long id) {
        
        log.info("Getting approval chain for verification ID: {}", id);
        
        return verificationService.getApprovalChain(id)
                .thenApply(chain -> ResponseEntity.ok(ApiResponse.success(chain)));
    }
    
    @GetMapping("/notifications")
    @Operation(summary = "Get notifications")
    public CompletableFuture<ResponseEntity<ApiResponse<List<Notification>>>> getNotifications(
            @RequestHeader("X-Customer-Id") Long customerId) {
        
        log.info("Getting notifications for customer ID: {}", customerId);
        
        return notificationService.getNotificationsForUser(customerId)
                .thenApply(notifications -> ResponseEntity.ok(ApiResponse.success(notifications)));
    }
    
    @GetMapping("/notifications/unread")
    @Operation(summary = "Get unread notifications")
    public CompletableFuture<ResponseEntity<ApiResponse<List<Notification>>>> getUnreadNotifications(
            @RequestHeader("X-Customer-Id") Long customerId) {
        
        log.info("Getting unread notifications for customer ID: {}", customerId);
        
        return notificationService.getUnreadNotificationsForUser(customerId)
                .thenApply(notifications -> ResponseEntity.ok(ApiResponse.success(notifications)));
    }
    
    @GetMapping("/notifications/unread/count")
    @Operation(summary = "Get unread count")
    public CompletableFuture<ResponseEntity<ApiResponse<Long>>> getUnreadCount(
            @RequestHeader("X-Customer-Id") Long customerId) {
        
        log.info("Getting unread count for customer ID: {}", customerId);
        
        return notificationService.getUnreadCountForUser(customerId)
                .thenApply(count -> ResponseEntity.ok(ApiResponse.success(count)));
    }
    
    @PutMapping("/notifications/{id}/read")
    @Operation(summary = "Mark notification as read")
    public CompletableFuture<ResponseEntity<ApiResponse<Notification>>> markAsRead(
            @PathVariable Long id) {
        
        log.info("Marking notification as read: {}", id);
        
        return notificationService.markAsRead(id)
                .thenApply(notification -> ResponseEntity.ok(
                        ApiResponse.success(notification, "Notification marked as read")));
    }
    
    @PutMapping("/notifications/read-all")
    @Operation(summary = "Mark all as read")
    public CompletableFuture<ResponseEntity<ApiResponse<Integer>>> markAllAsRead(
            @RequestHeader("X-Customer-Id") Long customerId) {
        
        log.info("Marking all notifications as read for customer ID: {}", customerId);
        
        return notificationService.markAllAsReadForUser(customerId)
                .thenApply(count -> ResponseEntity.ok(
                        ApiResponse.success(count, count + " notifications marked as read")));
    }
}