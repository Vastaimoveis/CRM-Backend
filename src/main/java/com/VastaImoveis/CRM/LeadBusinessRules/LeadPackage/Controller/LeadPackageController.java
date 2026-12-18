
package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Controller;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.DTO.LeadPackageRequestDTO;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.DTO.LeadPackageResponseDTO;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Service.LeadPackageService;

import com.VastaImoveis.CRM.shared.utils.ApiResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/lead-packages")
public class LeadPackageController {

    private final LeadPackageService leadPackageService;

    public LeadPackageController(LeadPackageService leadPackageService) {
        this.leadPackageService = leadPackageService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<LeadPackageResponseDTO>> create(
            @Valid @RequestBody LeadPackageRequestDTO dto
    ) {
        LeadPackageResponseDTO response = leadPackageService.create(dto);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(
                        true,
                        response,
                        "Pasta de documentos criada com sucesso.",
                        null
                ));
    }


    @GetMapping
    public ResponseEntity<ApiResponse<List<LeadPackageResponseDTO>>> findAll() {

        List<LeadPackageResponseDTO> response =
                leadPackageService.findAll();

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        response,
                        "Pastas de documentos encontradas com sucesso.",
                        null
                )
        );
    }

    @GetMapping("/lead/{leadId}")
    public ResponseEntity<ApiResponse<LeadPackageResponseDTO>> findByLeadId(
            @PathVariable UUID leadId
    ) {
        LeadPackageResponseDTO response =
                leadPackageService.findByLeadId(leadId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        response,
                        "Pasta de documentos encontrada com sucesso.",
                        null
                )
        );
    }

    @GetMapping("/{packageId}")
    public ResponseEntity<ApiResponse<LeadPackageResponseDTO>> findById(
            @PathVariable UUID packageId
    ) {
        LeadPackageResponseDTO response =
                leadPackageService.findById(packageId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        response,
                        "Pasta de documentos encontrada com sucesso.",
                        null
                )
        );
    }

    @PutMapping("/{packageId}")
    public ResponseEntity<ApiResponse<LeadPackageResponseDTO>> update(
            @PathVariable UUID packageId,
            @Valid @RequestBody LeadPackageRequestDTO dto
    ) {
        LeadPackageResponseDTO response =
                leadPackageService.update(packageId, dto);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        response,
                        "Pasta de documentos atualizada com sucesso.",
                        null
                )
        );
    }

    @DeleteMapping("/{packageId}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable UUID packageId
    ) {
        leadPackageService.delete(packageId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        null,
                        "Pasta de documentos excluída com sucesso.",
                        null
                )
        );
    }
}
