package com.socialanalytics.dashboard.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.socialanalytics.dashboard.dto.MetricRefreshSummary;
import com.socialanalytics.dashboard.dto.MetricSnapshotMessage;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialMetric;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.repository.PostRepository;
import com.socialanalytics.dashboard.repository.SocialMetricRepository;
import com.socialanalytics.dashboard.service.MetricRefreshService;

@SpringBootTest
class MetricsPipelineIntegrationTest {

    private static final Duration MAX_WAIT = Duration.ofSeconds(10);

    @Autowired
    private MetricRefreshService metricRefreshService;

    @Autowired
    private MetricSnapshotPublisher publisher;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private SocialMetricRepository metricRepository;

    private Post facebookPost;
    private Post twitterPost;

    @BeforeEach
    void setUp() {
        facebookPost = postRepository.save(new Post("pipeline_fb", SocialProvider.FACEBOOK, "fb content"));
        twitterPost = postRepository.save(new Post("pipeline_tw", SocialProvider.TWITTER, "tw content"));
    }

    @AfterEach
    void tearDown() {
        postRepository.deleteById(facebookPost.getId());
        postRepository.deleteById(twitterPost.getId());
    }

    @Test
    void publishedSnapshotIsConsumedByListenerAndStored() {
        publisher.publish(new MetricSnapshotMessage(facebookPost.getId(), 321, 21, 9000, Instant.EPOCH));

        SocialMetric stored = awaitMetricOf(facebookPost.getId());

        assertThat(stored.getLikes()).isEqualTo(321);
        assertThat(stored.getShares()).isEqualTo(21);
        assertThat(stored.getFollowers()).isEqualTo(9000);
        assertThat(stored.getCollectedAt()).isEqualTo(Instant.EPOCH);
    }

    @Test
    void refreshCrawlsEveryAccountAndPersistsThroughTheQueue() {
        MetricRefreshSummary summary = metricRefreshService.refreshAll();

        assertThat(summary.posts()).isGreaterThanOrEqualTo(2);
        assertThat(summary.failed()).isZero();
        assertThat(awaitMetricOf(facebookPost.getId()).getFollowers()).isPositive();
        assertThat(awaitMetricOf(twitterPost.getId()).getFollowers()).isPositive();
    }

    private SocialMetric awaitMetricOf(Long postId) {
        Instant deadline = Instant.now().plus(MAX_WAIT);
        while (Instant.now().isBefore(deadline)) {
            Optional<SocialMetric> metric = metricRepository.findFirstByPostIdOrderByCollectedAtDesc(postId);
            if (metric.isPresent()) {
                return metric.get();
            }
            sleepBriefly();
        }
        throw new AssertionError("No metric stored for post " + postId + " within " + MAX_WAIT);
    }

    private void sleepBriefly() {
        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
