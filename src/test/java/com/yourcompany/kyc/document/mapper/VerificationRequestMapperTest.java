package com.yourcompany.kyc.document.mapper;

import com.yourcompany.kyc.document.dto.VerificationRequestResponseDTO;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class VerificationRequestMapperTest {
    
    private VerificationRequestMapper mapper;
    private User customer;
    private User requestor;
    private User firstOfficer;
    private User secondOfficer;
    private User firstApprover;
    private User secondApprover;
    private VerificationRequest verification;
    
    @BeforeEach
    void setUp() {
        mapper = new VerificationRequestMapper();
        
        customer = User.builder()
                .id(1L)
                .name("Test Customer")
                .email("customer@test.com")
                .role(Role.CUSTOMER)
                .build();
        
        requestor = User.builder()
                .id(2L)
                .name("Test Requestor")
                .email("requestor@test.com")
                .role(Role.VERIFICATION_REQUESTOR)
                .build();
        
        firstOfficer = User.builder()
                .id(3L)
                .name("First Officer")
                .email("first@test.com")
                .role(Role.VERIFICATION_OFFICER)
                .build();
        
        secondOfficer = User.builder()
                .id(4L)
                .name("Second Officer")
                .email("second@test.com")
                .role(Role.VERIFICATION_OFFICER)
                .build();
        
        firstApprover = User.builder()
                .id(5L)
                .name("First Approver")
                .email("firstapprover@test.com")
                .role(Role.VERIFICATION_OFFICER)
                .build();
        
        secondApprover = User.builder()
                .id(6L)
                .name("Second Approver")
                .email("secondapprover@test.com")
                .role(Role.VERIFICATION_OFFICER)
                .build();
        
        verification = VerificationRequest.builder()
                .id(100L)
                .customer(customer)
                .createdBy(requestor)
                .firstOfficer(firstOfficer)
                .secondOfficer(secondOfficer)
                .firstApprovedBy(firstApprover)
                .secondApprovedBy(secondApprover)
                .firstApprovalDate(LocalDateTime.now())
                .secondApprovalDate(LocalDateTime.now())
                .status(VerificationStatus.APPROVED)
                .rejectionReason(null)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }
    
    @Test
    @DisplayName("Map verification request to DTO with all fields")
    void mapVerificationRequestToDtoWithAllFields() {
        // Act
        VerificationRequestResponseDTO dto = mapper.toResponseDTO(verification);
        
        // Assert
        assertNotNull(dto);
        assertEquals(verification.getId(), dto.getId());
        assertEquals(customer.getId(), dto.getCustomerId());
        assertEquals(customer.getName(), dto.getCustomerName());
        assertEquals(customer.getEmail(), dto.getCustomerEmail());
        assertEquals(verification.getStatus().name(), dto.getStatus());
        assertEquals(firstOfficer.getId(), dto.getFirstOfficerId());
        assertEquals(firstOfficer.getName(), dto.getFirstOfficerName());
        assertEquals(secondOfficer.getId(), dto.getSecondOfficerId());
        assertEquals(secondOfficer.getName(), dto.getSecondOfficerName());
        assertEquals(firstApprover.getId(), dto.getFirstApprovedById());
        assertEquals(firstApprover.getName(), dto.getFirstApprovedByName());
        assertEquals(secondApprover.getId(), dto.getSecondApprovedById());
        assertEquals(secondApprover.getName(), dto.getSecondApprovedByName());
        assertEquals(requestor.getId(), dto.getCreatedById());
        assertEquals(requestor.getName(), dto.getCreatedByName());
    }
    
    @Test
    @DisplayName("Map verification request to DTO with null officers")
    void mapVerificationRequestToDtoWithNullOfficers() {
        // Arrange
        verification.setFirstOfficer(null);
        verification.setSecondOfficer(null);
        verification.setFirstApprovedBy(null);
        verification.setSecondApprovedBy(null);
        
        // Act
        VerificationRequestResponseDTO dto = mapper.toResponseDTO(verification);
        
        // Assert
        assertNotNull(dto);
        assertNull(dto.getFirstOfficerId());
        assertNull(dto.getSecondOfficerId());
        assertNull(dto.getFirstApprovedById());
        assertNull(dto.getSecondApprovedById());
    }
    
    @Test
    @DisplayName("Map verification request to DTO with rejection reason")
    void mapVerificationRequestToDtoWithRejectionReason() {
        // Arrange
        verification.setStatus(VerificationStatus.REJECTED);
        verification.setRejectionReason("Documents incomplete");
        
        // Act
        VerificationRequestResponseDTO dto = mapper.toResponseDTO(verification);
        
        // Assert
        assertNotNull(dto);
        assertEquals("Documents incomplete", dto.getRejectionReason());
    }
}

