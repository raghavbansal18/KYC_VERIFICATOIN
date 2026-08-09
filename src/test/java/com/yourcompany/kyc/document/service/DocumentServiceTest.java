package com.yourcompany.kyc.document.service;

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
import com.yourcompany.kyc.document.service.impl.DocumentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for DocumentService
 * 
 * TEST CATEGORIES:
 * 1. Upload Tests - role validation, workflow states, file validation
 * 2. Delete Tests - ownership, workflow states
 * 3. Officer Access Tests - assignment, maker-checker rules
 * 4. Download Tests - decryption correctness
 * 5. List Documents Tests - access control
 */
@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {
    
    @Mock
    private DocumentRepository documentRepository;
    
    @Mock
    private VerificationRequestRepository verificationRequestRepository;
    
    @Mock
    private UserRepository userRepository;
    
    @Mock
    private MinioService minioService;
    
    @Mock
    private AuditLogService auditLogService;
    
    @Mock
    private NotificationService notificationService;
    
    @InjectMocks
    private DocumentServiceImpl documentService;
    
    // Test fixtures
    private User customer;
    private User requestor;
    private User firstOfficer;
    private User secondOfficer;
    private User admin;
    private VerificationRequest verification;
    private Document document;
    
    @BeforeEach
    void setUp() {
        // Set maxFileSize via reflection (since @Value doesn't work in unit tests)
        ReflectionTestUtils.setField(documentService, "maxFileSize", 10485760L); // 10 MB
        
        // Create test users
        customer = User.builder()
                .id(1L)
                .name("Test Customer")
                .email("customer@test.com")
                .role(Role.CUSTOMER)
                .build();
        
        requestor = User.builder()
                .id(2L)
                .name("Test Requestor")
                .email("requestor@test.com")
                .role(Role.VERIFICATION_REQUESTOR)
                .build();
        
        firstOfficer = User.builder()
                .id(3L)
                .name("First Officer (MAKER)")
                .email("maker@test.com")
                .role(Role.VERIFICATION_OFFICER)
                .build();
        
        secondOfficer = User.builder()
                .id(4L)
                .name("Second Officer (CHECKER)")
                .email("checker@test.com")
                .role(Role.VERIFICATION_OFFICER)
                .build();
        
        admin = User.builder()
                .id(5L)
                .name("Admin")
                .email("admin@test.com")
                .role(Role.ADMIN)
                .build();
        
        // Create test verification
        verification = VerificationRequest.builder()
                .id(100L)
                .customer(customer)
                .createdBy(requestor)
                .firstOfficer(firstOfficer)
                .secondOfficer(secondOfficer)
                .status(VerificationStatus.PENDING)
                .build();
        
        // Create test document
        document = Document.builder()
                .id(200L)
                .verificationRequest(verification)
                .uploadedBy(customer)
                .documentName("test.pdf")
                .documentType(DocumentType.PAN)
                .fileExtension("pdf")
                .folderName("1_100")
                .storageObjectName("1_100/uuid_test.pdf")
                .contentType("application/pdf")
                .fileSize(1024L)
                .uploadedAt(LocalDateTime.now())
                .build();
    }
    
    // ==================== Upload Tests ====================
    
    @Nested
    @DisplayName("Upload Document Tests")
    class UploadTests {
        
        @Test
        @DisplayName("Customer can upload to their own verification in PENDING state")
        void customerUploadAllowed_pendingState() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.PENDING);
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.save(any(Document.class))).thenReturn(document);
            when(minioService.uploadFile(any(), anyString())).thenReturn("url");
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.uploadDocuments(
                    customer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN");
            
            // Assert
            assertNotNull(result.get());
            verify(documentRepository, times(1)).save(any(Document.class));
        }
        
        @Test
        @DisplayName("Customer can upload in RESUBMIT state")
        void customerUploadAllowed_resubmitState() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.RESUBMIT);
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.save(any(Document.class))).thenReturn(document);
            when(minioService.uploadFile(any(), anyString())).thenReturn("url");
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.uploadDocuments(
                    customer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN");
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Upload blocked in APPROVED state")
        void uploadBlocked_approvedState() {
            // Arrange
            verification.setStatus(VerificationStatus.APPROVED);
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(InvalidDocumentStateException.class, () -> 
                    documentService.uploadDocuments(
                            customer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN").get());
        }
        
        @Test
        @DisplayName("Upload blocked in REJECTED state")
        void uploadBlocked_rejectedState() {
            // Arrange
            verification.setStatus(VerificationStatus.REJECTED);
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(InvalidDocumentStateException.class, () -> 
                    documentService.uploadDocuments(
                            customer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN").get());
        }
        
        @Test
        @DisplayName("Customer cannot upload to another customer's verification")
        void customerCannotUploadToOthersVerification() {
            // Arrange
            User otherCustomer = User.builder()
                    .id(99L)
                    .role(Role.CUSTOMER)
                    .build();
            
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(otherCustomer.getId())).thenReturn(Optional.of(otherCustomer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(DocumentAccessDeniedException.class, () -> 
                    documentService.uploadDocuments(
                            otherCustomer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN").get());
        }
        
        @Test
        @DisplayName("Requestor can upload to verification they created")
        void requestorCanUploadToTheirVerification() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.PENDING);
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(requestor.getId())).thenReturn(Optional.of(requestor));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.save(any(Document.class))).thenReturn(document);
            when(minioService.uploadFile(any(), anyString())).thenReturn("url");
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.uploadDocuments(
                    requestor.getId(), verification.getId(), new MultipartFile[]{file}, "PAN");
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Admin can upload to any verification")
        void adminCanUploadToAnyVerification() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.PENDING);
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.save(any(Document.class))).thenReturn(document);
            when(minioService.uploadFile(any(), anyString())).thenReturn("url");
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.uploadDocuments(
                    admin.getId(), verification.getId(), new MultipartFile[]{file}, "PAN");
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Invalid file type rejected")
        void invalidFileTypeRejected() {
            // Arrange
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.exe", "application/x-msdownload", "malicious content".getBytes());
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(InvalidFileTypeException.class, () -> 
                    documentService.uploadDocuments(
                            customer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN").get());
        }
        
        @Test
        @DisplayName("File size exceeded rejected")
        void fileSizeExceededRejected() {
            // Arrange
            byte[] largeContent = new byte[10485761]; // 10MB + 1 byte
            MockMultipartFile file = new MockMultipartFile(
                    "file", "large.pdf", "application/pdf", largeContent);
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(FileSizeExceededException.class, () -> 
                    documentService.uploadDocuments(
                            customer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN").get());
        }
        
        @Test
        @DisplayName("User not found throws exception")
        void userNotFoundThrowsException() {
            // Arrange
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.empty());
            
            // Act & Assert
            assertThrows(NotFoundException.class, () -> 
                    documentService.uploadDocuments(
                            customer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN").get());
        }
        
        @Test
        @DisplayName("Verification not found throws exception")
        void verificationNotFoundThrowsException() {
            // Arrange
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.empty());
            
            // Act & Assert
            assertThrows(NotFoundException.class, () -> 
                    documentService.uploadDocuments(
                            customer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN").get());
        }
        
        @Test
        @DisplayName("Invalid document type throws exception")
        void invalidDocumentTypeThrowsException() {
            // Arrange
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(ConflictException.class, () -> 
                    documentService.uploadDocuments(
                            customer.getId(), verification.getId(), new MultipartFile[]{file}, "INVALID_TYPE").get());
        }
    }
    
    // ==================== Delete Tests ====================
    
    @Nested
    @DisplayName("Delete Document Tests")
    class DeleteTests {
        
        @Test
        @DisplayName("Uploader can delete their own document")
        void uploaderCanDelete() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            doNothing().when(minioService).deleteFile(anyString());
            doNothing().when(documentRepository).delete(any(Document.class));
            
            // Act
            CompletableFuture<Void> result = documentService.deleteDocument(
                    document.getId(), customer.getId(), verification.getId());
            
            // Assert
            assertNull(result.get());
            verify(documentRepository, times(1)).delete(document);
        }
        
        @Test
        @DisplayName("Cannot delete document from APPROVED verification")
        void cannotDeleteFromApproved() {
            // Arrange
            verification.setStatus(VerificationStatus.APPROVED);
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            
            // Act & Assert
            assertThrows(InvalidDocumentStateException.class, () -> 
                    documentService.deleteDocument(document.getId(), customer.getId(), verification.getId()).get());
        }
        
        @Test
        @DisplayName("Cannot delete document from REJECTED verification")
        void cannotDeleteFromRejected() {
            // Arrange
            verification.setStatus(VerificationStatus.REJECTED);
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            
            // Act & Assert
            assertThrows(InvalidDocumentStateException.class, () -> 
                    documentService.deleteDocument(document.getId(), customer.getId(), verification.getId()).get());
        }
        
        @Test
        @DisplayName("Non-owner cannot delete document")
        void nonOwnerCannotDelete() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            User otherUser = User.builder()
                    .id(99L)
                    .role(Role.CUSTOMER)
                    .build();
            
            when(userRepository.findById(otherUser.getId())).thenReturn(Optional.of(otherUser));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            
            // Act & Assert
            assertThrows(DocumentAccessDeniedException.class, () -> 
                    documentService.deleteDocument(document.getId(), otherUser.getId(), verification.getId()).get());
        }
        
        @Test
        @DisplayName("Admin can delete any document")
        void adminCanDeleteAnyDocument() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            
            when(userRepository.findById(admin.getId())).thenReturn(Optional.of(admin));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            doNothing().when(minioService).deleteFile(anyString());
            doNothing().when(documentRepository).delete(any(Document.class));
            
            // Act
            CompletableFuture<Void> result = documentService.deleteDocument(
                    document.getId(), admin.getId(), verification.getId());
            
            // Assert
            assertNull(result.get());
            verify(documentRepository, times(1)).delete(document);
        }
        
        @Test
        @DisplayName("Requestor can delete from verification they created")
        void requestorCanDeleteFromTheirVerification() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            
            when(userRepository.findById(requestor.getId())).thenReturn(Optional.of(requestor));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            doNothing().when(minioService).deleteFile(anyString());
            doNothing().when(documentRepository).delete(any(Document.class));
            
            // Act
            CompletableFuture<Void> result = documentService.deleteDocument(
                    document.getId(), requestor.getId(), verification.getId());
            
            // Assert
            assertNull(result.get());
        }
        
        @Test
        @DisplayName("Document not found throws exception")
        void documentNotFoundThrowsException() {
            // Arrange
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.empty());
            
            // Act & Assert
            assertThrows(NotFoundException.class, () -> 
                    documentService.deleteDocument(document.getId(), customer.getId(), verification.getId()).get());
        }
        
        @Test
        @DisplayName("Document belongs to different verification throws exception")
        void documentWrongVerificationThrowsException() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            Long wrongVerificationId = 999L;
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            
            // Act & Assert
            assertThrows(ConflictException.class, () -> 
                    documentService.deleteDocument(document.getId(), customer.getId(), wrongVerificationId).get());
        }
    }
    
    // ==================== Officer Access Tests ====================
    
    @Nested
    @DisplayName("Officer Document Access Tests")
    class OfficerAccessTests {
        
        @Test
        @DisplayName("First officer (MAKER) can access documents in IN_REVIEW state")
        void makerCanAccessInReview() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.findByVerificationRequestId(verification.getId())).thenReturn(List.of(document));
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.getDocumentsForOfficer(
                    verification.getId(), firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Second officer (CHECKER) cannot access documents in IN_REVIEW state")
        void checkerCannotAccessInReview() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            
            when(userRepository.findById(secondOfficer.getId())).thenReturn(Optional.of(secondOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(DocumentAccessDeniedException.class, () -> 
                    documentService.getDocumentsForOfficer(verification.getId(), secondOfficer.getId()).get());
        }
        
        @Test
        @DisplayName("Second officer (CHECKER) can access documents in FIRST_APPROVED state")
        void checkerCanAccessAfterFirstApproval() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.FIRST_APPROVED);
            
            when(userRepository.findById(secondOfficer.getId())).thenReturn(Optional.of(secondOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.findByVerificationRequestId(verification.getId())).thenReturn(List.of(document));
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.getDocumentsForOfficer(
                    verification.getId(), secondOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Unassigned officer cannot access documents")
        void unassignedOfficerCannotAccess() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            User unassignedOfficer = User.builder()
                    .id(99L)
                    .role(Role.VERIFICATION_OFFICER)
                    .build();
            
            when(userRepository.findById(unassignedOfficer.getId())).thenReturn(Optional.of(unassignedOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(DocumentAccessDeniedException.class, () -> 
                    documentService.getDocumentsForOfficer(verification.getId(), unassignedOfficer.getId()).get());
        }
        
        @Test
        @DisplayName("Officer cannot access documents in APPROVED state")
        void officerCannotAccessApproved() {
            // Arrange
            verification.setStatus(VerificationStatus.APPROVED);
            
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(InvalidDocumentStateException.class, () -> 
                    documentService.getDocumentsForOfficer(verification.getId(), firstOfficer.getId()).get());
        }
        
        @Test
        @DisplayName("Officer cannot access documents in REJECTED state")
        void officerCannotAccessRejected() {
            // Arrange
            verification.setStatus(VerificationStatus.REJECTED);
            
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(InvalidDocumentStateException.class, () -> 
                    documentService.getDocumentsForOfficer(verification.getId(), firstOfficer.getId()).get());
        }
        
        @Test
        @DisplayName("Officer can access documents in RESUBMIT state")
        void officerCanAccessResubmit() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.RESUBMIT);
            
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.findByVerificationRequestId(verification.getId())).thenReturn(List.of(document));
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.getDocumentsForOfficer(
                    verification.getId(), firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Non-officer role cannot use officer endpoint")
        void nonOfficerCannotUseOfficerEndpoint() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(DocumentAccessDeniedException.class, () -> 
                    documentService.getDocumentsForOfficer(verification.getId(), customer.getId()).get());
        }
    }
    
    // ==================== Download Tests ====================
    
    @Nested
    @DisplayName("Document Download Tests")
    class DownloadTests {
        
        @Test
        @DisplayName("Officer can download document")
        void officerCanDownload() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            byte[] fileContent = "test content".getBytes();
            
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            when(minioService.downloadFile(anyString())).thenReturn(new ByteArrayInputStream(fileContent));
            
            // Act
            CompletableFuture<DocumentDownloadDTO> result = documentService.downloadDocumentForOfficer(
                    document.getId(), verification.getId(), firstOfficer.getId());
            
            // Assert
            DocumentDownloadDTO downloadDTO = result.get();
            assertNotNull(downloadDTO);
            assertEquals(document.getDocumentName(), downloadDTO.getFilename());
            assertEquals(document.getContentType(), downloadDTO.getContentType());
            assertEquals(fileContent.length, downloadDTO.getContentLength());
        }
        
        @Test
        @DisplayName("Download fails if document belongs to different verification")
        void downloadFailsForWrongVerification() {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            Long wrongVerificationId = 999L;
            
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.findById(wrongVerificationId)).thenReturn(Optional.of(
                    VerificationRequest.builder()
                            .id(wrongVerificationId)
                            .firstOfficer(firstOfficer)
                            .status(VerificationStatus.IN_REVIEW)
                            .build()));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            
            // Act & Assert
            assertThrows(DocumentAccessDeniedException.class, () -> 
                    documentService.downloadDocumentForOfficer(
                            document.getId(), wrongVerificationId, firstOfficer.getId()).get());
        }
        
        @Test
        @DisplayName("Get document metadata for officer")
        void getDocumentMetadataForOfficer() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            
            // Act
            CompletableFuture<DocumentResponseDTO> result = documentService.getDocumentMetadataForOfficer(
                    document.getId(), verification.getId(), firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(document.getId(), result.get().getId());
        }
    }
    
    // ==================== List Documents Tests ====================
    
    @Nested
    @DisplayName("List Documents Tests")
    class ListDocumentsTests {
        
        @Test
        @DisplayName("Customer can list their own documents")
        void customerCanListOwnDocuments() throws Exception {
            // Arrange
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.findByVerificationRequestId(verification.getId())).thenReturn(List.of(document));
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.getDocumentsByVerificationId(
                    verification.getId(), customer.getId());
            
            // Assert
            assertNotNull(result.get());
            assertEquals(1, result.get().size());
        }
        
        @Test
        @DisplayName("Requestor can list documents from verification they created")
        void requestorCanListDocuments() throws Exception {
            // Arrange
            when(userRepository.findById(requestor.getId())).thenReturn(Optional.of(requestor));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.findByVerificationRequestId(verification.getId())).thenReturn(List.of(document));
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.getDocumentsByVerificationId(
                    verification.getId(), requestor.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Assigned officer can list documents")
        void assignedOfficerCanListDocuments() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.IN_REVIEW);
            when(userRepository.findById(firstOfficer.getId())).thenReturn(Optional.of(firstOfficer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.findByVerificationRequestId(verification.getId())).thenReturn(List.of(document));
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.getDocumentsByVerificationId(
                    verification.getId(), firstOfficer.getId());
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Unauthorized user cannot list documents")
        void unauthorizedUserCannotListDocuments() {
            // Arrange
            User unauthorizedUser = User.builder()
                    .id(99L)
                    .role(Role.CUSTOMER)
                    .build();
            
            when(userRepository.findById(unauthorizedUser.getId())).thenReturn(Optional.of(unauthorizedUser));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            
            // Act & Assert
            assertThrows(DocumentAccessDeniedException.class, () -> 
                    documentService.getDocumentsByVerificationId(verification.getId(), unauthorizedUser.getId()).get());
        }
    }
    
    // ==================== Legacy Methods Tests ====================
    
    @Nested
    @DisplayName("Legacy Methods Tests")
    class LegacyMethodsTests {
        
        @Test
        @DisplayName("Legacy uploadDocumentsByCustomer delegates to uploadDocuments")
        void legacyUploadByCustomer() throws Exception {
            // Arrange
            verification.setStatus(VerificationStatus.PENDING);
            MockMultipartFile file = new MockMultipartFile(
                    "file", "test.pdf", "application/pdf", "test content".getBytes());
            
            when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
            when(verificationRequestRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
            when(documentRepository.save(any(Document.class))).thenReturn(document);
            when(minioService.uploadFile(any(), anyString())).thenReturn("url");
            when(verificationRequestRepository.save(any(VerificationRequest.class))).thenReturn(verification);
            
            // Act
            CompletableFuture<List<DocumentResponseDTO>> result = documentService.uploadDocumentsByCustomer(
                    customer.getId(), verification.getId(), new MultipartFile[]{file}, "PAN");
            
            // Assert
            assertNotNull(result.get());
        }
        
        @Test
        @DisplayName("Legacy deleteDocument without userId works")
        void legacyDeleteDocument() throws Exception {
            // Arrange
            when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
            doNothing().when(minioService).deleteFile(anyString());
            doNothing().when(documentRepository).delete(any(Document.class));
            
            // Act
            CompletableFuture<Void> result = documentService.deleteDocument(document.getId());
            
            // Assert
            assertNull(result.get());
        }
    }
}
