package com.socialanalytics.dashboard.dto;

import com.socialanalytics.dashboard.entity.SocialProvider;

public record PostRef(Long id, String externalPostId, SocialProvider provider, Long ownerId) {
}
