package com.socialanalytics.dashboard.job;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.socialanalytics.dashboard.dto.MetricRefreshSummary;
import com.socialanalytics.dashboard.service.MetricRefreshService;

@ExtendWith(MockitoExtension.class)
class UpdateSocialMetricsJobTest {

    @Mock
    private MetricRefreshService metricRefreshService;

    @InjectMocks
    private UpdateSocialMetricsJob job;

    @Test
    void jobDelegatesToRefreshService() {
        when(metricRefreshService.refreshAll()).thenReturn(new MetricRefreshSummary(2, 5, 5, 0));

        job.updateSocialMetricsJob();

        verify(metricRefreshService).refreshAll();
    }

    @Test
    void jobSwallowsFailureSoTheScheduleKeepsRunning() {
        when(metricRefreshService.refreshAll()).thenThrow(new IllegalStateException("database down"));

        assertThatCode(job::updateSocialMetricsJob).doesNotThrowAnyException();
    }
}
