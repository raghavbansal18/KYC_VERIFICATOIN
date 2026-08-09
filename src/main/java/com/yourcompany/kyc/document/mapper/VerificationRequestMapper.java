package com.yourcompany.kyc.document.mapper;

import com.yourcompany.kyc.document.dto.VerificationRequestResponseDTO;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import org.springframework.stereotype.Component;

@Component
public class VerificationRequestMapper {
    
    public VerificationRequestResponseDTO toResponseDTO(VerificationRequest request) {
        VerificationRequestResponseDTO dto = VerificationRequestResponseDTO.builder()
                .id(request.getId())
                .customerId(request.getCustomer().getId())
                .customerName(request.getCustomer().getName())
                .customerEmail(request.getCustomer().getEmail())
                .status(request.getStatus().name())
                .createdAt(request.getCreatedAt())
                .updatedAt(request.getUpdatedAt())
                .rejectionReason(request.getRejectionReason())
                .build();
        
        if (request.getFirstOfficer() != null) {
            dto.setFirstOfficerId(request.getFirstOfficer().getId());
            dto.setFirstOfficerName(request.getFirstOfficer().getName());
        }
        
        if (request.getSecondOfficer() != null) {
            dto.setSecondOfficerId(request.getSecondOfficer().getId());
            dto.setSecondOfficerName(request.getSecondOfficer().getName());
        }
        
        if (request.getFirstApprovedBy() != null) {
            dto.setFirstApprovedById(request.getFirstApprovedBy().getId());
            dto.setFirstApprovedByName(request.getFirstApprovedBy().getName());
            dto.setFirstApprovalDate(request.getFirstApprovalDate());
        }
        
        if (request.getSecondApprovedBy() != null) {
            dto.setSecondApprovedById(request.getSecondApprovedBy().getId());
            dto.setSecondApprovedByName(request.getSecondApprovedBy().getName());
            dto.setSecondApprovalDate(request.getSecondApprovalDate());
        }
        
        if (request.getCreatedBy() != null) {
            dto.setCreatedById(request.getCreatedBy().getId());
            dto.setCreatedByName(request.getCreatedBy().getName());
        }
        
        return dto;
    }
}
