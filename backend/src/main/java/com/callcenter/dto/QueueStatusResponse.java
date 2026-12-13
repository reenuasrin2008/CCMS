package com.callcenter.dto;

import java.util.List;

public record QueueStatusResponse(
        int size,
        boolean empty,
        Long nextCallId,
        long availableAgentsCount,
        List<QueueItemResponse> items
) {
}
