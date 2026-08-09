package com.yourcompany.kyc.document.exception;

/**
 * Exception thrown when a user attempts to access a document they are not authorized to view.
 * 
 * This is used for:
 * - Officer not assigned to verification
 * - User not owning the document
 * - Role mismatch (e.g., customer trying officer endpoint)
 */
public class DocumentAccessDeniedException extends RuntimeException {
    
    private final Long documentId;
    private final Long userId;
    private final String reason;
    
    public DocumentAccessDeniedException(String message) {
        super(message);
        this.documentId = null;
        this.userId = null;
        this.reason = message;
    }
    
    public DocumentAccessDeniedException(Long documentId, Long userId, String reason) {
        super(String.format("Access denied to document %d for user %d: %s", documentId, userId, reason));
        this.documentId = documentId;
        this.userId = userId;
        this.reason = reason;
    }
    
    public Long getDocumentId() {
        return documentId;
    }
    
    public Long getUserId() {
        return userId;
    }
    
    public String getReason() {
        return reason;
    }
}
