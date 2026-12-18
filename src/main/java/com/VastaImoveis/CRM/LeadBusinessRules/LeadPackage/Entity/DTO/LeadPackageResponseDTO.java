
package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.DTO;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.Domain.Perfil;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.DTO.LeadPackageParticipantResponse;

import java.util.List;
import java.util.UUID;

public record LeadPackageResponseDTO(
        UUID id,
        UUID leadId,
        String nome,
        Perfil perfil,
        String empreendimento,
        String leadNome,
        String corretorNome,
        Long totalDocumentos,
        List<LeadPackageParticipantResponse> participantes
) {}
