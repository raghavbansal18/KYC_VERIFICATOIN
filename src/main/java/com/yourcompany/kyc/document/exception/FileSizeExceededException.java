package com.yourcompany.kyc.document.exception;

/**
 * Exception thrown when a file exceeds the maximum allowed size.
 */
public class FileSizeExceededException extends RuntimeException {
    
    private final String fileName;
    private final long fileSize;
    private final long maxSize;
    
    public FileSizeExceededException(String fileName, long fileSize, long maxSize) {
        super(String.format(
            "File '%s' exceeds maximum size. Size: %d bytes, Max allowed: %d bytes (%d MB)",
            fileName, fileSize, maxSize, maxSize / (1024 * 1024)));
        this.fileName = fileName;
        this.fileSize = fileSize;
        this.maxSize = maxSize;
    }
    
    public String getFileName() {
        return fileName;
    }
    
    public long getFileSize() {
        return fileSize;
    }
    
    public long getMaxSize() {
        return maxSize;
    }
}
