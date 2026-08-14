package com.socialanalytics.dashboard.dto;

import java.time.Instant;

import com.socialanalytics.dashboard.entity.SocialProvider;

public record PostResponse(
        Long id,
        String externalPostId,
        SocialProvider provider,
        String content,
        Instant postedAt,
        Long ownerId,
        Instant createdAt) {
}
