package com.socialanalytics.dashboard.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;

import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialMetric;
import com.socialanalytics.dashboard.entity.SocialProvider;

import jakarta.persistence.EntityManager;

@DataJpaTest
class PostRepositoryTest {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private SocialMetricRepository metricRepository;

    @Autowired
    private EntityManager entityManager;

    private Post facebookPost;

    @BeforeEach
    void setUp() {
        facebookPost = postRepository.save(new Post("fb_1", SocialProvider.FACEBOOK, "hello"));
        postRepository.save(new Post("tw_1", SocialProvider.TWITTER, "tweet"));
    }

    @Test
    void findByProviderAndExternalPostIdMatchesOnBothColumns() {
        assertThat(postRepository.findByProviderAndExternalPostId(SocialProvider.FACEBOOK, "fb_1")).isPresent();
        assertThat(postRepository.findByProviderAndExternalPostId(SocialProvider.TWITTER, "fb_1")).isEmpty();
    }

    @Test
    void existsByProviderAndExternalPostIdReflectsStoredRows() {
        assertThat(postRepository.existsByProviderAndExternalPostId(SocialProvider.TWITTER, "tw_1")).isTrue();
        assertThat(postRepository.existsByProviderAndExternalPostId(SocialProvider.TWITTER, "tw_404")).isFalse();
    }

    @Test
    void findByProviderPagesOnlyMatchingRows() {
        assertThat(postRepository.findByProvider(SocialProvider.FACEBOOK, PageRequest.of(0, 10)))
                .hasSize(1)
                .allMatch(post -> post.getProvider() == SocialProvider.FACEBOOK);
    }

    @Test
    void uniqueConstraintRejectsSameProviderAndExternalId() {
        Post duplicate = new Post("fb_1", SocialProvider.FACEBOOK, "duplicate");

        assertThatThrownBy(() -> postRepository.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void sameExternalIdIsAllowedOnDifferentProvider() {
        postRepository.save(new Post("fb_1", SocialProvider.TWITTER, "same id other network"));

        entityManager.flush();

        assertThat(postRepository.count()).isEqualTo(3);
    }

    @Test
    void deletingPostCascadesToItsMetrics() {
        facebookPost.getMetrics().add(new SocialMetric(facebookPost, 10, 1, 100, Instant.EPOCH));
        postRepository.save(facebookPost);
        entityManager.flush();
        assertThat(metricRepository.count()).isEqualTo(1);

        postRepository.delete(facebookPost);
        entityManager.flush();

        assertThat(metricRepository.count()).isZero();
    }

    @Test
    void findLatestPerPostReturnsMostRecentSnapshotOfEachPost() {
        facebookPost.getMetrics().add(new SocialMetric(facebookPost, 10, 1, 100, Instant.parse("2026-08-01T00:00:00Z")));
        facebookPost.getMetrics().add(new SocialMetric(facebookPost, 50, 5, 300, Instant.parse("2026-08-02T00:00:00Z")));
        postRepository.save(facebookPost);
        entityManager.flush();

        assertThat(metricRepository.findLatestPerPost())
                .singleElement()
                .satisfies(metric -> assertThat(metric.getLikes()).isEqualTo(50));
    }
}
