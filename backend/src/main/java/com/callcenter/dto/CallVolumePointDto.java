package com.callcenter.dto;

public record CallVolumePointDto(
        String label,
        long totalCalls,
        long completedCalls,
        long cancelledCalls,
        double averageDurationSeconds
) {
}
