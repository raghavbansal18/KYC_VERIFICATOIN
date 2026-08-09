package com.yourcompany.kyc.document.exception;

import com.yourcompany.kyc.document.util.KycConstants;

public class YearlyKycLimitExceededException extends BusinessLimitExceededException {
    
    private final Long customerId;
    private final int year;
    
    public YearlyKycLimitExceededException(Long customerId, int currentCount, int year) {
        super(
            String.format(
                "Customer ID %d has reached the maximum KYC request limit (%d/%d) for year %d",
                customerId, currentCount, KycConstants.MAX_YEARLY_KYC_REQUESTS, year
            ),
            KycConstants.LIMIT_TYPE_YEARLY_KYC,
            currentCount,
            KycConstants.MAX_YEARLY_KYC_REQUESTS
        );
        this.customerId = customerId;
        this.year = year;
    }
    
    public Long getCustomerId() {
        return customerId;
    }
    
    public int getYear() {
        return year;
    }
    
    public static int getMaxYearlyRequests() {
        return KycConstants.MAX_YEARLY_KYC_REQUESTS;
    }
}
