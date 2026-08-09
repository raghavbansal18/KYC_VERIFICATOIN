package com.yourcompany.kyc.document.service;

import com.yourcompany.kyc.document.enums.KycAction;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import com.yourcompany.kyc.document.exception.InvalidStateTransitionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class KycStateTransitionValidatorTest {
    
    private KycStateTransitionValidator validator;
    
    @BeforeEach
    void setUp() {
        validator = new KycStateTransitionValidator();
    }
    
    @Nested
    @DisplayName("Validate Transition Tests")
    class ValidateTransitionTests {
        
        @Test
        @DisplayName("Valid transition from IN_REVIEW to FIRST_APPROVE")
        void validTransitionInReviewToFirstApprove() {
            // Act & Assert - should not throw
            assertDoesNotThrow(() -> 
                    validator.validateTransition(100L, VerificationStatus.IN_REVIEW, KycAction.FIRST_APPROVE));
        }
        
        @Test
        @DisplayName("Valid transition from FIRST_APPROVED to SECOND_APPROVE")
        void validTransitionFirstApprovedToSecondApprove() {
            // Act & Assert - should not throw
            assertDoesNotThrow(() -> 
                    validator.validateTransition(100L, VerificationStatus.FIRST_APPROVED, KycAction.SECOND_APPROVE));
        }
        
        @Test
        @DisplayName("Valid transition from IN_REVIEW to REJECT")
        void validTransitionInReviewToReject() {
            // Act & Assert - should not throw
            assertDoesNotThrow(() -> 
                    validator.validateTransition(100L, VerificationStatus.IN_REVIEW, KycAction.REJECT));
        }
        
        @Test
        @DisplayName("Valid transition from FIRST_APPROVED to REJECT")
        void validTransitionFirstApprovedToReject() {
            // Act & Assert - should not throw
            assertDoesNotThrow(() -> 
                    validator.validateTransition(100L, VerificationStatus.FIRST_APPROVED, KycAction.REJECT));
        }
        
        @Test
        @DisplayName("Valid transition from IN_REVIEW to REQUEST_RESUBMISSION")
        void validTransitionInReviewToRequestResubmission() {
            // Act & Assert - should not throw
            assertDoesNotThrow(() -> 
                    validator.validateTransition(100L, VerificationStatus.IN_REVIEW, KycAction.REQUEST_RESUBMISSION));
        }
        
        @Test
        @DisplayName("Invalid transition from PENDING to FIRST_APPROVE throws exception")
        void invalidTransitionPendingToFirstApprove() {
            // Act & Assert
            assertThrows(InvalidStateTransitionException.class, () -> 
                    validator.validateTransition(100L, VerificationStatus.PENDING, KycAction.FIRST_APPROVE));
        }
        
        @Test
        @DisplayName("Invalid transition from APPROVED throws exception")
        void invalidTransitionFromApproved() {
            // Act & Assert
            assertThrows(InvalidStateTransitionException.class, () -> 
                    validator.validateTransition(100L, VerificationStatus.APPROVED, KycAction.FIRST_APPROVE));
        }
        
        @Test
        @DisplayName("Invalid transition from REJECTED throws exception")
        void invalidTransitionFromRejected() {
            // Act & Assert
            assertThrows(InvalidStateTransitionException.class, () -> 
                    validator.validateTransition(100L, VerificationStatus.REJECTED, KycAction.FIRST_APPROVE));
        }
        
        @Test
        @DisplayName("Invalid transition from IN_REVIEW to SECOND_APPROVE throws exception")
        void invalidTransitionInReviewToSecondApprove() {
            // Act & Assert
            assertThrows(InvalidStateTransitionException.class, () -> 
                    validator.validateTransition(100L, VerificationStatus.IN_REVIEW, KycAction.SECOND_APPROVE));
        }
    }
    
    @Nested
    @DisplayName("Is Transition Valid Tests")
    class IsTransitionValidTests {
        
        @Test
        @DisplayName("Is transition valid returns true for valid transitions")
        void isTransitionValidReturnsTrue() {
            // Act
            boolean result = validator.isTransitionValid(VerificationStatus.IN_REVIEW, KycAction.FIRST_APPROVE);
            
            // Assert
            assertTrue(result);
        }
        
        @Test
        @DisplayName("Is transition valid returns false for invalid transitions")
        void isTransitionValidReturnsFalse() {
            // Act
            boolean result = validator.isTransitionValid(VerificationStatus.PENDING, KycAction.FIRST_APPROVE);
            
            // Assert
            assertFalse(result);
        }
        
        @Test
        @DisplayName("Is transition valid returns false for terminal states")
        void isTransitionValidReturnsFalseForTerminalStates() {
            // Act
            boolean result = validator.isTransitionValid(VerificationStatus.APPROVED, KycAction.FIRST_APPROVE);
            
            // Assert
            assertFalse(result);
        }
    }
    
    @Nested
    @DisplayName("Get Target Status Tests")
    class GetTargetStatusTests {
        
        @Test
        @DisplayName("Get target status for FIRST_APPROVE")
        void getTargetStatusForFirstApprove() {
            // Act
            VerificationStatus result = validator.getTargetStatus(KycAction.FIRST_APPROVE);
            
            // Assert
            assertEquals(VerificationStatus.FIRST_APPROVED, result);
        }
        
        @Test
        @DisplayName("Get target status for SECOND_APPROVE")
        void getTargetStatusForSecondApprove() {
            // Act
            VerificationStatus result = validator.getTargetStatus(KycAction.SECOND_APPROVE);
            
            // Assert
            assertEquals(VerificationStatus.APPROVED, result);
        }
        
        @Test
        @DisplayName("Get target status for REJECT")
        void getTargetStatusForReject() {
            // Act
            VerificationStatus result = validator.getTargetStatus(KycAction.REJECT);
            
            // Assert
            assertEquals(VerificationStatus.REJECTED, result);
        }
        
        @Test
        @DisplayName("Get target status for REQUEST_RESUBMISSION")
        void getTargetStatusForRequestResubmission() {
            // Act
            VerificationStatus result = validator.getTargetStatus(KycAction.REQUEST_RESUBMISSION);
            
            // Assert
            assertEquals(VerificationStatus.RESUBMIT, result);
        }
    }
    
    @Nested
    @DisplayName("Get Valid Actions Tests")
    class GetValidActionsTests {
        
        @Test
        @DisplayName("Get valid actions for IN_REVIEW")
        void getValidActionsForInReview() {
            // Act
            Set<KycAction> result = validator.getValidActions(VerificationStatus.IN_REVIEW);
            
            // Assert
            assertNotNull(result);
            assertTrue(result.contains(KycAction.FIRST_APPROVE));
            assertTrue(result.contains(KycAction.REJECT));
            assertTrue(result.contains(KycAction.REQUEST_RESUBMISSION));
        }
        
        @Test
        @DisplayName("Get valid actions for FIRST_APPROVED")
        void getValidActionsForFirstApproved() {
            // Act
            Set<KycAction> result = validator.getValidActions(VerificationStatus.FIRST_APPROVED);
            
            // Assert
            assertNotNull(result);
            assertTrue(result.contains(KycAction.SECOND_APPROVE));
            assertTrue(result.contains(KycAction.REJECT));
            assertTrue(result.contains(KycAction.REQUEST_RESUBMISSION));
        }
        
        @Test
        @DisplayName("Get valid actions for terminal states returns empty")
        void getValidActionsForTerminalStates() {
            // Act
            Set<KycAction> result = validator.getValidActions(VerificationStatus.APPROVED);
            
            // Assert
            assertNotNull(result);
            assertTrue(result.isEmpty());
        }
    }
    
    @Nested
    @DisplayName("Is Terminal State Tests")
    class IsTerminalStateTests {
        
        @Test
        @DisplayName("Is terminal state returns true for APPROVED")
        void isTerminalStateReturnsTrueForApproved() {
            // Act
            boolean result = validator.isTerminalState(VerificationStatus.APPROVED);
            
            // Assert
            assertTrue(result);
        }
        
        @Test
        @DisplayName("Is terminal state returns true for REJECTED")
        void isTerminalStateReturnsTrueForRejected() {
            // Act
            boolean result = validator.isTerminalState(VerificationStatus.REJECTED);
            
            // Assert
            assertTrue(result);
        }
        
        @Test
        @DisplayName("Is terminal state returns false for IN_REVIEW")
        void isTerminalStateReturnsFalseForInReview() {
            // Act
            boolean result = validator.isTerminalState(VerificationStatus.IN_REVIEW);
            
            // Assert
            assertFalse(result);
        }
    }
}

