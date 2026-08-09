package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.DocumentResponseDTO;
import com.yourcompany.kyc.document.service.DocumentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DocumentController Tests")
class DocumentControllerTest {

    @Mock
    private DocumentService documentService;

    @InjectMocks
    private DocumentController documentController;

    private DocumentResponseDTO documentResponseDTO;
    private MockMultipartFile mockFile;

    @BeforeEach
    void setUp() {
        documentResponseDTO = DocumentResponseDTO.builder()
                .id(1L)
                .documentName("test.pdf")
                .contentType("application/pdf")
                .fileSize(1024L)
                .build();

        mockFile = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "test content".getBytes()
        );
    }

    @Nested
    @DisplayName("Document Upload Tests")
    class DocumentUploadTests {

        @Test
        @DisplayName("Should upload single document successfully")
        void shouldUploadSingleDocumentSuccessfully() throws Exception {
            List<DocumentResponseDTO> documents = Arrays.asList(documentResponseDTO);
            when(documentService.uploadDocuments(anyLong(), anyLong(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(documents));

            List<MultipartFile> files = Arrays.asList(mockFile);
            CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> result =
                    documentController.uploadDocuments(1L, 100L, "PASSPORT", files);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            assertTrue(result.get().getBody().getMessage().contains("1 document(s) uploaded successfully"));
            verify(documentService, times(1)).uploadDocuments(eq(100L), eq(1L), any(), eq("PASSPORT"));
        }

        @Test
        @DisplayName("Should upload multiple documents successfully")
        void shouldUploadMultipleDocumentsSuccessfully() throws Exception {
            DocumentResponseDTO doc2 = DocumentResponseDTO.builder()
                    .id(2L)
                    .documentName("test2.pdf")
                    .contentType("application/pdf")
                    .fileSize(2048L)
                    .build();

            List<DocumentResponseDTO> documents = Arrays.asList(documentResponseDTO, doc2);
            when(documentService.uploadDocuments(anyLong(), anyLong(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(documents));

            MockMultipartFile mockFile2 = new MockMultipartFile(
                    "file",
                    "test2.pdf",
                    "application/pdf",
                    "test content 2".getBytes()
            );

            List<MultipartFile> files = Arrays.asList(mockFile, mockFile2);
            CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> result =
                    documentController.uploadDocuments(1L, 100L, "PASSPORT", files);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertEquals(2, result.get().getBody().getData().size());
            assertTrue(result.get().getBody().getMessage().contains("2 document(s) uploaded successfully"));
            verify(documentService, times(1)).uploadDocuments(anyLong(), anyLong(), any(), anyString());
        }

        @Test
        @DisplayName("Should upload documents with different document types")
        void shouldUploadDocumentsWithDifferentTypes() throws Exception {
            List<DocumentResponseDTO> documents = Arrays.asList(documentResponseDTO);
            when(documentService.uploadDocuments(anyLong(), anyLong(), any(), anyString()))
                    .thenReturn(CompletableFuture.completedFuture(documents));

            List<MultipartFile> files = Arrays.asList(mockFile);
            String[] documentTypes = {"PASSPORT", "DRIVER_LICENSE", "NATIONAL_ID"};

            for (String docType : documentTypes) {
                CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> result =
                        documentController.uploadDocuments(1L, 100L, docType, files);

                assertNotNull(result.get());
                assertEquals(200, result.get().getStatusCode().value());
                verify(documentService).uploadDocuments(eq(100L), eq(1L), any(), eq(docType));
            }
        }
    }

    @Nested
    @DisplayName("Document Retrieval Tests")
    class DocumentRetrievalTests {

        @Test
        @DisplayName("Should get documents by verification ID successfully")
        void shouldGetDocumentsByVerificationIdSuccessfully() throws Exception {
            List<DocumentResponseDTO> documents = Arrays.asList(documentResponseDTO);
            when(documentService.getDocumentsByVerificationId(anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(documents));

            CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> result =
                    documentController.getDocuments(1L, 100L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals(1, result.get().getBody().getData().size());
            verify(documentService, times(1)).getDocumentsByVerificationId(1L, 100L);
        }

        @Test
        @DisplayName("Should handle empty document list")
        void shouldHandleEmptyDocumentList() throws Exception {
            when(documentService.getDocumentsByVerificationId(anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(Arrays.asList()));

            CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> result =
                    documentController.getDocuments(1L, 100L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertTrue(result.get().getBody().getData().isEmpty());
        }

        @Test
        @DisplayName("Should get documents for different users")
        void shouldGetDocumentsForDifferentUsers() throws Exception {
            List<DocumentResponseDTO> documents = Arrays.asList(documentResponseDTO);
            when(documentService.getDocumentsByVerificationId(anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(documents));

            Long[] userIds = {100L, 200L, 300L};
            for (Long userId : userIds) {
                CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> result =
                        documentController.getDocuments(1L, userId);

                assertNotNull(result.get());
                assertEquals(200, result.get().getStatusCode().value());
                verify(documentService).getDocumentsByVerificationId(1L, userId);
            }
        }
    }

    @Nested
    @DisplayName("Document Deletion Tests")
    class DocumentDeletionTests {

        @Test
        @DisplayName("Should delete document successfully")
        void shouldDeleteDocumentSuccessfully() throws Exception {
            when(documentService.deleteDocument(anyLong(), anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(null));

            CompletableFuture<ResponseEntity<ApiResponse<Void>>> result =
                    documentController.deleteDocument(1L, 10L, 100L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertNotNull(result.get().getBody());
            assertEquals("Document deleted successfully", result.get().getBody().getMessage());
            verify(documentService, times(1)).deleteDocument(10L, 100L, 1L);
        }

        @Test
        @DisplayName("Should delete multiple documents")
        void shouldDeleteMultipleDocuments() throws Exception {
            when(documentService.deleteDocument(anyLong(), anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(null));

            Long[] documentIds = {10L, 20L, 30L};
            for (Long docId : documentIds) {
                CompletableFuture<ResponseEntity<ApiResponse<Void>>> result =
                        documentController.deleteDocument(1L, docId, 100L);

                assertNotNull(result.get());
                assertEquals(200, result.get().getStatusCode().value());
                verify(documentService).deleteDocument(docId, 100L, 1L);
            }
        }

        @Test
        @DisplayName("Should handle document deletion for different verifications")
        void shouldHandleDocumentDeletionForDifferentVerifications() throws Exception {
            when(documentService.deleteDocument(anyLong(), anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(null));

            Long[] verificationIds = {1L, 2L, 3L};
            for (Long verificationId : verificationIds) {
                CompletableFuture<ResponseEntity<ApiResponse<Void>>> result =
                        documentController.deleteDocument(verificationId, 10L, 100L);

                assertNotNull(result.get());
                assertEquals(200, result.get().getStatusCode().value());
                verify(documentService).deleteDocument(10L, 100L, verificationId);
            }
        }
    }
}
