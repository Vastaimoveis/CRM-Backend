package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Mapper;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.LeadPackageParticipant;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.DTO.LeadPackageParticipantRequest;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.DTO.LeadPackageParticipantResponse;

public class LeadPackageParticipantMapper {

    public static LeadPackageParticipant toEntity(
            LeadPackageParticipantRequest request
    ) {

        LeadPackageParticipant participant = new LeadPackageParticipant();

        participant.setNome(request.nome());
        participant.setCpf(request.cpf());
        participant.setEmail(request.email());
        participant.setTelefone(request.telefone());
        participant.setTipo(request.tipo());

        return participant;
    }

    public static void updateEntity(
            LeadPackageParticipant participant,
            LeadPackageParticipantRequest request
    ) {

        participant.setNome(request.nome());
        participant.setCpf(request.cpf());
        participant.setEmail(request.email());
        participant.setTelefone(request.telefone());
        participant.setTipo(request.tipo());
    }

    public static LeadPackageParticipantResponse toResponse(
            LeadPackageParticipant participant
    ) {

        return new LeadPackageParticipantResponse(
                participant.getId(),
                participant.getNome(),
                participant.getCpf(),
                participant.getEmail(),
                participant.getTelefone(),
                participant.getTipo(),
                participant.getLead() != null
                        ? participant.getLead().getId()
                        : null,
                participant.getCreatedAt()
        );
    }
}