package com.fortal.server.controller;

import com.fortal.server.dto.ListResponse;
import com.fortal.server.dto.MemberResponse;
import com.fortal.server.service.CommunityMemberService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/communities/{communityId}/members")
public class CommunityMemberController {
    private final CommunityMemberService memberService;

    public CommunityMemberController(
            CommunityMemberService memberService
    ) {
        this.memberService = memberService;
    }

    @GetMapping
    public ResponseEntity<ListResponse<MemberResponse>> list(
            @PathVariable UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        return ResponseEntity.ok(
                new ListResponse<>(
                        memberService.list(
                                communityId,
                                userId
                        )
                )
        );
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> leave(
            @PathVariable UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        memberService.leave(
                communityId,
                userId
        );
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> remove(
            @PathVariable UUID communityId,
            @PathVariable UUID userId,
            @AuthenticationPrincipal UUID requesterId
    ) {
        memberService.remove(
                communityId,
                requesterId,
                userId
        );
        return ResponseEntity.noContent().build();
    }
}
