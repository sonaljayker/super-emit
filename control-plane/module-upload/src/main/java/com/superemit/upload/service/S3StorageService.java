package com.superemit.upload.service;

import com.superemit.upload.config.S3Properties;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URI;

@Service
public class S3StorageService {

    private final S3Properties properties;
    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    public S3StorageService(S3Properties properties) {
        this.properties = properties;
        StaticCredentialsProvider creds = StaticCredentialsProvider.create(
                AwsBasicCredentials.create(properties.getAccessKey(), properties.getSecretKey())
        );
        URI endpointUri = URI.create(properties.getEndpoint());
        Region region = Region.of(properties.getRegion());

        this.s3Client = S3Client.builder()
                .endpointOverride(endpointUri)
                .region(region)
                .credentialsProvider(creds)
                .forcePathStyle(true)
                .build();

        this.s3Presigner = S3Presigner.builder()
                .endpointOverride(endpointUri)
                .region(region)
                .credentialsProvider(creds)
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
    }

    public String presignRawUpload(String objectKey, String contentType) {
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(properties.getRawBucket())
                .key(objectKey)
                .contentType(contentType)
                .build();

        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(properties.getPresignExpiry())
                .putObjectRequest(putRequest)
                .build();

        return s3Presigner.presignPutObject(presignRequest).url().toString();
    }

    public HeadObjectResponse headRawObject(String objectKey) {
        return s3Client.headObject(HeadObjectRequest.builder()
                .bucket(properties.getRawBucket())
                .key(objectKey)
                .build());
    }

    @PreDestroy
    void close() {
        s3Presigner.close();
        s3Client.close();
    }
}
