package com.yourcompany.kyc.document.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * Service for MinIO object storage operations
 */
public interface MinioService {
    
    /**
     * Upload a file to MinIO
     * 
     * @param file the file to upload
     * @param objectName the name/path of the object in MinIO
     * @return the URL or path of the uploaded file
     */
    String uploadFile(MultipartFile file, String objectName);
    
    /**
     * Download a file from MinIO
     * 
     * @param objectName the name/path of the object in MinIO
     * @return InputStream of the file
     */
    InputStream downloadFile(String objectName);
    
    /**
     * Delete a file from MinIO
     * 
     * @param objectName the name/path of the object in MinIO
     */
    void deleteFile(String objectName);
    
    /**
     * Check if bucket exists, create if not
     */
    void ensureBucketExists();
    
    /**
     * Get the URL for accessing a file
     * 
     * @param objectName the name/path of the object
     * @return the URL to access the file
     */
    String getFileUrl(String objectName);
}
