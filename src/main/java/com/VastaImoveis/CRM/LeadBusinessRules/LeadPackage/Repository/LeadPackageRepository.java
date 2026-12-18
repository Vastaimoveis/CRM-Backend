
package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Repository;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.DTO.LeadPackageResponseDTO;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackage.Entity.Domain.LeadPackage;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadPackageRepository extends JpaRepository<LeadPackage, UUID> {

    Optional<LeadPackage> findByLead_Id(UUID leadId);

    boolean existsByLead_Id(UUID leadId);

    @Query("""
            SELECT p
            FROM LeadPackage p
            JOIN FETCH p.lead l
            LEFT JOIN FETCH l.user
            """)
    List<LeadPackage> findAllWithLeadAndUser();

    @Query("""
            SELECT p
            FROM LeadPackage p
            JOIN FETCH p.lead l
            LEFT JOIN FETCH l.user
            WHERE l.user.id = :userId
            """)
    List<LeadPackage> findAllByLeadUserIdWithLeadAndUser(
            @Param("userId") UUID userId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM LeadPackage p WHERE p.id = :packageId")
    Optional<LeadPackage> findByIdForUpdate(
            @Param("packageId") UUID packageId
    );


    @Query("""
    SELECT DISTINCT p
    FROM LeadPackage p
    JOIN FETCH p.lead l
    LEFT JOIN FETCH l.user
    LEFT JOIN FETCH p.participants
    WHERE (:canViewAll = true OR l.user.id = :userId)
    ORDER BY p.nome ASC
    """)
    List<LeadPackage> findAllWithDetails(
            @Param("canViewAll") boolean canViewAll,
            @Param("userId") UUID userId
    );

}
