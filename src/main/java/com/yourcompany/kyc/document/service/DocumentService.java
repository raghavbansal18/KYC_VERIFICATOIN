package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.dto.DocumentDownloadDTO;
import com.yourcompany.kyc.document.dto.DocumentResponseDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Service interface for document operations.
 * 
 * DESIGN PRINCIPLES:
 * - All business logic (role validation, workflow checks) here
 * - Controllers are thin - delegate everything to service
 * - Encryption/decryption handled internally
 * 
 * ROLE VALIDATION:
 * - uploadDocuments: CUSTOMER or VERIFICATION_REQUESTOR
 * - deleteDocument: Owner or verification creator
 * - Officer methods: VERIFICATION_OFFICER only
 * 
 * WORKFLOW VALIDATION:
 * - Upload: PENDING or RESUBMIT only
 * - Delete: Not APPROVED or REJECTED
 * - Officer access: IN_REVIEW, FIRST_APPROVED, RESUBMIT
 */
public interface DocumentService {
    
    // ==================== Unified Upload (replaces customer/requestor endpoints) ====================
    
    /**
     * Upload documents for a verification request.
     * Role and permissions validated internally based on userId.
     * 
     * @param userId User performing upload (CUSTOMER or VERIFICATION_REQUESTOR)
     * @param verificationId Verification to upload to
     * @param files Files to upload (PDF, JPG, PNG only)
     * @param documentType Type of document (PAN, AADHAAR, etc.)
     * @return List of uploaded document metadata
     */
    CompletableFuture<List<DocumentResponseDTO>> uploadDocuments(
            Long userId,
            Long verificationId,
            MultipartFile[] files,
            String documentType);
    
    // ==================== List Documents ====================
    
    /**
     * Get all documents for a verification (with access control).
     * 
     * @param verificationId Verification ID
     * @param userId User requesting (for access control)
     * @return List of document metadata
     */
    CompletableFuture<List<DocumentResponseDTO>> getDocumentsByVerificationId(
            Long verificationId, 
            Long userId);
    
    // ==================== Delete Document ====================
    
    /**
     * Delete a document (with ownership and workflow validation).
     * 
     * @param documentId Document to delete
     * @param userId User performing delete
     * @param verificationId Verification the document belongs to
     */
    CompletableFuture<Void> deleteDocument(Long documentId, Long userId, Long verificationId);
    
    // ==================== Officer Document Access ====================
    
    /**
     * Get documents for officer view (enforces assignment and workflow rules).
     * 
     * @param verificationId Verification ID
     * @param officerId Officer requesting access
     * @return List of document metadata
     */
    CompletableFuture<List<DocumentResponseDTO>> getDocumentsForOfficer(
            Long verificationId, 
            Long officerId);
    
    /**
     * Get single document metadata for officer (view mode).
     * 
     * @param documentId Document ID
     * @param verificationId Verification ID
     * @param officerId Officer requesting access
     * @return Document metadata
     */
    CompletableFuture<DocumentResponseDTO> getDocumentMetadataForOfficer(
            Long documentId,
            Long verificationId, 
            Long officerId);
    
    /**
     * Download document for officer (decrypted stream).
     * 
     * @param documentId Document ID
     * @param verificationId Verification ID
     * @param officerId Officer requesting access
     * @return Download DTO with decrypted stream
     */
    CompletableFuture<DocumentDownloadDTO> downloadDocumentForOfficer(
            Long documentId,
            Long verificationId, 
            Long officerId);
    
    // ==================== Legacy Methods (kept for backward compatibility) ====================
    
    /**
     * @deprecated Use uploadDocuments() instead
     */
    @Deprecated(since = "1.1.0", forRemoval = true)
    CompletableFuture<List<DocumentResponseDTO>> uploadDocumentsByCustomer(
            Long customerId,
            Long verificationId,
            MultipartFile[] files,
            String documentType);
    
    /**
     * @deprecated Use uploadDocuments() instead
     */
    @Deprecated(since = "1.1.0", forRemoval = true)
    CompletableFuture<List<DocumentResponseDTO>> uploadDocumentsByRequestor(
            Long requestorId,
            Long customerId,
            Long verificationId,
            MultipartFile[] files,
            String documentType);
    
    /**
     * @deprecated Use getDocumentsByVerificationId(verificationId, userId) instead
     */
    @Deprecated(since = "1.1.0", forRemoval = true)
    CompletableFuture<List<DocumentResponseDTO>> getDocumentsByVerificationId(Long verificationId);
    
    /**
     * @deprecated Use deleteDocument(documentId, userId, verificationId) instead
     */
    @Deprecated(since = "1.1.0", forRemoval = true)
    CompletableFuture<Void> deleteDocument(Long documentId);
}
