
package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Service;

import com.VastaImoveis.CRM.Exception.BusinessException;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.Domain.LeadPackage;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Repository.LeadPackageRepository;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.LeadPackageParticipant;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.TipoParticipante;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.DTO.LeadPackageParticipantRequest;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.DTO.LeadPackageParticipantResponse;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Mapper.LeadPackageParticipantMapper;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Repository.LeadPackageParticipantRepository;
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
public class LeadPackageParticipantService {

    private static final int MAX_PARTICIPANTES = 4;
    private static final int MAX_SECUNDARIOS = 3;

    private final LeadPackageRepository leadPackageRepository;
    private final LeadPackageParticipantRepository participantRepository;

    public LeadPackageParticipantService(
            LeadPackageRepository leadPackageRepository,
            LeadPackageParticipantRepository participantRepository
    ) {
        this.leadPackageRepository = leadPackageRepository;
        this.participantRepository = participantRepository;
    }

    @Transactional(readOnly = true)
    public List<LeadPackageParticipantResponse> findAll(UUID packageId) {

        User currentUser = SecurityUtils.getCurrentUser();

        validateViewPermission(currentUser);

        LeadPackage leadPackage = findAndValidatePackageAccess(
                packageId,
                currentUser
        );

        return participantRepository
                .findAllByLeadPackage_Id(leadPackage.getId())
                .stream()
                .map(LeadPackageParticipantMapper::toResponse)
                .toList();
    }

    @Transactional
    public LeadPackageParticipantResponse create(
            UUID packageId,
            LeadPackageParticipantRequest request
    ) {

        User currentUser = SecurityUtils.getCurrentUser();

        validateEditPermission(currentUser);

        LeadPackage leadPackage = findAndValidatePackageEditAccess(
                packageId,
                currentUser
        );

        if (request.tipo() != TipoParticipante.SECUNDARIO) {
            throw new BusinessException(
                    "Somente participantes secundários podem ser cadastrados por esta operação."
            );
        }

        long totalParticipantes =
                participantRepository.countByLeadPackage_Id(leadPackage.getId());

        long totalSecundarios =
                participantRepository.countByLeadPackage_IdAndTipo(
                        leadPackage.getId(),
                        TipoParticipante.SECUNDARIO
                );

        if (totalParticipantes >= MAX_PARTICIPANTES) {
            throw new BusinessException(
                    "A pasta já atingiu o limite de 4 participantes."
            );
        }

        if (totalSecundarios >= MAX_SECUNDARIOS) {
            throw new BusinessException(
                    "A pasta já possui o limite de 3 participantes secundários."
            );
        }

        LeadPackageParticipant participant =
                LeadPackageParticipantMapper.toEntity(request);

        leadPackage.addParticipant(participant);

        LeadPackageParticipant saved =
                participantRepository.save(participant);

        return LeadPackageParticipantMapper.toResponse(saved);
    }

    @Transactional
    public LeadPackageParticipantResponse update(
            UUID packageId,
            UUID participantId,
            LeadPackageParticipantRequest request
    ) {

        User currentUser = SecurityUtils.getCurrentUser();

        validateEditPermission(currentUser);

        LeadPackage leadPackage = findAndValidatePackageEditAccess(
                packageId,
                currentUser
        );

        LeadPackageParticipant participant = participantRepository
                .findByIdAndLeadPackage_Id(
                        participantId,
                        leadPackage.getId()
                )
                .orElseThrow(() -> new EntityNotFoundException(
                        "Participante não encontrado nesta pasta."
                ));

        validateSecondaryParticipant(participant);

        if (request.tipo() != TipoParticipante.SECUNDARIO) {
            throw new BusinessException(
                    "Não é permitido alterar o tipo do participante."
            );
        }

        LeadPackageParticipantMapper.updateEntity(participant, request);

        return LeadPackageParticipantMapper.toResponse(participant);
    }

    @Transactional
    public void delete(
            UUID packageId,
            UUID participantId
    ) {

        User currentUser = SecurityUtils.getCurrentUser();

        validateEditPermission(currentUser);

        LeadPackage leadPackage = findAndValidatePackageEditAccess(
                packageId,
                currentUser
        );

        LeadPackageParticipant participant = participantRepository
                .findByIdAndLeadPackage_Id(
                        participantId,
                        leadPackage.getId()
                )
                .orElseThrow(() -> new EntityNotFoundException(
                        "Participante não encontrado nesta pasta."
                ));

        validateSecondaryParticipant(participant);

        if (!participant.getDocuments().isEmpty()) {
            throw new BusinessException(
                    "Não é possível excluir um participante que possui documentos."
            );
        }

        leadPackage.removeParticipant(participant);
    }

    private LeadPackage findAndValidatePackageAccess(
            UUID packageId,
            User currentUser
    ) {

        LeadPackage leadPackage = leadPackageRepository.findById(packageId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pasta de documentos não encontrada."
                ));

        boolean isOwner = leadPackage.getLead().getUser() != null
                && leadPackage.getLead().getUser().getId()
                .equals(currentUser.getId());

        boolean canViewAll = currentUser.hasPermission(
                PermissionName.PACKAGE_VIEW_ALL
        );

        if (!isOwner && !canViewAll) {
            throw new AccessDeniedException(
                    "Você não possui acesso a esta pasta."
            );
        }

        return leadPackage;
    }

    private LeadPackage findAndValidatePackageEditAccess(
            UUID packageId,
            User currentUser
    ) {

        LeadPackage leadPackage = leadPackageRepository.findById(packageId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pasta de documentos não encontrada."
                ));

        boolean isOwner = leadPackage.getLead().getUser() != null
                && leadPackage.getLead().getUser().getId()
                .equals(currentUser.getId());

        boolean canEditAll = currentUser.hasPermission(
                PermissionName.PACKAGE_EDIT_ALL
        );

        if (!isOwner && !canEditAll) {
            throw new AccessDeniedException(
                    "Você não possui permissão para alterar esta pasta."
            );
        }

        return leadPackage;
    }

    private void validateSecondaryParticipant(
            LeadPackageParticipant participant
    ) {

        if (participant.getTipo() == TipoParticipante.PRINCIPAL) {
            throw new BusinessException(
                    "O participante principal não pode ser alterado ou removido por esta operação."
            );
        }
    }

    private void validateViewPermission(User user) {

        if (user == null || !user.hasPermission(PermissionName.PACKAGE_VIEW)) {
            throw new AccessDeniedException(
                    "Você não possui permissão para visualizar participantes."
            );
        }
    }

    private void validateEditPermission(User user) {

        if (user == null || !user.hasPermission(PermissionName.PACKAGE_EDIT)) {
            throw new AccessDeniedException(
                    "Você não possui permissão para gerenciar participantes."
            );
        }
    }
}
