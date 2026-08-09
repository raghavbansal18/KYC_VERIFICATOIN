package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.dto.*;
import com.yourcompany.kyc.document.entity.VerificationRequest;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface VerificationService {
    
    // Create verification request (Verification Requestor)
    CompletableFuture<VerificationRequest> createVerificationRequest(CreateVerificationRequestDTO dto, Long requestorId);
    
    // Assign officers to verification request (Verification Requestor)
    CompletableFuture<VerificationRequest> assignOfficers(Long verificationId, AssignOfficersDTO dto);
    
    // Get pending reviews for officer (Verification Officer)
    CompletableFuture<List<VerificationRequest>> getPendingReviewsForOfficer(Long officerId);
    
    // =====================================================
    // UNIFIED ACTION-BASED ENDPOINT (State Machine)
    // =====================================================
    
    /**
     * Performs an action on a verification request using state machine validation.
     * This is the single entry point for all officer actions:
     * - FIRST_APPROVE, SECOND_APPROVE, REJECT, REQUEST_RESUBMISSION
     * 
     * @param verificationId The verification request ID
     * @param actionRequest The action to perform with optional comment
     * @param officerId The officer performing the action
     * @return The updated verification request
     */
    CompletableFuture<VerificationRequest> performAction(
            Long verificationId, 
            VerificationActionRequestDTO actionRequest, 
            Long officerId);
    
    // =====================================================
    // LEGACY METHODS (Kept for backward compatibility)
    // These delegate to performAction internally
    // =====================================================
    
    // First approval by officer (Verification Officer)
    @Deprecated(since = "1.1.0", forRemoval = true)
    CompletableFuture<VerificationRequest> firstApproval(ApprovalRequestDTO dto, Long officerId);
    
    // Second approval by officer (Verification Officer)
    @Deprecated(since = "1.1.0", forRemoval = true)
    CompletableFuture<VerificationRequest> secondApproval(ApprovalRequestDTO dto, Long officerId);
    
    // Reject verification request (Verification Officer)
    @Deprecated(since = "1.1.0", forRemoval = true)
    CompletableFuture<VerificationRequest> rejectVerification(ApprovalRequestDTO dto, Long officerId);
    
    // Request resubmission (Verification Officer)
    @Deprecated(since = "1.1.0", forRemoval = true)
    CompletableFuture<VerificationRequest> requestResubmission(ApprovalRequestDTO dto, Long officerId);
    
    // Get verification request by ID
    CompletableFuture<VerificationRequest> getVerificationById(Long verificationId);
    
    // Get approval chain for customer
    CompletableFuture<ApprovalChainDTO> getApprovalChain(Long verificationId);
    
    // Get verification requests by customer
    CompletableFuture<List<VerificationRequest>> getVerificationsByCustomer(Long customerId);
    
    // Get all verification requests (Admin)
    CompletableFuture<List<VerificationRequest>> getAllVerifications();
}
