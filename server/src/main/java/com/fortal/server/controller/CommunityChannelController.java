package com.fortal.server.controller;

import com.fortal.server.dto.ChannelResponse;
import com.fortal.server.dto.ListResponse;
import com.fortal.server.service.ChannelService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
            @PathVariable UUID community_id,
            @AuthenticationPrincipal UUID userId
    ) {
        return ResponseEntity.ok(
                new ListResponse<>(
                        channelService.list(
                                community_id,
                                userId
                        )
                )
        );
    }
}
