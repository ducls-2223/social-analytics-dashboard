package com.socialanalytics.dashboard.mapper;

import java.time.Instant;

import org.springframework.stereotype.Component;

import com.socialanalytics.dashboard.dto.MetricRequest;
import com.socialanalytics.dashboard.dto.MetricResponse;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialMetric;

@Component
public class MetricMapper {

    public SocialMetric toEntity(MetricRequest request, Post post) {
        Instant collectedAt = request.collectedAt() == null ? Instant.now() : request.collectedAt();
        return new SocialMetric(post, request.likes(), request.shares(), request.followers(), collectedAt);
    }

    public MetricResponse toResponse(SocialMetric metric) {
        return new MetricResponse(
                metric.getId(),
                metric.getPost().getId(),
                metric.getLikes(),
                metric.getShares(),
                metric.getFollowers(),
                metric.getCollectedAt());
    }
}
