package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.enums.KycAction;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import com.yourcompany.kyc.document.exception.InvalidStateTransitionException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * KYC State Machine Validator
 * 
 * Enforces valid state transitions in the KYC verification workflow.
 * This is a critical component that ensures business rules are respected.
 * 
 * Design Rationale:
 * - Centralized transition rules (single source of truth)
 * - Fail-fast validation (throws exception on invalid transitions)
 * - Immutable transition rules (defined at class load time)
 * - O(1) lookup for valid transitions using EnumMap/EnumSet
 * 
 * State Transition Matrix:
 * ┌─────────────────┬────────────────┬────────────────┬────────────────┬────────────────────┐
 * │ Current Status  │ FIRST_APPROVE  │ SECOND_APPROVE │ REJECT         │ REQUEST_RESUBMIT   │
 * ├─────────────────┼────────────────┼────────────────┼────────────────┼────────────────────┤
 * │ PENDING         │ ❌             │ ❌             │ ❌             │ ❌                 │
 * │ IN_REVIEW       │ ✅ → FIRST_APP │ ❌             │ ✅ → REJECTED  │ ✅ → RESUBMIT      │
 * │ FIRST_APPROVED  │ ❌             │ ✅ → APPROVED  │ ✅ → REJECTED  │ ✅ → RESUBMIT      │
 * │ RESUBMIT        │ ❌             │ ❌             │ ✅ → REJECTED  │ ❌                 │
 * │ APPROVED        │ ❌ (final)     │ ❌ (final)     │ ❌ (final)     │ ❌ (final)         │
 * │ REJECTED        │ ❌ (final)     │ ❌ (final)     │ ❌ (final)     │ ❌ (final)         │
 * └─────────────────┴────────────────┴────────────────┴────────────────┴────────────────────┘
 * 
 * TERMINAL STATES: APPROVED, REJECTED - No further actions allowed
 */
@Component
public class KycStateTransitionValidator {
    
    /**
     * Maps each action to the set of statuses from which it can be executed.
     * This is the core state machine definition.
     */
    private static final Map<KycAction, Set<VerificationStatus>> VALID_TRANSITIONS;
    
    /**
     * Maps each action to the resulting status after successful execution.
     */
    private static final Map<KycAction, VerificationStatus> TARGET_STATES;
    
    /**
     * Terminal states - no actions can be performed from these states.
     */
    private static final Set<VerificationStatus> TERMINAL_STATES = EnumSet.of(
            VerificationStatus.APPROVED,
            VerificationStatus.REJECTED
    );
    
    static {
        // Initialize valid transitions
        VALID_TRANSITIONS = new EnumMap<>(KycAction.class);
        
        // FIRST_APPROVE: Only from IN_REVIEW
        VALID_TRANSITIONS.put(KycAction.FIRST_APPROVE, EnumSet.of(
                VerificationStatus.IN_REVIEW
        ));
        
        // SECOND_APPROVE: Only from FIRST_APPROVED
        VALID_TRANSITIONS.put(KycAction.SECOND_APPROVE, EnumSet.of(
                VerificationStatus.FIRST_APPROVED
        ));
        
        // REJECT: From IN_REVIEW, FIRST_APPROVED, or RESUBMIT
        // Once rejected, no further actions allowed (terminal state)
        VALID_TRANSITIONS.put(KycAction.REJECT, EnumSet.of(
                VerificationStatus.IN_REVIEW,
                VerificationStatus.FIRST_APPROVED,
                VerificationStatus.RESUBMIT
        ));
        
        // REQUEST_RESUBMISSION: From IN_REVIEW or FIRST_APPROVED
        VALID_TRANSITIONS.put(KycAction.REQUEST_RESUBMISSION, EnumSet.of(
                VerificationStatus.IN_REVIEW,
                VerificationStatus.FIRST_APPROVED
        ));
        
        // Initialize target states
        TARGET_STATES = new EnumMap<>(KycAction.class);
        TARGET_STATES.put(KycAction.FIRST_APPROVE, VerificationStatus.FIRST_APPROVED);
        TARGET_STATES.put(KycAction.SECOND_APPROVE, VerificationStatus.APPROVED);
        TARGET_STATES.put(KycAction.REJECT, VerificationStatus.REJECTED);
        TARGET_STATES.put(KycAction.REQUEST_RESUBMISSION, VerificationStatus.RESUBMIT);
    }
    
    /**
     * Validates if the given action can be performed from the current status.
     * Throws InvalidStateTransitionException if the transition is not allowed.
     * 
     * @param verificationId The verification request ID (for error messaging)
     * @param currentStatus The current status of the verification
     * @param action The action being attempted
     * @throws InvalidStateTransitionException if transition is invalid
     */
    public void validateTransition(Long verificationId, VerificationStatus currentStatus, KycAction action) {
        // Check if current status is terminal
        if (TERMINAL_STATES.contains(currentStatus)) {
            throw new InvalidStateTransitionException(verificationId, currentStatus, action);
        }
        
        // Check if action is valid from current status
        Set<VerificationStatus> validFromStatuses = VALID_TRANSITIONS.get(action);
        if (validFromStatuses == null || !validFromStatuses.contains(currentStatus)) {
            throw new InvalidStateTransitionException(verificationId, currentStatus, action);
        }
    }
    
    /**
     * Checks if a transition is valid without throwing an exception.
     * Useful for UI to determine which actions to show.
     * 
     * @param currentStatus The current status
     * @param action The action to check
     * @return true if the transition is valid
     */
    public boolean isTransitionValid(VerificationStatus currentStatus, KycAction action) {
        if (TERMINAL_STATES.contains(currentStatus)) {
            return false;
        }
        Set<VerificationStatus> validFromStatuses = VALID_TRANSITIONS.get(action);
        return validFromStatuses != null && validFromStatuses.contains(currentStatus);
    }
    
    /**
     * Gets the target status for a given action.
     * 
     * @param action The action
     * @return The status that will result from this action
     */
    public VerificationStatus getTargetStatus(KycAction action) {
        return TARGET_STATES.get(action);
    }
    
    /**
     * Gets all valid actions for the current status.
     * Useful for API responses to indicate available actions.
     * 
     * @param currentStatus The current status
     * @return Set of valid actions (may be empty for terminal states)
     */
    public Set<KycAction> getValidActions(VerificationStatus currentStatus) {
        if (TERMINAL_STATES.contains(currentStatus)) {
            return EnumSet.noneOf(KycAction.class);
        }
        
        EnumSet<KycAction> validActions = EnumSet.noneOf(KycAction.class);
        for (KycAction action : KycAction.values()) {
            Set<VerificationStatus> validFromStatuses = VALID_TRANSITIONS.get(action);
            if (validFromStatuses != null && validFromStatuses.contains(currentStatus)) {
                validActions.add(action);
            }
        }
        return validActions;
    }
    
    /**
     * Checks if the given status is a terminal (final) state.
     * 
     * @param status The status to check
     * @return true if no further actions can be performed
     */
    public boolean isTerminalState(VerificationStatus status) {
        return TERMINAL_STATES.contains(status);
    }
}
