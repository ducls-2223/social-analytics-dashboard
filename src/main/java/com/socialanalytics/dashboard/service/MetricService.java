package com.socialanalytics.dashboard.service;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.socialanalytics.dashboard.dto.MetricRequest;
import com.socialanalytics.dashboard.dto.MetricResponse;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialMetric;
import com.socialanalytics.dashboard.exception.ResourceNotFoundException;
import com.socialanalytics.dashboard.mapper.MetricMapper;
import com.socialanalytics.dashboard.repository.PostRepository;
import com.socialanalytics.dashboard.repository.SocialMetricRepository;

@Service
@Transactional(readOnly = true)
public class MetricService {

    private final SocialMetricRepository metricRepository;
    private final PostRepository postRepository;
    private final MetricMapper metricMapper;

    public MetricService(SocialMetricRepository metricRepository, PostRepository postRepository,
            MetricMapper metricMapper) {
        this.metricRepository = metricRepository;
        this.postRepository = postRepository;
        this.metricMapper = metricMapper;
    }

    public Page<MetricResponse> findAll(Long postId, Pageable pageable) {
        Page<SocialMetric> metrics = postId == null
                ? metricRepository.findAll(pageable)
                : metricRepository.findByPostId(postId, pageable);
        return metrics.map(metricMapper::toResponse);
    }

    public MetricResponse findById(Long id) {
        return metricMapper.toResponse(getMetricOrThrow(id));
    }

    public MetricResponse findLatestByPost(Long postId) {
        return metricRepository.findFirstByPostIdOrderByCollectedAtDesc(postId)
                .map(metricMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("SocialMetric for post", postId));
    }

    public Optional<Instant> findLastUpdatedAt() {
        return metricRepository.findLastCollectedAt();
    }

    @Transactional
    public MetricResponse create(MetricRequest request) {
        Post post = postRepository.findById(request.postId())
                .orElseThrow(() -> new ResourceNotFoundException("Post", request.postId()));
        SocialMetric metric = metricMapper.toEntity(request, post);
        return metricMapper.toResponse(metricRepository.save(metric));
    }

    @Transactional
    public void delete(Long id) {
        metricRepository.delete(getMetricOrThrow(id));
    }

    private SocialMetric getMetricOrThrow(Long id) {
        return metricRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SocialMetric", id));
    }
}
