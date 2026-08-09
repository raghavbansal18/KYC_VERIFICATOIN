package com.yourcompany.kyc.document.exception;

import com.yourcompany.kyc.document.dto.ApiResponse;
import com.yourcompany.kyc.document.enums.KycAction;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {
    
    private GlobalExceptionHandler exceptionHandler;
    
    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }
    
    @Nested
    @DisplayName("Handle NotFoundException Tests")
    class HandleNotFoundExceptionTests {
        
        @Test
        @DisplayName("Handle NotFoundException returns 404")
        void handleNotFoundException() {
            // Arrange
            NotFoundException ex = new NotFoundException("Resource not found");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleNotFound(ex);
            
            // Assert
            assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
            assertNotNull(response.getBody());
            assertFalse(response.getBody().isSuccess());
        }
    }
    
    @Nested
    @DisplayName("Handle ValidationException Tests")
    class HandleValidationExceptionTests {
        
        @Test
        @DisplayName("Handle ValidationException returns 400")
        void handleValidationException() {
            // Arrange
            ValidationException ex = new ValidationException("Validation failed");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleValidation(ex);
            
            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle ConflictException Tests")
    class HandleConflictExceptionTests {
        
        @Test
        @DisplayName("Handle ConflictException returns 409")
        void handleConflictException() {
            // Arrange
            ConflictException ex = new ConflictException("Conflict occurred");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleConflict(ex);
            
            // Assert
            assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle AuthorizationException Tests")
    class HandleAuthorizationExceptionTests {
        
        @Test
        @DisplayName("Handle AuthorizationException returns 403")
        void handleAuthorizationException() {
            // Arrange
            AuthorizationException ex = new AuthorizationException("Access denied");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleAuthorization(ex);
            
            // Assert
            assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle BusinessLimitExceededException Tests")
    class HandleBusinessLimitExceededExceptionTests {
        
        @Test
        @DisplayName("Handle BusinessLimitExceededException returns 429")
        void handleBusinessLimitExceededException() {
            // Arrange
            BusinessLimitExceededException ex = new BusinessLimitExceededException(
                    "Limit exceeded", "YEARLY_KYC_REQUEST", 5, 4);
            
            // Act
            ResponseEntity<ApiResponse<Map<String, Object>>> response = exceptionHandler.handleBusinessLimitExceeded(ex);
            
            // Assert
            assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle InvalidStateTransitionException Tests")
    class HandleInvalidStateTransitionExceptionTests {
        
        @Test
        @DisplayName("Handle InvalidStateTransitionException returns 409")
        void handleInvalidStateTransitionException() {
            // Arrange
            InvalidStateTransitionException ex = new InvalidStateTransitionException(
                    100L, VerificationStatus.APPROVED, KycAction.FIRST_APPROVE);
            
            // Act
            ResponseEntity<ApiResponse<Map<String, Object>>> response = exceptionHandler.handleInvalidStateTransition(ex);
            
            // Assert
            assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle DocumentAccessDeniedException Tests")
    class HandleDocumentAccessDeniedExceptionTests {
        
        @Test
        @DisplayName("Handle DocumentAccessDeniedException returns 403")
        void handleDocumentAccessDeniedException() {
            // Arrange
            DocumentAccessDeniedException ex = new DocumentAccessDeniedException(
                    100L, 1L, "Access denied");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleDocumentAccessDenied(ex);
            
            // Assert
            assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle InvalidDocumentStateException Tests")
    class HandleInvalidDocumentStateExceptionTests {
        
        @Test
        @DisplayName("Handle InvalidDocumentStateException returns 409")
        void handleInvalidDocumentStateException() {
            // Arrange
            InvalidDocumentStateException ex = new InvalidDocumentStateException(
                    100L, VerificationStatus.APPROVED, "upload document");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleInvalidDocumentState(ex);
            
            // Assert
            assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle InvalidFileTypeException Tests")
    class HandleInvalidFileTypeExceptionTests {
        
        @Test
        @DisplayName("Handle InvalidFileTypeException returns 400")
        void handleInvalidFileTypeException() {
            // Arrange
            InvalidFileTypeException ex = new InvalidFileTypeException(
                    "test.exe", "exe", null);
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleInvalidFileType(ex);
            
            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle FileSizeExceededException Tests")
    class HandleFileSizeExceededExceptionTests {
        
        @Test
        @DisplayName("Handle FileSizeExceededException returns 413")
        void handleFileSizeExceededException() {
            // Arrange
            FileSizeExceededException ex = new FileSizeExceededException(
                    "test.pdf", 10485761L, 10485760L);
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleFileSizeExceeded(ex);
            
            // Assert
            assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle MethodArgumentNotValidException Tests")
    class HandleMethodArgumentNotValidExceptionTests {
        
        @Test
        @DisplayName("Handle MethodArgumentNotValidException returns 400")
        void handleMethodArgumentNotValidException() {
            // Arrange
            MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
            org.springframework.validation.BindingResult bindingResult = mock(org.springframework.validation.BindingResult.class);
            FieldError fieldError = new FieldError("object", "field", "error message");
            
            when(ex.getBindingResult()).thenReturn(bindingResult);
            when(bindingResult.getAllErrors()).thenReturn(java.util.Arrays.asList(fieldError));
            
            // Act
            ResponseEntity<ApiResponse<Map<String, String>>> response = exceptionHandler.handleValidationExceptions(ex);
            
            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle MissingRequestHeaderException Tests")
    class HandleMissingRequestHeaderExceptionTests {
        
        @Test
        @DisplayName("Handle MissingRequestHeaderException returns 400")
        void handleMissingRequestHeaderException() {
            // Arrange
            MissingRequestHeaderException ex = new MissingRequestHeaderException(
                    "X-User-Id", null);
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleMissingHeader(ex);
            
            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle MissingServletRequestParameterException Tests")
    class HandleMissingServletRequestParameterExceptionTests {
        
        @Test
        @DisplayName("Handle MissingServletRequestParameterException returns 400")
        void handleMissingServletRequestParameterException() {
            // Arrange
            MissingServletRequestParameterException ex = new MissingServletRequestParameterException(
                    "userId", "Long");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleMissingParameter(ex);
            
            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle MissingServletRequestPartException Tests")
    class HandleMissingServletRequestPartExceptionTests {
        
        @Test
        @DisplayName("Handle MissingServletRequestPartException returns 400")
        void handleMissingServletRequestPartException() {
            // Arrange
            MissingServletRequestPartException ex = new MissingServletRequestPartException(
                    "file");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleMissingFilePart(ex);
            
            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle MethodArgumentTypeMismatchException Tests")
    class HandleMethodArgumentTypeMismatchExceptionTests {
        
        @Test
        @DisplayName("Handle MethodArgumentTypeMismatchException returns 400")
        void handleMethodArgumentTypeMismatchException() {
            // Arrange
            MethodArgumentTypeMismatchException ex = new MethodArgumentTypeMismatchException(
                    "invalid", Long.class, "userId", null, null);
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleTypeMismatch(ex);
            
            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle HttpMessageNotReadableException Tests")
    class HandleHttpMessageNotReadableExceptionTests {
        
        @Test
        @DisplayName("Handle HttpMessageNotReadableException returns 400")
        void handleHttpMessageNotReadableException() {
            // Arrange
            HttpMessageNotReadableException ex = mock(HttpMessageNotReadableException.class);
            when(ex.getMessage()).thenReturn("Invalid JSON");
            when(ex.getMostSpecificCause()).thenReturn(new RuntimeException("Parse error"));
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleInvalidJson(ex);
            
            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle MaxUploadSizeExceededException Tests")
    class HandleMaxUploadSizeExceededExceptionTests {
        
        @Test
        @DisplayName("Handle MaxUploadSizeExceededException returns 413")
        void handleMaxUploadSizeExceededException() {
            // Arrange
            MaxUploadSizeExceededException ex = new MaxUploadSizeExceededException(10485760L);
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleMaxSizeException(ex);
            
            // Assert
            assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle IllegalArgumentException Tests")
    class HandleIllegalArgumentExceptionTests {
        
        @Test
        @DisplayName("Handle IllegalArgumentException returns 400")
        void handleIllegalArgumentException() {
            // Arrange
            IllegalArgumentException ex = new IllegalArgumentException("Invalid argument");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleIllegalArgument(ex);
            
            // Assert
            assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
    
    @Nested
    @DisplayName("Handle General Exception Tests")
    class HandleGeneralExceptionTests {
        
        @Test
        @DisplayName("Handle general Exception returns 500")
        void handleGeneralException() {
            // Arrange
            Exception ex = new Exception("Unexpected error");
            
            // Act
            ResponseEntity<ApiResponse<Void>> response = exceptionHandler.handleGeneral(ex);
            
            // Assert
            assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
            assertNotNull(response.getBody());
        }
    }
}

