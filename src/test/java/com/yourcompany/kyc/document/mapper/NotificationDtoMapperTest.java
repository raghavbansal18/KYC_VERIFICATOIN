package com.yourcompany.kyc.document.mapper;

import com.yourcompany.kyc.document.dto.NotificationResponseDto;
import com.yourcompany.kyc.document.entity.Notification;
import com.yourcompany.kyc.document.entity.User;
import com.yourcompany.kyc.document.entity.VerificationRequest;
import com.yourcompany.kyc.document.enums.Role;
import com.yourcompany.kyc.document.enums.VerificationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NotificationDtoMapperTest {
    
    private NotificationDtoMapper mapper;
    private User user;
    private VerificationRequest verification;
    private Notification notification;
    
    @BeforeEach
    void setUp() {
        mapper = new NotificationDtoMapper();
        
        user = User.builder()
                .id(1L)
                .name("Test User")
                .email("test@example.com")
                .role(Role.CUSTOMER)
                .build();
        
        verification = VerificationRequest.builder()
                .id(100L)
                .status(VerificationStatus.PENDING)
                .build();
        
        notification = Notification.builder()
                .id(200L)
                .user(user)
                .verificationRequest(verification)
                .subject("Test Subject")
                .message("Test Message")
                .isRead(false)
                .sent(true)
                .createdAt(LocalDateTime.now())
                .build();
    }
    
    @Nested
    @DisplayName("To Notification Response DTO Tests")
    class ToNotificationResponseDtoTests {
        
        @Test
        @DisplayName("Map notification to DTO successfully")
        void mapNotificationToDtoSuccessfully() {
            // Act
            NotificationResponseDto dto = mapper.toNotificationResponseDto(notification);
            
            // Assert
            assertNotNull(dto);
            assertEquals(notification.getId(), dto.getId());
            assertEquals(user.getId(), dto.getUserId());
            assertEquals(verification.getId(), dto.getVerificationId());
            assertEquals(notification.getSubject(), dto.getSubject());
            assertEquals(notification.getMessage(), dto.getMessage());
            assertEquals(notification.isRead(), dto.isRead());
            assertEquals(notification.isSent(), dto.isSent());
            assertEquals(notification.getCreatedAt(), dto.getCreatedAt());
        }
        
        @Test
        @DisplayName("Map notification with null user")
        void mapNotificationWithNullUser() {
            // Arrange
            notification.setUser(null);
            
            // Act
            NotificationResponseDto dto = mapper.toNotificationResponseDto(notification);
            
            // Assert
            assertNotNull(dto);
            assertNull(dto.getUserId());
        }
        
        @Test
        @DisplayName("Map notification with null verification request")
        void mapNotificationWithNullVerificationRequest() {
            // Arrange
            notification.setVerificationRequest(null);
            
            // Act
            NotificationResponseDto dto = mapper.toNotificationResponseDto(notification);
            
            // Assert
            assertNotNull(dto);
            assertNull(dto.getVerificationId());
        }
        
        @Test
        @DisplayName("Map null notification returns null")
        void mapNullNotification() {
            // Act
            NotificationResponseDto dto = mapper.toNotificationResponseDto(null);
            
            // Assert
            assertNull(dto);
        }
    }
    
    @Nested
    @DisplayName("To Notification Response DTOs Tests")
    class ToNotificationResponseDtosTests {
        
        @Test
        @DisplayName("Map list of notifications to DTOs successfully")
        void mapListOfNotificationsToDtosSuccessfully() {
            // Arrange
            Notification notification2 = Notification.builder()
                    .id(201L)
                    .user(user)
                    .subject("Test Subject 2")
                    .message("Test Message 2")
                    .isRead(true)
                    .sent(false)
                    .createdAt(LocalDateTime.now())
                    .build();
            
            List<Notification> notifications = List.of(notification, notification2);
            
            // Act
            List<NotificationResponseDto> dtos = mapper.toNotificationResponseDtos(notifications);
            
            // Assert
            assertNotNull(dtos);
            assertEquals(2, dtos.size());
            assertEquals(notification.getId(), dtos.get(0).getId());
            assertEquals(notification2.getId(), dtos.get(1).getId());
        }
        
        @Test
        @DisplayName("Map null list returns empty list")
        void mapNullListReturnsEmptyList() {
            // Act
            List<NotificationResponseDto> dtos = mapper.toNotificationResponseDtos(null);
            
            // Assert
            assertNotNull(dtos);
            assertTrue(dtos.isEmpty());
        }
        
        @Test
        @DisplayName("Map empty list returns empty list")
        void mapEmptyListReturnsEmptyList() {
            // Arrange
            List<Notification> notifications = List.of();
            
            // Act
            List<NotificationResponseDto> dtos = mapper.toNotificationResponseDtos(notifications);
            
            // Assert
            assertNotNull(dtos);
            assertTrue(dtos.isEmpty());
        }
    }
}

