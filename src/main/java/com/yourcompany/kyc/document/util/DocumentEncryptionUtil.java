package com.yourcompany.kyc.document.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utility class for AES-256-GCM encryption/decryption of documents.
 * 
 * WHY AES-256-GCM?
 * - AES-256 provides strong encryption (256-bit key)
 * - GCM mode provides both confidentiality AND integrity (authenticated encryption)
 * - GCM prevents tampering - any modification to ciphertext will fail decryption
 * 
 * Storage Format:
 * [12 bytes IV][encrypted data][16 bytes auth tag]
 * 
 * The IV is stored with the ciphertext because:
 * - IV must be unique per encryption but doesn't need to be secret
 * - Storing together simplifies key management
 */
@Component
@Slf4j
public class DocumentEncryptionUtil {
    
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;  // 96 bits - recommended for GCM
    private static final int GCM_TAG_LENGTH = 128; // 128 bits auth tag
    
    private final SecretKey secretKey;
    
    /**
     * Initialize encryption utility with key from configuration.
     * 
     * @param encryptionKey Base64-encoded 256-bit key from application properties
     */
    public DocumentEncryptionUtil(
            @Value("${document.encryption.key:default-32-byte-key-for-testing!!}") String encryptionKey) {
        
        // Ensure key is exactly 32 bytes (256 bits) for AES-256
        byte[] keyBytes;
        if (encryptionKey.length() == 32) {
            keyBytes = encryptionKey.getBytes();
        } else {
            // Try Base64 decode
            try {
                keyBytes = Base64.getDecoder().decode(encryptionKey);
            } catch (Exception e) {
                // Pad/truncate to 32 bytes for development
                keyBytes = padOrTruncate(encryptionKey.getBytes(), 32);
            }
        }
        
        if (keyBytes.length != 32) {
            keyBytes = padOrTruncate(keyBytes, 32);
        }
        
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
        log.info("Document encryption initialized with AES-256-GCM");
    }
    
    /**
     * Encrypt document bytes using AES-256-GCM.
     * 
     * @param plainBytes Raw document bytes
     * @return Encrypted bytes (IV + ciphertext + auth tag)
     */
    public byte[] encrypt(byte[] plainBytes) {
        try {
            // Generate random IV (Initialization Vector)
            // WHY random IV? Ensures same plaintext encrypts to different ciphertext each time
            byte[] iv = new byte[GCM_IV_LENGTH];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);
            
            // Initialize cipher for encryption
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec);
            
            // Encrypt the document
            byte[] cipherBytes = cipher.doFinal(plainBytes);
            
            // Combine IV + ciphertext for storage
            // WHY combine? Simplifies storage - only need to store one blob
            ByteBuffer buffer = ByteBuffer.allocate(iv.length + cipherBytes.length);
            buffer.put(iv);
            buffer.put(cipherBytes);
            
            log.debug("Encrypted {} bytes to {} bytes", plainBytes.length, buffer.array().length);
            return buffer.array();
            
        } catch (Exception e) {
            log.error("Encryption failed", e);
            throw new RuntimeException("Failed to encrypt document", e);
        }
    }
    
    /**
     * Decrypt document bytes using AES-256-GCM.
     * 
     * @param encryptedBytes Encrypted bytes (IV + ciphertext + auth tag)
     * @return Decrypted document bytes
     */
    public byte[] decrypt(byte[] encryptedBytes) {
        try {
            // Extract IV from beginning of encrypted data
            ByteBuffer buffer = ByteBuffer.wrap(encryptedBytes);
            byte[] iv = new byte[GCM_IV_LENGTH];
            buffer.get(iv);
            
            // Extract ciphertext (rest of the data)
            byte[] cipherBytes = new byte[buffer.remaining()];
            buffer.get(cipherBytes);
            
            // Initialize cipher for decryption
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec);
            
            // Decrypt - this also verifies the auth tag
            // WHY verify auth tag? Ensures data hasn't been tampered with
            byte[] plainBytes = cipher.doFinal(cipherBytes);
            
            log.debug("Decrypted {} bytes to {} bytes", encryptedBytes.length, plainBytes.length);
            return plainBytes;
            
        } catch (Exception e) {
            log.error("Decryption failed - possible tampering or wrong key", e);
            throw new RuntimeException("Failed to decrypt document - data may be corrupted or tampered", e);
        }
    }
    
    /**
     * Pad or truncate byte array to specified length.
     */
    private byte[] padOrTruncate(byte[] bytes, int length) {
        byte[] result = new byte[length];
        System.arraycopy(bytes, 0, result, 0, Math.min(bytes.length, length));
        return result;
    }
}
