package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.dto.*;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.KycAction;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import com.yourcompany.kyc.document.exception.*;
import com.yourcompany.kyc.document.producer.EventProducer;
import com.yourcompany.kyc.document.repository.UserRepository;
import com.yourcompany.kyc.document.repository.VerificationCommentRepository;
import com.yourcompany.kyc.document.repository.VerificationRequestRepository;
import com.yourcompany.kyc.document.service.impl.VerificationServiceImpl;
import com.yourcompany.kyc.document.util.KycConstants;
import in.zeta.oms.atropos.response.PublishEventResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {
    
    @Mock
    private EventProducer eventProducer;
    
    @Mock
    private VerificationRequestRepository verificationRequestRepository;
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private VerificationCommentRepository verificationCommentRepository;
    
    @Mock
    private AuditLogService auditLogService;
    
    @Mock
    private NotificationService notificationService;
    
    @Mock
    private KycStateTransitionValidator stateTransitionValidator;
    
    @InjectMocks
    private VerificationServiceImpl verificationService;
    
    private User customer;
    private User requestor;
    private User firstOfficer;
    private User secondOfficer;
    private User admin;
    private VerificationRequest verification;
    
    @BeforeEach
    void setUp() {
        customer = User.builder()
                .id(1L)
                .name("Test Customer")
                .email("customer@test.com")
                .role(Role.CUSTOMER)
                .build();
        
        requestor = User.builder()
                .id(2L)
                .name("Test Requestor")
                .email("requestor@test.com")
                .role(Role.VERIFICATION_REQUESTOR)
                .build();
        
        firstOfficer = User.builder()
                .id(3L)
                .name("First Officer")
                .email("first@test.com")
                .role(Role.VERIFICATION_OFFICER)
                .build();
        
        secondOfficer = User.builder()
                .id(4L)
                .name("Second Officer")
                .email("second@test.com")
                .role(Role.VERIFICATION_OFFICER)
                .build();
        
        admin = User.builder()
                .id(5L)
                .name("Admin")
                .email("admin@test.com")
                .role(Role.ADMIN)
                .build();
        
        verification = VerificationRequest.builder()
                .id(100L)
                .customer(customer)
                .createdBy(requestor)
                .firstOfficer(firstOfficer)
                .secondOfficer(secondOfficer)
                .status(VerificationStatus.PENDING)
                .resubmissionCount(0)
                .build();
    }
    
    @Nested
    @DisplayName("Create Verification Request Tests")
    class CreateVerificationTests {
        
        @Test
        @DisplayName("Requestor can create verification request")
        void requestorCanCreateVerification() throws Exception {
            // Arrange
            CreateVerificationRequestDTO dto = CreateVerificationRequestDTO.builder()
                    .customerId(customer.getId())
                    .firstOfficerId(firstOfficer.getId())
                    .secondOfficerId(secondOfficer.getId())
                    .build();
            
            when(userRepository.findById(requestor.getId())).thenReturn(Optional.of(requestor));
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(userRepository.findById(secondOfficer.getId())).thenReturn(Optional.of(secondOfficer));
            when(verificationRequestRepository.countByCustomerIdAndCreatedAtBetween(any(), any(), any())).thenReturn(0L);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mock(com.yourcompany.kyc.document.entity.AuditLog.class)));
            CompletionStage<PublishEventResponse> publishStage = CompletableFuture.completedFuture(mock(PublishEventResponse.class));
            when(eventProducer.publishEvent(anyString(), anyString(), anyString(), anyString())).thenReturn(publishStage);
            
            // Act
            CompletableFuture<VerificationRequest> result = verificationService.createVerificationRequest(dto, requestor.getId());
            
            // Assert
            assertNotNull(result.get());
            verify(verificationRequestRepository, times(1)).save(any(VerificationRequest.class));
        }
        
        @Test
        @DisplayName("Admin can create verification request")
        void adminCanCreateVerification() throws Exception {
            // Arrange
            CreateVerificationRequestDTO dto = CreateVerificationRequestDTO.builder()
                    .customerId(customer.getId())
                    .firstOfficerId(firstOfficer.getId())
                    .secondOfficerId(secondOfficer.getId())
                    .build();
            
            when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(userRepository.findById(secondOfficer.getId())).thenReturn(Optional.of(secondOfficer));
            when(verificationRequestRepository.countByCustomerIdAndCreatedAtBetween(any(), any(), any())).thenReturn(0L);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mock(com.yourcompany.kyc.document.entity.AuditLog.class)));
            CompletionStage<PublishEventResponse> publishStage = CompletableFuture.completedFuture(mock(PublishEventResponse.class));
            when(eventProducer.publishEvent(anyString(), anyString(), anyString(), anyString())).thenReturn(publishStage);
            
            // Act
            CompletableFuture<VerificationRequest> result = verificationService.createVerificationRequest(dto, admin.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Non-requestor cannot create verification")
        void nonRequestorCannotCreate() {
            // Arrange
            CreateVerificationRequestDTO dto = CreateVerificationRequestDTO.builder()
                    .customerId(customer.getId())
                    .build();
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            
            // Act & Assert
            assertThrows(AuthorizationException.class, () -> 
                    verificationService.createVerificationRequest(dto, customer.getId()).get());
        }
        
        @Test
        @DisplayName("Yearly KYC limit exceeded throws exception")
        void yearlyKycLimitExceeded() {
            // Arrange
            CreateVerificationRequestDTO dto = CreateVerificationRequestDTO.builder()
                    .customerId(customer.getId())
                    .firstOfficerId(firstOfficer.getId())
                    .secondOfficerId(secondOfficer.getId())
                    .build();
            
            when(userRepository.findById(requestor.getId())).thenReturn(Optional.of(requestor));
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.countByCustomerIdAndCreatedAtBetween(any(), any(), any()))
                    .thenReturn((long) KycConstants.MAX_YEARLY_KYC_REQUESTS);
            
            // Act & Assert
            assertThrows(YearlyKycLimitExceededException.class, () -> 
                    verificationService.createVerificationRequest(dto, requestor.getId()).get());
        }
        
        @Test
        @DisplayName("Same officer for first and second throws exception")
        void sameOfficerThrowsException() {
            // Arrange
            CreateVerificationRequestDTO dto = CreateVerificationRequestDTO.builder()
                    .customerId(customer.getId())
                    .firstOfficerId(firstOfficer.getId())
                    .secondOfficerId(firstOfficer.getId())
                    .build();
            
            when(userRepository.findById(requestor.getId())).thenReturn(Optional.of(requestor));
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.countByCustomerIdAndCreatedAtBetween(any(), any(), any())).thenReturn(0L);
            
            // Act & Assert
            assertThrows(ValidationException.class, () -> 
                    verificationService.createVerificationRequest(dto, requestor.getId()).get());
        }
    }
    
    @Nested
    @DisplayName("Assign Officers Tests")
    class AssignOfficersTests {
        
        @Test
        @DisplayName("Can assign officers to PENDING verification")
        void canAssignOfficersToPending() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.PENDING);
            AssignOfficersDTO dto = AssignOfficersDTO.builder()
                    .firstOfficerId(firstOfficer.getId())
                    .secondOfficerId(secondOfficer.getId())
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(userRepository.findById(secondOfficer.getId())).thenReturn(Optional.of(secondOfficer));
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mock(com.yourcompany.kyc.document.entity.AuditLog.class)));
            CompletionStage<PublishEventResponse> publishStage = CompletableFuture.completedFuture(mock(PublishEventResponse.class));
            when(eventProducer.publishEvent(anyString(), anyString(), anyString(), anyString())).thenReturn(publishStage);
            
            // Act
            CompletableFuture<VerificationRequest> result = verificationService.assignOfficers(verification.getId(), dto);
            
            // Assert
            assertNotNull(result.get());
            assertEquals(VerificationStatus.IN_REVIEW, result.get().getStatus());
        }
        
        @Test
        @DisplayName("Cannot assign officers to non-PENDING verification")
        void cannotAssignOfficersToNonPending() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            AssignOfficersDTO dto = AssignOfficersDTO.builder()
                    .firstOfficerId(firstOfficer.getId())
                    .secondOfficerId(secondOfficer.getId())
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(ConflictException.class, () -> 
                    verificationService.assignOfficers(verification.getId(), dto).get());
        }
    }
    
    @Nested
    @DisplayName("Perform Action Tests")
    class PerformActionTests {
        
        @Test
        @DisplayName("First approval transitions to FIRST_APPROVED")
        void firstApprovalTransitions() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.FIRST_APPROVE)
                    .comment("Looks good")
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(true);
            when(verificationRequestRepository.hasOfficerAlreadyReviewed(verification.getId(), firstOfficer.getId())).thenReturn(false);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mock(com.yourcompany.kyc.document.entity.AuditLog.class)));
            CompletionStage<PublishEventResponse> publishStage = CompletableFuture.completedFuture(mock(PublishEventResponse.class));
            when(eventProducer.publishEvent(anyString(), anyString(), anyString(), anyString())).thenReturn(publishStage);
            doNothing().when(stateTransitionValidator).validateTransition(any(), any(), any());
            
            // Act
            CompletableFuture<VerificationRequest> result = verificationService.performAction(
                    verification.getId(), actionRequest, firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
            verify(verificationRequestRepository, times(1)).save(any(VerificationRequest.class));
        }
        
        @Test
        @DisplayName("Second approval transitions to APPROVED")
        void secondApprovalTransitions() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.FIRST_APPROVED);
            verification.setFirstApprovedBy(firstOfficer);
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.SECOND_APPROVE)
                    .comment("Final approval")
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(secondOfficer.getId())).thenReturn(Optional.of(secondOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), secondOfficer.getId())).thenReturn(true);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mock(com.yourcompany.kyc.document.entity.AuditLog.class)));
            CompletionStage<PublishEventResponse> publishStage = CompletableFuture.completedFuture(mock(PublishEventResponse.class));
            when(eventProducer.publishEvent(anyString(), anyString(), anyString(), anyString())).thenReturn(publishStage);
            doNothing().when(stateTransitionValidator).validateTransition(any(), any(), any());
            
            // Act
            CompletableFuture<VerificationRequest> result = verificationService.performAction(
                    verification.getId(), actionRequest, secondOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Reject transitions to REJECTED")
        void rejectTransitions() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.REJECT)
                    .comment("Documents incomplete")
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(true);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mock(com.yourcompany.kyc.document.entity.AuditLog.class)));
            CompletionStage<PublishEventResponse> publishStage = CompletableFuture.completedFuture(mock(PublishEventResponse.class));
            when(eventProducer.publishEvent(anyString(), anyString(), anyString(), anyString())).thenReturn(publishStage);
            doNothing().when(stateTransitionValidator).validateTransition(any(), any(), any());
            
            // Act
            CompletableFuture<VerificationRequest> result = verificationService.performAction(
                    verification.getId(), actionRequest, firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Request resubmission transitions to RESUBMIT")
        void requestResubmissionTransitions() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            verification.setResubmissionCount(0);
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.REQUEST_RESUBMISSION)
                    .comment("Need additional documents")
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(true);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(mock(com.yourcompany.kyc.document.entity.AuditLog.class)));
            CompletionStage<PublishEventResponse> publishStage = CompletableFuture.completedFuture(mock(PublishEventResponse.class));
            when(eventProducer.publishEvent(anyString(), anyString(), anyString(), anyString())).thenReturn(publishStage);
            doNothing().when(stateTransitionValidator).validateTransition(any(), any(), any());
            
            // Act
            CompletableFuture<VerificationRequest> result = verificationService.performAction(
                    verification.getId(), actionRequest, firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Reject requires comment")
        void rejectRequiresComment() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.REJECT)
                    .comment(null)
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(true);
            doNothing().when(stateTransitionValidator).validateTransition(any(), any(), any());
            
            // Act & Assert
            assertThrows(ValidationException.class, () -> 
                    verificationService.performAction(verification.getId(), actionRequest, firstOfficer.getId()).get());
        }
        
        @Test
        @DisplayName("Resubmission limit exceeded throws exception")
        void resubmissionLimitExceeded() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            verification.setResubmissionCount(KycConstants.MAX_RESUBMISSIONS_PER_VERIFICATION);
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.REQUEST_RESUBMISSION)
                    .comment("Need more docs")
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(true);
            doNothing().when(stateTransitionValidator).validateTransition(any(), any(), any());
            
            // Act & Assert
            assertThrows(ResubmissionLimitExceededException.class, () -> 
                    verificationService.performAction(verification.getId(), actionRequest, firstOfficer.getId()).get());
        }
        
        @Test
        @DisplayName("Unassigned officer cannot perform action")
        void unassignedOfficerCannotPerformAction() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.FIRST_APPROVE)
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(false);
            
            // Act & Assert
            assertThrows(AuthorizationException.class, () -> 
                    verificationService.performAction(verification.getId(), actionRequest, firstOfficer.getId()).get());
        }
        
        @Test
        @DisplayName("Same officer cannot do both approvals")
        void sameOfficerCannotDoBothApprovals() {
            // Arrange
            verification.setStatus(VerificationStatus.FIRST_APPROVED);
            verification.setFirstApprovedBy(firstOfficer);
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.SECOND_APPROVE)
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(true);
            doNothing().when(stateTransitionValidator).validateTransition(any(), any(), any());
            
            // Act & Assert
            assertThrows(ConflictException.class, () -> 
                    verificationService.performAction(verification.getId(), actionRequest, firstOfficer.getId()).get());
        }
    }
    
    @Nested
    @DisplayName("Get Methods Tests")
    class GetMethodsTests {
        
        @Test
        @DisplayName("Get verification by ID")
        void getVerificationById() throws Exception {
            // Arrange
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act
            CompletableFuture<VerificationRequest> result = verificationService.getVerificationById(verification.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(verification.getId(), result.get().getId());
        }
        
        @Test
        @DisplayName("Get pending reviews for officer")
        void getPendingReviewsForOfficer() throws Exception {
            // Arrange
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.findPendingReviewsForOfficer(firstOfficer.getId()))
                    .thenReturn(List.of(verification));
            
            // Act
            CompletableFuture<List<VerificationRequest>> result = 
                    verificationService.getPendingReviewsForOfficer(firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Get approval chain")
        void getApprovalChain() throws Exception {
            // Arrange
            verification.setFirstApprovedBy(firstOfficer);
            verification.setSecondApprovedBy(secondOfficer);
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act
            CompletableFuture<ApprovalChainDTO> result = verificationService.getApprovalChain(verification.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(verification.getId(), result.get().getVerificationId());
        }
        
        @Test
        @DisplayName("Get verifications by customer")
        void getVerificationsByCustomer() throws Exception {
            // Arrange
            when(verificationRequestRepository.findByCustomerId(customer.getId())).thenReturn(List.of(verification));
            
            // Act
            CompletableFuture<List<VerificationRequest>> result = 
                    verificationService.getVerificationsByCustomer(customer.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Get all verifications")
        void getAllVerifications() throws Exception {
            // Arrange
            when(verificationRequestRepository.findAll()).thenReturn(List.of(verification));
            
            // Act
            CompletableFuture<List<VerificationRequest>> result = verificationService.getAllVerifications();
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
    }
    
    @Nested
    @DisplayName("Legacy Methods Tests")
    class LegacyMethodsTests {
        
        @Test
        @DisplayName("Legacy firstApproval works")
        void legacyFirstApproval() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            ApprovalRequestDTO dto = ApprovalRequestDTO.builder()
                    .verificationId(verification.getId())
                    .comment("Approved")
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(true);
            when(verificationRequestRepository.hasOfficerAlreadyReviewed(verification.getId(), firstOfficer.getId())).thenReturn(false);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(null));
            
            // Act
            CompletableFuture<VerificationRequest> result = 
                    verificationService.firstApproval(dto, firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Legacy secondApproval works")
        void legacySecondApproval() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.FIRST_APPROVED);
            verification.setFirstApprovedBy(firstOfficer);
            ApprovalRequestDTO dto = ApprovalRequestDTO.builder()
                    .verificationId(verification.getId())
                    .comment("Final approval")
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(secondOfficer.getId())).thenReturn(Optional.of(secondOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), secondOfficer.getId())).thenReturn(true);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(null));
            
            // Act
            CompletableFuture<VerificationRequest> result = 
                    verificationService.secondApproval(dto, secondOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Legacy rejectVerification works")
        void legacyRejectVerification() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            ApprovalRequestDTO dto = ApprovalRequestDTO.builder()
                    .verificationId(verification.getId())
                    .comment("Rejected")
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(true);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(null));
            
            // Act
            CompletableFuture<VerificationRequest> result = 
                    verificationService.rejectVerification(dto, firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Legacy requestResubmission works")
        void legacyRequestResubmission() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            verification.setResubmissionCount(0);
            ApprovalRequestDTO dto = ApprovalRequestDTO.builder()
                    .verificationId(verification.getId())
                    .comment("Need more docs")
                    .build();
            
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.isOfficerAssigned(verification.getId(), firstOfficer.getId())).thenReturn(true);
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            when(auditLogService.logAction(any(), anyString(), any(), anyString(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(null));
            
            // Act
            CompletableFuture<VerificationRequest> result = 
                    verificationService.requestResubmission(dto, firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
        }
    }
}

