package com.yourcompany.kyc.document.exception;

import com.yourcompany.kyc.document.enums.VerificationStatus;

/**
 * Exception thrown when a document operation is attempted on a verification
 * that is not in a valid state for that operation.
 * 
 * Examples:
 * - Uploading documents when verification is APPROVED/REJECTED
 * - Deleting documents when verification is APPROVED/REJECTED  
 * - Officer viewing documents when verification is COMPLETED
 */
public class InvalidDocumentStateException extends RuntimeException {
    
    private final Long verificationId;
    private final VerificationStatus currentStatus;
    private final String operation;
    
    public InvalidDocumentStateException(Long verificationId, VerificationStatus currentStatus, String operation) {
        super(String.format(
            "Cannot %s: Verification %d has status '%s'. Operation not allowed in this state.",
            operation, verificationId, currentStatus));
        this.verificationId = verificationId;
        this.currentStatus = currentStatus;
        this.operation = operation;
    }
    
    public InvalidDocumentStateException(String message) {
        super(message);
        this.verificationId = null;
        this.currentStatus = null;
        this.operation = null;
    }
    
    public Long getVerificationId() {
        return verificationId;
    }
    
    public VerificationStatus getCurrentStatus() {
        return currentStatus;
    }
    
    public String getOperation() {
        return operation;
    }
}
