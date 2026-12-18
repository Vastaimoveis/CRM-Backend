
package com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Domain.TipoDocumento;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record DocumentUploadConfirmationRequest(

        @NotBlank(message = "O nome do arquivo é obrigatório.")
        @Size(max = 255, message = "O nome do arquivo deve ter no máximo 255 caracteres.")
        String originalFileName,

        @NotBlank(message = "O tipo do arquivo é obrigatório.")
        String contentType,

        @NotNull(message = "O tamanho do arquivo é obrigatório.")
        @Positive(message = "O tamanho do arquivo deve ser maior que zero.")
        Long sizeBytes,

        @NotNull(message = "A categoria do documento é obrigatória.")
        TipoDocumento tipoDocumento

) {}
