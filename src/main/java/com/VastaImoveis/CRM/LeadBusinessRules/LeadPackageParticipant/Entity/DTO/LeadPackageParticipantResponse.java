package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.DTO;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.TipoParticipante;

import java.time.LocalDateTime;
import java.util.UUID;

public record LeadPackageParticipantResponse(

        UUID id,
        String nome,
        String cpf,
        String email,
        String telefone,
        TipoParticipante tipo,
        UUID leadId,
        LocalDateTime createdAt

) {}