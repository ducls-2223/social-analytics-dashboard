package com.socialanalytics.dashboard.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.socialanalytics.dashboard.entity.SocialMetric;

public interface SocialMetricRepository extends JpaRepository<SocialMetric, Long> {
    Page<SocialMetric> findByPostId(Long postId, Pageable pageable);

    Optional<SocialMetric> findFirstByPostIdOrderByCollectedAtDesc(Long postId);

    List<SocialMetric> findByCollectedAtBetween(Instant from, Instant to);

    @Query("select max(m.collectedAt) from SocialMetric m")
    Optional<Instant> findLastCollectedAt();

    @Query("""
            select m from SocialMetric m
            where m.collectedAt = (
                select max(latest.collectedAt) from SocialMetric latest where latest.post = m.post
            )
            """)
    List<SocialMetric> findLatestPerPost();
}
