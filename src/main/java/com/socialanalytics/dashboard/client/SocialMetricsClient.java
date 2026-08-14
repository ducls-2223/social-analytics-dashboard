package com.socialanalytics.dashboard.client;

import com.socialanalytics.dashboard.entity.SocialProvider;

public interface SocialMetricsClient {

    SocialProvider provider();

    SocialMetricSnapshot fetchMetrics(String externalPostId);
}
