package com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Response;

import java.time.LocalDateTime;

public record ValidateInvitationResponseDTO(
    String nome,
    String email,
    String telefone,
    LocalDateTime expiresAt
) {}