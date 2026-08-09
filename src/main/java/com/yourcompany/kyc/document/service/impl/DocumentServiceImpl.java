package com.yourcompany.kyc.document.service.impl;

import com.yourcompany.kyc.document.dto.DocumentDownloadDTO;
import com.yourcompany.kyc.document.dto.DocumentResponseDTO;
import com.yourcompany.kyc.document.entity.Document;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.DocumentType;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import com.yourcompany.kyc.document.exception.*;
import com.yourcompany.kyc.document.repository.DocumentRepository;
import com.yourcompany.kyc.document.repository.UserRepository;
import com.yourcompany.kyc.document.repository.VerificationRequestRepository;
import com.yourcompany.kyc.document.service.AuditLogService;
import com.yourcompany.kyc.document.service.DocumentService;
import com.yourcompany.kyc.document.service.MinioService;
import com.yourcompany.kyc.document.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Document Service Implementation
 * 
 * KEY RESPONSIBILITIES:
 * 1. Role validation (who can upload/delete/view)
 * 2. Workflow validation (what states allow operations)
 * 3. File validation (type, size)
 * 4. MinIO storage operations
 * 
 * MAKER-CHECKER ENFORCEMENT:
 * - MAKER (firstOfficer) can view during IN_REVIEW
 * - CHECKER (secondOfficer) can view only after FIRST_APPROVED
 * - Both cannot access during APPROVED/REJECTED
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentServiceImpl implements DocumentService {
    
    private final DocumentRepository documentRepository;
    private final VerificationRequestRepository verificationRequestRepository;
    private final UserRepository userRepository;
    private final MinioService minioService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    
    // ==================== Configuration ====================
    
    @Value("${document.max-file-size:10485760}") // 10 MB default
    private long maxFileSize;
    
    private static final Set<String> ALLOWED_FILE_TYPES = Set.of("pdf", "jpg", "jpeg", "png");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf", 
            "image/jpeg", 
            "image/png"
    );
    
    // States that allow document upload
    private static final Set<VerificationStatus> UPLOAD_ALLOWED_STATES = Set.of(
            VerificationStatus.PENDING,
            VerificationStatus.RESUBMIT
    );
    
    // States that block document deletion (final states)
    private static final Set<VerificationStatus> DELETE_BLOCKED_STATES = Set.of(
            VerificationStatus.APPROVED,
            VerificationStatus.REJECTED
    );
    
    // States that allow officer document access
    private static final Set<VerificationStatus> OFFICER_ACCESS_ALLOWED_STATES = Set.of(
            VerificationStatus.IN_REVIEW,
            VerificationStatus.FIRST_APPROVED,
            VerificationStatus.RESUBMIT
    );
    
    // ==================== Unified Upload ====================
    
    @Override
    @Async("asyncExecutor")
    @Transactional
    public CompletableFuture<List<DocumentResponseDTO>> uploadDocuments(
            Long userId,
            Long verificationId,
            MultipartFile[] files,
            String documentType) {
        
        log.info("Processing upload: user={}, verification={}, files={}", userId, verificationId, files.length);
        
        // 1. Validate user exists
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with ID: " + userId));
        
        // 2. Validate verification exists
        VerificationRequest verification = verificationRequestRepository.findById(verificationId)
                .orElseThrow(() -> new NotFoundException("Verification not found with ID: " + verificationId));
        
        // 3. Validate role and permissions
        // WHY: Role-based access - only CUSTOMER or REQUESTOR can upload
        validateUploadPermissions(user, verification);
        
        // 4. Validate workflow state
        // WHY: Business rule - can only upload in PENDING or RESUBMIT states
        validateUploadState(verification);
        
        // 5. Validate files (type, size)
        validateFiles(files);
        
        // 6. Parse document type
        DocumentType docType = parseDocumentType(documentType);
        
        // 7. Track status change
        // WHY: Status should change to IN_REVIEW from both PENDING and RESUBMIT states
        boolean shouldChangeStatus = verification.getStatus() == VerificationStatus.PENDING 
                || verification.getStatus() == VerificationStatus.RESUBMIT;
        String previousStatus = verification.getStatus().name();
        
        // 8. Upload files (with encryption)
        List<Document> documents = uploadFilesToStorage(files, docType, verification, user);
        
        // 9. Handle status transition (PENDING → IN_REVIEW)
        if (shouldChangeStatus && !documents.isEmpty()) {
            handleStatusTransition(verification, user, previousStatus);
        }
        
        // 10. Convert to DTOs
        List<DocumentResponseDTO> dtos = documents.stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
        
        log.info("Successfully uploaded {} documents for verification {}", documents.size(), verificationId);
        
        return CompletableFuture.completedFuture(dtos);
    }
    
    // ==================== List Documents ====================
    
    @Override
    @Async("asyncExecutor")
    @Transactional(readOnly = true)
    public CompletableFuture<List<DocumentResponseDTO>> getDocumentsByVerificationId(
            Long verificationId, 
            Long userId) {
        
        log.debug("Fetching documents: verification={}, user={}", verificationId, userId);
        
        // Validate user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with ID: " + userId));
        
        // Validate verification
        VerificationRequest verification = verificationRequestRepository.findById(verificationId)
                .orElseThrow(() -> new NotFoundException("Verification not found with ID: " + verificationId));
        
        // Validate access (customer, requestor, or assigned officer)
        validateReadAccess(user, verification);
        
        List<Document> documents = documentRepository.findByVerificationRequestId(verificationId);
        
        return CompletableFuture.completedFuture(
                documents.stream().map(this::toResponseDTO).collect(Collectors.toList())
        );
    }
    
    // ==================== Delete Document ====================
    
    @Override
    @Async("asyncExecutor")
    @Transactional
    public CompletableFuture<Void> deleteDocument(Long documentId, Long userId, Long verificationId) {
        log.info("Delete request: document={}, user={}, verification={}", documentId, userId, verificationId);
        
        // 1. Validate user
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found with ID: " + userId));
        
        // 2. Validate document exists
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found with ID: " + documentId));
        
        // 3. Validate document belongs to verification
        if (!document.getVerificationRequest().getId().equals(verificationId)) {
            throw new ConflictException("Document " + documentId + " does not belong to verification " + verificationId);
        }
        
        VerificationRequest verification = document.getVerificationRequest();
        
        // 4. Validate delete permissions
        // WHY: Only uploader, verification owner, or admin can delete
        validateDeletePermissions(user, document, verification);
        
        // 5. Validate workflow state
        // WHY: Cannot delete from APPROVED or REJECTED verifications
        if (DELETE_BLOCKED_STATES.contains(verification.getStatus())) {
            throw new InvalidDocumentStateException(verificationId, verification.getStatus(), "delete document");
        }
        
        // 6. Delete from MinIO
        try {
            if (document.getStorageObjectName() != null) {
                minioService.deleteFile(document.getStorageObjectName());
            }
        } catch (Exception e) {
            log.error("Error deleting file from MinIO: {}", document.getStorageObjectName(), e);
            // Continue with DB deletion even if MinIO fails
        }
        
        // 7. Delete from database
        documentRepository.delete(document);
        
        log.info("Successfully deleted document {}", documentId);
        
        return CompletableFuture.completedFuture(null);
    }
    
    // ==================== Officer Document Access ====================
    
    @Override
    @Async("asyncExecutor")
    @Transactional(readOnly = true)
    public CompletableFuture<List<DocumentResponseDTO>> getDocumentsForOfficer(
            Long verificationId, 
            Long officerId) {
        
        log.debug("Officer {} listing documents for verification {}", officerId, verificationId);
        
        // 1. Validate officer
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException("Officer not found with ID: " + officerId));
        
        // 2. Validate verification
        VerificationRequest verification = verificationRequestRepository.findById(verificationId)
                .orElseThrow(() -> new NotFoundException("Verification not found with ID: " + verificationId));
        
        // 3. Validate officer access (role, assignment, workflow)
        validateOfficerAccess(officer, verification);
        
        // 4. Fetch and return documents
        List<Document> documents = documentRepository.findByVerificationRequestId(verificationId);
        
        return CompletableFuture.completedFuture(
                documents.stream().map(this::toResponseDTO).collect(Collectors.toList())
        );
    }
    
    @Override
    @Async("asyncExecutor")
    @Transactional(readOnly = true)
    public CompletableFuture<DocumentResponseDTO> getDocumentMetadataForOfficer(
            Long documentId,
            Long verificationId, 
            Long officerId) {
        
        log.debug("Officer {} viewing metadata for document {}", officerId, documentId);
        
        // 1. Validate officer and access
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException("Officer not found with ID: " + officerId));
        
        VerificationRequest verification = verificationRequestRepository.findById(verificationId)
                .orElseThrow(() -> new NotFoundException("Verification not found with ID: " + verificationId));
        
        validateOfficerAccess(officer, verification);
        
        // 2. Get document
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found with ID: " + documentId));
        
        // 3. Validate document belongs to verification
        if (!document.getVerificationRequest().getId().equals(verificationId)) {
            throw new DocumentAccessDeniedException(documentId, officerId, 
                    "Document does not belong to this verification");
        }
        
        return CompletableFuture.completedFuture(toResponseDTO(document));
    }
    
    @Override
    @Async("asyncExecutor")
    @Transactional(readOnly = true)
    public CompletableFuture<DocumentDownloadDTO> downloadDocumentForOfficer(
            Long documentId,
            Long verificationId, 
            Long officerId) {
        
        log.info("Officer {} downloading document {}", officerId, documentId);
        
        // 1. Validate officer and access
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new NotFoundException("Officer not found with ID: " + officerId));
        
        VerificationRequest verification = verificationRequestRepository.findById(verificationId)
                .orElseThrow(() -> new NotFoundException("Verification not found with ID: " + verificationId));
        
        validateOfficerAccess(officer, verification);
        
        // 2. Get document
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found with ID: " + documentId));
        
        // 3. Validate document belongs to verification
        if (!document.getVerificationRequest().getId().equals(verificationId)) {
            throw new DocumentAccessDeniedException(documentId, officerId, 
                    "Document does not belong to this verification");
        }
        
        // 4. Download from MinIO (no encryption)
        InputStream fileStream = minioService.downloadFile(document.getStorageObjectName());
        
        // 5. Read file content
        byte[] fileBytes;
        try {
            fileBytes = fileStream.readAllBytes();
        } catch (Exception e) {
            log.error("Error reading file: {}", document.getStorageObjectName(), e);
            throw new RuntimeException("Failed to read document from storage", e);
        }
        
        // 6. Build download DTO
        String contentType = document.getContentType() != null ? 
                document.getContentType() : "application/octet-stream";
        
        DocumentDownloadDTO downloadDTO = DocumentDownloadDTO.builder()
                .filename(document.getDocumentName())
                .contentType(contentType)
                .contentLength(fileBytes.length)
                .inputStream(new ByteArrayInputStream(fileBytes))
                .build();
        
        log.info("Document {} downloaded successfully by officer {}", documentId, officerId);
        
        return CompletableFuture.completedFuture(downloadDTO);
    }
    
    // ==================== Validation Methods ====================
    
    /**
     * Validate user has permission to upload documents.
     * 
     * Rules:
     * - CUSTOMER can upload to their own verification
     * - VERIFICATION_REQUESTOR can upload to verifications they created
     * - ADMIN can upload to any verification
     */
    private void validateUploadPermissions(User user, VerificationRequest verification) {
        Role role = user.getRole();
        log.info("=== UPLOAD PERMISSION CHECK ===");
        log.info("User: id={}, role={}", user.getId(), role);
        log.info("Verification: id={}, customer={}", verification.getId(), verification.getCustomer());
        
        if (role == Role.ADMIN) {
            // Admin bypass
            log.info("ADMIN bypass - permission granted");
            return;
        }
        
        if (role == Role.CUSTOMER) {
            // Customer can only upload to their own verification
            User customer = verification.getCustomer();
            log.info("Customer from verification: id={}, class={}", 
                    customer != null ? customer.getId() : "NULL", 
                    customer != null ? customer.getClass().getName() : "NULL");
            if (customer == null) {
                throw new DocumentAccessDeniedException(null, user.getId(),
                        "Verification has no associated customer");
            }
            Long customerIdInVerification = customer.getId();
            log.info("Checking CUSTOMER permission: user.id={}, verification.customer.id={}", 
                    user.getId(), customerIdInVerification);
            log.info("Are they equal? {}", customerIdInVerification.equals(user.getId()));
            if (!customerIdInVerification.equals(user.getId())) {
                log.warn("Permission denied: customerIdInVerification={} != user.getId()={}", 
                        customerIdInVerification, user.getId());
                throw new DocumentAccessDeniedException(null, user.getId(),
                        "Customer can only upload documents to their own verification");
            }
            log.info("Permission GRANTED for customer");
        } else if (role == Role.VERIFICATION_REQUESTOR) {
            // Requestor can only upload to verifications they created
            if (!verification.getCreatedBy().getId().equals(user.getId())) {
                throw new DocumentAccessDeniedException(null, user.getId(),
                        "Requestor can only upload to verifications they created");
            }
        } else {
            // Other roles cannot upload
            throw new DocumentAccessDeniedException(null, user.getId(),
                    "User role " + role + " is not allowed to upload documents");
        }
    }
    
    /**
     * Validate verification is in a state that allows upload.
     */
    private void validateUploadState(VerificationRequest verification) {
        if (!UPLOAD_ALLOWED_STATES.contains(verification.getStatus())) {
            throw new InvalidDocumentStateException(verification.getId(), verification.getStatus(), "upload documents");
        }
    }
    
    /**
     * Validate files meet requirements (type, size).
     */
    private void validateFiles(MultipartFile[] files) {
        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                continue;
            }
            
            // Validate file size
            if (file.getSize() > maxFileSize) {
                throw new FileSizeExceededException(file.getOriginalFilename(), file.getSize(), maxFileSize);
            }
            
            // Validate file type by extension
            String filename = file.getOriginalFilename();
            String extension = "";
            if (filename != null && filename.contains(".")) {
                extension = filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
            }
            
            if (!ALLOWED_FILE_TYPES.contains(extension)) {
                throw new InvalidFileTypeException(filename, extension, ALLOWED_FILE_TYPES);
            }
            
            // Validate content type
            String contentType = file.getContentType();
            if (contentType != null && !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
                throw new InvalidFileTypeException(filename, contentType, ALLOWED_FILE_TYPES);
            }
        }
    }
    
    /**
     * Validate user has read access to verification documents.
     */
    private void validateReadAccess(User user, VerificationRequest verification) {
        Role role = user.getRole();
        
        if (role == Role.ADMIN) {
            return;
        }
        
        // Customer can view their own
        if (role == Role.CUSTOMER && verification.getCustomer().getId().equals(user.getId())) {
            return;
        }
        
        // Requestor can view verifications they created
        if (role == Role.VERIFICATION_REQUESTOR && verification.getCreatedBy().getId().equals(user.getId())) {
            return;
        }
        
        // Officer can view if assigned
        if (role == Role.VERIFICATION_OFFICER) {
            boolean isAssigned = 
                    (verification.getFirstOfficer() != null && verification.getFirstOfficer().getId().equals(user.getId())) ||
                    (verification.getSecondOfficer() != null && verification.getSecondOfficer().getId().equals(user.getId()));
            if (isAssigned) {
                return;
            }
        }
        
        throw new DocumentAccessDeniedException(null, user.getId(), 
                "User does not have access to this verification's documents");
    }
    
    /**
     * Validate user has permission to delete document.
     */
    private void validateDeletePermissions(User user, Document document, VerificationRequest verification) {
        Role role = user.getRole();
        
        if (role == Role.ADMIN) {
            return;
        }
        
        // Uploader can delete their own document
        if (document.getUploadedBy().getId().equals(user.getId())) {
            return;
        }
        
        // Customer can delete documents from their verification
        if (role == Role.CUSTOMER && verification.getCustomer().getId().equals(user.getId())) {
            return;
        }
        
        // Requestor can delete from verifications they created
        if (role == Role.VERIFICATION_REQUESTOR && verification.getCreatedBy().getId().equals(user.getId())) {
            return;
        }
        
        throw new DocumentAccessDeniedException(document.getId(), user.getId(),
                "User does not have permission to delete this document");
    }
    
    /**
     * Validate officer has access to verification documents.
     * 
     * CRITICAL MAKER-CHECKER RULES:
     * 1. Officer must have VERIFICATION_OFFICER role
     * 2. Officer must be assigned to this verification
     * 3. Verification must be in an accessible state
     * 4. CHECKER (secondOfficer) cannot access until FIRST_APPROVED
     */
    private void validateOfficerAccess(User officer, VerificationRequest verification) {
        // Rule 1: Must be VERIFICATION_OFFICER role
        if (officer.getRole() != Role.VERIFICATION_OFFICER) {
            throw new DocumentAccessDeniedException(null, officer.getId(),
                    "Only VERIFICATION_OFFICER role can access this endpoint");
        }
        
        // Rule 2: Must be assigned to this verification
        boolean isFirstOfficer = verification.getFirstOfficer() != null && 
                verification.getFirstOfficer().getId().equals(officer.getId());
        boolean isSecondOfficer = verification.getSecondOfficer() != null && 
                verification.getSecondOfficer().getId().equals(officer.getId());
        
        if (!isFirstOfficer && !isSecondOfficer) {
            throw new DocumentAccessDeniedException(null, officer.getId(),
                    "Officer is not assigned to this verification");
        }
        
        // Rule 3: Verification must be in accessible state
        if (!OFFICER_ACCESS_ALLOWED_STATES.contains(verification.getStatus())) {
            throw new InvalidDocumentStateException(verification.getId(), verification.getStatus(), 
                    "view documents as officer");
        }
        
        // Rule 4: CHECKER (secondOfficer) cannot access until FIRST_APPROVED
        // WHY: Maker-checker pattern - checker reviews AFTER maker approval
        if (isSecondOfficer && !isFirstOfficer) {
            if (verification.getStatus() == VerificationStatus.IN_REVIEW) {
                throw new DocumentAccessDeniedException(null, officer.getId(),
                        "Second officer (CHECKER) cannot access documents until first approval is complete");
            }
        }
    }
    
    // ==================== Helper Methods ====================
    
    private DocumentType parseDocumentType(String documentType) {
        try {
            return DocumentType.valueOf(documentType.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ConflictException("Invalid document type: '" + documentType + 
                    "'. Valid types: " + Arrays.toString(DocumentType.values()));
        }
    }
    
    private List<Document> uploadFilesToStorage(
            MultipartFile[] files,
            DocumentType docType,
            VerificationRequest verification,
            User uploadedBy) {
        
        List<Document> documents = new ArrayList<>();
        String folderName = verification.getCustomer().getId() + "_" + verification.getId();
        
        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                log.warn("Skipping empty file: {}", file.getOriginalFilename());
                continue;
            }
            
            try {
                String fileName = file.getOriginalFilename();
                String fileExtension = "";
                if (fileName != null && fileName.contains(".")) {
                    fileExtension = fileName.substring(fileName.lastIndexOf(".") + 1);
                }
                
                // Generate unique storage name
                String storageObjectName = folderName + "/" + UUID.randomUUID() + "_" + fileName;
                
                // Upload to MinIO (encryption handled separately if needed)
                minioService.uploadFile(file, storageObjectName);
                
                // Create document entity
                Document document = Document.builder()
                        .verificationRequest(verification)
                        .uploadedBy(uploadedBy)
                        .documentName(fileName)
                        .documentType(docType)
                        .fileExtension(fileExtension)
                        .folderName(folderName)
                        .storageObjectName(storageObjectName)
                        .contentType(file.getContentType())
                        .fileSize(file.getSize())
                        .build();
                
                Document savedDocument = documentRepository.save(document);
                documents.add(savedDocument);
                
                log.debug("Uploaded document: {} as {}", fileName, storageObjectName);
                
            } catch (Exception e) {
                log.error("Failed to upload file: {}", file.getOriginalFilename(), e);
                throw new RuntimeException("Failed to upload file: " + file.getOriginalFilename(), e);
            }
        }
        
        return documents;
    }
    
    private void handleStatusTransition(VerificationRequest verification, User user, String previousStatus) {
        verification.setStatus(VerificationStatus.IN_REVIEW);
        verificationRequestRepository.save(verification);
        
        String folderName = verification.getCustomer().getId() + "_" + verification.getId();
        
        // Async audit logging
        CompletableFuture.runAsync(() -> {
            try {
                auditLogService.logAction(verification, "DOCUMENT_UPLOAD", user,
                        "Document uploaded. Folder: " + folderName + ". Status changed from " + 
                        previousStatus + " to IN_REVIEW.",
                        previousStatus, VerificationStatus.IN_REVIEW.name());
            } catch (Exception e) {
                log.error("Failed to log audit action", e);
            }
        });
        
        // Async officer notification
        if (verification.getFirstOfficer() != null) {
            CompletableFuture.runAsync(() -> {
                try {
                    notificationService.notifyDocumentUploaded(
                            verification.getFirstOfficer(),
                            verification.getId(),
                            verification.getCustomer().getId(),
                            folderName);
                } catch (Exception e) {
                    log.error("Failed to notify first officer", e);
                }
            });
        }
        
        log.info("Status changed from {} to IN_REVIEW for verification {}", previousStatus, verification.getId());
    }
    
    private DocumentResponseDTO toResponseDTO(Document document) {
        return DocumentResponseDTO.builder()
                .id(document.getId())
                .verificationRequestId(document.getVerificationRequest().getId())
                .uploadedById(document.getUploadedBy().getId())
                .uploadedByName(document.getUploadedBy().getName())
                .uploadedByRole(document.getUploadedBy().getRole().name())
                .documentName(document.getDocumentName())
                .documentType(document.getDocumentType())
                .fileExtension(document.getFileExtension())
                .contentType(document.getContentType())
                .fileSize(document.getFileSize())
                .folderName(document.getFolderName())
                .uploadedAt(document.getUploadedAt())
                .build();
    }
    
    // ==================== Legacy Methods (Backward Compatibility) ====================
    
    @Override
    @Deprecated
    @Async("asyncExecutor")
    @Transactional
    public CompletableFuture<List<DocumentResponseDTO>> uploadDocumentsByCustomer(
            Long customerId,
            Long verificationId,
            MultipartFile[] files,
            String documentType) {
        // Delegate to unified method
        return uploadDocuments(customerId, verificationId, files, documentType);
    }
    
    @Override
    @Deprecated
    @Async("asyncExecutor")
    @Transactional
    public CompletableFuture<List<DocumentResponseDTO>> uploadDocumentsByRequestor(
            Long requestorId,
            Long customerId,
            Long verificationId,
            MultipartFile[] files,
            String documentType) {
        // Delegate to unified method
        return uploadDocuments(requestorId, verificationId, files, documentType);
    }
    
    @Override
    @Deprecated
    @Async("asyncExecutor")
    @Transactional(readOnly = true)
    public CompletableFuture<List<DocumentResponseDTO>> getDocumentsByVerificationId(Long verificationId) {
        // For backward compatibility, return all documents without access check
        List<Document> documents = documentRepository.findByVerificationRequestId(verificationId);
        return CompletableFuture.completedFuture(
                documents.stream().map(this::toResponseDTO).collect(Collectors.toList())
        );
    }
    
    @Override
    @Deprecated
    @Async("asyncExecutor")
    @Transactional
    public CompletableFuture<Void> deleteDocument(Long documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new NotFoundException("Document not found with ID: " + documentId));
        
        try {
            if (document.getStorageObjectName() != null) {
                minioService.deleteFile(document.getStorageObjectName());
            }
        } catch (Exception e) {
            log.error("Error deleting file from MinIO: {}", documentId, e);
        }
        
        documentRepository.delete(document);
        return CompletableFuture.completedFuture(null);
    }
}
