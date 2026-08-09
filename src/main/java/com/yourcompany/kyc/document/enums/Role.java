package com.yourcompany.kyc.document.enums;

/**
 * User roles in the KYC Verification System
 */
public enum Role {
    CUSTOMER,               // End customer requiring KYC verification
    VERIFICATION_OFFICER,   // Officer who reviews and approves/rejects KYC
    VERIFICATION_REQUESTOR, // Requestor who initiates KYC verification
    ADMIN                   // System administrator
}
