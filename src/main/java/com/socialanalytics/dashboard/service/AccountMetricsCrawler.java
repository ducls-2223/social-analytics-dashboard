package com.socialanalytics.dashboard.service;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import com.socialanalytics.dashboard.client.SocialMetricSnapshot;
import com.socialanalytics.dashboard.client.SocialMetricsClientRegistry;
import com.socialanalytics.dashboard.config.AsyncConfig;
import com.socialanalytics.dashboard.dto.AccountCrawlResult;
import com.socialanalytics.dashboard.dto.MetricSnapshotMessage;
import com.socialanalytics.dashboard.dto.PostRef;
import com.socialanalytics.dashboard.messaging.MetricSnapshotPublisher;

@Service
public class AccountMetricsCrawler {

    private static final Logger log = LoggerFactory.getLogger(AccountMetricsCrawler.class);

    private final SocialMetricsClientRegistry clientRegistry;
    private final MetricSnapshotPublisher publisher;

    public AccountMetricsCrawler(SocialMetricsClientRegistry clientRegistry, MetricSnapshotPublisher publisher) {
        this.clientRegistry = clientRegistry;
        this.publisher = publisher;
    }

    @Async(AsyncConfig.METRICS_EXECUTOR)
    public CompletableFuture<AccountCrawlResult> crawlAccount(String account, List<PostRef> posts) {
        log.info("Crawling {} post(s) of account {} on thread {}",
                posts.size(), account, Thread.currentThread().getName());
        int published = 0;
        int failed = 0;
        for (PostRef post : posts) {
            if (crawlSinglePost(post)) {
                published++;
            } else {
                failed++;
            }
        }
        return CompletableFuture.completedFuture(new AccountCrawlResult(account, published, failed));
    }

    private boolean crawlSinglePost(PostRef post) {
        try {
            SocialMetricSnapshot snapshot = clientRegistry.forProvider(post.provider())
                    .fetchMetrics(post.externalPostId());
            publisher.publish(new MetricSnapshotMessage(
                    post.id(), snapshot.likes(), snapshot.shares(), snapshot.followers(), snapshot.collectedAt()));
            return true;
        } catch (RuntimeException e) {
            log.error("Crawl failed for post {} ({})", post.id(), post.externalPostId(), e);
            return false;
        }
    }
}
