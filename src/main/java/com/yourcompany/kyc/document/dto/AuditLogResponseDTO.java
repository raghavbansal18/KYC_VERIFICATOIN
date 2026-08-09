package com.yourcompany.kyc.document.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for AuditLog responses - prevents lazy loading issues
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuditLogResponseDTO {
    
    private Long id;
    private Long verificationRequestId;
    private String actionType;
    private Long performedById;
    private String performedByName;
    private String remarks;
    private String previousStatus;
    private String newStatus;
    private LocalDateTime createdAt;
}
