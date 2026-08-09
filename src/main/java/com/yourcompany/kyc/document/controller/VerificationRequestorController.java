package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.*;
import com.yourcompany.kyc.document.mapper.VerificationRequestMapper;
import com.yourcompany.kyc.document.service.VerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/requestor")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Verification Requestor", description = "APIs for Verification Requestors to create and manage KYC requests")
public class VerificationRequestorController {
    
    private final VerificationService verificationService;
    private final VerificationRequestMapper mapper;
    
    @PostMapping("/verification")
    @Operation(summary = "Create verification request")
    public CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> createVerificationRequest(
            @RequestHeader("X-Requestor-Id") Long requestorId,
            @Valid @RequestBody CreateVerificationRequestDTO dto) {
        
        log.info("Creating verification request for customer ID: {} by requestor ID: {}", dto.getCustomerId(), requestorId);
        
        return verificationService.createVerificationRequest(dto, requestorId)
                .thenApply(request -> ResponseEntity.ok(
                        ApiResponse.success(mapper.toResponseDTO(request), "Verification request created successfully")));
    }
    
    @PutMapping("/verification/{id}/assign-officers")
    @Operation(summary = "Assign officers")
    public CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> assignOfficers(
            @PathVariable Long id,
            @Valid @RequestBody AssignOfficersDTO dto) {
        
        log.info("Assigning officers to verification ID: {}", id);
        
        return verificationService.assignOfficers(id, dto)
                .thenApply(request -> ResponseEntity.ok(
                        ApiResponse.success(mapper.toResponseDTO(request), "Officers assigned successfully")));
    }
    
    @GetMapping("/verifications")
    @Operation(summary = "Get all verifications")
    public CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> getAllVerifications() {
        
        log.info("Getting all verifications");
        
        return verificationService.getAllVerifications()
                .thenApply(requests -> {
                    List<VerificationRequestResponseDTO> dtos = requests.stream()
                            .map(mapper::toResponseDTO)
                            .collect(Collectors.toList());
                    return ResponseEntity.ok(ApiResponse.success(dtos));
                });
    }
    
    @GetMapping("/verification/{id}")
    @Operation(summary = "Get verification details")
    public CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> getVerificationDetails(
            @PathVariable Long id) {
        
        log.info("Getting verification details for ID: {}", id);
        
        return verificationService.getVerificationById(id)
                .thenApply(request -> ResponseEntity.ok(ApiResponse.success(mapper.toResponseDTO(request))));
    }
    
    @GetMapping("/customer/{customerId}/verifications")
    @Operation(summary = "Get customer verifications")
    public CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> getCustomerVerifications(
            @PathVariable Long customerId) {
        
        log.info("Getting verifications for customer ID: {}", customerId);
        
        return verificationService.getVerificationsByCustomer(customerId)
                .thenApply(requests -> {
                    List<VerificationRequestResponseDTO> dtos = requests.stream()
                            .map(mapper::toResponseDTO)
                            .collect(Collectors.toList());
                    return ResponseEntity.ok(ApiResponse.success(dtos));
                });
    }
}
