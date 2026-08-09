package com.yourcompany.kyc.document.service.impl;

import com.yourcompany.kyc.document.entity.AuditLog;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.repository.AuditLogRepository;
import com.yourcompany.kyc.document.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AuditLogServiceImpl implements AuditLogService {
    
    private final AuditLogRepository auditLogRepository;
    
    @Override
    @Async
    public CompletableFuture<AuditLog> logAction(VerificationRequest verificationRequest, String actionType,
                                                  User performedBy, String remarks, 
                                                  String previousStatus, String newStatus) {
        log.info("Logging audit action: {} for verification ID: {} by user ID: {}", 
                actionType, verificationRequest.getId(), performedBy.getId());
        
        AuditLog auditLog = AuditLog.builder()
                .verificationRequest(verificationRequest)
                .actionType(actionType)
                .performedBy(performedBy)
                .remarks(remarks)
                .previousStatus(previousStatus)
                .newStatus(newStatus)
                .build();
        
        AuditLog savedLog = auditLogRepository.save(auditLog);
        log.debug("Audit log created with ID: {}", savedLog.getId());
        
        return CompletableFuture.completedFuture(savedLog);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<AuditLog>> getAuditLogsByVerificationId(Long verificationId) {
        log.debug("Fetching audit logs for verification ID: {}", verificationId);
        List<AuditLog> logs = auditLogRepository.findByVerificationRequestIdOrderByCreatedAtDesc(verificationId);
        return CompletableFuture.completedFuture(logs);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<AuditLog>> getAuditLogsByUserId(Long userId) {
        log.debug("Fetching audit logs for user ID: {}", userId);
        List<AuditLog> logs = auditLogRepository.findByPerformedByIdOrderByCreatedAtDesc(userId);
        return CompletableFuture.completedFuture(logs);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<AuditLog>> getAuditLogsByActionType(String actionType) {
        log.debug("Fetching audit logs by action type: {}", actionType);
        List<AuditLog> logs = auditLogRepository.findByActionTypeOrderByCreatedAtDesc(actionType);
        return CompletableFuture.completedFuture(logs);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<AuditLog>> getAuditLogsByDateRange(LocalDateTime start, LocalDateTime end) {
        log.debug("Fetching audit logs between {} and {}", start, end);
        List<AuditLog> logs = auditLogRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
        return CompletableFuture.completedFuture(logs);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<AuditLog>> getAllAuditLogs() {
        log.debug("Fetching all audit logs");
        List<AuditLog> logs = auditLogRepository.findAll();
        return CompletableFuture.completedFuture(logs);
    }
}
