
package com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Service;

import com.VastaImoveis.CRM.LeadBusinessRules.Lead.Entity.Domain.Lead;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Domain.LeadDocument;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Domain.TipoDocumento;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto.DocumentUploadConfirmationRequest;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto.DocumentUploadResponse;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto.LeadDocumentResponse;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Dto.LeadDocumentsByLeadResponse;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Mapper.LeadDocumentMapper;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Repository.LeadDocumentRepository;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.Domain.LeadPackage;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Repository.LeadPackageRepository;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.LeadPackageParticipant;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Repository.LeadPackageParticipantRepository;
import com.VastaImoveis.CRM.Storage.CloudflareR2StorageService;
import com.VastaImoveis.CRM.Storage.DTO.DocumentStorageAuditDTO;
import com.VastaImoveis.CRM.UserBusinessRules.Permissions.Entity.Domain.Permission;
import com.VastaImoveis.CRM.UserBusinessRules.Permissions.Entity.Domain.PermissionName;
import com.VastaImoveis.CRM.UserBusinessRules.Users.Entity.Domain.User;
import com.VastaImoveis.CRM.shared.utils.SecurityUtils;

import jakarta.persistence.EntityNotFoundException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class LeadDocumentService {

    private final LeadDocumentRepository documentRepository;
    private final LeadPackageRepository leadPackageRepository;
    private final CloudflareR2StorageService storageService;
    private final LeadPackageParticipantRepository participantRepository;
    private final LeadDocumentMapper documentMapper;

    private static final Logger log =
            LoggerFactory.getLogger(LeadDocumentService.class);

    private static final long MAX_FILE_SIZE = 15 * 1024 * 1024;

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "image/jpeg",
            "image/png",
            "image/webp",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    );

    public LeadDocumentService(
            LeadDocumentRepository documentRepository,
            LeadPackageRepository leadPackageRepository,
            CloudflareR2StorageService storageService,
            LeadDocumentMapper documentMapper,
            LeadPackageParticipantRepository participantRepository
    ) {
        this.documentRepository = documentRepository;
        this.leadPackageRepository = leadPackageRepository;
        this.storageService = storageService;
        this.documentMapper = documentMapper;
        this.participantRepository = participantRepository;
    }

    // =====================================================
    // CHAVE DO R2
    // =====================================================

    private String generateObjectKey(
            UUID packageId,
            UUID participantId,
            UUID documentId
    ) {
        return "lead-packages/"
                + packageId
                + "/participants/"
                + participantId
                + "/documents/"
                + documentId;
    }

    @Transactional(readOnly = true)
    public List<LeadDocument> findDocumentsWithMissingReferences() {

        User currentUser = getCurrentUser();

        requirePermission(
                currentUser,
                PermissionName.DOCUMENT_VIEW_ALL
        );

        return documentRepository.findDocumentsWithMissingReferences();
    }

    // =====================================================
    // LIMPEZA DE UPLOAD EM CASO DE FALHA TRANSACIONAL
    // =====================================================

    private void deleteObjectIfTransactionFails(String objectKey) {

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException(
                    "Não existe sincronização transacional ativa para proteger o upload."
            );
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(int status) {

                        if (status == STATUS_COMMITTED) {
                            return;
                        }

                        try {
                            storageService.deleteObject(objectKey);

                            log.info(
                                    "Arquivo removido do R2 após falha na confirmação: {}",
                                    objectKey
                            );

                        } catch (Exception exception) {

                            log.error(
                                    "Não foi possível remover o arquivo órfão do R2: {}",
                                    objectKey,
                                    exception
                            );
                        }
                    }
                }
        );
    }

    // =====================================================
    // VALIDAÇÕES DE DOCUMENTO
    // =====================================================

    private void validateTipoDocumento(TipoDocumento tipoDocumento) {

        if (tipoDocumento == null) {
            throw new IllegalArgumentException(
                    "A categoria do documento é obrigatória."
            );
        }
    }

    private int getDocumentLimit(TipoDocumento tipoDocumento) {

        return switch (tipoDocumento) {
            case HOLERITE -> 5;
            case CARTEIRA_TRABALHO, EXTRATO_FGTS -> 10;
            case EXTRATO_BANCARIO -> 30;
            case OUTROS -> 15;
            default -> 3;
        };
    }

    private LeadPackageParticipant findAndValidateParticipant(
            UUID packageId,
            UUID participantId
    ) {
        return participantRepository
                .findByIdAndLeadPackage_Id(participantId, packageId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Participante não encontrado nesta pasta."
                ));
    }

    // =====================================================
    // UPLOAD
    // =====================================================

    @Transactional
    public DocumentUploadResponse generateUploadUrl(
            UUID packageId,
            UUID participantId,
            String originalFileName,
            String contentType,
            Long sizeBytes,
            TipoDocumento tipoDocumento
    ) {

        User currentUser = getCurrentUser();

        requireUploadPermission(currentUser);

        LeadPackage leadPackage = findAndValidatePackageOwnership(
                packageId,
                currentUser
        );

        LeadPackageParticipant participant =
                findAndValidateParticipant(packageId, participantId);

        validateTipoDocumento(tipoDocumento);
        validateFile(originalFileName, contentType, sizeBytes);

        long documentosExistentes =
                documentRepository.countByParticipant_IdAndTipoDocumento(
                        participant.getId(),
                        tipoDocumento
                );

        if (documentosExistentes >= getDocumentLimit(tipoDocumento)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O limite de documentos para esta categoria foi atingido."
            );
        }

        UUID documentId = UUID.randomUUID();

        String safeFileName = sanitizeFileName(originalFileName);

        String objectKey = generateObjectKey(
                leadPackage.getId(),
                participant.getId(),
                documentId
        );

        String uploadUrl = storageService.generateUploadUrl(
                objectKey,
                contentType
        );

        return new DocumentUploadResponse(
                uploadUrl,
                documentId.toString(),
                safeFileName,
                600
        );
    }

    // =====================================================
    // CONFIRMAR UPLOAD
    // =====================================================

    @Transactional
    public LeadDocumentResponse confirmUpload(
            UUID packageId,
            UUID participantId,
            UUID documentId,
            DocumentUploadConfirmationRequest request
    ) {

        User currentUser = getCurrentUser();

        requireUploadPermission(currentUser);

        // Bloqueia a pasta durante a confirmação.
        LeadPackage leadPackage = leadPackageRepository
                .findByIdForUpdate(packageId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Package não encontrado.")
                );

        validatePackageOwnership(leadPackage, currentUser);

        LeadPackageParticipant participant =
                findAndValidateParticipant(packageId, participantId);

        String objectKey = generateObjectKey(
                leadPackage.getId(),
                participant.getId(),
                documentId
        );

        // Não excluir um objeto que já possui registro confirmado.
        if (documentRepository.existsByObjectKey(objectKey)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Este documento já foi confirmado."
            );
        }

        // A partir daqui, qualquer falha deve tentar limpar o R2.
        deleteObjectIfTransactionFails(objectKey);

        validateFile(
                request.originalFileName(),
                request.contentType(),
                request.sizeBytes()
        );

        validateTipoDocumento(request.tipoDocumento());

        TipoDocumento tipoDocumento = request.tipoDocumento();

        long documentosExistentes =
                documentRepository.countByParticipant_IdAndTipoDocumento(
                        participant.getId(),
                        tipoDocumento
                );

        int limite = getDocumentLimit(tipoDocumento);

        if (documentosExistentes >= limite) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O limite de documentos para a categoria "
                            + tipoDocumento
                            + " foi atingido."
            );
        }

        HeadObjectResponse metadata;

        try {
            metadata = storageService.headObject(objectKey);

        } catch (S3Exception e) {

            if (e.statusCode() == 404) {
                throw new EntityNotFoundException(
                        "Arquivo não encontrado no armazenamento. O upload pode não ter sido concluído."
                );
            }

            throw e;
        }

        Long actualSize = metadata.contentLength();

        if (actualSize == null
                || actualSize <= 0
                || actualSize > MAX_FILE_SIZE) {

            throw new IllegalArgumentException(
                    "O arquivo armazenado possui tamanho inválido."
            );
        }

        if (!actualSize.equals(request.sizeBytes())) {
            throw new IllegalArgumentException(
                    "O tamanho do arquivo enviado não corresponde ao informado."
            );
        }

        String actualContentType = metadata.contentType();

        if (actualContentType == null
                || !actualContentType.equalsIgnoreCase(request.contentType())) {

            throw new IllegalArgumentException(
                    "O tipo do arquivo enviado não corresponde ao informado."
            );
        }

        LeadDocument document = new LeadDocument();

        document.setParticipant(participant);
        document.setOriginalFileName(
                sanitizeFileName(request.originalFileName())
        );
        document.setObjectKey(objectKey);
        document.setContentType(actualContentType);
        document.setTipoDocumento(tipoDocumento);
        document.setSizeBytes(actualSize);
        document.setUploadedBy(currentUser);

        // Força o INSERT antes do retorno.
        // O callback protege contra falhas posteriores no commit.
        LeadDocument savedDocument = documentRepository.saveAndFlush(document);

        return documentMapper.toResponse(savedDocument);
    }

    // =====================================================
    // CANCELAR UPLOAD PENDENTE
    // =====================================================

    @Transactional
    public void cancelUpload(
            UUID packageId,
            UUID participantId,
            UUID documentId
    ) {

        User currentUser = getCurrentUser();

        requireUploadPermission(currentUser);

        LeadPackage leadPackage = leadPackageRepository
                .findByIdForUpdate(packageId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Package não encontrado.")
                );

        validatePackageOwnership(leadPackage, currentUser);

        LeadPackageParticipant participant =
                findAndValidateParticipant(packageId, participantId);

        String objectKey = generateObjectKey(
                leadPackage.getId(),
                participant.getId(),
                documentId
        );

        // Nunca excluir um documento que já foi confirmado.
        if (documentRepository.existsByObjectKey(objectKey)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O documento já foi confirmado e não pode ser cancelado como upload pendente."
            );
        }

        storageService.deleteObject(objectKey);
    }

    // =====================================================
    // LISTAR DOCUMENTOS POR PACKAGE
    // =====================================================

    @Transactional(readOnly = true)
    public List<LeadDocumentResponse> findAllByPackage(UUID packageId) {

        User currentUser = getCurrentUser();

        requirePermission(currentUser, PermissionName.DOCUMENT_VIEW);

        findAndValidatePackageAccess(packageId, currentUser);

        return documentRepository
                .findAllByParticipant_LeadPackage_IdOrderByCreatedAtDesc(packageId)
                .stream()
                .map(documentMapper::toResponse)
                .toList();
    }

    // =====================================================
    // LISTAR DOCUMENTOS AGRUPADOS POR LEAD
    // =====================================================

    @Transactional(readOnly = true)
    public Page<LeadDocumentsByLeadResponse> findAllDocumentsGroupedByLead(
            Pageable pageable
    ) {

        User currentUser = getCurrentUser();

        requirePermission(currentUser, PermissionName.DOCUMENT_VIEW_ALL);

        // 1. Busca os IDs das pastas que possuem documentos,
        // ordenados pela data do documento mais recente.
        Page<UUID> packageIdsPage =
                documentRepository.findPackageIdsWithDocuments(pageable);

        List<UUID> packageIds = packageIdsPage.getContent();

        if (packageIds.isEmpty()) {
            return new PageImpl<>(
                    List.of(),
                    pageable,
                    packageIdsPage.getTotalElements()
            );
        }

        // 2. Busca os documentos das pastas da página.
        List<LeadDocument> documents =
                documentRepository.findAllByPackageIdsOrdered(packageIds);

        // 3. Agrupa os documentos pela pasta.
        Map<UUID, List<LeadDocument>> documentsByPackage =
                documents.stream()
                        .collect(Collectors.groupingBy(
                                document -> document.getParticipant()
                                        .getLeadPackage()
                                        .getId(),
                                LinkedHashMap::new,
                                Collectors.toList()
                        ));

        // 4. Monta a resposta respeitando a ordem original das pastas.
        List<LeadDocumentsByLeadResponse> content =
                packageIds.stream()
                        .map(packageId -> {

                            List<LeadDocument> packageDocuments =
                                    documentsByPackage.getOrDefault(
                                            packageId,
                                            List.of()
                                    );

                            if (packageDocuments.isEmpty()) {
                                return null;
                            }

                            Lead lead = packageDocuments
                                    .getFirst()
                                    .getParticipant()
                                    .getLeadPackage()
                                    .getLead();

                            return documentMapper.toGroupedResponse(
                                    lead,
                                    packageDocuments
                            );
                        })
                        .filter(Objects::nonNull)
                        .toList();

        return new PageImpl<>(
                content,
                pageable,
                packageIdsPage.getTotalElements()
        );
    }

    // =====================================================
    // DOWNLOAD
    // =====================================================

    @Transactional(readOnly = true)
    public String generateDownloadUrl(
            UUID packageId,
            UUID documentId
    ) {

        User currentUser = getCurrentUser();

        requirePermission(currentUser, PermissionName.DOCUMENT_DOWNLOAD);

        findAndValidatePackageAccess(packageId, currentUser);

        LeadDocument document = documentRepository
                .findByIdAndParticipant_LeadPackage_Id(documentId, packageId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Documento não encontrado.")
                );

        return storageService.generateDownloadUrl(
                document.getObjectKey()
        );
    }

    // =====================================================
    // DELETE
    // =====================================================

    @Transactional
    public void deleteDocument(
            UUID packageId,
            UUID documentId
    ) {

        User currentUser = getCurrentUser();

        requirePermission(currentUser, PermissionName.DOCUMENT_DELETE);

        // A permissão de visualização geral não concede exclusão.
        findAndValidatePackageOwnership(packageId, currentUser);

        LeadDocument document = documentRepository
                .findByIdAndParticipant_LeadPackage_Id(documentId, packageId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Documento não encontrado.")
                );

        // Primeiro exclui do R2.
        // Se falhar, não exclui o registro do banco.
        storageService.deleteObject(document.getObjectKey());

        documentRepository.delete(document);
    }

    @Transactional(readOnly = true)
    public int removeOrphanDocumentsFromStorage() {

        Set<String> registeredKeys = documentRepository.findAllObjectKeys();

        List<S3Object> storageObjects = storageService.listAllObjects();

        int deleted = 0;

        for (S3Object object : storageObjects) {

            String objectKey = object.key();

            // Evita excluir uploads recentes.
            if (object.lastModified() != null &&
                    object.lastModified().isAfter(
                            Instant.now().minus(24, ChronoUnit.HOURS)
                    )) {
                continue;
            }

            if (!registeredKeys.contains(objectKey)) {
                storageService.deleteObject(objectKey);
                deleted++;
            }
        }

        return deleted;
    }

    @Transactional(readOnly = true)
    public DocumentStorageAuditDTO auditOrphanDocuments() {
        User currentUser = getCurrentUser();

        requirePermission(
                currentUser,
                PermissionName.DOCUMENT_VIEW_ALL
        );
        Set<String> registeredKeys = documentRepository.findAllObjectKeys();

        List<S3Object> storageObjects = storageService.listAllObjects();

        long totalOrphans = 0;
        long orphanSizeBytes = 0;

        for (S3Object object : storageObjects) {

            if (!registeredKeys.contains(object.key())) {
                totalOrphans++;
                orphanSizeBytes += object.size();
            }
        }

        return new DocumentStorageAuditDTO(
                registeredKeys.size(),
                storageObjects.size(),
                totalOrphans,
                orphanSizeBytes
        );
    }
    // =====================================================
    // VALIDAÇÕES DE AUTENTICAÇÃO E PERMISSÃO
    // =====================================================

    private User getCurrentUser() {

        User user = SecurityUtils.getCurrentUser();

        if (user == null) {
            throw new AccessDeniedException(
                    "Usuário autenticado não encontrado."
            );
        }

        return user;
    }

    private void requirePermission(
            User user,
            PermissionName permission
    ) {

        if (!user.hasPermission(permission)) {
            throw new AccessDeniedException(
                    "Você não possui permissão para esta operação."
            );
        }
    }

    // =====================================================
    // VALIDAÇÕES DE ACESSO AO PACKAGE
    // =====================================================

    private LeadPackage findAndValidatePackageAccess(
            UUID packageId,
            User currentUser
    ) {

        LeadPackage leadPackage = leadPackageRepository.findById(packageId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Package não encontrado.")
                );

        validatePackageViewAccess(leadPackage, currentUser);

        return leadPackage;
    }

    private LeadPackage findAndValidatePackageOwnership(
            UUID packageId,
            User currentUser
    ) {

        LeadPackage leadPackage = leadPackageRepository.findById(packageId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Package não encontrado.")
                );

        validatePackageOwnership(leadPackage, currentUser);

        return leadPackage;
    }

    private void validatePackageOwnership(
            LeadPackage leadPackage,
            User currentUser
    ) {

        boolean isOwner = leadPackage.getLead().getUser() != null
                && leadPackage.getLead().getUser().getId()
                .equals(currentUser.getId());

        boolean hasPermission = currentUser.hasPermission(PermissionName.DOCUMENT_UPLOAD_ALL);

        if (!isOwner && !hasPermission) {
            throw new AccessDeniedException(
                    "Você não possui permissão para modificar os documentos deste package."
            );
        }
    }

    private void validatePackageViewAccess(
            LeadPackage leadPackage,
            User currentUser
    ) {

        boolean isOwner = leadPackage.getLead().getUser() != null
                && leadPackage.getLead().getUser().getId()
                .equals(currentUser.getId());

        boolean canViewAll = currentUser.hasPermission(
                PermissionName.DOCUMENT_VIEW_ALL
        );

        if (!isOwner && !canViewAll) {
            throw new AccessDeniedException(
                    "Você não possui permissão para visualizar os documentos deste package."
            );
        }
    }

    // =====================================================
    // VALIDAÇÃO DE ARQUIVO
    // =====================================================

    private void validateFile(
            String fileName,
            String contentType,
            Long sizeBytes
    ) {

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException(
                    "Nome do arquivo inválido."
            );
        }

        if (contentType == null
                || !ALLOWED_CONTENT_TYPES.contains(contentType)) {

            throw new IllegalArgumentException(
                    "Tipo de arquivo não permitido."
            );
        }

        if (sizeBytes == null
                || sizeBytes <= 0
                || sizeBytes > MAX_FILE_SIZE) {

            throw new IllegalArgumentException(
                    "O arquivo deve possuir no máximo 15 MB."
            );
        }
    }

    // =====================================================
    // SANITIZAÇÃO DO NOME DO ARQUIVO
    // =====================================================

    private String sanitizeFileName(String fileName) {

        String safeName = fileName.replace("\\", "/");

        safeName = safeName.substring(
                safeName.lastIndexOf("/") + 1
        );

        safeName = safeName.replaceAll(
                "[\\p{Cntrl}]",
                ""
        );

        if (safeName.isBlank()) {
            throw new IllegalArgumentException(
                    "Nome do arquivo inválido."
            );
        }

        return safeName.length() > 255
                ? safeName.substring(0, 255)
                : safeName;
    }

    private void requireUploadPermission(User user) {

        boolean canUpload = user.hasPermission(
                PermissionName.DOCUMENT_UPLOAD
        );

        boolean canUploadAll = user.hasPermission(
                PermissionName.DOCUMENT_UPLOAD_ALL
        );

        if (!canUpload && !canUploadAll) {
            throw new AccessDeniedException(
                    "Você não possui permissão para enviar documentos."
            );
        }
    }
}
