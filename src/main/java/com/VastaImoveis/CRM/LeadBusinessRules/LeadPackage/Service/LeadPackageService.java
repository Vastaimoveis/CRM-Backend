
package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Service;

import com.VastaImoveis.CRM.Exception.BusinessException;
import com.VastaImoveis.CRM.Exception.ResourceNotFoundException;
import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Entity.Domain.Lead;
import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Repository.LeadRepository;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.Domain.LeadPackage;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.DTO.LeadPackageRequestDTO;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.DTO.LeadPackageResponseDTO;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Mapper.LeadPackageMapper;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Repository.LeadPackageRepository;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.LeadPackageParticipant;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.TipoParticipante;
import com.VastaImoveis.CRM.UserBusinessRules.Permissions.Entity.Domain.PermissionName;
import com.VastaImoveis.CRM.UserBusinessRules.Users.Entity.Domain.User;
import com.VastaImoveis.CRM.shared.utils.SecurityUtils;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class LeadPackageService {

    private final LeadPackageRepository leadPackageRepository;
    private final LeadRepository leadRepository;

    public LeadPackageService(
            LeadPackageRepository leadPackageRepository,
            LeadRepository leadRepository
    ) {
        this.leadPackageRepository = leadPackageRepository;
        this.leadRepository = leadRepository;
    }

    // =========================
    // CRIAÇÃO
    // =========================

    // =========================
// CONSULTA DE TODAS AS PASTAS
// =========================

    @Transactional(readOnly = true)
    public List<LeadPackageResponseDTO> findAll() {

        User currentUser = SecurityUtils.getCurrentUser();

        validatePermission(currentUser, PermissionName.PACKAGE_VIEW);

        boolean canViewAll = hasPermission(
                currentUser,
                PermissionName.PACKAGE_VIEW_ALL
        );

        return leadPackageRepository.findAllWithDetails(
                canViewAll,
                currentUser.getId()
        ).stream().map(LeadPackageMapper::toDTO).toList();
    }

    @Transactional
    public LeadPackageResponseDTO create(LeadPackageRequestDTO request) {
        Lead lead = leadRepository.findById(request.leadId())
                .orElseThrow(() -> new ResourceNotFoundException("Lead não encontrado"));

        // Mantenha aqui sua validação de propriedade/permissão.

        LeadPackage leadPackage = LeadPackageMapper.toEntity(request, lead);

        LeadPackageParticipant principal = new LeadPackageParticipant();
        principal.setNome(lead.getNome());
        principal.setEmail(lead.getEmail());
        principal.setTelefone(lead.getTelefone());
        principal.setTipo(TipoParticipante.PRINCIPAL);
        principal.setLead(lead);

        leadPackage.addParticipant(principal);

        LeadPackage saved = leadPackageRepository.save(leadPackage);

        return LeadPackageMapper.toDTO(saved);
    }
    // =========================
    // CONSULTA POR LEAD
    // =========================

    @Transactional(readOnly = true)
    public LeadPackageResponseDTO findByLeadId(UUID leadId) {

        User currentUser = SecurityUtils.getCurrentUser();

        validatePermission(currentUser, PermissionName.PACKAGE_VIEW);

        Lead lead = leadRepository.findById(leadId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Lead não encontrado.")
                );

        validateLeadViewAccess(lead, currentUser);

        LeadPackage leadPackage = leadPackageRepository.findByLead_Id(leadId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Este Lead ainda não possui uma pasta de documentos."
                        )
                );

        return LeadPackageMapper.toDTO(leadPackage);
    }

    // =========================
    // CONSULTA POR ID
    // =========================

    @Transactional(readOnly = true)
    public LeadPackageResponseDTO findById(UUID packageId) {

        User currentUser = SecurityUtils.getCurrentUser();

        validatePermission(currentUser, PermissionName.PACKAGE_VIEW);

        LeadPackage leadPackage = leadPackageRepository.findById(packageId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Pasta de documentos não encontrada."
                        )
                );

        validateLeadViewAccess(leadPackage.getLead(), currentUser);

        return LeadPackageMapper.toDTO(leadPackage);
    }

    // =========================
    // ATUALIZAÇÃO
    // =========================

    @Transactional
    public LeadPackageResponseDTO update(
            UUID packageId,
            LeadPackageRequestDTO dto
    ) {

        User currentUser = SecurityUtils.getCurrentUser();

        validatePermission(currentUser, PermissionName.PACKAGE_EDIT);

        LeadPackage leadPackage = leadPackageRepository.findById(packageId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Pasta de documentos não encontrada."
                        )
                );

        // Verifica se é o dono ou possui PACKAGE_EDIT_ALL.
        validatePackageEditAccess(leadPackage.getLead(), currentUser);

        // Impede transferir o package para outro Lead.
        if (!leadPackage.getLead().getId().equals(dto.leadId())) {
            throw new BusinessException(
                    "Não é permitido transferir uma pasta para outro Lead."
            );
        }

        LeadPackageMapper.updateEntity(leadPackage, dto);

        LeadPackage updated = leadPackageRepository.save(leadPackage);

        return LeadPackageMapper.toDTO(updated);
    }

    // =========================
    // EXCLUSÃO
    // =========================

    @Transactional
    public void delete(UUID packageId) {

        User currentUser = SecurityUtils.getCurrentUser();

        // Somente usuários com PACKAGE_DELETE podem excluir.
        validatePermission(currentUser, PermissionName.PACKAGE_DELETE);

        LeadPackage leadPackage = leadPackageRepository.findById(packageId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Pasta de documentos não encontrada."
                        )
                );

        // Não exige propriedade: PACKAGE_DELETE autoriza a exclusão
        // independentemente de qual corretor seja o dono do Lead.

        boolean hasDocuments = leadPackage.getParticipants().stream()
                .anyMatch(participant -> !participant.getDocuments().isEmpty());

        if (hasDocuments) {
            throw new BusinessException(
                    "Não é possível excluir uma pasta que possui documentos."
            );
        }

        leadPackageRepository.delete(leadPackage);
    }
    // =========================
    // VALIDAÇÃO DE PERMISSÃO
    // =========================

    private void validatePermission(
            User currentUser,
            PermissionName permission
    ) {

        if (currentUser == null) {
            throw new AccessDeniedException(
                    "Usuário não autenticado."
            );
        }

        boolean hasPermission = currentUser.getRole() != null
                && currentUser.getRole().getPermissions() != null
                && currentUser.getRole().getPermissions().stream()
                .anyMatch(p -> p.getName() == permission);

        if (!hasPermission) {
            throw new AccessDeniedException(
                    "Você não possui a permissão necessária para esta operação."
            );
        }
    }

    // =========================
    // VALIDAÇÃO DE PROPRIEDADE
    // =========================

    private void validateLeadOwnership(
            Lead lead,
            User currentUser
    ) {

        boolean isOwner = lead.getUser() != null
                && lead.getUser().getId().equals(currentUser.getId());

        if (!isOwner) {
            throw new AccessDeniedException(
                    "Você não possui acesso para modificar este Lead."
            );
        }
    }

    // =========================
    // VALIDAÇÃO DE VISUALIZAÇÃO
    // =========================

    private void validateLeadViewAccess(
            Lead lead,
            User currentUser
    ) {

        boolean isOwner = lead.getUser() != null
                && lead.getUser().getId().equals(currentUser.getId());

        boolean canViewAll = currentUser.getRole() != null
                && currentUser.getRole().getPermissions() != null
                && currentUser.getRole().getPermissions().stream()
                .anyMatch(p ->
                        p.getName() == PermissionName.PACKAGE_VIEW_ALL
                );

        if (!isOwner && !canViewAll) {
            throw new AccessDeniedException(
                    "Você não possui permissão para visualizar esta pasta."
            );
        }
    }

    private boolean hasPermission(User user, PermissionName permission) {
        return user.getRole() != null
                && user.getRole().getPermissions() != null
                && user.getRole().getPermissions().stream()
                .anyMatch(p -> p.getName() == permission);
    }

    private void validatePackageEditAccess(Lead lead, User currentUser) {

        boolean isOwner = lead.getUser() != null
                && lead.getUser().getId().equals(currentUser.getId());

        boolean canEditAll = hasPermission(
                currentUser,
                PermissionName.PACKAGE_EDIT_ALL
        );

        if (!isOwner && !canEditAll) {
            throw new AccessDeniedException(
                    "Você não tem permissão para editar este package."
            );
        }
    }
}
