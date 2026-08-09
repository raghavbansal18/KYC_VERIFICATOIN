package com.yourcompany.kyc.document.enums;

/**
 * Verification status states for maker-checker workflow
 * 
 * State Flow:

 */
public enum VerificationStatus {
    PENDING,         // Awaiting document upload
    IN_REVIEW,       // Documents uploaded, awaiting first officer review
    FIRST_APPROVED,  
    APPROVED,        
    REJECTED,        // Rejected by either officer - FINAL state
    RESUBMIT         // Needs resubmission (can return to IN_REVIEW)
}
