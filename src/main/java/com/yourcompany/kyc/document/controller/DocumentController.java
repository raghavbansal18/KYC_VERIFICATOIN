package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.DocumentResponseDTO;
import com.yourcompany.kyc.document.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/v1/verifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Documents", description = "Document upload and management")
public class DocumentController {
    
    private final DocumentService documentService;
    
    @PostMapping(value = "/{verificationId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload documents")
    public CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> uploadDocuments(
            @PathVariable Long verificationId,
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam("documentType") String documentType,
            @RequestParam("files") List<MultipartFile> files) {
        
        log.info("Upload request: user={}, verification={}, files={}", userId, verificationId, files.size());
        
        return documentService.uploadDocuments(userId, verificationId, files.toArray(new MultipartFile[0]), documentType)
                .thenApply(documents -> ResponseEntity.ok(
                        ApiResponse.success(documents, documents.size() + " document(s) uploaded successfully")));
    }
    
    @GetMapping("/{verificationId}/documents")
    @Operation(summary = "List verification documents")
    public CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> getDocuments(
            @PathVariable Long verificationId,
            @RequestHeader("X-User-Id") Long userId) {
        
        log.info("List documents: user={}, verification={}", userId, verificationId);
        
        return documentService.getDocumentsByVerificationId(verificationId, userId)
                .thenApply(documents -> ResponseEntity.ok(ApiResponse.success(documents)));
    }
    
    @DeleteMapping("/{verificationId}/documents/{documentId}")
    @Operation(summary = "Delete document")
    public CompletableFuture<ResponseEntity<ApiResponse<Void>>> deleteDocument(
            @PathVariable Long verificationId,
            @PathVariable Long documentId,
            @RequestHeader("X-User-Id") Long userId) {
        
        log.info("Delete request: user={}, verification={}, document={}", userId, verificationId, documentId);
        
        return documentService.deleteDocument(documentId, userId, verificationId)
                .thenApply(v -> ResponseEntity.ok(ApiResponse.success(null, "Document deleted successfully")));
    }
}
