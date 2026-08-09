package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.VerificationRequestResponseDTO;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import com.yourcompany.kyc.document.mapper.VerificationRequestMapper;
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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("VerificationOfficerController Tests")
class VerificationOfficerControllerTest {

    @Mock
    private VerificationService verificationService;

    @Mock
    private VerificationRequestMapper mapper;

    @InjectMocks
    private VerificationOfficerController verificationOfficerController;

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
                .firstOfficerId(testOfficer.getId())
                .firstOfficerName(testOfficer.getName())
                .status(VerificationStatus.IN_REVIEW.toString())
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("Get Pending Reviews Tests")
    class GetPendingReviewsTests {

        @Test
        @DisplayName("Should get pending reviews for officer successfully")
        void shouldGetPendingReviewsForOfficerSuccessfully() throws Exception {
            List<VerificationRequest> requests = Arrays.asList(testRequest);
            List<VerificationRequestResponseDTO> responseDTOs = Arrays.asList(testResponseDTO);

            when(verificationService.getPendingReviewsForOfficer(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(requests));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(testResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result =
                    verificationOfficerController.getPendingReviews(2L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            assertEquals(testResponseDTO.getId(), result.get().getBody().getData().get(0).getId());
            assertTrue(result.get().getBody().isSuccess());
            verify(verificationService, times(1)).getPendingReviewsForOfficer(2L);
            verify(mapper, times(1)).toResponseDTO(testRequest);
        }

        @Test
        @DisplayName("Should return empty list when no pending reviews")
        void shouldReturnEmptyListWhenNoPendingReviews() throws Exception {
            when(verificationService.getPendingReviewsForOfficer(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(Collections.emptyList()));

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result =
                    verificationOfficerController.getPendingReviews(2L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertTrue(result.get().getBody().getData().isEmpty());
            assertTrue(result.get().getBody().isSuccess());
            verify(verificationService, times(1)).getPendingReviewsForOfficer(2L);
            verify(mapper, never()).toResponseDTO(any());
        }

        @Test
        @DisplayName("Should get multiple pending reviews successfully")
        void shouldGetMultiplePendingReviewsSuccessfully() throws Exception {
            VerificationRequest secondRequest = VerificationRequest.builder()
                    .id(2L)
                    .customer(testCustomer)
                    .createdBy(testRequestor)
                    .firstOfficer(testOfficer)
                    .status(VerificationStatus.IN_REVIEW)
                    .resubmissionCount(0)
                    .createdAt(LocalDateTime.now())
                    .updatedAt(LocalDateTime.now())
                    .build();

            VerificationRequestResponseDTO secondResponseDTO = VerificationRequestResponseDTO.builder()
                    .id(2L)
                    .customerId(testCustomer.getId())
                    .customerName(testCustomer.getName())
                    .status(VerificationStatus.IN_REVIEW.toString())
                    .build();

            List<VerificationRequest> requests = Arrays.asList(testRequest, secondRequest);

            when(verificationService.getPendingReviewsForOfficer(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(requests));
            when(mapper.toResponseDTO(testRequest))
                    .thenReturn(testResponseDTO);
            when(mapper.toResponseDTO(secondRequest))
                    .thenReturn(secondResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result =
                    verificationOfficerController.getPendingReviews(2L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(2, result.get().getBody().getData().size());
            verify(verificationService, times(1)).getPendingReviewsForOfficer(2L);
            verify(mapper, times(2)).toResponseDTO(any(VerificationRequest.class));
        }

        @Test
        @DisplayName("Should handle error when getting pending reviews")
        void shouldHandleErrorWhenGettingPendingReviews() {
            when(verificationService.getPendingReviewsForOfficer(anyLong()))
                    .thenReturn(CompletableFuture.failedFuture(new RuntimeException("Service error")));

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result =
                    verificationOfficerController.getPendingReviews(2L);

            assertThrows(Exception.class, result::get);
            verify(verificationService, times(1)).getPendingReviewsForOfficer(2L);
            verify(mapper, never()).toResponseDTO(any());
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
                    verificationOfficerController.getVerificationDetails(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(testResponseDTO, result.get().getBody().getData());
            assertEquals(testResponseDTO.getId(), result.get().getBody().getData().getId());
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
                    verificationOfficerController.getVerificationDetails(999L);

            assertThrows(Exception.class, result::get);
            verify(verificationService, times(1)).getVerificationById(999L);
            verify(mapper, never()).toResponseDTO(any());
        }

        @Test
        @DisplayName("Should get verification details with all officer information")
        void shouldGetVerificationDetailsWithAllOfficerInformation() throws Exception {
            User secondOfficer = User.builder()
                    .id(4L)
                    .name("Second Officer")
                    .email("second@example.com")
                    .role(Role.VERIFICATION_OFFICER)
                    .build();

            testRequest.setSecondOfficer(secondOfficer);
            testRequest.setStatus(VerificationStatus.FIRST_APPROVED);
            testRequest.setFirstApprovedBy(testOfficer);
            testRequest.setFirstApprovalDate(LocalDateTime.now());

            testResponseDTO.setSecondOfficerId(secondOfficer.getId());
            testResponseDTO.setSecondOfficerName(secondOfficer.getName());
            testResponseDTO.setFirstApprovedById(testOfficer.getId());
            testResponseDTO.setFirstApprovedByName(testOfficer.getName());

            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(testRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(testResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationOfficerController.getVerificationDetails(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody().getData());
            assertEquals(testOfficer.getId(), result.get().getBody().getData().getFirstApprovedById());
            assertEquals(secondOfficer.getId(), result.get().getBody().getData().getSecondOfficerId());
            verify(verificationService, times(1)).getVerificationById(1L);
            verify(mapper, times(1)).toResponseDTO(testRequest);
        }

        @Test
        @DisplayName("Should handle service timeout")
        void shouldHandleServiceTimeout() {
            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.failedFuture(
                            new RuntimeException("Service timeout")));

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationOfficerController.getVerificationDetails(1L);

            assertThrows(Exception.class, result::get);
            verify(verificationService, times(1)).getVerificationById(1L);
        }
    }

    @Nested
    @DisplayName("Integration Tests")
    class IntegrationTests {

        @Test
        @DisplayName("Should handle concurrent requests properly")
        void shouldHandleConcurrentRequestsProperly() throws Exception {
            when(verificationService.getPendingReviewsForOfficer(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(Arrays.asList(testRequest)));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(testResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result1 =
                    verificationOfficerController.getPendingReviews(2L);
            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result2 =
                    verificationOfficerController.getPendingReviews(2L);

            assertNotNull(result1.get());
            assertNotNull(result2.get());
            assertEquals(200, result1.get().getStatusCode().value());
            assertEquals(200, result2.get().getStatusCode().value());
        }

        @Test
        @DisplayName("Should handle different officer IDs correctly")
        void shouldHandleDifferentOfficerIdsCorrectly() throws Exception {
            when(verificationService.getPendingReviewsForOfficer(2L))
                    .thenReturn(CompletableFuture.completedFuture(Arrays.asList(testRequest)));
            when(verificationService.getPendingReviewsForOfficer(3L))
                    .thenReturn(CompletableFuture.completedFuture(Collections.emptyList()));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(testResponseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result1 =
                    verificationOfficerController.getPendingReviews(2L);
            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result2 =
                    verificationOfficerController.getPendingReviews(3L);

            assertNotNull(result1.get());
            assertNotNull(result2.get());
            assertEquals(1, result1.get().getBody().getData().size());
            assertEquals(0, result2.get().getBody().getData().size());
            verify(verificationService, times(1)).getPendingReviewsForOfficer(2L);
            verify(verificationService, times(1)).getPendingReviewsForOfficer(3L);
        }
    }
}
