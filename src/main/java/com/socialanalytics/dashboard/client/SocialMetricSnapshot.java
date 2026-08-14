package com.socialanalytics.dashboard.client;

import java.time.Instant;

public record SocialMetricSnapshot(long likes, long shares, long followers, Instant collectedAt) {
}
