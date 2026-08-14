package com.socialanalytics.dashboard.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.socialanalytics.dashboard.dto.PostRef;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialProvider;

public interface PostRepository extends JpaRepository<Post, Long> {
    Optional<Post> findByProviderAndExternalPostId(SocialProvider provider, String externalPostId);

    boolean existsByProviderAndExternalPostId(SocialProvider provider, String externalPostId);

    Page<Post> findByProvider(SocialProvider provider, Pageable pageable);

    @Query("""
            select new com.socialanalytics.dashboard.dto.PostRef(p.id, p.externalPostId, p.provider, o.id)
            from Post p left join p.owner o
            """)
    List<PostRef> findAllRefs();
}
