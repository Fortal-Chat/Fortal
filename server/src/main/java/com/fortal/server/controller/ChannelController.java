package com.fortal.server.controller;

import com.fortal.server.dto.ChannelNameRequest;
import com.fortal.server.dto.ChannelResponse;
import com.fortal.server.service.ChannelService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/channels")
public class ChannelController {
    private final ChannelService channelService;
    private ChannelController(ChannelService channelService) {
        this.channelService = channelService;
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ChannelResponse> rename(
            @PathVariable UUID id,
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody ChannelNameRequest request
    ) {
        ChannelResponse channel = channelService.rename(
                id,
                userId,
                request.name()
        );
        return ResponseEntity.ok(channel);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal UUID userId
    ) {
        channelService.delete(id, userId);
        return ResponseEntity.noContent().build();
    }
}
