package com.suvadhari.familyapi.controller;

import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.dto.request.AddFamilyMemberRequest;
import com.suvadhari.familyapi.dto.request.UpdateFamilyMemberRequest;
import com.suvadhari.familyapi.dto.response.AddFamilyMemberResponse;
import com.suvadhari.familyapi.dto.response.FamilyMemberResponse;
import com.suvadhari.familyapi.dto.response.MessageResponse;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyMemberService;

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
 * POST   /api/family-groups/{groupId}/members   {firstName, lastName?, dateOfBirth?, gender?,
 *                                                relation?, relativeOfMemberId?, parentageType?,
 *                                                shareParents?, coParentMemberId?, invitePatientId?}
 * GET    /api/family-groups/{groupId}/members
 * GET    /api/family-members/{memberId}
 * PUT    /api/family-members/{memberId}          {firstName?, lastName?, dateOfBirth?, gender?, accessRole?}
 * DELETE /api/family-members/{memberId}          editors: remove; a linked user on their own record: leave
 * </pre>
 */
@RestController
@RequestMapping("/api")
public class FamilyMemberController {

    private final FamilyMemberService members;

    public FamilyMemberController(FamilyMemberService members) {
        this.members = members;
    }

    @PostMapping("/family-groups/{groupId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public AddFamilyMemberResponse add(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId,
                                       @Valid @RequestBody AddFamilyMemberRequest request) {
        return members.add(groupId, CurrentUser.from(jwt), request);
    }

    @GetMapping("/family-groups/{groupId}/members")
    public List<FamilyMemberResponse> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId) {
        return members.list(groupId, CurrentUser.from(jwt));
    }

    @GetMapping("/family-members/{memberId}")
    public FamilyMemberResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID memberId) {
        return members.get(memberId, CurrentUser.from(jwt));
    }

    @PutMapping("/family-members/{memberId}")
    public FamilyMemberResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID memberId,
                                       @Valid @RequestBody UpdateFamilyMemberRequest request) {
        return members.update(memberId, CurrentUser.from(jwt), request);
    }

    @DeleteMapping("/family-members/{memberId}")
    public MessageResponse remove(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID memberId) {
        return members.remove(memberId, CurrentUser.from(jwt));
    }
}
