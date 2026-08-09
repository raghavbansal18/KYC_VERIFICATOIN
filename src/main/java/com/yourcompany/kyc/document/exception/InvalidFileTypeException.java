package com.yourcompany.kyc.document.exception;

import java.util.Set;

/**
 * Exception thrown when a user attempts to upload a file with an unsupported type.
 * 
 * Allowed types: PDF, JPG, JPEG, PNG
 */
public class InvalidFileTypeException extends RuntimeException {
    
    private final String fileName;
    private final String fileType;
    private final Set<String> allowedTypes;
    
    public InvalidFileTypeException(String fileName, String fileType, Set<String> allowedTypes) {
        super(String.format(
            "Invalid file type for '%s': '%s'. Allowed types: %s",
            fileName, fileType, allowedTypes));
        this.fileName = fileName;
        this.fileType = fileType;
        this.allowedTypes = allowedTypes;
    }
    
    public String getFileName() {
        return fileName;
    }
    
    public String getFileType() {
        return fileType;
    }
    
    public Set<String> getAllowedTypes() {
        return allowedTypes;
    }
}
