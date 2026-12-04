package com.fortal.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommunityRequest(
        @NotBlank
        @Size(min=2, max = 100)
        String name
) {
    public CreateCommunityRequest {
        if(name != null){
            name = name.trim();
        }
    }
}
