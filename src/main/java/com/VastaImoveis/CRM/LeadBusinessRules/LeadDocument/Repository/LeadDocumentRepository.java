package com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Repository;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Domain.LeadDocument;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadDocument.Entity.Domain.TipoDocumento;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface LeadDocumentRepository extends JpaRepository<LeadDocument, UUID> {

    List<LeadDocument> findAllByParticipant_LeadPackage_IdOrderByCreatedAtDesc(
            UUID packageId
    );

    Optional<LeadDocument> findByIdAndParticipant_LeadPackage_Id(
            UUID documentId,
            UUID packageId
    );

    boolean existsByObjectKey(String objectKey);

    @Query(value = """
            SELECT d.participant.leadPackage.id
            FROM LeadDocument d
            GROUP BY d.participant.leadPackage.id
            ORDER BY MAX(d.createdAt) DESC
            """,
            countQuery = """
            SELECT COUNT(DISTINCT d.participant.leadPackage.id)
            FROM LeadDocument d
            """)
    Page<UUID> findPackageIdsWithDocuments(Pageable pageable);

    @Query("""
            SELECT d FROM LeadDocument d
            WHERE d.participant.leadPackage.id IN :packageIds
            ORDER BY d.participant.leadPackage.id ASC, d.createdAt DESC
            """)
    List<LeadDocument> findAllByPackageIdsOrdered(
            @Param("packageIds") Collection<UUID> packageIds
    );

    // CONTAGEM POR PARTICIPANTE
    long countByParticipant_IdAndTipoDocumento(
            UUID participantId,
            TipoDocumento tipoDocumento
    );

    // CONTAGEM POR PACOTE
    long countByParticipant_LeadPackage_IdAndTipoDocumento(
            UUID packageId,
            TipoDocumento tipoDocumento
    );

    // AUDITORIA: DOCUMENTOS POR CATEGORIA
    @Query("""
            SELECT d.tipoDocumento, COUNT(d)
            FROM LeadDocument d
            GROUP BY d.tipoDocumento
            ORDER BY d.tipoDocumento
            """)
    List<Object[]> countDocumentsByCategory();

    // AUDITORIA: DOCUMENTOS POR PARTICIPANTE E CATEGORIA
    @Query("""
            SELECT d.participant.id, d.tipoDocumento, COUNT(d)
            FROM LeadDocument d
            GROUP BY d.participant.id, d.tipoDocumento
            ORDER BY d.participant.id, d.tipoDocumento
            """)
    List<Object[]> countDocumentsByParticipantAndCategory();

    @Query("""
        SELECT d
        FROM LeadDocument d
        LEFT JOIN d.participant p
        LEFT JOIN p.leadPackage lp
        LEFT JOIN lp.lead l
        LEFT JOIN d.uploadedBy u
        WHERE p IS NULL
           OR lp IS NULL
           OR l IS NULL
           OR u IS NULL
        ORDER BY d.createdAt DESC
        """)
    List<LeadDocument> findDocumentsWithMissingReferences();

    @Query("SELECT d.objectKey FROM LeadDocument d")
    Set<String> findAllObjectKeys();
}