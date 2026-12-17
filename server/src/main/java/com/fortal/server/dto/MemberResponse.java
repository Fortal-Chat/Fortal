package com.fortal.server.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record MemberResponse(
        PublicUserResponse user,
        String role,
        @JsonProperty("joined_at") Instant joinedAt
) {
}
