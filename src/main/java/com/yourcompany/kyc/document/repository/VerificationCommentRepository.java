package com.yourcompany.kyc.document.repository;

import com.yourcompany.kyc.document.entity.VerificationComment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VerificationCommentRepository extends JpaRepository<VerificationComment, Long> {
    
    List<VerificationComment> findByVerificationRequestIdOrderByCreatedAtDesc(Long verificationRequestId);
    
    List<VerificationComment> findByCommentedById(Long userId);
}
