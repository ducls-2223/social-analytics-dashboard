package com.socialanalytics.dashboard.dto;

import java.time.Instant;

public record MetricSnapshotMessage(
        Long postId,
        long likes,
        long shares,
        long followers,
        Instant collectedAt) {
}
