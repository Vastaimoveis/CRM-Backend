package com.VastaImoveis.CRM.storage;

import com.VastaImoveis.CRM.Storage.CloudflareR2StorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@SpringBootTest
class CloudflareR2StorageServiceTest {

    @Autowired
    private CloudflareR2StorageService storageService;

    @Test
    void shouldConnectToR2Bucket() {
        assertDoesNotThrow(
                () -> storageService.verifyBucketAccess(),
                "Não foi possível acessar o bucket Cloudflare R2"
        );
    }
}
