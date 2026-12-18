package com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Domain.TipoDocumento;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.TipoParticipante;

import java.time.LocalDateTime;
import java.util.UUID;

public record LeadDocumentResponse(
        UUID id,
        String originalFileName,
        String contentType,
        Long sizeBytes,
        TipoDocumento tipoDocumento,
        String uploadedBy,
        LocalDateTime createdAt,
        UUID participantId,
        String participantNome,
        TipoParticipante tipoParticipante
) {}