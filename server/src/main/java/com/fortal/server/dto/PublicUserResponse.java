package com.fortal.server.dto;

import java.util.UUID;

public record PublicUserResponse(
        UUID id,
        String username
) {
}
