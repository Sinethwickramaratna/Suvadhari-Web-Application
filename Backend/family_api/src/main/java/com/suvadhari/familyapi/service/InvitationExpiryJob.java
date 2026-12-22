package com.suvadhari.familyapi.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Marks overdue invitations EXPIRED. Open invitations past their expiry can never be accepted anyway. */
@Component
public class InvitationExpiryJob {

    private static final Logger log = LoggerFactory.getLogger(InvitationExpiryJob.class);

    private final FamilyInvitationService invitations;

    public InvitationExpiryJob(FamilyInvitationService invitations) {
        this.invitations = invitations;
    }

    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1M")
    void expireOverdueInvitations() {
        int expired = invitations.expireOverdue();
        if (expired > 0) {
            log.info("Expired {} family invitation(s)", expired);
        }
    }
}
