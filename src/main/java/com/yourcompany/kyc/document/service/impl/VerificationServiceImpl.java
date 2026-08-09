package com.yourcompany.kyc.document.service.impl;

import com.yourcompany.kyc.document.dto.*;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationComment;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.KycAction;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import com.yourcompany.kyc.document.exception.AuthorizationException;
import com.yourcompany.kyc.document.exception.ConflictException;
import com.yourcompany.kyc.document.exception.NotFoundException;
import com.yourcompany.kyc.document.exception.ResubmissionLimitExceededException;
import com.yourcompany.kyc.document.exception.ValidationException;
import com.yourcompany.kyc.document.exception.YearlyKycLimitExceededException;
import com.yourcompany.kyc.document.producer.EventProducer;
import com.yourcompany.kyc.document.repository.UserRepository;
import com.yourcompany.kyc.document.repository.VerificationCommentRepository;
import com.yourcompany.kyc.document.repository.VerificationRequestRepository;
import com.yourcompany.kyc.document.service.AuditLogService;
import com.yourcompany.kyc.document.service.KycStateTransitionValidator;
import com.yourcompany.kyc.document.service.NotificationService;
import com.yourcompany.kyc.document.service.VerificationService;
import com.yourcompany.kyc.document.util.KycConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class VerificationServiceImpl implements VerificationService {
    
    private final EventProducer eventProducer;
    private final VerificationRequestRepository verificationRequestRepository;
    private final UserRepository userRepository;
    private final VerificationCommentRepository verificationCommentRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final KycStateTransitionValidator stateTransitionValidator;
    
    @Override
    @Async
    public CompletableFuture<VerificationRequest> createVerificationRequest(CreateVerificationRequestDTO dto, Long requestorId) {
        log.info("Creating verification request for customer ID: {} by requestor ID: {}", dto.getCustomerId(), requestorId);
        
        User requestor = userRepository.findById(requestorId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Requestor not found with ID: %d", requestorId)));
        
        if (requestor.getRole() != Role.VERIFICATION_REQUESTOR && requestor.getRole() != Role.ADMIN) {
            throw new AuthorizationException(String.format(
                "User ID %d is not authorized to create verification requests", requestorId));
        }
        
        User customer = userRepository.findById(dto.getCustomerId())
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Customer not found with ID: %d", dto.getCustomerId())));
        
        if (customer.getRole() != Role.CUSTOMER) {
            throw new ValidationException(String.format(
                "User ID %d must be a CUSTOMER", dto.getCustomerId()));
        }
        
        validateYearlyKycLimit(dto.getCustomerId());
        
        User firstOfficer = null;
        User secondOfficer = null;
        
        if (dto.getFirstOfficerId() != null) {
            firstOfficer = validateOfficer(dto.getFirstOfficerId());
        }
        
        if (dto.getSecondOfficerId() != null) {
            secondOfficer = validateOfficer(dto.getSecondOfficerId());
        }
        
        if (firstOfficer != null && secondOfficer != null && firstOfficer.getId().equals(secondOfficer.getId())) {
            throw new ValidationException(String.format(
                "First officer and second officer must be different persons"));
        }
        
        VerificationRequest verificationRequest = VerificationRequest.builder()
                .customer(customer)
                .createdBy(requestor)
                .firstOfficer(firstOfficer)
                .secondOfficer(secondOfficer)
                .status(VerificationStatus.PENDING)
                .build();
        
        VerificationRequest savedRequest = verificationRequestRepository.save(verificationRequest);
        log.info("Verification request created with ID: {}", savedRequest.getId());
        
        auditLogService.logAction(savedRequest, "CREATE", requestor, 
                "Verification request created", null, VerificationStatus.PENDING.name());
        
        if (firstOfficer != null) {
            notificationService.notifyOfficerAssignment(firstOfficer, savedRequest.getId());
        }
        if (secondOfficer != null) {
            notificationService.notifyOfficerAssignment(secondOfficer, savedRequest.getId());
        }
        
        eventProducer.publishEvent(
            String.valueOf(customer.getId()), 
            VerificationStatus.PENDING.name(), 
            String.format("Verification request %d created for customer %s by requestor %s", 
                savedRequest.getId(), customer.getName(), requestor.getName()),
            KycConstants.KAFKA_TOPIC
        );

        return CompletableFuture.completedFuture(savedRequest);
    }
    
    @Override
    @Async
    public CompletableFuture<VerificationRequest> assignOfficers(Long verificationId, AssignOfficersDTO dto) {
        log.info("Assigning officers to verification ID: {}", verificationId);
        
        VerificationRequest request = verificationRequestRepository.findById(verificationId)
                .orElseThrow(() -> new NotFoundException("Verification request not found with ID: " + verificationId));
        
        if (request.getStatus() != VerificationStatus.PENDING) {
            throw new ConflictException("Cannot assign officers when status is " + request.getStatus());
        }
        
        User firstOfficer = validateOfficer(dto.getFirstOfficerId());
        User secondOfficer = validateOfficer(dto.getSecondOfficerId());
        
        if (firstOfficer.getId().equals(secondOfficer.getId())) {
            throw new ValidationException("First and second officers must be different persons");
        }
        
        String previousStatus = request.getStatus().name();
        request.setFirstOfficer(firstOfficer);
        request.setSecondOfficer(secondOfficer);
        request.setStatus(VerificationStatus.IN_REVIEW);
        
        VerificationRequest updatedRequest = verificationRequestRepository.save(request);
        log.info("Officers assigned to verification ID: {}", verificationId);
        
        auditLogService.logAction(updatedRequest, "ASSIGN_OFFICERS", request.getCreatedBy(),
                "Officers assigned: " + firstOfficer.getName() + ", " + secondOfficer.getName(),
                previousStatus, VerificationStatus.IN_REVIEW.name());
        
        notificationService.notifyOfficerAssignment(firstOfficer, verificationId);
        notificationService.notifyOfficerAssignment(secondOfficer, verificationId);
        
        eventProducer.publishEvent(
            String.valueOf(request.getCustomer().getId()), 
            VerificationStatus.IN_REVIEW.name(), 
            String.format("Officers assigned to verification %d: %s and %s. Status changed from %s to %s", 
                verificationId, firstOfficer.getName(), secondOfficer.getName(), previousStatus, VerificationStatus.IN_REVIEW.name()),
            KycConstants.KAFKA_TOPIC
        );
        
        return CompletableFuture.completedFuture(updatedRequest);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<VerificationRequest>> getPendingReviewsForOfficer(Long officerId) {
        log.debug("Fetching pending reviews for officer ID: {}", officerId);
        
        // Validate officer exists
        userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification Officer not found with ID: %d. Please verify the officer ID exists in the system.", officerId)));
        
        List<VerificationRequest> pendingReviews = verificationRequestRepository.findPendingReviewsForOfficer(officerId);
        return CompletableFuture.completedFuture(pendingReviews);
    }
    
    // =====================================================
    // UNIFIED ACTION-BASED ENDPOINT (State Machine)
    // =====================================================
    
    @Override
    @Async
    public CompletableFuture<VerificationRequest> performAction(
            Long verificationId, 
            VerificationActionRequestDTO actionRequest, 
            Long officerId) {
        
        KycAction action = actionRequest.getAction();
        log.info("Performing action {} on verification ID: {} by officer ID: {}", 
                action, verificationId, officerId);
        
        // 1. Fetch and validate verification exists
        VerificationRequest request = verificationRequestRepository.findById(verificationId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification request not found with ID: %d.", verificationId)));
        
        // 2. Fetch and validate officer
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification Officer not found with ID: %d.", officerId)));
        
        // 3. Validate officer role
        validateOfficerRole(officer, officerId);
        
        // 4. Validate officer is assigned to this verification
        validateOfficerAssignment(verificationId, officerId);
        
        // 5. Validate state transition using state machine
        stateTransitionValidator.validateTransition(verificationId, request.getStatus(), action);
        
        // 6. Validate comment if required
        if (actionRequest.isCommentRequiredAndMissing()) {
            throw new ValidationException(String.format(
                "%s action requires a comment/reason. Please provide details.", 
                action.getDisplayName()));
        }
        
        // 7. Execute action-specific logic
        return executeAction(request, officer, actionRequest);
    }
    
    /**
     * Executes the specific action logic based on the action type.
     * This is the action dispatcher that routes to appropriate handlers.
     */
    private CompletableFuture<VerificationRequest> executeAction(
            VerificationRequest request, 
            User officer, 
            VerificationActionRequestDTO actionRequest) {
        
        KycAction action = actionRequest.getAction();
        String comment = actionRequest.getComment();
        
        return switch (action) {
            case FIRST_APPROVE -> executeFirstApproval(request, officer, comment);
            case SECOND_APPROVE -> executeSecondApproval(request, officer, comment);
            case REJECT -> executeRejection(request, officer, comment);
            case REQUEST_RESUBMISSION -> executeResubmissionRequest(request, officer, comment);
        };
    }
    
    /**
     * Executes first approval (Maker step in Maker-Checker).
     */
    private CompletableFuture<VerificationRequest> executeFirstApproval(
            VerificationRequest request, User officer, String comment) {
        
        // MAKER-CHECKER RULE: Officer cannot approve twice
        if (verificationRequestRepository.hasOfficerAlreadyReviewed(request.getId(), officer.getId())) {
            throw new ConflictException(String.format(
                "Officer ID %d has already reviewed this verification. " +
                "Maker-Checker requires different officers.", officer.getId()));
        }
        
        String previousStatus = request.getStatus().name();
        request.setFirstApprovedBy(officer);
        request.setFirstApprovalDate(LocalDateTime.now());
        request.setStatus(VerificationStatus.FIRST_APPROVED);
        
        if (comment != null && !comment.trim().isEmpty()) {
            addComment(request, officer, comment);
        }
        
        VerificationRequest saved = verificationRequestRepository.save(request);
        log.info("First approval completed for verification ID: {}", request.getId());
        
        // Audit and notifications
        auditLogService.logAction(saved, "FIRST_APPROVAL", officer,
                "First approval by " + officer.getName(), previousStatus, saved.getStatus().name());
        notifyPendingSecondApproval(request, officer);
        
        eventProducer.publishEvent(
            String.valueOf(request.getCustomer().getId()), 
            VerificationStatus.FIRST_APPROVED.name(), 
            String.format("Verification %d first approved by officer %s. Status changed from %s to %s", 
                request.getId(), officer.getName(), previousStatus, VerificationStatus.FIRST_APPROVED.name()),
            KycConstants.KAFKA_TOPIC
        );
        
        return CompletableFuture.completedFuture(saved);
    }
    
    /**
     * Executes second approval (Checker step in Maker-Checker).
     */
    private CompletableFuture<VerificationRequest> executeSecondApproval(
            VerificationRequest request, User officer, String comment) {
        
        // MAKER-CHECKER RULE: Same officer cannot do both approvals
        if (request.getFirstApprovedBy() != null && 
            request.getFirstApprovedBy().getId().equals(officer.getId())) {
            throw new ConflictException(String.format(
                "Officer ID %d performed first approval and cannot do second approval. " +
                "Maker-Checker requires two different officers.", officer.getId()));
        }
        
        String previousStatus = request.getStatus().name();
        request.setSecondApprovedBy(officer);
        request.setSecondApprovalDate(LocalDateTime.now());
        request.setStatus(VerificationStatus.APPROVED);
        
        if (comment != null && !comment.trim().isEmpty()) {
            addComment(request, officer, comment);
        }
        
        VerificationRequest saved = verificationRequestRepository.save(request);
        log.info("Second approval completed. Verification ID: {} is now APPROVED", request.getId());
        
        // Audit and notifications
        auditLogService.logAction(saved, "SECOND_APPROVAL", officer,
                "Second approval by " + officer.getName() + ". Verification completed.",
                previousStatus, saved.getStatus().name());
        notificationService.notifyStatusChange(request.getCustomer(), request.getId(), "APPROVED");
        
        eventProducer.publishEvent(
            String.valueOf(request.getCustomer().getId()), 
            VerificationStatus.APPROVED.name(), 
            String.format("Verification %d fully approved by officer %s. First approved by %s, second approved by %s. Status changed from %s to %s", 
                request.getId(), officer.getName(), 
                request.getFirstApprovedBy().getName(), officer.getName(), 
                previousStatus, VerificationStatus.APPROVED.name()),
            KycConstants.KAFKA_TOPIC
        );
        
        return CompletableFuture.completedFuture(saved);
    }
    
    /**
     * Executes rejection.
     */
    private CompletableFuture<VerificationRequest> executeRejection(
            VerificationRequest request, User officer, String comment) {
        
        String previousStatus = request.getStatus().name();
        request.setStatus(VerificationStatus.REJECTED);
        request.setRejectionReason(comment);
        
        addComment(request, officer, "REJECTED: " + comment);
        
        VerificationRequest saved = verificationRequestRepository.save(request);
        log.info("Verification ID: {} has been REJECTED", request.getId());
        
        // Audit and notifications
        auditLogService.logAction(saved, "REJECTION", officer,
                "Rejected by " + officer.getName() + ". Reason: " + comment,
                previousStatus, saved.getStatus().name());
        notificationService.notifyStatusChange(request.getCustomer(), request.getId(), "REJECTED");
        
        eventProducer.publishEvent(
            String.valueOf(request.getCustomer().getId()), 
            VerificationStatus.REJECTED.name(), 
            String.format("Verification %d rejected by officer %s. Reason: %s. Status changed from %s to %s", 
                request.getId(), officer.getName(), comment, previousStatus, VerificationStatus.REJECTED.name()),
            KycConstants.KAFKA_TOPIC
        );
        
        return CompletableFuture.completedFuture(saved);
    }
    
    /**
     * Executes resubmission request.
     */
    private CompletableFuture<VerificationRequest> executeResubmissionRequest(
            VerificationRequest request, User officer, String comment) {
        
        // BUSINESS RULE: Resubmission limit check
        validateResubmissionLimit(request);
        
        String previousStatus = request.getStatus().name();
        request.setStatus(VerificationStatus.RESUBMIT);
        request.setResubmissionCount(request.getResubmissionCount() + 1);
        
        // Reset approvals
        request.setFirstApprovedBy(null);
        request.setFirstApprovalDate(null);
        request.setSecondApprovedBy(null);
        request.setSecondApprovalDate(null);
        
        addComment(request, officer, "RESUBMIT REQUESTED: " + comment);
        
        VerificationRequest saved = verificationRequestRepository.save(request);
        log.info("Resubmission requested for verification ID: {}. Count: {}", 
                request.getId(), request.getResubmissionCount());
        
        // Audit and notifications
        auditLogService.logAction(saved, "RESUBMIT_REQUEST", officer,
                "Resubmission requested by " + officer.getName() + ". Reason: " + comment,
                previousStatus, saved.getStatus().name());
        notificationService.notifyStatusChange(request.getCustomer(), request.getId(),
                "RESUBMIT - Please provide additional documents");
        
        eventProducer.publishEvent(
            String.valueOf(request.getCustomer().getId()), 
            VerificationStatus.RESUBMIT.name(), 
            String.format("Verification %d resubmission requested by officer %s. Count: %d/%d. Reason: %s. Status changed from %s to %s", 
                request.getId(), officer.getName(), request.getResubmissionCount(), KycConstants.MAX_RESUBMISSIONS_PER_VERIFICATION,
                comment, previousStatus, VerificationStatus.RESUBMIT.name()),
            KycConstants.KAFKA_TOPIC
        );
        
        return CompletableFuture.completedFuture(saved);
    }
    
    /**
     * Helper to validate officer role.
     */
    private void validateOfficerRole(User officer, Long officerId) {
        if (officer.getRole() != Role.VERIFICATION_OFFICER && officer.getRole() != Role.ADMIN) {
            throw new AuthorizationException(String.format(
                "User ID %d (role: %s) is not authorized to perform verification actions. " +
                "Only VERIFICATION_OFFICER and ADMIN roles can perform actions.",
                officerId, officer.getRole()));
        }
    }
    
    /**
     * Helper to validate officer is assigned to verification.
     */
    private void validateOfficerAssignment(Long verificationId, Long officerId) {
        if (!verificationRequestRepository.isOfficerAssigned(verificationId, officerId)) {
            throw new AuthorizationException(String.format(
                "Officer ID %d is not assigned to verification request ID %d. " +
                "Only assigned officers can perform actions.",
                officerId, verificationId));
        }
    }
    
    /**
     * Helper to notify pending second approval.
     */
    private void notifyPendingSecondApproval(VerificationRequest request, User firstApprover) {
        User secondOfficer = request.getSecondOfficer();
        if (secondOfficer != null && !secondOfficer.getId().equals(firstApprover.getId())) {
            notificationService.notifyPendingApproval(secondOfficer, request.getId());
        } else {
            User firstOfficer = request.getFirstOfficer();
            if (firstOfficer != null && !firstOfficer.getId().equals(firstApprover.getId())) {
                notificationService.notifyPendingApproval(firstOfficer, request.getId());
            }
        }
    }
    
    // =====================================================
    // LEGACY METHODS (Backward Compatibility)
    // =====================================================

    @Override
    @Async
    public CompletableFuture<VerificationRequest> firstApproval(ApprovalRequestDTO dto, Long officerId) {
        log.info("Processing first approval for verification ID: {} by officer ID: {}", dto.getVerificationId(), officerId);
        
        VerificationRequest request = verificationRequestRepository.findById(dto.getVerificationId())
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification request not found with ID: %d. Please verify the verification request exists.", dto.getVerificationId())));
        
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification Officer not found with ID: %d. Please verify the officer ID exists in the system.", officerId)));
        
        // Validate officer role
        if (officer.getRole() != Role.VERIFICATION_OFFICER && officer.getRole() != Role.ADMIN) {
            throw new AuthorizationException(String.format(
                "User ID %d (role: %s) is not authorized to approve verification requests. Only VERIFICATION_OFFICER and ADMIN roles can approve requests.",
                officerId, officer.getRole()));
        }
        
        // MAKER-CHECKER RULE MC-2: Officer must be assigned to this verification
        if (!verificationRequestRepository.isOfficerAssigned(dto.getVerificationId(), officerId)) {
            throw new AuthorizationException(String.format(
                "Officer ID %d is not assigned to verification request ID %d. Only assigned officers can perform first approval.",
                officerId, dto.getVerificationId()));
        }
        
        // MAKER-CHECKER RULE MC-3: Status must be IN_REVIEW for first approval
        if (request.getStatus() != VerificationStatus.IN_REVIEW) {
            throw new ConflictException(String.format(
                "First approval requires status 'IN_REVIEW' but current status is '%s'. Please verify the request is ready for first approval.",
                request.getStatus()));
        }
        
        // MAKER-CHECKER RULE MC-4: Officer cannot approve twice
        if (verificationRequestRepository.hasOfficerAlreadyReviewed(dto.getVerificationId(), officerId)) {
            throw new ConflictException(String.format(
                "Officer ID %d has already reviewed verification request ID %d. Maker-Checker rule requires different officers for first and second approval.",
                officerId, dto.getVerificationId()));
        }
        
        String previousStatus = request.getStatus().name();
        request.setFirstApprovedBy(officer);
        request.setFirstApprovalDate(LocalDateTime.now());
        request.setStatus(VerificationStatus.FIRST_APPROVED);
        
        // Add comment if provided
        if (dto.getComment() != null && !dto.getComment().trim().isEmpty()) {
            addComment(request, officer, dto.getComment());
        }
        
        VerificationRequest updatedRequest = verificationRequestRepository.save(request);
        log.info("First approval completed for verification ID: {}", dto.getVerificationId());
        
        // Log audit
        auditLogService.logAction(updatedRequest, "FIRST_APPROVAL", officer,
                "First approval by " + officer.getName(), previousStatus, VerificationStatus.FIRST_APPROVED.name());
        
        // Notify second officer for pending approval
        User secondOfficer = request.getSecondOfficer();
        if (secondOfficer != null && !secondOfficer.getId().equals(officerId)) {
            notificationService.notifyPendingApproval(secondOfficer, dto.getVerificationId());
        } else {
            // If first approval was by second officer, notify first officer
            User firstOfficer = request.getFirstOfficer();
            if (firstOfficer != null && !firstOfficer.getId().equals(officerId)) {
                notificationService.notifyPendingApproval(firstOfficer, dto.getVerificationId());
            }
        }
        
        return CompletableFuture.completedFuture(updatedRequest);
    }
    
    @Override
    @Async
    public CompletableFuture<VerificationRequest> secondApproval(ApprovalRequestDTO dto, Long officerId) {
        log.info("Processing second approval for verification ID: {} by officer ID: {}", dto.getVerificationId(), officerId);
        
        VerificationRequest request = verificationRequestRepository.findById(dto.getVerificationId())
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification request not found with ID: %d. Please verify the verification request exists.", dto.getVerificationId())));
        
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification Officer not found with ID: %d. Please verify the officer ID exists in the system.", officerId)));
        
        // Validate officer role
        if (officer.getRole() != Role.VERIFICATION_OFFICER && officer.getRole() != Role.ADMIN) {
            throw new AuthorizationException(String.format(
                "User ID %d (role: %s) is not authorized to approve verification requests. Only VERIFICATION_OFFICER and ADMIN roles can approve requests.",
                officerId, officer.getRole()));
        }
        
        // MAKER-CHECKER RULE MC-2: Officer must be assigned to this verification
        if (!verificationRequestRepository.isOfficerAssigned(dto.getVerificationId(), officerId)) {
            throw new AuthorizationException(String.format(
                "Officer ID %d is not assigned to verification request ID %d. Only assigned officers can perform second approval.",
                officerId, dto.getVerificationId()));
        }
        
        // MAKER-CHECKER RULE MC-5: Status must be FIRST_APPROVED for second approval
        if (request.getStatus() != VerificationStatus.FIRST_APPROVED) {
            throw new ConflictException(String.format(
                "Second approval requires status 'FIRST_APPROVED' but current status is '%s'. Please ensure first approval is completed before second approval.",
                request.getStatus()));
        }
        
        // MAKER-CHECKER RULE MC-6: Same officer cannot do both approvals
        if (request.getFirstApprovedBy() != null && request.getFirstApprovedBy().getId().equals(officerId)) {
            throw new ConflictException(String.format(
                "Officer ID %d performed the first approval and cannot perform second approval. Maker-Checker rule requires two different officers (first approved by ID: %d).",
                officerId, request.getFirstApprovedBy().getId()));
        }
        
        String previousStatus = request.getStatus().name();
        request.setSecondApprovedBy(officer);
        request.setSecondApprovalDate(LocalDateTime.now());
        request.setStatus(VerificationStatus.APPROVED);
        
        // Add comment if provided
        if (dto.getComment() != null && !dto.getComment().trim().isEmpty()) {
            addComment(request, officer, dto.getComment());
        }
        
        VerificationRequest updatedRequest = verificationRequestRepository.save(request);
        log.info("Second approval completed for verification ID: {}. Request is now APPROVED.", dto.getVerificationId());
        
        // Log audit
        auditLogService.logAction(updatedRequest, "SECOND_APPROVAL", officer,
                "Second approval by " + officer.getName() + ". Verification completed.", 
                previousStatus, VerificationStatus.APPROVED.name());
        
        // Notify customer about approval
        notificationService.notifyStatusChange(request.getCustomer(), dto.getVerificationId(), "APPROVED");
        
        return CompletableFuture.completedFuture(updatedRequest);
    }
    
    @Override
    @Async
    public CompletableFuture<VerificationRequest> rejectVerification(ApprovalRequestDTO dto, Long officerId) {
        log.info("Processing rejection for verification ID: {} by officer ID: {}", dto.getVerificationId(), officerId);
        
        VerificationRequest request = verificationRequestRepository.findById(dto.getVerificationId())
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification request not found with ID: %d. Please verify the verification request exists.", dto.getVerificationId())));
        
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification Officer not found with ID: %d. Please verify the officer ID exists in the system.", officerId)));
        
        // Validate officer role
        if (officer.getRole() != Role.VERIFICATION_OFFICER && officer.getRole() != Role.ADMIN) {
            throw new AuthorizationException(String.format(
                "User ID %d (role: %s) is not authorized to reject verification requests. Only VERIFICATION_OFFICER and ADMIN roles can reject requests.",
                officerId, officer.getRole()));
        }
        
        // MAKER-CHECKER RULE MC-2: Officer must be assigned to this verification
        if (!verificationRequestRepository.isOfficerAssigned(dto.getVerificationId(), officerId)) {
            throw new AuthorizationException(String.format(
                "Officer ID %d is not assigned to verification request ID %d. Only assigned officers can reject verification requests.",
                officerId, dto.getVerificationId()));
        }
        
        // Can reject from IN_REVIEW or FIRST_APPROVED status
        if (request.getStatus() != VerificationStatus.IN_REVIEW && request.getStatus() != VerificationStatus.FIRST_APPROVED) {
            throw new ConflictException(String.format(
                "Cannot reject verification with status '%s'. Rejection is only allowed from 'IN_REVIEW' or 'FIRST_APPROVED' status.",
                request.getStatus()));
        }
        
        // Rejection comment is mandatory
        if (dto.getComment() == null || dto.getComment().trim().isEmpty()) {
            throw new ValidationException("Rejection reason (comment) is mandatory. Please provide a reason for rejecting this verification request.");
        }
        
        String previousStatus = request.getStatus().name();
        request.setStatus(VerificationStatus.REJECTED);
        request.setRejectionReason(dto.getComment());
        
        // Add comment
        addComment(request, officer, "REJECTED: " + dto.getComment());
        
        VerificationRequest updatedRequest = verificationRequestRepository.save(request);
        log.info("Verification ID: {} has been REJECTED", dto.getVerificationId());
        
        // Log audit
        auditLogService.logAction(updatedRequest, "REJECTION", officer,
                "Rejected by " + officer.getName() + ". Reason: " + dto.getComment(),
                previousStatus, VerificationStatus.REJECTED.name());
        
        // Notify customer about rejection
        notificationService.notifyStatusChange(request.getCustomer(), dto.getVerificationId(), "REJECTED");
        
        return CompletableFuture.completedFuture(updatedRequest);
    }
    
    @Override
    @Async
    public CompletableFuture<VerificationRequest> requestResubmission(ApprovalRequestDTO dto, Long officerId) {
        log.info("Requesting resubmission for verification ID: {} by officer ID: {}", dto.getVerificationId(), officerId);
        
        VerificationRequest request = verificationRequestRepository.findById(dto.getVerificationId())
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification request not found with ID: %d. Please verify the verification request exists.", dto.getVerificationId())));
        
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification Officer not found with ID: %d. Please verify the officer ID exists in the system.", officerId)));
        
        // Validate officer role
        if (officer.getRole() != Role.VERIFICATION_OFFICER && officer.getRole() != Role.ADMIN) {
            throw new AuthorizationException(String.format(
                "User ID %d (role: %s) is not authorized to request resubmission. Only VERIFICATION_OFFICER and ADMIN roles can request resubmission.",
                officerId, officer.getRole()));
        }
        
        // MAKER-CHECKER RULE MC-2: Officer must be assigned to this verification
        if (!verificationRequestRepository.isOfficerAssigned(dto.getVerificationId(), officerId)) {
            throw new AuthorizationException(String.format(
                "Officer ID %d is not assigned to verification request ID %d. Only assigned officers can request resubmission.",
                officerId, dto.getVerificationId()));
        }
        
        // Can request resubmission from IN_REVIEW or FIRST_APPROVED status
        if (request.getStatus() != VerificationStatus.IN_REVIEW && request.getStatus() != VerificationStatus.FIRST_APPROVED) {
            throw new ConflictException(String.format(
                "Cannot request resubmission with status '%s'. Resubmission can only be requested from 'IN_REVIEW' or 'FIRST_APPROVED' status.",
                request.getStatus()));
        }
        
        // Resubmission reason is mandatory
        if (dto.getComment() == null || dto.getComment().trim().isEmpty()) {
            throw new ValidationException("Resubmission reason (comment) is mandatory. Please specify what documents or information are needed.");
        }
        
        // BUSINESS RULE BR-2: Resubmission Limit (5 per verification)
        validateResubmissionLimit(request);
        
        String previousStatus = request.getStatus().name();
        request.setStatus(VerificationStatus.RESUBMIT);
        
        // Increment resubmission count
        request.setResubmissionCount(request.getResubmissionCount() + 1);
        log.info("Resubmission count for verification ID {} incremented to {}", 
                dto.getVerificationId(), request.getResubmissionCount());
        
        // Reset approvals if any
        request.setFirstApprovedBy(null);
        request.setFirstApprovalDate(null);
        request.setSecondApprovedBy(null);
        request.setSecondApprovalDate(null);
        
        // Add comment
        addComment(request, officer, "RESUBMIT REQUESTED: " + dto.getComment());
        
        VerificationRequest updatedRequest = verificationRequestRepository.save(request);
        log.info("Resubmission requested for verification ID: {}", dto.getVerificationId());
        
        // Log audit
        auditLogService.logAction(updatedRequest, "RESUBMIT_REQUEST", officer,
                "Resubmission requested by " + officer.getName() + ". Reason: " + dto.getComment(),
                previousStatus, VerificationStatus.RESUBMIT.name());
        
        // Notify customer about resubmission request
        notificationService.notifyStatusChange(request.getCustomer(), dto.getVerificationId(), 
                "RESUBMIT - Please provide additional documents");
        
        return CompletableFuture.completedFuture(updatedRequest);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<VerificationRequest> getVerificationById(Long verificationId) {
        log.debug("Fetching verification by ID: {}", verificationId);
        VerificationRequest request = verificationRequestRepository.findById(verificationId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification request not found with ID: %d. Please verify the verification request exists.", verificationId)));
        return CompletableFuture.completedFuture(request);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<ApprovalChainDTO> getApprovalChain(Long verificationId) {
        log.debug("Fetching approval chain for verification ID: {}", verificationId);
        
        VerificationRequest request = verificationRequestRepository.findById(verificationId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification request not found with ID: %d. Please verify the verification request exists.", verificationId)));
        
        ApprovalChainDTO dto = ApprovalChainDTO.builder()
                .verificationId(verificationId)
                .customerId(request.getCustomer().getId())
                .customerName(request.getCustomer().getName())
                .status(request.getStatus().name())
                .createdAt(request.getCreatedAt())
                .build();
        
        if (request.getFirstOfficer() != null) {
            dto.setFirstOfficerId(request.getFirstOfficer().getId());
            dto.setFirstOfficerName(request.getFirstOfficer().getName());
        }
        
        if (request.getSecondOfficer() != null) {
            dto.setSecondOfficerId(request.getSecondOfficer().getId());
            dto.setSecondOfficerName(request.getSecondOfficer().getName());
        }
        
        if (request.getFirstApprovedBy() != null) {
            dto.setFirstApprovedById(request.getFirstApprovedBy().getId());
            dto.setFirstApprovedByName(request.getFirstApprovedBy().getName());
            dto.setFirstApprovalDate(request.getFirstApprovalDate());
        }
        
        if (request.getSecondApprovedBy() != null) {
            dto.setSecondApprovedById(request.getSecondApprovedBy().getId());
            dto.setSecondApprovedByName(request.getSecondApprovedBy().getName());
            dto.setSecondApprovalDate(request.getSecondApprovalDate());
        }
        
        dto.setRejectionReason(request.getRejectionReason());
        
        return CompletableFuture.completedFuture(dto);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<VerificationRequest>> getVerificationsByCustomer(Long customerId) {
        log.debug("Fetching verifications for customer ID: {}", customerId);
        List<VerificationRequest> requests = verificationRequestRepository.findByCustomerId(customerId);
        return CompletableFuture.completedFuture(requests);
    }
    
    @Override
    @Async
    @Transactional(readOnly = true)
    public CompletableFuture<List<VerificationRequest>> getAllVerifications() {
        log.debug("Fetching all verifications");
        List<VerificationRequest> requests = verificationRequestRepository.findAll();
        return CompletableFuture.completedFuture(requests);
    }
    
    // Helper methods
    
    private User validateOfficer(Long officerId) {
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException(String.format(
                    "Verification Officer not found with ID: %d. Please verify the officer ID exists in the system.", officerId)));
        
        if (officer.getRole() != Role.VERIFICATION_OFFICER && officer.getRole() != Role.ADMIN) {
            throw new ValidationException(String.format(
                "User ID %d (role: %s) cannot be assigned as verification officer. Only VERIFICATION_OFFICER and ADMIN roles can perform verifications.",
                officerId, officer.getRole()));
        }
        
        return officer;
    }
    
    private void addComment(VerificationRequest request, User commentedBy, String commentText) {
        VerificationComment comment = VerificationComment.builder()
                .verificationRequest(request)
                .commentedBy(commentedBy)
                .commentText(commentText)
                .build();
        verificationCommentRepository.save(comment);
    }
    
    // =====================================================
    // BUSINESS RULE VALIDATION METHODS
    // =====================================================
    
    /**
     * BUSINESS RULE BR-1: Yearly KYC Request Limit
     * 
     * A customer can be asked to submit KYC at most 4 times per calendar year.
     * Once the limit is reached, no officer can initiate a new KYC request for
     * that customer until the next calendar year.
     * 
     * This is a HARD BLOCK - no workarounds allowed.
     * 
     * @param customerId The customer ID to check
     * @throws YearlyKycLimitExceededException if limit is exceeded
     */
    private void validateYearlyKycLimit(Long customerId) {
        int currentYear = Year.now().getValue();
        LocalDateTime yearStart = LocalDateTime.of(currentYear, 1, 1, 0, 0, 0);
        LocalDateTime yearEnd = LocalDateTime.of(currentYear, 12, 31, 23, 59, 59);
        
        long kycCountThisYear = verificationRequestRepository.countByCustomerIdAndCreatedAtBetween(
                customerId, yearStart, yearEnd);
        
        log.debug("Customer ID {} has {} KYC requests in year {} (limit: {})", 
                customerId, kycCountThisYear, currentYear, KycConstants.MAX_YEARLY_KYC_REQUESTS);
        
        if (kycCountThisYear >= KycConstants.MAX_YEARLY_KYC_REQUESTS) {
            log.warn("Customer ID {} has reached yearly KYC limit ({}/{}) for year {}", 
                    customerId, kycCountThisYear, KycConstants.MAX_YEARLY_KYC_REQUESTS, currentYear);
            throw new YearlyKycLimitExceededException(customerId, (int) kycCountThisYear, currentYear);
        }
    }
    
    private void validateResubmissionLimit(VerificationRequest request) {
        int currentResubmissions = request.getResubmissionCount() != null ? request.getResubmissionCount() : 0;
        
        log.debug("Verification ID {} has {} resubmissions (limit: {})", 
                request.getId(), currentResubmissions, KycConstants.MAX_RESUBMISSIONS_PER_VERIFICATION);
        
        if (currentResubmissions >= KycConstants.MAX_RESUBMISSIONS_PER_VERIFICATION) {
            log.warn("Verification ID {} has reached resubmission limit ({}/{})", 
                    request.getId(), currentResubmissions, KycConstants.MAX_RESUBMISSIONS_PER_VERIFICATION);
            throw new ResubmissionLimitExceededException(request.getId(), currentResubmissions);
        }
    }
}
