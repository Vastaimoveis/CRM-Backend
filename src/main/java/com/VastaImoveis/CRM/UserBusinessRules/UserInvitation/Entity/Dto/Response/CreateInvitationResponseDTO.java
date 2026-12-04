package com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Response;

public record CreateInvitationResponseDTO(
        InvitationResponseDTO invitation,
        String invitationLink
) {}