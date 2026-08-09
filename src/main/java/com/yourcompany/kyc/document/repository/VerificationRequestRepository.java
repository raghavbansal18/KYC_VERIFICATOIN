package com.yourcompany.kyc.document.repository;

import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface VerificationRequestRepository extends JpaRepository<VerificationRequest, Long> {

    // Find by customer and status
    Optional<VerificationRequest> findFirstByCustomerIdAndStatus(Long customerId, VerificationStatus status);

    // Check if customer has active verification
    boolean existsByCustomerIdAndStatusIn(Long customerId, List<VerificationStatus> statuses);

    // Count verifications for yearly limit check
    long countByCustomerIdAndCreatedAtBetween(Long customerId, LocalDateTime start, LocalDateTime end);

    // Find all by customer
    List<VerificationRequest> findByCustomerId(Long customerId);

    // MAKER-CHECKER: Find by first or second officer
    @Query("SELECT vr FROM VerificationRequest vr WHERE " +
           "vr.firstOfficer.id = :officerId OR vr.secondOfficer.id = :officerId")
    List<VerificationRequest> findByAssignedOfficer(@Param("officerId") Long officerId);

    // MAKER-CHECKER: Find pending reviews for officer (hasn't reviewed yet)
    @Query("SELECT vr FROM VerificationRequest vr WHERE " +
           "(vr.firstOfficer.id = :officerId OR vr.secondOfficer.id = :officerId) " +
           "AND vr.status IN (com.yourcompany.kyc.document.enums.VerificationStatus.IN_REVIEW, " +
           "com.yourcompany.kyc.document.enums.VerificationStatus.FIRST_APPROVED) " +
           "AND (vr.firstApprovedBy IS NULL OR vr.firstApprovedBy.id != :officerId) " +
           "AND (vr.secondApprovedBy IS NULL OR vr.secondApprovedBy.id != :officerId)")
    List<VerificationRequest> findPendingReviewsForOfficer(@Param("officerId") Long officerId);

    // MAKER-CHECKER: Check if officer already reviewed
    @Query("SELECT CASE WHEN COUNT(vr) > 0 THEN true ELSE false END " +
           "FROM VerificationRequest vr WHERE vr.id = :verificationId " +
           "AND (vr.firstApprovedBy.id = :officerId OR vr.secondApprovedBy.id = :officerId)")
    boolean hasOfficerAlreadyReviewed(
            @Param("verificationId") Long verificationId,
            @Param("officerId") Long officerId);

    // MAKER-CHECKER: Check if officer is assigned
    @Query("SELECT CASE WHEN COUNT(vr) > 0 THEN true ELSE false END " +
           "FROM VerificationRequest vr WHERE vr.id = :verificationId " +
           "AND (vr.firstOfficer.id = :officerId OR vr.secondOfficer.id = :officerId)")
    boolean isOfficerAssigned(
            @Param("verificationId") Long verificationId,
            @Param("officerId") Long officerId);

    // Find by created by (requestor)
    List<VerificationRequest> findByCreatedById(Long createdById);
}
