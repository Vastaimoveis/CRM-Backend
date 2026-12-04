package com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Mapper;

import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Domain.UserInvitation;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Request.CreateInvitationDTO;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Response.InvitationResponseDTO;

public class UserInvitationMapper {

    public static UserInvitation toEntity(CreateInvitationDTO dto) {

        UserInvitation invitation = new UserInvitation();

        invitation.setNome(dto.nome());
        invitation.setEmail(dto.email().trim().toLowerCase());
        invitation.setTelefone(dto.telefone());
        invitation.setRegiaoCorretor(dto.regiaoCorretor());

        return invitation;
    }

    public static InvitationResponseDTO toDTO(UserInvitation invitation) {

        return new InvitationResponseDTO(
                invitation.getId(),
                invitation.getNome(),
                invitation.getEmail(),
                invitation.getTelefone(),
                invitation.getRegiaoCorretor(),
                invitation.getInvitationStatus(),
                invitation.getCreatedAt(),
                invitation.getExpiresAt(),
                invitation.getAcceptedAt(),
                invitation.getGerenteResponsavel().getNome()
        );
    }
}