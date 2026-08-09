package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.UserDTO;
import com.yourcompany.kyc.document.entity.AuditLog;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.service.AuditLogService;
import com.yourcompany.kyc.document.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
 
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Admin", description = "Admin APIs for user management and audit logs")
public class AdminController {
    
    private final UserService userService;
    private final AuditLogService auditLogService;
    
    @PostMapping("/users")
    @Operation(summary = "Create user")
    public CompletableFuture<ResponseEntity<ApiResponse<User>>> createUser(
            @Valid @RequestBody UserDTO dto) {
        
        log.info("Creating user with email: {}", dto.getEmail());
        
        return userService.createUser(dto)
                .thenApply(user -> ResponseEntity.ok(
                        ApiResponse.success(user, "User created successfully")));
    }
    
    @GetMapping("/users")
    @Operation(summary = "Get all users")
    public CompletableFuture<ResponseEntity<ApiResponse<List<User>>>> getAllUsers() {
        
        log.info("Getting all users");
        
        return userService.getAllUsers()
                .thenApply(users -> ResponseEntity.ok(ApiResponse.success(users)));
    }
    
    @GetMapping("/users/{id}")
    @Operation(summary = "Get user by ID", description = "Get user details by ID")
    public CompletableFuture<ResponseEntity<ApiResponse<User>>> getUserById(
            @PathVariable Long id) {
        
        log.info("Getting user by ID: {}", id);
        
        return userService.getUserById(id)
                .thenApply(user -> ResponseEntity.ok(ApiResponse.success(user)));
    }
    
    @GetMapping("/users/role/{role}")
    @Operation(summary = "Get users by role", description = "Get all users with a specific role")
    public CompletableFuture<ResponseEntity<ApiResponse<List<User>>>> getUsersByRole(
            @PathVariable Role role) {
        
        log.info("Getting users by role: {}", role);
        
        return userService.getUsersByRole(role)
                .thenApply(users -> ResponseEntity.ok(ApiResponse.success(users)));
    }
    
    @PutMapping("/users/{id}")
    @Operation(summary = "Update user", description = "Update user details")
    public CompletableFuture<ResponseEntity<ApiResponse<User>>> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserDTO dto) {
        
        log.info("Updating user with ID: {}", id);
        
        return userService.updateUser(id, dto)
                .thenApply(user -> ResponseEntity.ok(
                        ApiResponse.success(user, "User updated successfully")));
    }
    
    @DeleteMapping("/users/{id}")
    @Operation(summary = "Delete user", description = "Delete a user")
    public CompletableFuture<ResponseEntity<ApiResponse<Void>>> deleteUser(
            @PathVariable Long id) {
        
        log.info("Deleting user with ID: {}", id);
        
        return userService.deleteUser(id)
                .thenApply(v -> ResponseEntity.ok(
                        ApiResponse.<Void>success(null, "User deleted successfully")));
    }
    
    // ==================== Audit Logs ====================
    
    @GetMapping("/audit-logs")
    @Operation(summary = "Get all audit logs", description = "Get all audit logs")
    public CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> getAllAuditLogs() {
        
        log.info("Getting all audit logs");
        
        return auditLogService.getAllAuditLogs()
                .thenApply(logs -> ResponseEntity.ok(ApiResponse.success(logs)));
    }
    
    @GetMapping("/audit-logs/verification/{verificationId}")
    @Operation(summary = "Get audit logs by verification", description = "Get all audit logs for a specific verification")
    public CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> getAuditLogsByVerification(
            @PathVariable Long verificationId) {
        
        log.info("Getting audit logs for verification ID: {}", verificationId);
        
        return auditLogService.getAuditLogsByVerificationId(verificationId)
                .thenApply(logs -> ResponseEntity.ok(ApiResponse.success(logs)));
    }
    
    @GetMapping("/audit-logs/user/{userId}")
    @Operation(summary = "Get audit logs by user", description = "Get all audit logs performed by a specific user")
    public CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> getAuditLogsByUser(
            @PathVariable Long userId) {
        
        log.info("Getting audit logs for user ID: {}", userId);
        
        return auditLogService.getAuditLogsByUserId(userId)
                .thenApply(logs -> ResponseEntity.ok(ApiResponse.success(logs)));
    }
    
    @GetMapping("/audit-logs/action/{actionType}")
    @Operation(summary = "Get audit logs by action", description = "Get all audit logs of a specific action type")
    public CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> getAuditLogsByAction(
            @PathVariable String actionType) {
        
        log.info("Getting audit logs by action type: {}", actionType);
        
        return auditLogService.getAuditLogsByActionType(actionType)
                .thenApply(logs -> ResponseEntity.ok(ApiResponse.success(logs)));
    }
    
    @GetMapping("/audit-logs/date-range")
    @Operation(summary = "Get audit logs by date range", description = "Get audit logs within a date range")
    public CompletableFuture<ResponseEntity<ApiResponse<List<AuditLog>>>> getAuditLogsByDateRange(
            @Parameter(description = "Start date (ISO format)") 
            @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @Parameter(description = "End date (ISO format)") 
            @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate) {
        
        log.info("Getting audit logs between {} and {}", startDate, endDate);
        
        return auditLogService.getAuditLogsByDateRange(startDate, endDate)
                .thenApply(logs -> ResponseEntity.ok(ApiResponse.success(logs)));
    }
}
