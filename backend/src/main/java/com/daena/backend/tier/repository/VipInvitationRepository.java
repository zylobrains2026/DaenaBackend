package com.daena.backend.tier.repository;

import com.daena.backend.tier.model.VipInvitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface VipInvitationRepository extends JpaRepository<VipInvitation, UUID> {
    
    List<VipInvitation> findByUserId(UUID userId);
    
    @Query("SELECT vi FROM VipInvitation vi WHERE vi.user.id = :userId AND vi.status = 'PENDING'")
    Optional<VipInvitation> findPendingInvitationByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT vi FROM VipInvitation vi WHERE vi.status = 'PENDING' ORDER BY vi.invitedAt DESC")
    List<VipInvitation> findAllPendingInvitations();
    
    @Query("SELECT CASE WHEN COUNT(vi) > 0 THEN TRUE ELSE FALSE END FROM VipInvitation vi WHERE vi.user.id = :userId AND vi.status = :status")
    boolean existsByUserIdAndStatus(@Param("userId") UUID userId, @Param("status") VipInvitation.InvitationStatus status);
    
    @Query("SELECT vi FROM VipInvitation vi WHERE vi.user.id = :userId ORDER BY vi.invitedAt DESC")
    List<VipInvitation> findByUserIdOrdered(@Param("userId") UUID userId);
}
