package com.yourcompany.kyc.document.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DocumentEncryptionUtilTest {
    
    private DocumentEncryptionUtil encryptionUtil;
    
    @BeforeEach
    void setUp() {
        // Use a test key
        String testKey = "12345678901234567890123456789012"; // 32 bytes
        encryptionUtil = new DocumentEncryptionUtil(testKey);
    }
    
    @Nested
    @DisplayName("Encrypt Tests")
    class EncryptTests {
        
        @Test
        @DisplayName("Encrypt document successfully")
        void encryptDocumentSuccessfully() {
            // Arrange
            byte[] plainBytes = "test document content".getBytes();
            
            // Act
            byte[] encryptedBytes = encryptionUtil.encrypt(plainBytes);
            
            // Assert
            assertNotNull(encryptedBytes);
            assertNotEquals(plainBytes, encryptedBytes);
            assertTrue(encryptedBytes.length > plainBytes.length);
        }
        
        @Test
        @DisplayName("Encrypt empty document")
        void encryptEmptyDocument() {
            // Arrange
            byte[] plainBytes = new byte[0];
            
            // Act
            byte[] encryptedBytes = encryptionUtil.encrypt(plainBytes);
            
            // Assert
            assertNotNull(encryptedBytes);
        }
        
        @Test
        @DisplayName("Encrypt large document")
        void encryptLargeDocument() {
            // Arrange
            byte[] plainBytes = new byte[1024 * 1024]; // 1 MB
            for (int i = 0; i < plainBytes.length; i++) {
                plainBytes[i] = (byte) (i % 256);
            }
            
            // Act
            byte[] encryptedBytes = encryptionUtil.encrypt(plainBytes);
            
            // Assert
            assertNotNull(encryptedBytes);
            assertTrue(encryptedBytes.length > plainBytes.length);
        }
    }
    
    @Nested
    @DisplayName("Decrypt Tests")
    class DecryptTests {
        
        @Test
        @DisplayName("Decrypt document successfully")
        void decryptDocumentSuccessfully() {
            // Arrange
            byte[] plainBytes = "test document content".getBytes();
            byte[] encryptedBytes = encryptionUtil.encrypt(plainBytes);
            
            // Act
            byte[] decryptedBytes = encryptionUtil.decrypt(encryptedBytes);
            
            // Assert
            assertNotNull(decryptedBytes);
            assertArrayEquals(plainBytes, decryptedBytes);
        }
        
        @Test
        @DisplayName("Decrypt empty document")
        void decryptEmptyDocument() {
            // Arrange
            byte[] plainBytes = new byte[0];
            byte[] encryptedBytes = encryptionUtil.encrypt(plainBytes);
            
            // Act
            byte[] decryptedBytes = encryptionUtil.decrypt(encryptedBytes);
            
            // Assert
            assertNotNull(decryptedBytes);
            assertArrayEquals(plainBytes, decryptedBytes);
        }
        
        @Test
        @DisplayName("Decrypt large document")
        void decryptLargeDocument() {
            // Arrange
            byte[] plainBytes = new byte[1024 * 1024]; // 1 MB
            for (int i = 0; i < plainBytes.length; i++) {
                plainBytes[i] = (byte) (i % 256);
            }
            byte[] encryptedBytes = encryptionUtil.encrypt(plainBytes);
            
            // Act
            byte[] decryptedBytes = encryptionUtil.decrypt(encryptedBytes);
            
            // Assert
            assertNotNull(decryptedBytes);
            assertArrayEquals(plainBytes, decryptedBytes);
        }
        
        @Test
        @DisplayName("Decrypt tampered document throws exception")
        void decryptTamperedDocument() {
            // Arrange
            byte[] plainBytes = "test document content".getBytes();
            byte[] encryptedBytes = encryptionUtil.encrypt(plainBytes);
            encryptedBytes[0] = (byte) (encryptedBytes[0] ^ 0xFF); // Tamper with data
            
            // Act & Assert
            assertThrows(RuntimeException.class, () -> 
                    encryptionUtil.decrypt(encryptedBytes));
        }
    }
    
    @Nested
    @DisplayName("Encrypt Decrypt Round Trip Tests")
    class EncryptDecryptRoundTripTests {
        
        @Test
        @DisplayName("Encrypt and decrypt round trip preserves data")
        void encryptDecryptRoundTrip() {
            // Arrange
            String originalText = "This is a test document with special characters: !@#$%^&*()";
            byte[] originalBytes = originalText.getBytes();
            
            // Act
            byte[] encrypted = encryptionUtil.encrypt(originalBytes);
            byte[] decrypted = encryptionUtil.decrypt(encrypted);
            
            // Assert
            assertArrayEquals(originalBytes, decrypted);
            assertEquals(originalText, new String(decrypted));
        }
        
        @Test
        @DisplayName("Encrypt produces different ciphertext each time")
        void encryptProducesDifferentCiphertext() {
            // Arrange
            byte[] plainBytes = "test document".getBytes();
            
            // Act
            byte[] encrypted1 = encryptionUtil.encrypt(plainBytes);
            byte[] encrypted2 = encryptionUtil.encrypt(plainBytes);
            
            // Assert
            assertNotEquals(encrypted1, encrypted2);
            // But both should decrypt to the same plaintext
            assertArrayEquals(encryptionUtil.decrypt(encrypted1), encryptionUtil.decrypt(encrypted2));
        }
    }
}

