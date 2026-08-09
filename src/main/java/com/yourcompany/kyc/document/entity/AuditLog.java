package com.yourcompany.kyc.document.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * AuditLog entity - Immutable audit trail for all verification actions
 */
@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "verification_request_id", nullable = false, updatable = false)
    @JsonIgnoreProperties({"customer", "createdBy", "firstOfficer", "secondOfficer", "firstApprovedBy", "secondApprovedBy"})
    private VerificationRequest verificationRequest;

    @Column(name = "action_type", nullable = false, updatable = false)
    private String actionType;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "performed_by", nullable = false, updatable = false)
    private User performedBy;

    @Column(updatable = false, columnDefinition = "TEXT")
    private String remarks;
    
    @Column(name = "previous_status", updatable = false)
    private String previousStatus;
    
    @Column(name = "new_status", updatable = false)
    private String newStatus;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
