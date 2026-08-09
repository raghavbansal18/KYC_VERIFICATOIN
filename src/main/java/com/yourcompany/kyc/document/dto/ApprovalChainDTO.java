package com.yourcompany.kyc.document.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for approval chain details - shows who approved and when
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalChainDTO {
    private Long verificationId;
    private Long customerId;
    private String customerName;
    private String status;

    // First Officer Assignment
    private Long firstOfficerId;
    private String firstOfficerName;
    private String firstOfficerEmail;

    // Second Officer Assignment
    private Long secondOfficerId;
    private String secondOfficerName;
    private String secondOfficerEmail;


    private Long firstApprovedById;
    private String firstApprovedByName;
    private LocalDateTime firstApprovalDate;

    private Long secondApprovedById;
    private String secondApprovedByName;
    private LocalDateTime secondApprovalDate;
    
    // Rejection reason
    private String rejectionReason;

    // Timeline
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
