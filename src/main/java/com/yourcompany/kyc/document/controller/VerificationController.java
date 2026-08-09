package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.VerificationActionRequestDTO;
import com.yourcompany.kyc.document.dto.VerificationRequestResponseDTO;
import com.yourcompany.kyc.document.enums.KycAction;
import com.yourcompany.kyc.document.mapper.VerificationRequestMapper;
import com.yourcompany.kyc.document.service.KycStateTransitionValidator;
import com.yourcompany.kyc.document.service.VerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/verifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Verifications", description = "Unified API for KYC verification actions")
public class VerificationController {
    
    private final VerificationService verificationService;
    private final KycStateTransitionValidator stateTransitionValidator;
    private final VerificationRequestMapper mapper;
    
    @PostMapping("/{id}/action")
    @Operation(
        summary = "Perform verification action",
        description = "Performs an action on a verification request using state machine validation."
    )
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "200", 
            description = "Action performed successfully"
        ),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "409", 
            description = "Invalid state transition - action not allowed from current status"
        ),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "403", 
            description = "Officer not authorized or not assigned"
        )
    })
    public CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> performAction(
            @Parameter(description = "Verification request ID") 
            @PathVariable Long id,
            
            @Parameter(description = "Officer ID (from auth in production)") 
            @RequestHeader("X-Officer-Id") Long officerId,
            
            @Valid @RequestBody VerificationActionRequestDTO actionRequest) {
        
        log.info("Officer {} performing {} on verification {}", 
                officerId, actionRequest.getAction(), id);
        
        return verificationService.performAction(id, actionRequest, officerId)
                .thenApply(request -> {
                    String message = getSuccessMessage(actionRequest.getAction());
                    return ResponseEntity.ok(ApiResponse.success(mapper.toResponseDTO(request), message));
                });
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Get verification details")
    public CompletableFuture<ResponseEntity<ApiResponse<VerificationRequestResponseDTO>>> getVerification(
            @PathVariable Long id) {
        
        log.info("Getting verification details for ID: {}", id);
        
        return verificationService.getVerificationById(id)
                .thenApply(request -> ResponseEntity.ok(ApiResponse.success(mapper.toResponseDTO(request))));
    }
    
    @GetMapping("/{id}/actions")
    @Operation(summary = "Get available actions")
    public CompletableFuture<ResponseEntity<ApiResponse<Set<KycAction>>>> getAvailableActions(
            @PathVariable Long id) {
        
        log.info("Getting available actions for verification ID: {}", id);
        
        return verificationService.getVerificationById(id)
                .thenApply(request -> {
                    Set<KycAction> actions = stateTransitionValidator.getValidActions(request.getStatus());
                    return ResponseEntity.ok(ApiResponse.success(actions, 
                            "Available actions for status: " + request.getStatus()));
                });
    }
    
    private String getSuccessMessage(KycAction action) {
        return switch (action) {
            case FIRST_APPROVE -> "First approval completed successfully";
            case SECOND_APPROVE -> "Second approval completed. Verification APPROVED.";
            case REJECT -> "Verification REJECTED";
            case REQUEST_RESUBMISSION -> "Resubmission requested. Customer notified.";
        };
    }
}
