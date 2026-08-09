package com.yourcompany.kyc.document.util;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.yourcompany.kyc.document.dto.NotificationEventPayload;
import lombok.extern.slf4j.Slf4j;

/**
 * Utility class for parsing Atropos event payloads.
 * 
 * Atropos/Kinesis events arrive in PubSubEvent format:
 * {
 *   "tenant": "0",
 *   "topicScope": "SYSTEM",
 *   "objectType": "raghavkyctopic",
 *   "objectID": "123",
 *   "operationType": "CREATED",
 *   "data": {
 *     "userId": "123",
 *     "subject": "KYC Approved",
 *     "message": "Your KYC is approved"
 *   }
 * }
 * 
 * This utility extracts the "data" field and parses it into
 * NotificationEventPayload for processing.
 * 
 * @author Raghav
 */
@Slf4j
public class JsonUtil {
    
    private static final Gson gson = new Gson();
    
    private JsonUtil() {
        // Private constructor to prevent instantiation
    }
    
    /**
     * Parse Atropos webhook payload and extract notification data.
     * 
     * @param eventPayload Raw JSON string from Atropos webhook
     * @return NotificationEventPayload extracted from the "data" field
     * @throws IllegalArgumentException if payload is invalid
     */
    public static NotificationEventPayload parseNotificationPayload(String eventPayload) {
        if (eventPayload == null || eventPayload.isBlank()) {
            throw new IllegalArgumentException("Event payload cannot be null or empty");
        }
        
        try {
            JsonObject root = JsonParser.parseString(eventPayload).getAsJsonObject();
            
            // Extract the "data" field from PubSubEvent
            JsonElement dataElement = root.get("data");
            
            if (dataElement == null) {
                // If no "data" field, try parsing the root directly
                // (for direct webhook calls without PubSubEvent wrapper)
                log.debug("No 'data' field found, parsing root object directly");
                return gson.fromJson(eventPayload, NotificationEventPayload.class);
            }
            
            // Parse the data field into NotificationEventPayload
            return gson.fromJson(dataElement, NotificationEventPayload.class);
            
        } catch (Exception e) {
            log.error("Failed to parse notification payload: {}", e.getMessage());
            throw new IllegalArgumentException("Invalid event payload format: " + e.getMessage(), e);
        }
    }
    
    /**
     * Convert object to JSON string.
     * 
     * @param obj Object to serialize
     * @return JSON string representation
     */
    public static String toJson(Object obj) {
        return gson.toJson(obj);
    }
    
    /**
     * Parse JSON string to object.
     * 
     * @param json JSON string
     * @param clazz Target class
     * @param <T> Type parameter
     * @return Parsed object
     */
    public static <T> T fromJson(String json, Class<T> clazz) {
        return gson.fromJson(json, clazz);
    }
}
