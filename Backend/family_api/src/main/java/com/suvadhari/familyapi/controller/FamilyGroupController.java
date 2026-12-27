package com.suvadhari.familyapi.controller;

import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.dto.request.CreateFamilyGroupRequest;
import com.suvadhari.familyapi.dto.request.UpdateFamilyGroupRequest;
import com.suvadhari.familyapi.dto.response.FamilyGroupResponse;
import com.suvadhari.familyapi.dto.response.MessageResponse;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyGroupService;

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
 * Family networks. PATIENT role (SecurityConfig); every call is then checked against the caller's
 * own access to the network.
 *
 * <pre>
 * POST   /api/family-groups          {familyName, description?}
 * GET    /api/family-groups          networks the caller can open
 * GET    /api/family-groups/{id}
 * PUT    /api/family-groups/{id}     {familyName, description?}        owner / manager
 * POST   /api/family-groups/{id}/archive   archive (read-only)         owner
 * DELETE /api/family-groups/{id}     delete (gone for everyone)          owner
 * </pre>
 */
@RestController
@RequestMapping("/api/family-groups")
public class FamilyGroupController {

    private final FamilyGroupService groups;

    public FamilyGroupController(FamilyGroupService groups) {
        this.groups = groups;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FamilyGroupResponse create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateFamilyGroupRequest request) {
        return groups.create(CurrentUser.from(jwt), request);
    }

    @GetMapping
    public List<FamilyGroupResponse> list(@AuthenticationPrincipal Jwt jwt) {
        return groups.listAccessible(CurrentUser.from(jwt));
    }

    @GetMapping("/{id}")
    public FamilyGroupResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return groups.get(id, CurrentUser.from(jwt));
    }

    @PutMapping("/{id}")
    public FamilyGroupResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                      @Valid @RequestBody UpdateFamilyGroupRequest request) {
        return groups.update(id, CurrentUser.from(jwt), request);
    }

    @PostMapping("/{id}/archive")
    public FamilyGroupResponse archive(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return groups.archive(id, CurrentUser.from(jwt));
    }

    @DeleteMapping("/{id}")
    public MessageResponse delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        groups.delete(id, CurrentUser.from(jwt));
        return new MessageResponse("Family network deleted");
    }
}
