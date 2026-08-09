package com.yourcompany.kyc.document.repository;

import com.yourcompany.kyc.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {
    
    List<Document> findByVerificationRequestId(Long verificationRequestId);
    
    List<Document> findByVerificationRequestIdAndFolderName(Long verificationRequestId, String folderName);
    
    boolean existsByVerificationRequestIdAndFolderName(Long verificationRequestId, String folderName);
}
