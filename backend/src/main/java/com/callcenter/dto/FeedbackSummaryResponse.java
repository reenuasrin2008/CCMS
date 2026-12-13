package com.callcenter.dto;

import java.util.Map;

public record FeedbackSummaryResponse(
        long totalCount,
        double averageRating,
        Map<Integer, Long> ratingDistribution
) {
}
