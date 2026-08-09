package com.yourcompany.kyc.document.exception;

import com.yourcompany.kyc.document.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Global exception handler for REST controllers with detailed error messages
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(NotFoundException ex) {
        log.error("❌ Resource Not Found: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error("❌ " + ex.getMessage()));
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(ValidationException ex) {
        log.error("⚠️ Validation Failed: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("⚠️ Validation Error: " + ex.getMessage()));
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleConflict(ConflictException ex) {
        log.error("⚠️ Conflict: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("⚠️ " + ex.getMessage()));
    }

    @ExceptionHandler(AuthorizationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthorization(AuthorizationException ex) {
        log.error("🔒 Authorization Failed: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error("🔒 Access Denied: " + ex.getMessage()));
    }

    @ExceptionHandler(BusinessLimitExceededException.class)
    public ResponseEntity<ApiResponse<Map<String, Object>>> handleBusinessLimitExceeded(BusinessLimitExceededException ex) {
        log.warn("🚫 Business Limit Exceeded - Type: {}, Current: {}, Max: {} - {}", 
                ex.getLimitType(), ex.getCurrentCount(), ex.getMaxAllowed(), ex.getMessage());
        
        Map<String, Object> limitDetails = new HashMap<>();
        limitDetails.put("limitType", ex.getLimitType());
        limitDetails.put("currentCount", ex.getCurrentCount());
        limitDetails.put("maxAllowed", ex.getMaxAllowed());
        
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(ApiResponse.<Map<String, Object>>builder()
                        .success(false)
                        .message("🚫 " + ex.getMessage())
                        .data(limitDetails)
                        .build());
    }

    @ExceptionHandler(InvalidStateTransitionException.class)
    public ResponseEntity<ApiResponse<Map<String, Object>>> handleInvalidStateTransition(InvalidStateTransitionException ex) {
        log.warn("⚠️ Invalid State Transition - Verification: {}, Current: {}, Attempted: {} - {}", 
                ex.getVerificationId(), ex.getCurrentStatus(), ex.getAttemptedAction(), ex.getMessage());
        
        Map<String, Object> transitionDetails = new HashMap<>();
        transitionDetails.put("verificationId", ex.getVerificationId());
        transitionDetails.put("currentStatus", ex.getCurrentStatus().name());
        transitionDetails.put("attemptedAction", ex.getAttemptedAction().name());
        
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.<Map<String, Object>>builder()
                        .success(false)
                        .message("⚠️ " + ex.getMessage())
                        .data(transitionDetails)
                        .build());
    }

    @ExceptionHandler(DocumentAccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleDocumentAccessDenied(DocumentAccessDeniedException ex) {
        log.warn("🔒 Document Access Denied: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiResponse.error("🔒 " + ex.getMessage()));
    }

    @ExceptionHandler(InvalidDocumentStateException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidDocumentState(InvalidDocumentStateException ex) {
        log.warn("⚠️ Invalid Document State: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.error("⚠️ " + ex.getMessage()));
    }

    @ExceptionHandler(InvalidFileTypeException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidFileType(InvalidFileTypeException ex) {
        log.warn("📎 Invalid File Type: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("📎 " + ex.getMessage()));
    }

    @ExceptionHandler(FileSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleFileSizeExceeded(FileSizeExceededException ex) {
        log.warn("📁 File Size Exceeded: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ApiResponse.error("📁 " + ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidationExceptions(
            MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        
        String summary = errors.entrySet().stream()
                .map(e -> e.getKey() + ": " + e.getValue())
                .collect(Collectors.joining(", "));
        
        log.error("⚠️ Validation Failed - {}", summary);
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.<Map<String, String>>builder()
                        .success(false)
                        .message("⚠️ Validation Failed: Please check the following fields")
                        .data(errors)
                        .build());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingHeader(MissingRequestHeaderException ex) {
        String message = String.format("🔑 Missing Required Header: '%s' is required for this request", ex.getHeaderName());
        log.error(message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(message));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParameter(MissingServletRequestParameterException ex) {
        String message = String.format("📝 Missing Required Parameter: '%s' (%s) is required", 
                ex.getParameterName(), ex.getParameterType());
        log.error(message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(message));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingFilePart(MissingServletRequestPartException ex) {
        String message = String.format("📎 Missing Required File: '%s' is required for upload", ex.getRequestPartName());
        log.error(message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(message));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String requiredType = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "unknown";
        String message = String.format("🔢 Invalid Parameter Type: '%s' should be %s but received '%s'", 
                ex.getName(), requiredType, ex.getValue());
        log.error(message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(message));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidJson(HttpMessageNotReadableException ex) {
        String message = "📄 Invalid Request Body: ";
        if (ex.getMessage().contains("Required request body is missing")) {
            message += "Request body is required but missing";
        } else if (ex.getMessage().contains("JSON parse error")) {
            message += "Invalid JSON format. Please check your request body syntax";
        } else {
            message += "Cannot parse request body. " + ex.getMostSpecificCause().getMessage();
        }
        log.error(message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(message));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxSizeException(MaxUploadSizeExceededException ex) {
        String message = "📁 File Too Large: Maximum upload size exceeded. Please upload smaller files";
        log.error(message + " - {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(ApiResponse.error(message));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Void>> handleIllegalArgument(IllegalArgumentException ex) {
        String message = "⚠️ Invalid Argument: " + ex.getMessage();
        log.error(message);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(message));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception ex) {
        log.error("💥 Internal Server Error: ", ex);
        
        // Provide more context in development
        String errorMessage = "💥 An unexpected error occurred: " + ex.getClass().getSimpleName();
        if (ex.getMessage() != null && !ex.getMessage().isEmpty()) {
            errorMessage += " - " + ex.getMessage();
        }
        errorMessage += ". Please check the request and try again, or contact support if the issue persists.";
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(errorMessage));
    }
}
