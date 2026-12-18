
package com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Controller;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto.*;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Service.LeadDocumentService;
import com.VastaImoveis.CRM.Storage.DTO.DocumentStorageAuditDTO;
import com.VastaImoveis.CRM.shared.utils.ApiResponse;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/lead-packages/{packageId}/documents")
public class LeadDocumentController {

    private final LeadDocumentService documentService;

    public LeadDocumentController(LeadDocumentService documentService) {
        this.documentService = documentService;
    }

    // =========================
    // LISTAGEM
    // =========================
    @GetMapping("/storage/audit")
    public ResponseEntity<DocumentStorageAuditDTO> auditOrphanDocuments() {

        return ResponseEntity.ok(
                documentService.auditOrphanDocuments()
        );
    }


    @GetMapping
    @PreAuthorize("hasAuthority('DOCUMENT_VIEW')")
    public ResponseEntity<ApiResponse<?>> findAllByPackage(
            @PathVariable UUID packageId
    ) {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        documentService.findAllByPackage(packageId),
                        "Documentos listados com sucesso."
                )
        );
    }

    // =========================
    // DOWNLOAD
    // =========================

    @GetMapping("/{documentId}/download")
    @PreAuthorize("hasAuthority('DOCUMENT_DOWNLOAD')")
    public ResponseEntity<ApiResponse<?>> generateDownloadUrl(
            @PathVariable UUID packageId,
            @PathVariable UUID documentId
    ) {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        documentService.generateDownloadUrl(
                                packageId,
                                documentId
                        ),
                        "Link de download gerado com sucesso."
                )
        );
    }

    // =========================
    // EXCLUSÃO
    // =========================

    @DeleteMapping("/{documentId}")
    @PreAuthorize("hasAuthority('DOCUMENT_DELETE')")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(
            @PathVariable UUID packageId,
            @PathVariable UUID documentId
    ) {
        documentService.deleteDocument(packageId, documentId);

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        null,
                        "Documento excluído com sucesso."
                )
        );
    }

    // =========================
    // GERAÇÃO DA URL DE UPLOAD
    // =========================

    @PostMapping("/participants/{participantId}/upload-url")
    @PreAuthorize("hasAuthority('DOCUMENT_UPLOAD')")
    public ResponseEntity<ApiResponse<DocumentUploadResponse>> generateUploadUrl(
            @PathVariable UUID packageId,
            @PathVariable UUID participantId,
            @Valid @RequestBody DocumentUploadRequest request
    ) {
        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        documentService.generateUploadUrl(
                                packageId,
                                participantId,
                                request.originalFileName(),
                                request.contentType(),
                                request.sizeBytes(),
                                request.tipoDocumento()
                        ),
                        "Link de upload gerado com sucesso."
                )
        );
    }

    // =========================
    // CONFIRMAÇÃO DO UPLOAD
    // =========================

    @PostMapping("/participants/{participantId}/{documentId}/confirm")
    @PreAuthorize("hasAuthority('DOCUMENT_UPLOAD')")
    public ResponseEntity<ApiResponse<LeadDocumentResponse>> confirmUpload(
            @PathVariable UUID packageId,
            @PathVariable UUID participantId,
            @PathVariable UUID documentId,
            @Valid @RequestBody DocumentUploadConfirmationRequest request
    ) {
        return ResponseEntity.status(201).body(
                new ApiResponse<>(
                        true,
                        documentService.confirmUpload(
                                packageId,
                                participantId,
                                documentId,
                                request
                        ),
                        "Upload de documento confirmado com sucesso."
                )
        );
    }

    // =========================
    // CANCELAMENTO DE UPLOAD
    // =========================

    @DeleteMapping("/participants/{participantId}/{documentId}/upload")
    @PreAuthorize("hasAuthority('DOCUMENT_UPLOAD')")
    public ResponseEntity<ApiResponse<Void>> cancelUpload(
            @PathVariable UUID packageId,
            @PathVariable UUID participantId,
            @PathVariable UUID documentId
    ) {
        documentService.cancelUpload(
                packageId,
                participantId,
                documentId
        );

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        null,
                        "Upload cancelado e arquivo removido do armazenamento."
                )
        );
    }
}
