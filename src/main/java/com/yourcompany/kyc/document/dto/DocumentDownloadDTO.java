package com.yourcompany.kyc.document.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.InputStream;

/**
 * DTO for document download response.
 * Contains decrypted file stream and metadata for HTTP response headers.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentDownloadDTO {
    
    /**
     * Original filename for Content-Disposition header
     */
    private String filename;
    
    /**
     * MIME type for Content-Type header (e.g., application/pdf, image/png)
     */
    private String contentType;
    
    /**
     * File size for Content-Length header
     */
    private long contentLength;
    
    /**
     * Decrypted file content stream
     */
    private InputStream inputStream;
}
