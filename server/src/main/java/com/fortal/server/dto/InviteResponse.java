package com.fortal.server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record InviteResponse(
        String code,
        InviteCommunity community,
        @JsonProperty("expires_at") Instant expiresAt
) {
    public record InviteCommunity(
            UUID id,
            String name
    ) {
    }
}
