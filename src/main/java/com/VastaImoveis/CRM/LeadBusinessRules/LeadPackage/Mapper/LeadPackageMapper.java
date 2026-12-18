
package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Mapper;

import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Entity.Domain.Lead;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.Domain.LeadPackage;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.DTO.LeadPackageRequestDTO;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.DTO.LeadPackageResponseDTO;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Mapper.LeadPackageParticipantMapper;

import java.util.stream.Collectors;

public class LeadPackageMapper {

    private LeadPackageMapper() {
    }

    public static LeadPackage toEntity(
            LeadPackageRequestDTO dto,
            Lead lead
    ) {
        LeadPackage leadPackage = new LeadPackage();

        leadPackage.setNome(dto.nome().trim());
        leadPackage.setPerfil(dto.perfil());
        leadPackage.setEmpreendimento(dto.empreendimento());
        leadPackage.setLead(lead);

        return leadPackage;
    }

    public static LeadPackageResponseDTO toDTO(LeadPackage leadPackage) {

        Lead lead = leadPackage.getLead();

        return new LeadPackageResponseDTO(
                leadPackage.getId(),
                lead.getId(),
                leadPackage.getNome(),
                leadPackage.getPerfil(),
                leadPackage.getEmpreendimento(),
                lead.getNome(),
                lead.getUser() != null ? lead.getUser().getNome() : null,
                null,
                leadPackage.getParticipants()
                        .stream()
                        .map(LeadPackageParticipantMapper::toResponse)
                        .collect(Collectors.toList())
        );
    }

    public static void updateEntity(
            LeadPackage leadPackage,
            LeadPackageRequestDTO dto
    ) {
        leadPackage.setNome(dto.nome().trim());
        leadPackage.setPerfil(dto.perfil());
        leadPackage.setEmpreendimento(dto.empreendimento());
    }
}
