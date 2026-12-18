
package com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Mapper;

import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Entity.Domain.Lead;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Domain.LeadDocument;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto.LeadDocumentResponse;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto.LeadDocumentsByLeadResponse;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LeadDocumentMapper {

    public LeadDocumentResponse toResponse(LeadDocument document) {

        return new LeadDocumentResponse(
                document.getId(),
                document.getOriginalFileName(),
                document.getContentType(),
                document.getSizeBytes(),
                document.getTipoDocumento(),
                document.getContentType(),
                document.getCreatedAt(),
                document.getParticipant().getId(),
                document.getParticipant().getNome(),
                document.getParticipant().getTipo()
        );
    }

    public LeadDocumentsByLeadResponse toGroupedResponse(
            Lead lead,
            List<LeadDocument> documents
    ) {

        String responsibleName = lead.getUser() != null
                ? lead.getUser().getNome()
                : null;

        return new LeadDocumentsByLeadResponse(
                lead.getId(),
                lead.getNome(),
                responsibleName,
                documents.stream()
                        .map(this::toResponse)
                        .toList()
        );
    }
}
