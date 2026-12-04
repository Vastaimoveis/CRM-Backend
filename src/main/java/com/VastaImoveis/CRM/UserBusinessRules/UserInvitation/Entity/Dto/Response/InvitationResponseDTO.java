package com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Response;

import com.VastaImoveis.CRM.UserBusinessRules.Users.Entity.Domain.RegiaoUsers;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Domain.InvitationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record InvitationResponseDTO(

        UUID id,

        String nome,

        String email,

        String telefone,

        RegiaoUsers regiaoCorretor,

        InvitationStatus invitationStatus,

        LocalDateTime createdAt,

        LocalDateTime expiresAt,

        LocalDateTime acceptedAt,

        String gerenteResponsavel

) {}