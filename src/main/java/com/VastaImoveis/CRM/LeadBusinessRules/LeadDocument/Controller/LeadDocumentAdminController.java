package com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Controller;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Service.LeadDocumentService;
import com.VastaImoveis.CRM.Storage.DTO.DocumentStorageAuditDTO;
import com.VastaImoveis.CRM.shared.utils.ApiResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/lead-documents/admin")
public class LeadDocumentAdminController {

    private final LeadDocumentService documentService;

    public LeadDocumentAdminController(LeadDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/storage/audit")
    @PreAuthorize("hasAuthority('DOCUMENT_VIEW_ALL')")
    public ResponseEntity<ApiResponse<DocumentStorageAuditDTO>> auditOrphanDocuments() {

        return ResponseEntity.ok(
                new ApiResponse<>(
                        true,
                        documentService.auditOrphanDocuments(),
                        "Auditoria do armazenamento realizada com sucesso."
                )
        );
    }
}