package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.VerificationActionRequestDTO;
import com.yourcompany.kyc.document.dto.VerificationRequestResponseDTO;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.KycAction;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import com.yourcompany.kyc.document.mapper.VerificationRequestMapper;
import com.yourcompany.kyc.document.service.KycStateTransitionValidator;
import com.yourcompany.kyc.document.service.VerificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("VerificationController Tests")
class VerificationControllerTest {

    @Mock
    private VerificationService verificationService;

    @Mock
    private KycStateTransitionValidator stateTransitionValidator;

    @Mock
    private VerificationRequestMapper mapper;

    @InjectMocks
    private VerificationController verificationController;

    private VerificationRequest testRequest;
    private VerificationRequestResponseDTO testResponseDTO;
    private User testCustomer;
    private User testOfficer;
    private User testRequestor;

    @BeforeEach
    void setUp() {
        testCustomer = User.builder()
                .id(1L)
                .name("Test Customer")
                .email("customer@example.com")
                .role(Role.CUSTOMER)
                .build();

        testOfficer = User.builder()
                .id(2L)
                .name("Test Officer")
                .email("officer@example.com")
                .role(Role.VERIFICATION_OFFICER)
                .build();

        testRequestor = User.builder()
                .id(3L)
                .name("Test Requestor")
                .email("requestor@example.com")
                .role(Role.VERIFICATION_REQUESTOR)
                .build();

        testRequest = VerificationRequest.builder()
                .id(1L)
                .customer(testCustomer)
                .createdBy(testRequestor)
                .firstOfficer(testOfficer)
                .status(VerificationStatus.IN_REVIEW)
                .resubmissionCount(0)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        testResponseDTO = VerificationRequestResponseDTO.builder()
                .id(1L)
                .customerId(testCustomer.getId())
                .customerName(testCustomer.getName())
                .customerEmail(testCustomer.getEmail())
                .status(VerificationStatus.IN_REVIEW.toString())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("Perform Action Tests")
    class PerformActionTests {

        @Test
        @DisplayName("Should perform FIRST_APPROVE action successfully")
        void shouldPerformFirstApproveActionSuccessfully() throws Exception {
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.FIRST_APPROVE)
                    .comment("Documents verified")
                    .build();

            testRequest.setStatus(VerificationStatus.FIRST_APPROVED);
            testRequest.setFirstApprovedBy(testOfficer);
            testRequest.setFirstApprovalDate(LocalDateTime.now());

            when(verificationService.performAction(anyLong(), any(VerificationActionRequestDTO.class), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(testResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationController.performAction(1L, 2L, actionRequest);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(testResponseDTO, result.get().getBody().getData());
            assertEquals("First approval completed successfully", result.get().getBody().getMessage());
            verify(verificationService, times(1)).performAction(1L, actionRequest, 2L);
            verify(mapper, times(1)).toResponseDTO(testRequest);
        }

        @Test
        @DisplayName("Should perform SECOND_APPROVE action successfully")
        void shouldPerformSecondApproveActionSuccessfully() throws Exception {
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.SECOND_APPROVE)
                    .comment("Final approval")
                    .build();

            testRequest.setStatus(VerificationStatus.APPROVED);
            testRequest.setSecondApprovedBy(testOfficer);
            testRequest.setSecondApprovalDate(LocalDateTime.now());

            when(verificationService.performAction(anyLong(), any(VerificationActionRequestDTO.class), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(testResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationController.performAction(1L, 2L, actionRequest);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals("Second approval completed. Verification APPROVED.", result.get().getBody().getMessage());
            verify(verificationService, times(1)).performAction(1L, actionRequest, 2L);
        }

        @Test
        @DisplayName("Should perform REJECT action successfully")
        void shouldPerformRejectActionSuccessfully() throws Exception {
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.REJECT)
                    .comment("Documents are invalid")
                    .build();

            testRequest.setStatus(VerificationStatus.REJECTED);
            testRequest.setRejectionReason("Documents are invalid");

            when(verificationService.performAction(anyLong(), any(VerificationActionRequestDTO.class), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(testResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationController.performAction(1L, 2L, actionRequest);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals("Verification REJECTED", result.get().getBody().getMessage());
            verify(verificationService, times(1)).performAction(1L, actionRequest, 2L);
        }

        @Test
        @DisplayName("Should perform REQUEST_RESUBMISSION action successfully")
        void shouldPerformRequestResubmissionActionSuccessfully() throws Exception {
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.REQUEST_RESUBMISSION)
                    .comment("Please provide clearer photos")
                    .build();

            testRequest.setStatus(VerificationStatus.RESUBMIT);
            testRequest.setResubmissionCount(1);

            when(verificationService.performAction(anyLong(), any(VerificationActionRequestDTO.class), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(testResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationController.performAction(1L, 2L, actionRequest);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals("Resubmission requested. Customer notified.", result.get().getBody().getMessage());
            verify(verificationService, times(1)).performAction(1L, actionRequest, 2L);
        }

        @Test
        @DisplayName("Should handle invalid action gracefully")
        void shouldHandleInvalidActionGracefully() {
            VerificationActionRequestDTO actionRequest = VerificationActionRequestDTO.builder()
                    .action(KycAction.FIRST_APPROVE)
                    .comment("Test")
                    .build();

            when(verificationService.performAction(anyLong(), any(VerificationActionRequestDTO.class), anyLong()))
                    .thenReturn(CompletableFuture.failedFuture(new IllegalArgumentException("Invalid action")));

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationController.performAction(1L, 2L, actionRequest);

            assertThrows(Exception.class, result::get);
            verify(verificationService, times(1)).performAction(1L, actionRequest, 2L);
        }
    }

    @Nested
    @DisplayName("Get Verification Details Tests")
    class GetVerificationDetailsTests {

        @Test
        @DisplayName("Should get verification details successfully")
        void shouldGetVerificationDetailsSuccessfully() throws Exception {
            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(testResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationController.getVerification(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(testResponseDTO, result.get().getBody().getData());
            assertTrue(result.get().getBody().isSuccess());
            verify(verificationService, times(1)).getVerificationById(1L);
            verify(mapper, times(1)).toResponseDTO(testRequest);
        }

        @Test
        @DisplayName("Should handle verification not found")
        void shouldHandleVerificationNotFound() {
            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Verification not found")));

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationController.getVerification(999L);

            assertThrows(Exception.class, result::get);
            verify(verificationService, times(1)).getVerificationById(999L);
            verify(mapper, never()).toResponseDTO(any());
        }
    }

    @Nested
    @DisplayName("Get Available Actions Tests")
    class GetAvailableActionsTests {

        @Test
        @DisplayName("Should get available actions for IN_REVIEW status")
        void shouldGetAvailableActionsForInReviewStatus() throws Exception {
            testRequest.setStatus(VerificationStatus.IN_REVIEW);
            Set<KycAction> availableActions = Set.of(
                    KycAction.FIRST_APPROVE,
                    KycAction.REJECT,
                    KycAction.REQUEST_RESUBMISSION
            );

            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testRequest));
            when(stateTransitionValidator.getValidActions(VerificationStatus.IN_REVIEW))
                    .thenReturn(availableActions);

            CompletableFuture<ResponseEntity<ApiResponse<Set<KycAction>>>> result =
                    verificationController.getAvailableActions(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(availableActions, result.get().getBody().getData());
            assertTrue(result.get().getBody().getMessage().contains("IN_REVIEW"));
            verify(verificationService, times(1)).getVerificationById(1L);
            verify(stateTransitionValidator, times(1)).getValidActions(VerificationStatus.IN_REVIEW);
        }

        @Test
        @DisplayName("Should get available actions for FIRST_APPROVED status")
        void shouldGetAvailableActionsForFirstApprovedStatus() throws Exception {
            testRequest.setStatus(VerificationStatus.FIRST_APPROVED);
            Set<KycAction> availableActions = Set.of(
                    KycAction.SECOND_APPROVE,
                    KycAction.REJECT,
                    KycAction.REQUEST_RESUBMISSION
            );

            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testRequest));
            when(stateTransitionValidator.getValidActions(VerificationStatus.FIRST_APPROVED))
                    .thenReturn(availableActions);

            CompletableFuture<ResponseEntity<ApiResponse<Set<KycAction>>>> result =
                    verificationController.getAvailableActions(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(availableActions, result.get().getBody().getData());
            assertTrue(result.get().getBody().getMessage().contains("FIRST_APPROVED"));
            verify(verificationService, times(1)).getVerificationById(1L);
            verify(stateTransitionValidator, times(1)).getValidActions(VerificationStatus.FIRST_APPROVED);
        }

        @Test
        @DisplayName("Should return empty set for final status")
        void shouldReturnEmptySetForFinalStatus() throws Exception {
            testRequest.setStatus(VerificationStatus.APPROVED);
            Set<KycAction> availableActions = Set.of();

            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testRequest));
            when(stateTransitionValidator.getValidActions(VerificationStatus.APPROVED))
                    .thenReturn(availableActions);

            CompletableFuture<ResponseEntity<ApiResponse<Set<KycAction>>>> result =
                    verificationController.getAvailableActions(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertTrue(result.get().getBody().getData().isEmpty());
            verify(verificationService, times(1)).getVerificationById(1L);
            verify(stateTransitionValidator, times(1)).getValidActions(VerificationStatus.APPROVED);
        }

        @Test
        @DisplayName("Should handle error when getting available actions")
        void shouldHandleErrorWhenGettingAvailableActions() {
            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Verification not found")));

            CompletableFuture<ResponseEntity<ApiResponse<Set<KycAction>>>> result =
                    verificationController.getAvailableActions(999L);

            assertThrows(Exception.class, result::get);
            verify(verificationService, times(1)).getVerificationById(999L);
            verify(stateTransitionValidator, never()).getValidActions(any());
        }
    }
}
