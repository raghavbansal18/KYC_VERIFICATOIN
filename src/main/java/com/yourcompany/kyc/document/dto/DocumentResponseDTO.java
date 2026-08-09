package com.yourcompany.kyc.document.dto;

import com.yourcompany.kyc.document.enums.DocumentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO for document response - contains metadata only, never encrypted content.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponseDTO {
    
    private Long id;
    private Long verificationRequestId;
    private Long uploadedById;
    private String uploadedByName;
    private String uploadedByRole;
    private String documentName;
    private DocumentType documentType;
    private String fileExtension;
    private String contentType;
    private Long fileSize;
    private String folderName;
    private LocalDateTime uploadedAt;
}
