package com.suvadhari.familyapi.controller;

import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.dto.request.CreateRelationshipRequest;
import com.suvadhari.familyapi.dto.response.MemberRelationshipsResponse;
import com.suvadhari.familyapi.dto.response.MessageResponse;
import com.suvadhari.familyapi.dto.response.RelationshipResponse;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyRelationshipService;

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
 * POST   /api/family-groups/{groupId}/relationships   {memberAId, memberBId, relationshipType | relation,
 *                                                       parentageType?, unionStatus?, effectiveFrom?, effectiveTo?}
 * GET    /api/family-groups/{groupId}/relationships   stored connections
 * DELETE /api/family-relationships/{relationshipId}   soft delete; members and accounts untouched
 * GET    /api/family-members/{memberId}/relationships direct + derived, from that member's side
 * </pre>
 */
@RestController
@RequestMapping("/api")
public class FamilyRelationshipController {

    private final FamilyRelationshipService relationships;

    public FamilyRelationshipController(FamilyRelationshipService relationships) {
        this.relationships = relationships;
    }

    @PostMapping("/family-groups/{groupId}/relationships")
    @ResponseStatus(HttpStatus.CREATED)
    public RelationshipResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId,
                                       @Valid @RequestBody CreateRelationshipRequest request) {
        return relationships.create(groupId, CurrentUser.from(jwt), request);
    }

    @GetMapping("/family-groups/{groupId}/relationships")
    public List<RelationshipResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId) {
        return relationships.list(groupId, CurrentUser.from(jwt));
    }

    @DeleteMapping("/family-relationships/{relationshipId}")
    public MessageResponse remove(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID relationshipId) {
        relationships.remove(relationshipId, CurrentUser.from(jwt));
        return new MessageResponse("Relationship removed");
    }

    @GetMapping("/family-members/{memberId}/relationships")
    public MemberRelationshipsResponse forMember(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID memberId) {
        return relationships.forMember(memberId, CurrentUser.from(jwt));
    }
}
