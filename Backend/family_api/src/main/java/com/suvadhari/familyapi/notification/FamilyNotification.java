package com.suvadhari.familyapi.notification;

import java.util.UUID;

/**
 * A notification to one user. Shown in the top bar and on the dashboard, so it carries relationship
 * information only: never clinical details.
 */
public record FamilyNotification(
        UUID recipientUserId,
        String type,
        String title,
        String body,
        String link,
        String referenceType,
        String referenceId) {

    /** Notification types sent by family_api. */
    public static final String INVITATION_RECEIVED = "FAMILY_INVITATION_RECEIVED";
    public static final String INVITATION_ACCEPTED = "FAMILY_INVITATION_ACCEPTED";
    public static final String INVITATION_DECLINED = "FAMILY_INVITATION_DECLINED";
    public static final String INVITATION_EXPIRED = "FAMILY_INVITATION_EXPIRED";
    public static final String MEMBER_REMOVED = "FAMILY_MEMBER_REMOVED";
    public static final String NETWORK_DELETED = "FAMILY_NETWORK_DELETED";

    public static final String REFERENCE_INVITATION = "FAMILY_INVITATION";
    public static final String CATEGORY = "FAMILY";
    public static final String SOURCE = "family_api";
}
