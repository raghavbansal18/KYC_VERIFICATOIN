package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.VerificationRequestResponseDTO;
import com.yourcompany.kyc.document.mapper.VerificationRequestMapper;
import com.yourcompany.kyc.document.service.VerificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/officer")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Verification Officer", description = "Officer-specific endpoints for verification workflow")
public class VerificationOfficerController {
    
    private final VerificationService verificationService;
    private final VerificationRequestMapper mapper;
    
    @GetMapping("/pending-reviews")
    @Operation(summary = "Get pending reviews")
    public CompletableFuture<ResponseEntity<ApiResponse<List<VerificationRequestResponseDTO>>>> getPendingReviews(
            @RequestHeader("X-Officer-Id") Long officerId) {
        
        log.info("Getting pending reviews for officer ID: {}", officerId);
        
        return verificationService.getPendingReviewsForOfficer(officerId)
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
}