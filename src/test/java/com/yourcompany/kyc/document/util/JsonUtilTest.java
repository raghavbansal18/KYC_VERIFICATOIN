package com.yourcompany.kyc.document.util;

import com.yourcompany.kyc.document.dto.NotificationEventPayload;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JsonUtilTest {
    
    @Nested
    @DisplayName("Parse Notification Payload Tests")
    class ParseNotificationPayloadTests {
        
        @Test
        @DisplayName("Parse notification payload with data field")
        void parseNotificationPayloadWithDataField() {
            // Arrange
            String eventPayload = "{\n" +
                    "  \"tenant\": \"0\",\n" +
                    "  \"topicScope\": \"SYSTEM\",\n" +
                    "  \"objectType\": \"raghavkyctopic\",\n" +
                    "  \"objectID\": \"123\",\n" +
                    "  \"operationType\": \"CREATED\",\n" +
                    "  \"data\": {\n" +
                    "    \"userId\": \"123\",\n" +
                    "    \"subject\": \"KYC Approved\",\n" +
                    "    \"message\": \"Your KYC is approved\"\n" +
                    "  }\n" +
                    "}";
            
            // Act
            NotificationEventPayload result = JsonUtil.parseNotificationPayload(eventPayload);
            
            // Assert
            assertNotNull(result);
            assertEquals("123", result.getUserId());
            assertEquals("KYC Approved", result.getSubject());
            assertEquals("Your KYC is approved", result.getMessage());
        }
        
        @Test
        @DisplayName("Parse notification payload without data field")
        void parseNotificationPayloadWithoutDataField() {
            // Arrange
            String eventPayload = "{\n" +
                    "  \"userId\": \"123\",\n" +
                    "  \"subject\": \"KYC Approved\",\n" +
                    "  \"message\": \"Your KYC is approved\"\n" +
                    "}";
            
            // Act
            NotificationEventPayload result = JsonUtil.parseNotificationPayload(eventPayload);
            
            // Assert
            assertNotNull(result);
            assertEquals("123", result.getUserId());
            assertEquals("KYC Approved", result.getSubject());
        }
        
        @Test
        @DisplayName("Parse notification payload with null throws exception")
        void parseNotificationPayloadWithNull() {
            // Act & Assert
            assertThrows(IllegalArgumentException.class, () -> 
                    JsonUtil.parseNotificationPayload(null));
        }
        
        @Test
        @DisplayName("Parse notification payload with empty string throws exception")
        void parseNotificationPayloadWithEmptyString() {
            // Act & Assert
            assertThrows(IllegalArgumentException.class, () -> 
                    JsonUtil.parseNotificationPayload("   "));
        }
        
        @Test
        @DisplayName("Parse notification payload with invalid JSON throws exception")
        void parseNotificationPayloadWithInvalidJson() {
            // Arrange
            String invalidJson = "{ invalid json }";
            
            // Act & Assert
            assertThrows(IllegalArgumentException.class, () -> 
                    JsonUtil.parseNotificationPayload(invalidJson));
        }
    }
    
    @Nested
    @DisplayName("To Json Tests")
    class ToJsonTests {
        
        @Test
        @DisplayName("Convert object to JSON string")
        void convertObjectToJsonString() {
            // Arrange
            NotificationEventPayload payload = NotificationEventPayload.builder()
                    .userId("123")
                    .subject("Test Subject")
                    .message("Test Message")
                    .build();
            
            // Act
            String result = JsonUtil.toJson(payload);
            
            // Assert
            assertNotNull(result);
            assertTrue(result.contains("123"));
            assertTrue(result.contains("Test Subject"));
        }
        
        @Test
        @DisplayName("Convert null to JSON string")
        void convertNullToJsonString() {
            // Act
            String result = JsonUtil.toJson(null);
            
            // Assert
            assertEquals("null", result);
        }
    }
    
    @Nested
    @DisplayName("From Json Tests")
    class FromJsonTests {
        
        @Test
        @DisplayName("Parse JSON string to object")
        void parseJsonStringToObject() {
            // Arrange
            String json = "{\n" +
                    "  \"userId\": \"123\",\n" +
                    "  \"subject\": \"Test Subject\",\n" +
                    "  \"message\": \"Test Message\"\n" +
                    "}";
            
            // Act
            NotificationEventPayload result = JsonUtil.fromJson(json, NotificationEventPayload.class);
            
            // Assert
            assertNotNull(result);
            assertEquals("123", result.getUserId());
            assertEquals("Test Subject", result.getSubject());
            assertEquals("Test Message", result.getMessage());
        }
    }
}

