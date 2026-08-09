package com.yourcompany.kyc.document.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("HelloWorldController Tests")
class HelloWorldControllerTest {

    @InjectMocks
    private HelloWorldController helloWorldController;

    @Test
    @DisplayName("Should return Hello World")
    void shouldReturnHelloWorld() {
        String result = helloWorldController.getHelloWorld();
        assertEquals("Hello World", result);
    }

    @Test
    @DisplayName("Should return OK for health check")
    void shouldReturnHealthOk() {
        ResponseEntity<String> result = helloWorldController.health();
        assertEquals(200, result.getStatusCode().value());
        assertEquals("OK", result.getBody());
    }
}
