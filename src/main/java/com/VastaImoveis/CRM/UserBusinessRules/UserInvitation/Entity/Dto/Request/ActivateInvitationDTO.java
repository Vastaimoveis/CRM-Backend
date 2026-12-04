package com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActivateInvitationDTO(

        @NotBlank
        String token,

        @NotBlank
        @Size(min = 8)
        String password,

        @NotBlank
        String confirmPassword

) {}