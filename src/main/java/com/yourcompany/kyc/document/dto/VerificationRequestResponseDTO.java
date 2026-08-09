package com.yourcompany.kyc.document.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for verification request details
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerificationRequestResponseDTO {
    private Long id;
    private Long customerId;
    private String customerName;
    private String customerEmail;
    
    private Long createdById;
    private String createdByName;
    
    private Long firstOfficerId;
    private String firstOfficerName;
    
    private Long secondOfficerId;
    private String secondOfficerName;
    
    private Long firstApprovedById;
    private String firstApprovedByName;
    private LocalDateTime firstApprovalDate;
    
    private Long secondApprovedById;
    private String secondApprovedByName;
    private LocalDateTime secondApprovalDate;
    
    private String status;
    private String rejectionReason;
    private String additionalDetails;
    
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
