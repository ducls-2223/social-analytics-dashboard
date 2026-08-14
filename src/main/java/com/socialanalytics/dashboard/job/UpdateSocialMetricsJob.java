package com.socialanalytics.dashboard.job;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.socialanalytics.dashboard.dto.MetricRefreshSummary;
import com.socialanalytics.dashboard.service.MetricRefreshService;

@Component
public class UpdateSocialMetricsJob {

    private static final Logger log = LoggerFactory.getLogger(UpdateSocialMetricsJob.class);

    private final MetricRefreshService metricRefreshService;

    public UpdateSocialMetricsJob(MetricRefreshService metricRefreshService) {
        this.metricRefreshService = metricRefreshService;
    }

    @Scheduled(
            fixedDelayString = "${social.metrics.update-interval}",
            initialDelayString = "${social.metrics.initial-delay}")
    public void updateSocialMetricsJob() {
        long startedAt = System.currentTimeMillis();
        try {
            MetricRefreshSummary summary = metricRefreshService.refreshAll();
            log.info("Metrics refresh done in {} ms: {} account(s), {} post(s), {} published, {} failed",
                    System.currentTimeMillis() - startedAt,
                    summary.accounts(), summary.posts(), summary.published(), summary.failed());
        } catch (RuntimeException e) {
            log.error("Scheduled metrics refresh failed", e);
        }
    }
}
