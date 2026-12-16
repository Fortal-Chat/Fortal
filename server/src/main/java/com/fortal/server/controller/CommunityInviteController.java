package com.fortal.server.controller;

import com.fortal.server.dto.InviteResponse;
import com.fortal.server.service.InviteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/communities/{communityId}/invites")
public class CommunityInviteController {
    private final InviteService inviteService;

    public CommunityInviteController(InviteService inviteService) {
        this.inviteService = inviteService;
    }

    @PostMapping
    public ResponseEntity<InviteResponse> create(
            @PathVariable UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        InviteResponse invite = inviteService.create(
                communityId,
                userId
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(invite);
    }
}
