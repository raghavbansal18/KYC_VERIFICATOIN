package com.yourcompany.kyc.document.entity;

import com.yourcompany.kyc.document.enums.DocumentType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Document entity - Stores document metadata only.
 * 
 * KEY DESIGN DECISIONS:
 * - Actual files are stored in MinIO (encrypted with AES-256-GCM)
 * - Only metadata stored in database for security
 * - encryptedObjectName references the MinIO object path
 * - originalFilename preserved for download response
 * 
 * Storage Format in MinIO:
 * bucket/customerId_verificationId/encrypted_filename.enc
 */
@Entity
@Table(name = "documents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "verification_request_id", nullable = false)
    private VerificationRequest verificationRequest;

    /**
     * User who uploaded the document.
     * Can be CUSTOMER (self-upload) or VERIFICATION_REQUESTOR (on behalf of customer).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;

    /**
     * Original filename as uploaded by user.
     * Preserved for download Content-Disposition header.
     */
    @Column(name = "document_name", nullable = false)
    private String documentName;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 50)
    private DocumentType documentType;

    @Column(name = "file_extension", length = 50)
    private String fileExtension;

    /**
     * Folder structure in MinIO: customerId_verificationId
     */
    @Column(name = "folder_name")
    private String folderName;

    /**
     * Full object path in MinIO for the encrypted file.
     * Format: customerId_verificationId/uuid_filename.enc
     */
    @Column(name = "storage_object_name")
    private String storageObjectName;

    /**
     * Content type of the original file (e.g., application/pdf, image/png)
     */
    @Column(name = "content_type", length = 100)
    private String contentType;

    /**
     * Original file size in bytes (before encryption)
     */
    @Column(name = "file_size")
    private Long fileSize;

    @CreationTimestamp
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;
}
