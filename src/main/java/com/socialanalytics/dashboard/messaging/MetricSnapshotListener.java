package com.socialanalytics.dashboard.messaging;

import java.time.Instant;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.socialanalytics.dashboard.config.JmsConfig;
import com.socialanalytics.dashboard.dto.MetricSnapshotMessage;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialMetric;
import com.socialanalytics.dashboard.repository.PostRepository;
import com.socialanalytics.dashboard.repository.SocialMetricRepository;

@Component
public class MetricSnapshotListener {

    private static final Logger log = LoggerFactory.getLogger(MetricSnapshotListener.class);

    private final PostRepository postRepository;
    private final SocialMetricRepository metricRepository;

    public MetricSnapshotListener(PostRepository postRepository, SocialMetricRepository metricRepository) {
        this.postRepository = postRepository;
        this.metricRepository = metricRepository;
    }

    @JmsListener(destination = JmsConfig.METRICS_SNAPSHOT_QUEUE)
    @Transactional
    public void onSnapshot(MetricSnapshotMessage message) {
        Optional<Post> post = postRepository.findById(message.postId());
        if (post.isEmpty()) {
            log.warn("Dropping snapshot for unknown post {}", message.postId());
            return;
        }
        Instant collectedAt = message.collectedAt() == null ? Instant.now() : message.collectedAt();
        metricRepository.save(new SocialMetric(
                post.get(), message.likes(), message.shares(), message.followers(), collectedAt));
        log.debug("Stored snapshot for post {} on thread {}", message.postId(), Thread.currentThread().getName());
    }
}
