package com.fortal.server.dto;

import java.util.List;

public record ListResponse<T>(
        List<T> items
) {
}
