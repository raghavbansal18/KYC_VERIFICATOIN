package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.*;
import com.yourcompany.kyc.document.entity.VerificationRequest;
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

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("VerificationRequestorController Tests")
class VerificationRequestorControllerTest {

    @Mock
    private VerificationService verificationService;

    @Mock
    private VerificationRequestMapper mapper;

    @InjectMocks
    private VerificationRequestorController verificationRequestorController;

    private VerificationRequest verificationRequest;
    private VerificationRequestResponseDTO responseDTO;
    private CreateVerificationRequestDTO createDTO;
    private AssignOfficersDTO assignDTO;

    @BeforeEach
    void setUp() {
        verificationRequest = VerificationRequest.builder()
                .id(1L)
                .status(VerificationStatus.PENDING)
                .build();

        responseDTO = VerificationRequestResponseDTO.builder()
                .id(1L)
                .status(VerificationStatus.PENDING.name())
                .build();

        createDTO = CreateVerificationRequestDTO.builder()
                .customerId(100L)
                .firstOfficerId(200L)
                .secondOfficerId(300L)
                .build();

        assignDTO = AssignOfficersDTO.builder()
                .firstOfficerId(200L)
                .secondOfficerId(300L)
                .build();
    }

    @Nested
    @DisplayName("Create Verification Request Tests")
    class CreateVerificationRequestTests {

        @Test
        @DisplayName("Should create verification request successfully")
        void shouldCreateVerificationRequestSuccessfully() throws Exception {
            when(verificationService.createVerificationRequest(any(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(verificationRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(responseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationRequestorController.createVerificationRequest(1L, createDTO);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertEquals(responseDTO, result.get().getBody().getData());
            assertTrue(result.get().getBody().getMessage().contains("created successfully"));
            verify(verificationService, times(1)).createVerificationRequest(createDTO, 1L);
        }
    }

    @Nested
    @DisplayName("Assign Officers Tests")
    class AssignOfficersTests {

        @Test
        @DisplayName("Should assign officers successfully")
        void shouldAssignOfficersSuccessfully() throws Exception {
            when(verificationService.assignOfficers(anyLong(), any()))
                    .thenReturn(CompletableFuture.completedFuture(verificationRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(responseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationRequestorController.assignOfficers(1L, assignDTO);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertTrue(result.get().getBody().getMessage().contains("Officers assigned successfully"));
            verify(verificationService, times(1)).assignOfficers(1L, assignDTO);
        }
    }

    @Nested
    @DisplayName("Get Verifications Tests")
    class GetVerificationsTests {

        @Test
        @DisplayName("Should get all verifications successfully")
        void shouldGetAllVerificationsSuccessfully() throws Exception {
            List<VerificationRequest> requests = Arrays.asList(verificationRequest);
            when(verificationService.getAllVerifications())
                    .thenReturn(CompletableFuture.completedFuture(requests));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(responseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result =
                    verificationRequestorController.getAllVerifications();

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertEquals(1, result.get().getBody().getData().size());
            verify(verificationService, times(1)).getAllVerifications();
        }

        @Test
        @DisplayName("Should get verification details successfully")
        void shouldGetVerificationDetailsSuccessfully() throws Exception {
            when(verificationService.getVerificationById(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(verificationRequest));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(responseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> result =
                    verificationRequestorController.getVerificationDetails(1L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertEquals(responseDTO, result.get().getBody().getData());
            verify(verificationService, times(1)).getVerificationById(1L);
        }

        @Test
        @DisplayName("Should get customer verifications successfully")
        void shouldGetCustomerVerificationsSuccessfully() throws Exception {
            List<VerificationRequest> requests = Arrays.asList(verificationRequest);
            when(verificationService.getVerificationsByCustomer(anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(requests));
            when(mapper.toResponseDTO(any(VerificationRequest.class)))
                    .thenReturn(responseDTO);

            CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> result =
                    verificationRequestorController.getCustomerVerifications(100L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertEquals(1, result.get().getBody().getData().size());
            verify(verificationService, times(1)).getVerificationsByCustomer(100L);
        }
    }
}
