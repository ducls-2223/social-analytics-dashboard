package com.socialanalytics.dashboard.client;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Component;

import com.socialanalytics.dashboard.entity.SocialProvider;

@Component
public class MockFacebookMetricsClient implements SocialMetricsClient {

    @Override
    public SocialProvider provider() {
        return SocialProvider.FACEBOOK;
    }

    @Override
    public SocialMetricSnapshot fetchMetrics(String externalPostId) {
        long seed = Math.abs(externalPostId.hashCode() % 500);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return new SocialMetricSnapshot(
                seed + random.nextLong(0, 200),
                seed / 5 + random.nextLong(0, 30),
                5000 + seed + random.nextLong(0, 100),
                Instant.now());
    }
}
