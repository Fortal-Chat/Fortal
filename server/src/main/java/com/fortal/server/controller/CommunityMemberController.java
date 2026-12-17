package com.fortal.server.controller;

import com.fortal.server.dto.ListResponse;
import com.fortal.server.dto.MemberResponse;
import com.fortal.server.service.CommunityMemberService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
