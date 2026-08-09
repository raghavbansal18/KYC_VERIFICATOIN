package com.yourcompany.kyc.document.dto;

import com.yourcompany.kyc.document.enums.DocumentType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.multipart.MultipartFile;

/**
 * DTO for document upload requests
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentUploadDTO {
    
    @NotNull(message = "Verification ID is required - specify which verification request these documents belong to")
    private Long verificationId;
    
    @NotNull(message = "Document type is required - specify one of: PAN, AADHAAR, PASSPORT, DRIVING_LICENSE, VOTER_ID, BANK_STATEMENT, UTILITY_BILL, OTHER")
    private DocumentType documentType;
    
    @NotNull(message = "At least one file is required - please select files to upload")
    private MultipartFile[] files;
    
    private String folderName; // Optional, will be auto-generated if not provided
}
