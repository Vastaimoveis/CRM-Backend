
package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.DTO;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.Domain.Perfil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record LeadPackageRequestDTO(

        @NotNull(message = "O ID do Lead é obrigatório.")
        UUID leadId,

        @NotBlank(message = "O nome do Lead é obrigatório.")
        @Size(max = 255, message = "O nome deve ter no máximo 255 caracteres.")
        String nome,

        Perfil perfil,

        @Size(max = 255, message = "O empreendimento deve ter no máximo 255 caracteres.")
        String empreendimento

) {}
