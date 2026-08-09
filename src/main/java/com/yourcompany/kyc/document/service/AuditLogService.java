package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.entity.AuditLog;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface AuditLogService {
    
    CompletableFuture<AuditLog> logAction(VerificationRequest verificationRequest, String actionType, 
                                           User performedBy, String remarks, String previousStatus, String newStatus);
    
    CompletableFuture<List<AuditLog>> getAuditLogsByVerificationId(Long verificationId);
    
    CompletableFuture<List<AuditLog>> getAuditLogsByUserId(Long userId);
    
    CompletableFuture<List<AuditLog>> getAuditLogsByActionType(String actionType);
    
    CompletableFuture<List<AuditLog>> getAuditLogsByDateRange(LocalDateTime start, LocalDateTime end);
    
    CompletableFuture<List<AuditLog>> getAllAuditLogs();
}
