package com.callcenter.dto;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors,
        String path
) {
    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, Map.of(), path);
    }

    public static ApiError of(int status, String error, String message, Map<String, String> fieldErrors, String path) {
        return new ApiError(Instant.now(), status, error, message, fieldErrors, path);
    }
}
