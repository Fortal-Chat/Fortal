package com.fortal.server.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record ChannelNameRequest(
        @NotNull
        @Pattern(regexp = "^[a-z0-9_-]{1,32}$")
        String name
) {
}
