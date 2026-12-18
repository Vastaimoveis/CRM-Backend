package com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Repository;

import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.LeadPackageParticipant;
import com.VastaImoveis.CRM.LeadBusinessRules.LeadPackageParticipant.Entity.Domain.TipoParticipante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LeadPackageParticipantRepository extends JpaRepository<LeadPackageParticipant, UUID> {

    List<LeadPackageParticipant> findAllByLeadPackage_Id(UUID packageId);

    Optional<LeadPackageParticipant> findByIdAndLeadPackage_Id(
            UUID participantId,
            UUID packageId
    );

    long countByLeadPackage_Id(UUID packageId);

    long countByLeadPackage_IdAndTipo(
            UUID packageId,
            TipoParticipante tipo
    );

    boolean existsByLeadPackage_IdAndTipo(
            UUID packageId,
            TipoParticipante tipo
    );

    boolean existsByLead_Id(UUID leadId);


}