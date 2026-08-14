package com.socialanalytics.dashboard.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.socialanalytics.dashboard.dto.MetricSnapshotMessage;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialMetric;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.repository.PostRepository;
import com.socialanalytics.dashboard.repository.SocialMetricRepository;

@ExtendWith(MockitoExtension.class)
class MetricSnapshotListenerTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private SocialMetricRepository metricRepository;

    private MetricSnapshotListener listener;
    private Post post;

    @BeforeEach
    void setUp() {
        listener = new MetricSnapshotListener(postRepository, metricRepository);
        post = new Post("fb_1", SocialProvider.FACEBOOK, "content");
    }

    @Test
    void snapshotIsStoredAsNewMetricRow() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));

        listener.onSnapshot(new MetricSnapshotMessage(1L, 120, 15, 5300, Instant.EPOCH));

        ArgumentCaptor<SocialMetric> saved = ArgumentCaptor.forClass(SocialMetric.class);
        verify(metricRepository).save(saved.capture());
        assertThat(saved.getValue().getPost()).isSameAs(post);
        assertThat(saved.getValue().getLikes()).isEqualTo(120);
        assertThat(saved.getValue().getShares()).isEqualTo(15);
        assertThat(saved.getValue().getFollowers()).isEqualTo(5300);
        assertThat(saved.getValue().getCollectedAt()).isEqualTo(Instant.EPOCH);
    }

    @Test
    void messageForDeletedPostIsDroppedInsteadOfCrashingTheListener() {
        when(postRepository.findById(404L)).thenReturn(Optional.empty());

        listener.onSnapshot(new MetricSnapshotMessage(404L, 1, 1, 1, Instant.EPOCH));

        verify(metricRepository, never()).save(any(SocialMetric.class));
    }

    @Test
    void missingCollectedAtFallsBackToNow() {
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        Instant before = Instant.now();

        listener.onSnapshot(new MetricSnapshotMessage(1L, 1, 1, 1, null));

        ArgumentCaptor<SocialMetric> saved = ArgumentCaptor.forClass(SocialMetric.class);
        verify(metricRepository).save(saved.capture());
        assertThat(saved.getValue().getCollectedAt()).isBetween(before, Instant.now());
    }
}
