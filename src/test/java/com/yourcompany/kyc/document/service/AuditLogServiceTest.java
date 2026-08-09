package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.entity.AuditLog;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import com.yourcompany.kyc.document.repository.AuditLogRepository;
import com.yourcompany.kyc.document.service.impl.AuditLogServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {
    
    @Mock
    private AuditLogRepository auditLogRepository;
    
    @InjectMocks
    private AuditLogServiceImpl auditLogService;
    
    private User user;
    private VerificationRequest verification;
    private AuditLog auditLog;
    
    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(1L)
                .name("Test User")
                .email("test@example.com")
                .role(Role.CUSTOMER)
                .build();
        
        verification = VerificationRequest.builder()
                .id(100L)
                .status(VerificationStatus.PENDING)
                .build();
        
        auditLog = AuditLog.builder()
                .id(200L)
                .verificationRequest(verification)
                .performedBy(user)
                .actionType("CREATE")
                .remarks("Test remarks")
                .previousStatus(null)
                .newStatus("PENDING")
                .build();
    }
    
    @Nested
    @DisplayName("Log Action Tests")
    class LogActionTests {
        
        @Test
        @DisplayName("Log action successfully")
        void logActionSuccessfully() throws Exception {
            // Arrange
            when(auditLogRepository.save(any(AuditLog.class))).thenReturn(auditLog);
            
            // Act
            CompletableFuture<AuditLog> result = auditLogService.logAction(
                    verification, "CREATE", user, "Test remarks", null, "PENDING");
            
            // Assert
            assertNotNull(result.get());
            verify(auditLogRepository, times(1)).save(any(AuditLog.class));
        }
    }
    
    @Nested
    @DisplayName("Get Audit Logs Tests")
    class GetAuditLogsTests {
        
        @Test
        @DisplayName("Get audit logs by verification ID successfully")
        void getAuditLogsByVerificationIdSuccessfully() throws Exception {
            // Arrange
            when(auditLogRepository.findByVerificationRequestIdOrderByCreatedAtDesc(verification.getId()))
                    .thenReturn(List.of(auditLog));
            
            // Act
            CompletableFuture<List<AuditLog>> result = 
                    auditLogService.getAuditLogsByVerificationId(verification.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Get audit logs by user ID successfully")
        void getAuditLogsByUserIdSuccessfully() throws Exception {
            // Arrange
            when(auditLogRepository.findByPerformedByIdOrderByCreatedAtDesc(user.getId()))
                    .thenReturn(List.of(auditLog));
            
            // Act
            CompletableFuture<List<AuditLog>> result = 
                    auditLogService.getAuditLogsByUserId(user.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Get audit logs by action type successfully")
        void getAuditLogsByActionTypeSuccessfully() throws Exception {
            // Arrange
            when(auditLogRepository.findByActionTypeOrderByCreatedAtDesc("CREATE"))
                    .thenReturn(List.of(auditLog));
            
            // Act
            CompletableFuture<List<AuditLog>> result = 
                    auditLogService.getAuditLogsByActionType("CREATE");
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Get audit logs by date range successfully")
        void getAuditLogsByDateRangeSuccessfully() throws Exception {
            // Arrange
            LocalDateTime start = LocalDateTime.now().minusDays(7);
            LocalDateTime end = LocalDateTime.now();
            when(auditLogRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, end))
                    .thenReturn(List.of(auditLog));
            
            // Act
            CompletableFuture<List<AuditLog>> result = 
                    auditLogService.getAuditLogsByDateRange(start, end);
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Get all audit logs successfully")
        void getAllAuditLogsSuccessfully() throws Exception {
            // Arrange
            when(auditLogRepository.findAll()).thenReturn(List.of(auditLog));
            
            // Act
            CompletableFuture<List<AuditLog>> result = auditLogService.getAllAuditLogs();
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
    }
}

