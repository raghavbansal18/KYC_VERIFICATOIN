package com.yourcompany.kyc.document.exception;

import com.yourcompany.kyc.document.enums.KycAction;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when an invalid state transition is attempted in the KYC workflow.
 * 
 * This exception enforces the state machine rules:
 * - Only valid actions can be performed from each state
 * - Prevents business rule violations at the domain level
 * 
 * Returns HTTP 409 (Conflict) as this represents a state conflict.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class InvalidStateTransitionException extends RuntimeException {
    
    private final VerificationStatus currentStatus;
    private final KycAction attemptedAction;
    private final Long verificationId;
    
    public InvalidStateTransitionException(
            Long verificationId,
            VerificationStatus currentStatus, 
            KycAction attemptedAction) {
        super(buildMessage(verificationId, currentStatus, attemptedAction));
        this.verificationId = verificationId;
        this.currentStatus = currentStatus;
        this.attemptedAction = attemptedAction;
    }
    
    private static String buildMessage(
            Long verificationId,
            VerificationStatus currentStatus, 
            KycAction attemptedAction) {
        return String.format(
            "Invalid state transition for Verification ID %d: " +
            "Cannot perform action '%s' when status is '%s'. " +
            "Please check the verification workflow rules.",
            verificationId,
            attemptedAction.getDisplayName(),
            currentStatus.name()
        );
    }
    
    public VerificationStatus getCurrentStatus() {
        return currentStatus;
    }
    
    public KycAction getAttemptedAction() {
        return attemptedAction;
    }
    
    public Long getVerificationId() {
        return verificationId;
    }
}
