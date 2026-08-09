package com.yourcompany.kyc.document.config;

import io.minio.MinioClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO client configuration
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class MinioConfig {

    private final MinioProperties minioProperties;

    @Bean
    public MinioClient minioClient() {
        log.info("Initializing MinIO client with URL: {}", minioProperties.getUrl());
        
        MinioClient client = MinioClient.builder()
                .endpoint(minioProperties.getUrl())
                .credentials(minioProperties.getAccessKey(), minioProperties.getSecretKey())
                .build();
        
        // Set timeout values (in milliseconds)
        client.setTimeout(
                minioProperties.getConnectTimeout().longValue(),
                minioProperties.getWriteTimeout().longValue(),
                minioProperties.getReadTimeout().longValue()
        );
        
        return client;
    }
}
