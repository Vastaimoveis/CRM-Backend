
package com.VastaImoveis.CRM.Storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
public class CloudflareR2StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final String bucket;

    private static final Duration URL_EXPIRATION =
            Duration.ofMinutes(10);

    public CloudflareR2StorageService(
            S3Client s3Client,
            S3Presigner s3Presigner,
            @Value("${r2.bucket}") String bucket
    ) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.bucket = bucket;
    }

    public void verifyBucketAccess() {

        HeadBucketRequest request = HeadBucketRequest.builder()
                .bucket(bucket)
                .build();

        s3Client.headBucket(request);
    }

    public String generateUploadUrl(
            String objectKey,
            String contentType
    ) {

        PutObjectRequest putObjectRequest =
                PutObjectRequest.builder()
                        .bucket(bucket)
                        .key(objectKey)
                        .contentType(contentType)
                        .build();

        PutObjectPresignRequest presignRequest =
                PutObjectPresignRequest.builder()
                        .signatureDuration(URL_EXPIRATION)
                        .putObjectRequest(putObjectRequest)
                        .build();

        PresignedPutObjectRequest presignedRequest =
                s3Presigner.presignPutObject(presignRequest);

        return presignedRequest.url().toString();
    }

    public String generateDownloadUrl(String objectKey) {

        var getObjectRequest =
                software.amazon.awssdk.services.s3.model.GetObjectRequest
                        .builder()
                        .bucket(bucket)
                        .key(objectKey)
                        .build();

        GetObjectPresignRequest presignRequest =
                GetObjectPresignRequest.builder()
                        .signatureDuration(URL_EXPIRATION)
                        .getObjectRequest(getObjectRequest)
                        .build();

        PresignedGetObjectRequest presignedRequest =
                s3Presigner.presignGetObject(presignRequest);

        return presignedRequest.url().toString();
    }

    public boolean objectExists(String objectKey) {

        try {
            headObject(objectKey);
            return true;

        } catch (S3Exception e) {

            if (e.statusCode() == 404) {
                return false;
            }

            throw e;
        }
    }

    public List<S3Object> listAllObjects() {

        List<S3Object> objects = new ArrayList<>();

        String continuationToken = null;

        do {
            ListObjectsV2Request request = ListObjectsV2Request.builder()
                    .bucket(bucket)
                    .continuationToken(continuationToken)
                    .build();

            ListObjectsV2Response response =
                    s3Client.listObjectsV2(request);

            objects.addAll(response.contents());

            continuationToken = response.nextContinuationToken();

        } while (continuationToken != null);

        return objects;
    }

    public void deleteObject(String objectKey) {

        s3Client.deleteObject(
                DeleteObjectRequest.builder()
                        .bucket(bucket)
                        .key(objectKey)
                        .build()
        );
    }

    public HeadObjectResponse headObject(String objectKey) {

        HeadObjectRequest request = HeadObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .build();

        return s3Client.headObject(request);
    }
}
