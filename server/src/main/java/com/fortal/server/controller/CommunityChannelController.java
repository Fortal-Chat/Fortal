package com.fortal.server.controller;

import com.fortal.server.dto.ChannelNameRequest;
import com.fortal.server.dto.ChannelResponse;
import com.fortal.server.dto.ListResponse;
import com.fortal.server.service.ChannelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/communities/{community_id}/channels")
public class CommunityChannelController {
    private final ChannelService channelService;

    public CommunityChannelController(
            ChannelService channelService
    ) {
        this.channelService = channelService;
    }

    @GetMapping
    public ResponseEntity<ListResponse<ChannelResponse>> list(
            @PathVariable("community_id") UUID communityId,
            @AuthenticationPrincipal UUID userId
    ) {
        return ResponseEntity.ok(
                new ListResponse<>(
                        channelService.list(
                                communityId,
                                userId
                        )
                )
        );
    }


    @PostMapping
    public ResponseEntity<ChannelResponse> create(
            @PathVariable("community_id") UUID communityId,
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody ChannelNameRequest request
    ) {
        ChannelResponse channel = channelService.create(
                communityId,
                userId,
                request.name()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(channel);
    }

}
