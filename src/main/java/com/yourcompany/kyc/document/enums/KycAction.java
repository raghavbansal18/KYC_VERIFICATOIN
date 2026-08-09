package com.yourcompany.kyc.document.enums;

/**
 * KYC Actions that can be performed by Verification Officers.
 * 
 * These actions drive the KYC state machine transitions.
 * Each action is only valid from specific states (see KycStateTransitionValidator).
 * 
 * State Machine:
 * ┌─────────────────────────────────────────────────────────────────────────────┐
 * │  PENDING ──(docs uploaded)──► IN_REVIEW                                    │
 * │     │                            │                                          │
 * │     │                     ┌──────┴───────┬────────────────┐                │
 * │     │                     ▼              ▼                ▼                │
 * │     │              FIRST_APPROVE    REJECT         REQUEST_RESUBMIT        │
 * │     │                     │              │                │                │
 * │     │                     ▼              ▼                ▼                │
 * │     │              FIRST_APPROVED   REJECTED ◄────── RESUBMIT ◄────┐       │
 * │     │                     │          (final)              │        │       │
 * │     │              ┌──────┴───────┐                       │        │       │
 * │     │              ▼              ▼                       │        │       │
 * │     │       SECOND_APPROVE    REJECT                      │        │       │
 * │     │              │              │                       │        │       │
 * │     │              ▼              ▼                       │        │       │
 * │     │          APPROVED       REJECTED                    │        │       │
 * │     │          (final)        (final)                     │        │       │
 * │     │                                                     │        │       │
 * │     │              REQUEST_RESUBMIT ─────────────────────►│        │       │
 * │     │                                                     │        │       │
 * │     └───────────────────── (docs re-uploaded) ────────────┴────────┘       │
 * └─────────────────────────────────────────────────────────────────────────────┘
 */
public enum KycAction {
    
    /**
     * First officer approval (Maker step in Maker-Checker pattern).
     * Valid from: IN_REVIEW
     * Transitions to: FIRST_APPROVED
     */
    FIRST_APPROVE("First Approval", "Perform first officer approval"),
    
    /**
     * Second officer approval (Checker step in Maker-Checker pattern).
     * Valid from: FIRST_APPROVED
     * Transitions to: APPROVED (final)
     */
    SECOND_APPROVE("Second Approval", "Perform second officer approval (final approval)"),
    
    /**
     * Reject the verification request.
     * Valid from: IN_REVIEW, FIRST_APPROVED
     * Transitions to: REJECTED (final)
     */
    REJECT("Reject", "Reject the verification request"),
    
    /**
     * Request customer to resubmit documents.
     * Valid from: IN_REVIEW, FIRST_APPROVED
     * Transitions to: RESUBMIT
     */
    REQUEST_RESUBMISSION("Request Resubmission", "Request customer to resubmit documents");
    
    private final String displayName;
    private final String description;
    
    KycAction(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
}
