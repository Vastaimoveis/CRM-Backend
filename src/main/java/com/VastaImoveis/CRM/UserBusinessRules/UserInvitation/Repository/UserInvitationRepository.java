package com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Repository;

import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Domain.UserInvitation;
import com.VastaImoveis.CRM.UserBusinessRules.UserInvitation.Entity.Domain.InvitationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface UserInvitationRepository
        extends JpaRepository<UserInvitation, UUID> {

    Optional<UserInvitation> findByTokenHash(String tokenHash);

    boolean existsByEmailIgnoreCaseAndInvitationStatusAndExpiresAtAfter(
            String email,
            InvitationStatus invitationStatus,
            LocalDateTime now
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM UserInvitation i WHERE i.tokenHash = :tokenHash")
    Optional<UserInvitation> findByTokenHashForUpdate(
            @Param("tokenHash") String tokenHash
    );
}