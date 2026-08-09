package com.yourcompany.kyc.document.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for approval requests (first or second)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalRequestDTO {

    @NotNull(message = "Verification ID is required - specify which verification request to approve")
    private Long verificationId;

    @NotNull(message = "Customer ID is required - specify the customer being verified (for validation)")
    private Long customerId;

    @Size(max = 1000, message = "Comment cannot exceed 1000 characters - please shorten your comment")
    private String comment;
}
