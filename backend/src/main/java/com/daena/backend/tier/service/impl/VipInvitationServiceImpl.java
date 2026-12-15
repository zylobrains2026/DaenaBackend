package com.daena.backend.tier.service.impl;

import com.daena.backend.tier.model.CustomerProfile;
import com.daena.backend.tier.model.MembershipTier;
import com.daena.backend.tier.model.VipInvitation;
import com.daena.backend.tier.repository.CustomerProfileRepository;
import com.daena.backend.tier.repository.VipInvitationRepository;
import com.daena.backend.tier.service.VipInvitationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class VipInvitationServiceImpl implements VipInvitationService {

    private static final Logger log = LoggerFactory.getLogger(VipInvitationServiceImpl.class);

    @Autowired
    private VipInvitationRepository invitationRepository;

    @Autowired
    private CustomerProfileRepository profileRepository;

    @Override
    @Transactional(readOnly = true)
    public VipInvitation getPendingInvitation(UUID userId) {
        return invitationRepository.findPendingInvitationByUserId(userId).orElse(null);
    }

    @Override
    public void acceptInvitation(UUID invitationId, UUID userId) {
        VipInvitation invitation = invitationRepository.findById(invitationId)
            .orElseThrow(() -> new RuntimeException("Invitation not found"));
        
        // Verify invitation belongs to user
        if (!invitation.getUser().getId().equals(userId)) {
            throw new RuntimeException("Invitation does not belong to user");
        }
        
        // Verify invitation is pending
        if (invitation.getStatus() != VipInvitation.InvitationStatus.PENDING) {
            throw new RuntimeException("Invitation is not pending");
        }
        
        // Accept invitation
        invitation.setStatus(VipInvitation.InvitationStatus.ACCEPTED);
        invitation.setAcceptedAt(LocalDateTime.now());
        invitationRepository.save(invitation);
        
        // Update customer profile
        CustomerProfile profile = profileRepository.findByUserId(userId)
            .orElseThrow(() -> new RuntimeException("Profile not found"));
        
        profile.setTier(MembershipTier.VIP);
        profile.setIsVipInvited(true);
        profile.setVipInviteType(invitation.getInvitationType());
        profile.setTierUpdatedAt(LocalDateTime.now());
        profileRepository.save(profile);
        
        log.info("User {} accepted VIP invitation {}", userId, invitationId);
    }

    @Override
    public void declineInvitation(UUID invitationId, UUID userId) {
        VipInvitation invitation = invitationRepository.findById(invitationId)
            .orElseThrow(() -> new RuntimeException("Invitation not found"));
        
        // Verify invitation belongs to user
        if (!invitation.getUser().getId().equals(userId)) {
            throw new RuntimeException("Invitation does not belong to user");
        }
        
        // Verify invitation is pending
        if (invitation.getStatus() != VipInvitation.InvitationStatus.PENDING) {
            throw new RuntimeException("Invitation is not pending");
        }
        
        // Decline invitation
        invitation.setStatus(VipInvitation.InvitationStatus.DECLINED);
        invitation.setDeclinedAt(LocalDateTime.now());
        invitationRepository.save(invitation);
        
        log.info("User {} declined VIP invitation {}", userId, invitationId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VipInvitation> getAllPendingInvitations() {
        return invitationRepository.findAllPendingInvitations();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VipInvitation> getInvitationHistory(UUID userId) {
        return invitationRepository.findByUserIdOrdered(userId);
    }
}
