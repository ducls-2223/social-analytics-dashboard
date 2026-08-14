package com.socialanalytics.dashboard.dto;

import java.time.Instant;

public record MetricResponse(
        Long id,
        Long postId,
        long likes,
        long shares,
        long followers,
        Instant collectedAt) {
}
