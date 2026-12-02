package com.superemit.upload.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "superemit.s3")
public class S3Properties {
    private String endpoint = "http://localhost:9000";
    private String region = "us-east-1";
    private String accessKey = "minioadmin";
    private String secretKey = "minioadmin";
    private String rawBucket = "super-emit-raw";
    private String publicBucket = "super-emit-public";
    private Duration presignExpiry = Duration.ofMinutes(60);
    private boolean verifyObjectOnComplete = true;
}
