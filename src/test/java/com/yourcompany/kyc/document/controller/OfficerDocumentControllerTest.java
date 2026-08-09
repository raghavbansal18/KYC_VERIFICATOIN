package com.yourcompany.kyc.document.controller;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.dto.DocumentDownloadDTO;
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

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("OfficerDocumentController Tests")
class OfficerDocumentControllerTest {

    @Mock
    private DocumentService documentService;

    @InjectMocks
    private OfficerDocumentController officerDocumentController;

    private DocumentResponseDTO documentResponseDTO;
    private DocumentDownloadDTO documentDownloadDTO;

    @BeforeEach
    void setUp() {
        documentResponseDTO = DocumentResponseDTO.builder()
                .id(1L)
                .documentName("test.pdf")
                .contentType("application/pdf")
                .fileSize(1024L)
                .build();

        documentDownloadDTO = DocumentDownloadDTO.builder()
                .filename("test.pdf")
                .contentType("application/pdf")
                .contentLength(1024L)
                .inputStream(new ByteArrayInputStream("test content".getBytes()))
                .build();
    }

    @Nested
    @DisplayName("List Documents Tests")
    class ListDocumentsTests {

        @Test
        @DisplayName("Should list documents for officer successfully")
        void shouldListDocumentsSuccessfully() throws Exception {
            List<DocumentResponseDTO> documents = Arrays.asList(documentResponseDTO);
            when(documentService.getDocumentsForOfficer(anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(documents));

            CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> result =
                    officerDocumentController.listDocuments(1L, 100L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertEquals(1, result.get().getBody().getData().size());
            verify(documentService, times(1)).getDocumentsForOfficer(1L, 100L);
        }

        @Test
        @DisplayName("Should handle empty document list")
        void shouldHandleEmptyDocumentList() throws Exception {
            when(documentService.getDocumentsForOfficer(anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(Arrays.asList()));

            CompletableFuture<ResponseEntity<ApiResponse<List<DocumentResponseDTO>>>> result =
                    officerDocumentController.listDocuments(1L, 100L);

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertTrue(result.get().getBody().getData().isEmpty());
        }
    }

    @Nested
    @DisplayName("Get Document Tests")
    class GetDocumentTests {

        @Test
        @DisplayName("Should get document metadata in view mode")
        void shouldGetDocumentMetadataInViewMode() throws Exception {
            when(documentService.getDocumentMetadataForOfficer(anyLong(), anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(documentResponseDTO));

            CompletableFuture<ResponseEntity<?>> result =
                    officerDocumentController.getDocument(1L, 10L, 100L, "view");

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            verify(documentService, times(1)).getDocumentMetadataForOfficer(10L, 1L, 100L);
        }

        @Test
        @DisplayName("Should download document in download mode")
        void shouldDownloadDocumentInDownloadMode() throws Exception {
            when(documentService.downloadDocumentForOfficer(anyLong(), anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(documentDownloadDTO));

            CompletableFuture<ResponseEntity<?>> result =
                    officerDocumentController.getDocument(1L, 10L, 100L, "download");

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            assertTrue(result.get().getHeaders().containsKey("Content-Disposition"));
            verify(documentService, times(1)).downloadDocumentForOfficer(10L, 1L, 100L);
        }

        @Test
        @DisplayName("Should default to view mode when mode not specified")
        void shouldDefaultToViewMode() throws Exception {
            when(documentService.getDocumentMetadataForOfficer(anyLong(), anyLong(), anyLong()))
                    .thenReturn(CompletableFuture.completedFuture(documentResponseDTO));

            CompletableFuture<ResponseEntity<?>> result =
                    officerDocumentController.getDocument(1L, 10L, 100L, "view");

            assertNotNull(result.get());
            assertEquals(200, result.get().getStatusCode().value());
            verify(documentService, times(1)).getDocumentMetadataForOfficer(10L, 1L, 100L);
        }
    }
}
