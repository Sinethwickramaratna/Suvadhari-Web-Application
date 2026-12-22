package com.suvadhari.familyapi.controller;

import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.dto.request.SendInvitationRequest;
import com.suvadhari.familyapi.dto.response.FamilyGroupResponse;
import com.suvadhari.familyapi.dto.response.InvitationResponse;
import com.suvadhari.familyapi.dto.response.MessageResponse;
import com.suvadhari.familyapi.dto.response.PendingInvitationSummary;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyInvitationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * <pre>
 * POST /api/family-invitations                  {familyMemberId, patientId}   owner / manager
 * GET  /api/family-invitations/my-invitations   open invitations to the caller
 * POST /api/family-invitations/{id}/accept      invitee: links their account to the member
 * POST /api/family-invitations/{id}/reject      invitee
 * POST /api/family-invitations/{id}/cancel      owner / manager: withdraw
 * </pre>
 */
@RestController
@RequestMapping("/api/family-invitations")
public class FamilyInvitationController {

    private final FamilyInvitationService invitations;

    public FamilyInvitationController(FamilyInvitationService invitations) {
        this.invitations = invitations;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PendingInvitationSummary send(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SendInvitationRequest request) {
        return invitations.send(CurrentUser.from(jwt), request);
    }

    @GetMapping("/my-invitations")
    public List<InvitationResponse> mine(@AuthenticationPrincipal Jwt jwt) {
        return invitations.myInvitations(CurrentUser.from(jwt));
    }

    @PostMapping("/{id}/accept")
    public FamilyGroupResponse accept(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return invitations.accept(id, CurrentUser.from(jwt));
    }

    @PostMapping("/{id}/reject")
    public MessageResponse reject(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        invitations.reject(id, CurrentUser.from(jwt));
        return new MessageResponse("Invitation declined");
    }

    @PostMapping("/{id}/cancel")
    public MessageResponse cancel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        invitations.cancel(id, CurrentUser.from(jwt));
        return new MessageResponse("Invitation withdrawn");
    }
}
