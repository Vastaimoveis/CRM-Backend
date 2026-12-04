
package com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Controller;

import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Request.ActivateInvitationDTO;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Request.CreateInvitationDTO;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Response.CreateInvitationResponseDTO;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Dto.Response.ValidateInvitationResponseDTO;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Service.UserInvitationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users/invitations")
public class UserInvitationController {

    private final UserInvitationService service;

    public UserInvitationController(UserInvitationService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('USER_CREATE', 'USER_CREATE_ANY_REGION')")
    public ResponseEntity<CreateInvitationResponseDTO> createInvitation(
            @Valid @RequestBody CreateInvitationDTO dto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.createInvitation(dto));
    }

    @GetMapping("/validate")
    public ResponseEntity<ValidateInvitationResponseDTO> validateInvitation(
            @RequestParam String token
    ) {
        return ResponseEntity.ok(service.validateInvitation(token));
    }

    @PostMapping("/activate")
    public ResponseEntity<Void> activateInvitation(
            @Valid @RequestBody ActivateInvitationDTO dto
    ) {
        service.activateInvitation(dto);
        return ResponseEntity.noContent().build();
    }
}
