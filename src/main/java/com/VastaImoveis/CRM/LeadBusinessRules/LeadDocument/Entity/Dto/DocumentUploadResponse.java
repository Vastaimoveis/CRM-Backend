package com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto;

public record DocumentUploadResponse(
        String uploadUrl,
        String documentId,
        String fileName,
        long expiresInSeconds
) {}