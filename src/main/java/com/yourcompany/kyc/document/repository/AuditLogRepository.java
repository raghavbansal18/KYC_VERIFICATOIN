package com.yourcompany.kyc.document.repository;

import com.yourcompany.kyc.document.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    
    List<AuditLog> findByVerificationRequestIdOrderByCreatedAtDesc(Long verificationRequestId);
    
    List<AuditLog> findByPerformedByIdOrderByCreatedAtDesc(Long userId);
    
    List<AuditLog> findByActionTypeOrderByCreatedAtDesc(String actionType);
    
    List<AuditLog> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);
}
