package com.fortal.server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record ChannelResponse(
        UUID id,
        @JsonProperty("community_id") UUID community_id,
        String name,
        String type,
        int position,
        @JsonProperty("created_at") Instant createdAt
) {
}
