package com.socialanalytics.dashboard.client;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Component;

import com.socialanalytics.dashboard.entity.SocialProvider;

@Component
public class MockTwitterMetricsClient implements SocialMetricsClient {

    @Override
    public SocialProvider provider() {
        return SocialProvider.TWITTER;
    }

    @Override
    public SocialMetricSnapshot fetchMetrics(String externalPostId) {
        long seed = Math.abs(externalPostId.hashCode() % 300);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return new SocialMetricSnapshot(
                seed + random.nextLong(0, 120),
                seed / 3 + random.nextLong(0, 60),
                1200 + seed + random.nextLong(0, 80),
                Instant.now());
    }
}
