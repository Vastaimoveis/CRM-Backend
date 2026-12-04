package com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Request;

import com.VastaImoveis.CRM.UserBusinessRules.Users.Entity.Domain.RegiaoUsers;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateInvitationDTO(

        @NotBlank(message = "O nome é obrigatório")
        @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
        String nome,

        @NotBlank(message = "O e-mail é obrigatório")
        @Email(message = "Informe um e-mail válido")
        @Size(max = 150)
        String email,

        @NotBlank(message = "O telefone é obrigatório")
        @Size(max = 20)
        String telefone,

        @NotNull(message = "A região é obrigatória")
        RegiaoUsers regiaoCorretor

) {}