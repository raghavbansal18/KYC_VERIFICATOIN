package com.yourcompany.kyc.document.entity;

import com.yourcompany.kyc.document.enums.VerificationStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * VerificationRequest entity - Core entity for KYC verification with maker-checker support
 * 
 * Maker-Checker Pattern:
 * - firstOfficer (Maker) and secondOfficer (Checker) must be different
 * - firstApprovedBy and secondApprovedBy must be different (database constraint)
 */
@Entity
@Table(name = "verification_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VerificationRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    // MAKER-CHECKER: Dual officer assignment
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "first_officer_id")
    private User firstOfficer;  // Maker

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "second_officer_id")
    private User secondOfficer;  // Checker

    // MAKER-CHECKER: Approval tracking
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "first_approved_by")
    private User firstApprovedBy;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "second_approved_by")
    private User secondApprovedBy;

    @Column(name = "first_approval_date")
    private LocalDateTime firstApprovalDate;

    @Column(name = "second_approval_date")
    private LocalDateTime secondApprovalDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private VerificationStatus status;
    
    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    /**
     * Tracks the number of times resubmission has been requested for this verification.
     * Business Rule: Maximum 5 resubmissions allowed per verification request.
     * After 5 resubmissions, officer must either APPROVE or REJECT.
     */
    @Column(name = "resubmission_count", nullable = false)
    @Builder.Default
    private Integer resubmissionCount = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "additional_details", columnDefinition = "TEXT")
    private String additionalDetails;
}
