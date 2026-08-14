package com.socialanalytics.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.socialanalytics.dashboard.dto.MetricRequest;
import com.socialanalytics.dashboard.dto.MetricResponse;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialMetric;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.exception.ResourceNotFoundException;
import com.socialanalytics.dashboard.mapper.MetricMapper;
import com.socialanalytics.dashboard.repository.PostRepository;
import com.socialanalytics.dashboard.repository.SocialMetricRepository;

@ExtendWith(MockitoExtension.class)
class MetricServiceTest {

    @Mock
    private SocialMetricRepository metricRepository;

    @Mock
    private PostRepository postRepository;

    private MetricService metricService;
    private Post post;

    @BeforeEach
    void setUp() {
        metricService = new MetricService(metricRepository, postRepository, new MetricMapper());
        post = new Post("fb_1", SocialProvider.FACEBOOK, "content");
        setId(post, 1L);
    }

    @Test
    void createStoresSnapshotForExistingPost() {
        MetricRequest request = new MetricRequest(1L, 10, 2, 500, Instant.EPOCH);
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(metricRepository.save(any(SocialMetric.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MetricResponse response = metricService.create(request);

        assertThat(response.postId()).isEqualTo(1L);
        assertThat(response.likes()).isEqualTo(10);
        assertThat(response.collectedAt()).isEqualTo(Instant.EPOCH);
    }

    @Test
    void createDefaultsCollectedAtToNowWhenMissing() {
        MetricRequest request = new MetricRequest(1L, 1, 1, 1, null);
        when(postRepository.findById(1L)).thenReturn(Optional.of(post));
        when(metricRepository.save(any(SocialMetric.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Instant before = Instant.now();
        MetricResponse response = metricService.create(request);

        assertThat(response.collectedAt()).isBetween(before, Instant.now());
    }

    @Test
    void createRejectsUnknownPost() {
        MetricRequest request = new MetricRequest(404L, 1, 1, 1, null);
        when(postRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> metricService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Post not found: 404");
        verify(metricRepository, never()).save(any(SocialMetric.class));
    }

    @Test
    void findLatestByPostThrowsWhenNoSnapshotYet() {
        when(metricRepository.findFirstByPostIdOrderByCollectedAtDesc(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> metricService.findLatestByPost(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("SocialMetric for post not found: 1");
    }

    @Test
    void findLatestByPostReturnsMostRecentSnapshot() {
        SocialMetric metric = new SocialMetric(post, 99, 9, 900, Instant.EPOCH);
        when(metricRepository.findFirstByPostIdOrderByCollectedAtDesc(1L)).thenReturn(Optional.of(metric));

        assertThat(metricService.findLatestByPost(1L).likes()).isEqualTo(99);
    }

    @Test
    void findAllFiltersByPostIdWhenGiven() {
        Pageable pageable = PageRequest.of(0, 5);
        when(metricRepository.findByPostId(1L, pageable))
                .thenReturn(new PageImpl<>(List.of(new SocialMetric(post, 1, 1, 1, Instant.EPOCH))));

        assertThat(metricService.findAll(1L, pageable)).hasSize(1);
        verify(metricRepository, never()).findAll(pageable);
    }

    @Test
    void findLastUpdatedAtIsEmptyWhenNoMetricExists() {
        when(metricRepository.findLastCollectedAt()).thenReturn(Optional.empty());

        assertThat(metricService.findLastUpdatedAt()).isEmpty();
    }

    @Test
    void deleteRemovesExistingMetric() {
        SocialMetric metric = new SocialMetric(post, 1, 1, 1, Instant.EPOCH);
        when(metricRepository.findById(3L)).thenReturn(Optional.of(metric));

        metricService.delete(3L);

        verify(metricRepository).delete(metric);
    }

    private void setId(Object target, Long id) {
        try {
            Field field = target.getClass().getDeclaredField("id");
            field.setAccessible(true);
            field.set(target, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
