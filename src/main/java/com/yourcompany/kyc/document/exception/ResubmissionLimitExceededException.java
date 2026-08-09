package com.yourcompany.kyc.document.exception;

import com.yourcompany.kyc.document.util.KycConstants;

public class ResubmissionLimitExceededException extends BusinessLimitExceededException {
    
    private final Long verificationId;
    
    public ResubmissionLimitExceededException(Long verificationId, int currentCount) {
        super(
            String.format(
                "Verification ID %d has reached the maximum resubmission limit (%d/%d)",
                verificationId, currentCount, KycConstants.MAX_RESUBMISSIONS_PER_VERIFICATION
            ),
            KycConstants.LIMIT_TYPE_RESUBMISSION,
            currentCount,
            KycConstants.MAX_RESUBMISSIONS_PER_VERIFICATION
        );
        this.verificationId = verificationId;
    }
    
    public Long getVerificationId() {
        return verificationId;
    }
    
    public static int getMaxResubmissions() {
        return KycConstants.MAX_RESUBMISSIONS_PER_VERIFICATION;
    }
}
