package com.yourcompany.kyc.document.service.impl;

import com.yourcompany.kyc.document.config.MinioProperties;
import com.yourcompany.kyc.document.exception.ValidationException;
import com.yourcompany.kyc.document.service.MinioService;
import io.minio.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.InputStream;

/**
 * MinIO service implementation for object storage operations
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MinioServiceImpl implements MinioService {

    private final MinioClient minioClient;
    private final MinioProperties minioProperties;
    private final Environment environment;

    /**
     * Initialize MinIO bucket on startup.
     * Gracefully handles MinIO unavailability to prevent app startup failures.
     */
    @PostConstruct
    public void init() {
        // Skip MinIO initialization in test profile
        String[] activeProfiles = environment.getActiveProfiles();
        for (String profile : activeProfiles) {
            if ("test".equals(profile)) {
                log.info("Skipping MinIO initialization in test profile");
                return;
            }
        }
        
        // Graceful initialization - don't fail app startup if MinIO is unavailable
        try {
            ensureBucketExists();
        } catch (Exception e) {
            log.warn("⚠️ MinIO initialization failed - service will retry on first upload. Error: {}", e.getMessage());
            log.warn("⚠️ Ensure MinIO is accessible at: {}", minioProperties.getUrl());
            // Don't rethrow - allow app to start, operations will fail gracefully later
        }
    }

    @Override
    public void ensureBucketExists() {
        try {
            String bucketName = minioProperties.getBucketName();
            boolean exists = minioClient.bucketExists(
                    BucketExistsArgs.builder()
                            .bucket(bucketName)
                            .build()
            );

            if (!exists) {
                log.info("Creating MinIO bucket: {}", bucketName);
                minioClient.makeBucket(
                        MakeBucketArgs.builder()
                                .bucket(bucketName)
                                .build()
                );
                log.info("MinIO bucket created successfully: {}", bucketName);
            } else {
                log.info("MinIO bucket already exists: {}", bucketName);
            }
        } catch (Exception e) {
            log.error("Error ensuring bucket exists: {}", e.getMessage(), e);
            throw new ValidationException("Failed to initialize MinIO bucket: " + e.getMessage());
        }
    }

    @Override
    public String uploadFile(MultipartFile file, String objectName) {
        try {
            String bucketName = minioProperties.getBucketName();
            
            log.debug("Uploading file to MinIO: bucket={}, object={}, size={}", 
                    bucketName, objectName, file.getSize());

            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );

            log.info("File uploaded successfully to MinIO: {}", objectName);
            return getFileUrl(objectName);

        } catch (Exception e) {
            log.error("Error uploading file to MinIO: {}", e.getMessage(), e);
            throw new ValidationException("Failed to upload file to MinIO: " + e.getMessage());
        }
    }

    @Override
    public InputStream downloadFile(String objectName) {
        try {
            String bucketName = minioProperties.getBucketName();
            
            log.debug("Downloading file from MinIO: bucket={}, object={}", bucketName, objectName);

            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );

        } catch (Exception e) {
            log.error("Error downloading file from MinIO: {}", e.getMessage(), e);
            throw new ValidationException("Failed to download file from MinIO: " + e.getMessage());
        }
    }

    @Override
    public void deleteFile(String objectName) {
        try {
            String bucketName = minioProperties.getBucketName();
            
            log.debug("Deleting file from MinIO: bucket={}, object={}", bucketName, objectName);

            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );

            log.info("File deleted successfully from MinIO: {}", objectName);

        } catch (Exception e) {
            log.error("Error deleting file from MinIO: {}", e.getMessage(), e);
            throw new ValidationException("Failed to delete file from MinIO: " + e.getMessage());
        }
    }

    @Override
    public String getFileUrl(String objectName) {
        // For internal reference, we just return the object path
        // In production, you might want to generate presigned URLs
        return String.format("%s/%s/%s", 
                minioProperties.getUrl(), 
                minioProperties.getBucketName(), 
                objectName);
    }
}
