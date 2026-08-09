package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.config.MinioProperties;
import com.yourcompany.kyc.document.exception.ValidationException;
import com.yourcompany.kyc.document.service.impl.MinioServiceImpl;
import io.minio.MinioClient;
import io.minio.GetObjectResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MinioServiceTest {
    
    @Mock
    private MinioClient minioClient;
    
    @Mock
    private MinioProperties minioProperties;
    
    @Mock
    private Environment environment;
    
    @InjectMocks
    private MinioServiceImpl minioService;
    
    private MultipartFile file;
    private String objectName;
    private String bucketName;
    
    @BeforeEach
    void setUp() {
        file = new MockMultipartFile(
                "file", "test.pdf", "application/pdf", "test content".getBytes());
        objectName = "test/object.pdf";
        bucketName = "test-bucket";
    }
    
    @Nested
    @DisplayName("Upload File Tests")
    class UploadFileTests {
        
        @Test
        @DisplayName("Upload file successfully")
        void uploadFileSuccessfully() throws Exception {
            // Arrange
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            when(minioProperties.getUrl()).thenReturn("http://localhost:9000");
            io.minio.ObjectWriteResponse response = mock(io.minio.ObjectWriteResponse.class);
            when(minioClient.putObject(any())).thenReturn(response);
            
            // Act
            String result = minioService.uploadFile(file, objectName);
            
            // Assert
            assertNotNull(result);
            verify(minioClient, times(1)).putObject(any());
        }
        
        @Test
        @DisplayName("Upload file with exception throws ValidationException")
        void uploadFileWithException() throws Exception {
            // Arrange
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            doThrow(new RuntimeException("Upload failed")).when(minioClient).putObject(any());
            
            // Act & Assert
            assertThrows(ValidationException.class, () -> 
                    minioService.uploadFile(file, objectName));
        }
    }
    
    @Nested
    @DisplayName("Download File Tests")
    class DownloadFileTests {
        
        @Test
        @DisplayName("Download file successfully")
        void downloadFileSuccessfully() throws Exception {
            // Arrange
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            GetObjectResponse getObjectResponse = mock(GetObjectResponse.class);
            when(minioClient.getObject(any())).thenReturn(getObjectResponse);
            
            // Act
            InputStream result = minioService.downloadFile(objectName);
            
            // Assert
            assertNotNull(result);
            verify(minioClient, times(1)).getObject(any());
        }
        
        @Test
        @DisplayName("Download file with exception throws ValidationException")
        void downloadFileWithException() throws Exception {
            // Arrange
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            when(minioClient.getObject(any())).thenThrow(new RuntimeException("Download failed"));
            
            // Act & Assert
            assertThrows(ValidationException.class, () -> 
                    minioService.downloadFile(objectName));
        }
    }
    
    @Nested
    @DisplayName("Delete File Tests")
    class DeleteFileTests {
        
        @Test
        @DisplayName("Delete file successfully")
        void deleteFileSuccessfully() throws Exception {
            // Arrange
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            doNothing().when(minioClient).removeObject(any());
            
            // Act
            minioService.deleteFile(objectName);
            
            // Assert
            verify(minioClient, times(1)).removeObject(any());
        }
        
        @Test
        @DisplayName("Delete file with exception throws ValidationException")
        void deleteFileWithException() throws Exception {
            // Arrange
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            doThrow(new RuntimeException("Delete failed")).when(minioClient).removeObject(any());
            
            // Act & Assert
            assertThrows(ValidationException.class, () -> 
                    minioService.deleteFile(objectName));
        }
    }
    
    @Nested
    @DisplayName("Ensure Bucket Exists Tests")
    class EnsureBucketExistsTests {
        
        @Test
        @DisplayName("Ensure bucket exists when bucket already exists")
        void ensureBucketExistsWhenBucketExists() throws Exception {
            // Arrange
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            when(minioClient.bucketExists(any())).thenReturn(true);
            
            // Act
            minioService.ensureBucketExists();
            
            // Assert
            verify(minioClient, times(1)).bucketExists(any());
            verify(minioClient, never()).makeBucket(any());
        }
        
        @Test
        @DisplayName("Ensure bucket exists when bucket does not exist")
        void ensureBucketExistsWhenBucketNotExists() throws Exception {
            // Arrange
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            when(minioClient.bucketExists(any())).thenReturn(false);
            doNothing().when(minioClient).makeBucket(any());
            
            // Act
            minioService.ensureBucketExists();
            
            // Assert
            verify(minioClient, times(1)).bucketExists(any());
            verify(minioClient, times(1)).makeBucket(any());
        }
        
        @Test
        @DisplayName("Ensure bucket exists with exception throws ValidationException")
        void ensureBucketExistsWithException() throws Exception {
            // Arrange
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            when(minioClient.bucketExists(any())).thenThrow(new RuntimeException("Bucket check failed"));
            
            // Act & Assert
            assertThrows(ValidationException.class, () -> 
                    minioService.ensureBucketExists());
        }
    }
    
    @Nested
    @DisplayName("Get File URL Tests")
    class GetFileUrlTests {
        
        @Test
        @DisplayName("Get file URL successfully")
        void getFileUrlSuccessfully() {
            // Arrange
            when(minioProperties.getUrl()).thenReturn("http://localhost:9000");
            when(minioProperties.getBucketName()).thenReturn(bucketName);
            
            // Act
            String result = minioService.getFileUrl(objectName);
            
            // Assert
            assertNotNull(result);
            assertTrue(result.contains(bucketName));
            assertTrue(result.contains(objectName));
        }
    }
}

