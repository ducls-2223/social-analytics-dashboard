package com.socialanalytics.dashboard.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByProviderAndSocialId(SocialProvider provider, String socialId);
}
