package com.socialanalytics.dashboard.dto;

import java.time.Instant;

import com.socialanalytics.dashboard.entity.SocialProvider;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PostRequest(
        @NotBlank @Size(max = 100) String externalPostId,
        @NotNull SocialProvider provider,
        @NotBlank String content,
        Instant postedAt,
        Long ownerId) {
}
