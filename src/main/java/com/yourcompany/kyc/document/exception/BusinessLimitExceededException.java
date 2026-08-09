package com.yourcompany.kyc.document.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Base exception for business limit violations.
 * Used when system-defined limits are exceeded (e.g., yearly KYC limit, resubmission limit).
 * 
 * Returns HTTP 429 (Too Many Requests) to indicate rate/limit exceeded.
 */
@ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
public class BusinessLimitExceededException extends RuntimeException {
    
    private final String limitType;
    private final int currentCount;
    private final int maxAllowed;
    
    public BusinessLimitExceededException(String message, String limitType, int currentCount, int maxAllowed) {
        super(message);
        this.limitType = limitType;
        this.currentCount = currentCount;
        this.maxAllowed = maxAllowed;
    }
    
    public String getLimitType() {
        return limitType;
    }
    
    public int getCurrentCount() {
        return currentCount;
    }
    
    public int getMaxAllowed() {
        return maxAllowed;
    }
}
