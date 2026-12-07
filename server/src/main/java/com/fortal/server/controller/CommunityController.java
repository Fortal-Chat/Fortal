package com.fortal.server.controller;

import com.fortal.server.dto.CommunityResponse;
import com.fortal.server.dto.CreateCommunityRequest;
import com.fortal.server.dto.ListResponse;
import com.fortal.server.service.CommunityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/communities")
public class CommunityController {
    private final CommunityService communityService;

    public CommunityController(
            CommunityService communityService
    ) {
        this.communityService = communityService;
    }

    @PostMapping
    public ResponseEntity<CommunityResponse> create(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateCommunityRequest request
            ) {
        CommunityResponse community = communityService.create(
                userId,
                request.name()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(community);
    }

    @GetMapping
    public ResponseEntity<ListResponse<CommunityResponse>> list(
            @AuthenticationPrincipal UUID userId
    ) {
        return ResponseEntity.ok(
                new ListResponse<>(
                        communityService.listForUser(userId)
                )
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommunityResponse> getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UUID userId
    ) {
        CommunityResponse community = communityService.getById(
                id,
                userId
        );

        return ResponseEntity.ok(community);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<CommunityResponse> rename(
            @PathVariable UUID id,
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody CreateCommunityRequest request
    ) {
        CommunityResponse community = communityService.rename(
                id,
                userId,
                request.name()
        );

        return ResponseEntity.ok(community);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UUID userId
    ) {
        communityService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }
}
