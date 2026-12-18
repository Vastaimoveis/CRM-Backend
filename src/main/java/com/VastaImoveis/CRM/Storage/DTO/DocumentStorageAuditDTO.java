package com.VastaImoveis.CRM.Storage.DTO;

public record DocumentStorageAuditDTO(
        long totalDatabase,
        long totalStorage,
        long totalOrphans,
        long orphanSizeBytes
) {}