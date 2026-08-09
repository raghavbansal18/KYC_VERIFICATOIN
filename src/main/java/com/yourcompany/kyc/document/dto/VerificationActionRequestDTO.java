package com.yourcompany.kyc.document.dto;

import com.yourcompany.kyc.document.enums.KycAction;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for performing actions on a KYC verification.
 * 
 * This is the unified request format for all officer actions:
 * - FIRST_APPROVE: First officer approval (Maker)
 * - SECOND_APPROVE: Second officer approval (Checker)
 * - REJECT: Reject the verification
 * - REQUEST_RESUBMISSION: Request customer to resubmit documents
 * 
 * Design Rationale:
 * - Single endpoint reduces API surface and cognitive load
 * - Action-based design aligns with state machine semantics
 * - Comment field is conditionally required based on action type
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Request to perform an action on a KYC verification")
public class VerificationActionRequestDTO {
    
    @NotNull(message = "Action is required")
    @Schema(
        description = "The action to perform on the verification",
        example = "FIRST_APPROVE",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private KycAction action;
    
    @Size(max = 1000, message = "Comment must not exceed 1000 characters")
    @Schema(
        description = "Comment or reason for the action. Required for REJECT and REQUEST_RESUBMISSION actions.",
        example = "Documents verified successfully",
        maxLength = 1000
    )
    private String comment;
    
    /**
     * Validates that comment is provided when required.
     * Called by the service layer before processing.
     * 
     * @return true if comment requirements are satisfied
     */
    public boolean isCommentRequiredAndMissing() {
        if (action == KycAction.REJECT || action == KycAction.REQUEST_RESUBMISSION) {
            return comment == null || comment.trim().isEmpty();
        }
        return false;
    }
}
