package com.fortal.server.controller;

import com.fortal.server.dto.CommunityResponse;
import com.fortal.server.dto.InviteResponse;
import com.fortal.server.service.InviteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/invites")
public class InviteController {
    private final InviteService inviteService;

    public InviteController(InviteService inviteService){
        this.inviteService = inviteService;
    }

    @GetMapping("/{code}")
    public ResponseEntity<InviteResponse> getByCode(
            @PathVariable String code
    ) {
        return ResponseEntity.ok(
                inviteService.getByCode(code)
        );
    }

    @PostMapping("/{code}/accept")
    public ResponseEntity<CommunityResponse> accept(
            @PathVariable String code,
            @AuthenticationPrincipal UUID userId
    ) {
        CommunityResponse community = inviteService.accept(
                code,
                userId
        );
        return ResponseEntity.ok(community);
    }
}
