package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.DocumentResponseDTO;
import com.yourcompany.kyc.document.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Officer Document Controller
 * 
 * PURPOSE:
 * Allow Verification Officers (MAKER/CHECKER) to view and download
 * customer documents during the verification workflow.
 * 
 * DESIGN DECISIONS:
 * - Separate controller to keep officer-specific logic isolated
 * - Uses query param ?mode=view|download for flexibility
 * - All authorization and workflow checks in service layer
 * - Controller never sees encrypted content
 * 
 * AUTHORIZATION RULES (enforced in service):
 * - Officer must be assigned to the verification (firstOfficer or secondOfficer)
 * - Officer must have VERIFICATION_OFFICER role
 * 
 * WORKFLOW RULES (enforced in service):
 * - MAKER can access during: IN_REVIEW, FIRST_APPROVED, RESUBMIT
 * - CHECKER can access during: FIRST_APPROVED (after MAKER approval)
 * - No access during: APPROVED, REJECTED (final states)
 * 
 * MAKER-CHECKER ENFORCEMENT:
 * - MAKER (firstOfficer) → Can view during FIRST_APPROVAL phase
 * - CHECKER (secondOfficer) → Can view ONLY after FIRST_APPROVED
 */
@RestController
@RequestMapping("/api/v1/officer/verifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Officer Documents", description = "Document view/download for Verification Officers")
public class OfficerDocumentController {
    
    private final DocumentService documentService;
    
    // ==================== List Documents ====================
    
    @GetMapping("/{verificationId}/documents")
    @Operation(
        summary = "List verification documents (Officer)",
        description = """
            Get all documents for a verification request.
            
            **Authorization:** Officer must be assigned to this verification.
            
            **Workflow:** Only accessible when status is IN_REVIEW, FIRST_APPROVED, or RESUBMIT.
            """
    )
    public CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> listDocuments(
            @Parameter(description = "Verification request ID") 
            @PathVariable Long verificationId,
            
            @Parameter(description = "Officer ID (from auth header)") 
            @RequestHeader("X-Officer-Id") Long officerId) {
        
        log.info("Officer {} listing documents for verification {}", officerId, verificationId);
        
        return documentService.getDocumentsForOfficer(verificationId, officerId)
                .thenApply(documents -> ResponseEntity.ok(ApiResponse.success(documents)));
    }
    
    // ==================== View / Download Single Document ====================
    
    @GetMapping("/{verificationId}/documents/{documentId}")
    @Operation(
        summary = "View or download document (Officer)",
        description = """
            View metadata or download a specific document.
            
            **Query Parameters:**
            - `mode=view` → Returns document metadata (JSON)
            - `mode=download` → Returns decrypted file as attachment
            
            **Authorization:**
            - Officer must be assigned to this verification
            - MAKER can access during IN_REVIEW phase
            - CHECKER can access ONLY after FIRST_APPROVED
            
            **Security:**
            - Files are decrypted in service layer
            - Controller never sees encrypted bytes
            """,
        parameters = {
            @Parameter(name = "verificationId", description = "Verification request ID", required = true, in = ParameterIn.PATH),
            @Parameter(name = "documentId", description = "Document ID", required = true, in = ParameterIn.PATH),
            @Parameter(name = "X-Officer-Id", description = "Officer ID (from auth header)", required = true, in = ParameterIn.HEADER),
            @Parameter(name = "mode", description = "Mode: 'view' for metadata, 'download' for file", required = false, in = ParameterIn.QUERY)
        }
    )
    public CompletableFuture<ResponseEntity<?>> getDocument(
            @PathVariable Long verificationId,
            @PathVariable Long documentId,
            @RequestHeader("X-Officer-Id") Long officerId,
            @RequestParam(value = "mode", defaultValue = "view") String mode) {
        
        log.info("Officer {} requesting document {} (mode={}) for verification {}", 
                officerId, documentId, mode, verificationId);
        
        if ("download".equalsIgnoreCase(mode)) {
            // Download mode - stream decrypted file
            // Note: We use .join() here to make download synchronous
            // This avoids issues with InputStream being closed before response is sent
            try {
                var downloadResult = documentService.downloadDocumentForOfficer(documentId, verificationId, officerId).join();
                
                // Build response with proper headers for file download
                InputStreamResource resource = new InputStreamResource(downloadResult.getInputStream());
                
                return CompletableFuture.completedFuture(
                        ResponseEntity.ok()
                                .header(HttpHeaders.CONTENT_DISPOSITION, 
                                        "attachment; filename=\"" + downloadResult.getFilename() + "\"")
                                .contentType(MediaType.parseMediaType(downloadResult.getContentType()))
                                .contentLength(downloadResult.getContentLength())
                                .body(resource)
                );
            } catch (Exception e) {
                log.error("Error downloading document {}: {}", documentId, e.getMessage(), e);
                throw e;
            }
        } else {
            // View mode - return metadata only
            return documentService.getDocumentMetadataForOfficer(documentId, verificationId, officerId)
                    .thenApply(metadata -> ResponseEntity.ok(ApiResponse.success(metadata)));
        }
    }
}
