package com.yourcompany.kyc.document.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO configuration properties
 */
@Configuration
@ConfigurationProperties(prefix = "minio")
@Data
public class MinioProperties {
    private String url;
    private String accessKey;
    private String secretKey;
    private String bucketName;
    private Integer connectTimeout = 10000;
    private Integer writeTimeout = 60000;
    private Integer readTimeout = 10000;
}
