package com.suvadhari.familyapi.repository;

import java.util.UUID;

import com.suvadhari.familyapi.entity.FamilyGroup;
import com.suvadhari.familyapi.model.AccessRole;

/** A family network together with the caller's own member record in it. */
public record GroupMembership(FamilyGroup group, UUID memberId, AccessRole accessRole) {
}
