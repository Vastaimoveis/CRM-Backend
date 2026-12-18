
package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Controller;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.DTO.LeadPackageParticipantRequest;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.DTO.LeadPackageParticipantResponse;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Service.LeadPackageParticipantService;

// Ajuste este import para o pacote real da sua ApiResponse

import com.VastaImoveis.CRM.shared.utils.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/lead-packages/{packageId}/participants")
public class LeadPackageParticipantController {

    private final LeadPackageParticipantService participantService;

    public LeadPackageParticipantController(
            LeadPackageParticipantService participantService
    ) {
        this.participantService = participantService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<LeadPackageParticipantResponse>>> findAll(
            @PathVariable UUID packageId
    ) {
        List<LeadPackageParticipantResponse> data =
                participantService.findAll(packageId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        data,
                        "Participantes encontrados com sucesso."
                )
        );
    }

    @PostMapping
    public ResponseEntity<ApiResponse<LeadPackageParticipantResponse>> create(
            @PathVariable UUID packageId,
            @Valid @RequestBody LeadPackageParticipantRequest request
    ) {
        LeadPackageParticipantResponse data =
                participantService.create(packageId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(
                new ApiResponse<>(
                        true,
                        data,
                        "Participante criado com sucesso."
                )
        );
    }

    @PutMapping("/{participantId}")
    public ResponseEntity<ApiResponse<LeadPackageParticipantResponse>> update(
            @PathVariable UUID packageId,
            @PathVariable UUID participantId,
            @Valid @RequestBody LeadPackageParticipantRequest request
    ) {
        LeadPackageParticipantResponse data =
                participantService.update(
                        packageId,
                        participantId,
                        request
                );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        data,
                        "Participante atualizado com sucesso."
                )
        );
    }

    @DeleteMapping("/{participantId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID packageId,
            @PathVariable UUID participantId
    ) {
        participantService.delete(packageId, participantId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        null,
                        "Participante removido com sucesso."
                )
        );
    }
}
