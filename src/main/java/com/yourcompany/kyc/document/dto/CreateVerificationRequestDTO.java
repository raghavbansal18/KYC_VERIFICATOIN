package com.yourcompany.kyc.document.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for creating a new verification request
 * Requires two different officers (maker-checker pattern)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateVerificationRequestDTO {

    @NotNull(message = "Customer ID is required - specify the customer who needs KYC verification")
    private Long customerId;

    @NotNull(message = "First officer ID is required - specify the first verification officer (Maker)")
    private Long firstOfficerId;  // Maker

    @NotNull(message = "Second officer ID is required - specify the second verification officer (Checker). Must be different from first officer")
    private Long secondOfficerId;  // Checker

    @Size(max = 500, message = "Additional details cannot exceed 500 characters - current length exceeds limit")
    private String additionalDetails;
}
