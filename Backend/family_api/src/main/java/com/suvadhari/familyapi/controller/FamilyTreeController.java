package com.suvadhari.familyapi.controller;

import java.util.List;
import java.util.UUID;

import com.suvadhari.familyapi.dto.response.FamilyTreeResponse;
import com.suvadhari.familyapi.dto.response.RelativeResponse;
import com.suvadhari.familyapi.security.CurrentUser;
import com.suvadhari.familyapi.service.FamilyTreeService;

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
 * GET /api/family-groups/{groupId}/tree?rootMemberId=   nodes + stored and derived edges (default root: caller)
 * GET /api/family-members/{memberId}/relatives?hereditaryOnly=false
 * </pre>
 */
@RestController
@RequestMapping("/api")
public class FamilyTreeController {

    private final FamilyTreeService trees;

    public FamilyTreeController(FamilyTreeService trees) {
        this.trees = trees;
    }

    @GetMapping("/family-groups/{groupId}/tree")
    public FamilyTreeResponse tree(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID groupId,
                                   @RequestParam(required = false) UUID rootMemberId) {
        return trees.tree(groupId, rootMemberId, CurrentUser.from(jwt));
    }

    @GetMapping("/family-members/{memberId}/relatives")
    public List<RelativeResponse> relatives(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID memberId,
                                            @RequestParam(defaultValue = "false") boolean hereditaryOnly) {
        return trees.relatives(memberId, CurrentUser.from(jwt), hereditaryOnly);
    }
}
