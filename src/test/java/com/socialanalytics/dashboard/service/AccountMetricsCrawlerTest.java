package com.socialanalytics.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.socialanalytics.dashboard.client.MockFacebookMetricsClient;
import com.socialanalytics.dashboard.client.MockTwitterMetricsClient;
import com.socialanalytics.dashboard.client.SocialMetricSnapshot;
import com.socialanalytics.dashboard.client.SocialMetricsClient;
import com.socialanalytics.dashboard.client.SocialMetricsClientRegistry;
import com.socialanalytics.dashboard.dto.AccountCrawlResult;
import com.socialanalytics.dashboard.dto.MetricSnapshotMessage;
import com.socialanalytics.dashboard.dto.PostRef;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.messaging.MetricSnapshotPublisher;

@ExtendWith(MockitoExtension.class)
class AccountMetricsCrawlerTest {

    @Mock
    private MetricSnapshotPublisher publisher;

    @Mock
    private SocialMetricsClient failingClient;

    private SocialMetricsClientRegistry realRegistry;

    @BeforeEach
    void setUp() {
        realRegistry = new SocialMetricsClientRegistry(
                List.of(new MockFacebookMetricsClient(), new MockTwitterMetricsClient()));
    }

    @Test
    void everyPostOfTheAccountIsPublishedToTheQueue() {
        AccountMetricsCrawler crawler = new AccountMetricsCrawler(realRegistry, publisher);

        AccountCrawlResult result = crawler.crawlAccount("account-1", List.of(
                new PostRef(1L, "fb_1", SocialProvider.FACEBOOK, 1L),
                new PostRef(2L, "tw_1", SocialProvider.TWITTER, 1L))).join();

        assertThat(result).isEqualTo(new AccountCrawlResult("account-1", 2, 0));
        ArgumentCaptor<MetricSnapshotMessage> messages = ArgumentCaptor.forClass(MetricSnapshotMessage.class);
        verify(publisher, times(2)).publish(messages.capture());
        assertThat(messages.getAllValues()).extracting(MetricSnapshotMessage::postId).containsExactly(1L, 2L);
        assertThat(messages.getAllValues()).allSatisfy(message -> {
            assertThat(message.likes()).isNotNegative();
            assertThat(message.followers()).isPositive();
            assertThat(message.collectedAt()).isNotNull();
        });
    }

    @Test
    void oneFailingPostDoesNotAbortTheRestOfTheAccount() {
        when(failingClient.provider()).thenReturn(SocialProvider.FACEBOOK);
        when(failingClient.fetchMetrics("fb_boom")).thenThrow(new IllegalStateException("provider timeout"));
        when(failingClient.fetchMetrics("fb_ok"))
                .thenReturn(new SocialMetricSnapshot(5, 1, 100, Instant.EPOCH));
        AccountMetricsCrawler crawler = new AccountMetricsCrawler(
                new SocialMetricsClientRegistry(List.of(failingClient)), publisher);

        AccountCrawlResult result = crawler.crawlAccount("account-1", List.of(
                new PostRef(1L, "fb_boom", SocialProvider.FACEBOOK, 1L),
                new PostRef(2L, "fb_ok", SocialProvider.FACEBOOK, 1L))).join();

        assertThat(result).isEqualTo(new AccountCrawlResult("account-1", 1, 1));
        verify(publisher, times(1)).publish(any(MetricSnapshotMessage.class));
    }

    @Test
    void providerWithoutRegisteredClientIsReportedAsFailure() {
        AccountMetricsCrawler crawler = new AccountMetricsCrawler(
                new SocialMetricsClientRegistry(List.of(new MockFacebookMetricsClient())), publisher);

        AccountCrawlResult result = crawler.crawlAccount("account-1",
                List.of(new PostRef(1L, "tw_1", SocialProvider.TWITTER, 1L))).join();

        assertThat(result.failed()).isEqualTo(1);
        verify(publisher, never()).publish(any(MetricSnapshotMessage.class));
    }
}
