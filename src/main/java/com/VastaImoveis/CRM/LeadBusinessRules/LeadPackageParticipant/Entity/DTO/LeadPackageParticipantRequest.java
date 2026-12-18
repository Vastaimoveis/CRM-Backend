package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.DTO;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.TipoParticipante;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LeadPackageParticipantRequest(

        @NotBlank(message = "O nome é obrigatório.")
        @Size(max = 150)
        String nome,

        @Size(max = 14)
        String cpf,

        @Email(message = "E-mail inválido.")
        @Size(max = 150)
        String email,

        @Size(max = 20)
        String telefone,

        @NotNull(message = "O tipo de participante é obrigatório.")
        TipoParticipante tipo

) {}