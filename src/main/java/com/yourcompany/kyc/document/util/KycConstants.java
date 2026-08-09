package com.yourcompany.kyc.document.util;

public final class KycConstants {
    
    private KycConstants() {
        throw new UnsupportedOperationException("Utility class");
    }
    
    public static final int MAX_YEARLY_KYC_REQUESTS = 4;
    public static final int MAX_RESUBMISSIONS_PER_VERIFICATION = 5;
    
    public static final String KAFKA_TOPIC = "raghavkyctopic";
    
    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_CUSTOMER_ID = "X-Customer-Id";
    public static final String HEADER_OFFICER_ID = "X-Officer-Id";
    public static final String HEADER_REQUESTOR_ID = "X-Requestor-Id";
    public static final String HEADER_REQUEST_ID = "X-Request-ID";
    
    public static final String LIMIT_TYPE_YEARLY_KYC = "YEARLY_KYC_REQUEST";
    public static final String LIMIT_TYPE_RESUBMISSION = "RESUBMISSION_PER_VERIFICATION";
}
