package com.daena.backend.tier.service;

import com.daena.backend.tier.model.VipInvitation;

import java.util.List;
import java.util.UUID;

public interface VipInvitationService {
    
    /**
     * Get pending invitation for a user
     */
    VipInvitation getPendingInvitation(UUID userId);
    
    /**
     * Accept a VIP invitation
     */
    void acceptInvitation(UUID invitationId, UUID userId);
    
    /**
     * Decline a VIP invitation
     */
    void declineInvitation(UUID invitationId, UUID userId);
    
    /**
     * Get all pending invitations (admin)
     */
    List<VipInvitation> getAllPendingInvitations();
    
    /**
     * Get invitation history for a user
     */
    List<VipInvitation> getInvitationHistory(UUID userId);
}
