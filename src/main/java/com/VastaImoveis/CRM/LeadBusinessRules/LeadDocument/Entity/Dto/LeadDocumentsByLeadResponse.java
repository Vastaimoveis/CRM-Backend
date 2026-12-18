
package com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto;

import java.util.List;
import java.util.UUID;

public record LeadDocumentsByLeadResponse(
        UUID leadId,
        String leadName,
        String responsibleName,
        List<LeadDocumentResponse> documents
) {}
