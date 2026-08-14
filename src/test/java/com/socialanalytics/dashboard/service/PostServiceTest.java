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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import com.socialanalytics.dashboard.dto.PostRequest;
import com.socialanalytics.dashboard.dto.PostResponse;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.entity.User;
import com.socialanalytics.dashboard.exception.DuplicateResourceException;
import com.socialanalytics.dashboard.exception.ResourceNotFoundException;
import com.socialanalytics.dashboard.mapper.PostMapper;
import com.socialanalytics.dashboard.repository.PostRepository;
import com.socialanalytics.dashboard.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private UserRepository userRepository;

    private PostService postService;

    @BeforeEach
    void setUp() {
        postService = new PostService(postRepository, userRepository, new PostMapper());
    }

    @Test
    void createSavesNewPostWhenExternalIdIsFree() {
        PostRequest request = new PostRequest("fb_1", SocialProvider.FACEBOOK, "hello", Instant.EPOCH, null);
        when(postRepository.findByProviderAndExternalPostId(SocialProvider.FACEBOOK, "fb_1"))
                .thenReturn(Optional.empty());
        when(postRepository.save(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PostResponse response = postService.create(request);

        assertThat(response.externalPostId()).isEqualTo("fb_1");
        assertThat(response.provider()).isEqualTo(SocialProvider.FACEBOOK);
        assertThat(response.content()).isEqualTo("hello");
        verify(postRepository).save(any(Post.class));
    }

    @Test
    void createRejectsDuplicateExternalIdOnSameProvider() {
        PostRequest request = new PostRequest("fb_1", SocialProvider.FACEBOOK, "hello", null, null);
        when(postRepository.findByProviderAndExternalPostId(SocialProvider.FACEBOOK, "fb_1"))
                .thenReturn(Optional.of(postWithId(7L, "fb_1")));

        assertThatThrownBy(() -> postService.create(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("fb_1");
        verify(postRepository, never()).save(any(Post.class));
    }

    @Test
    void createResolvesOwnerAndFailsWhenUserMissing() {
        PostRequest request = new PostRequest("fb_1", SocialProvider.FACEBOOK, "hello", null, 42L);
        when(postRepository.findByProviderAndExternalPostId(SocialProvider.FACEBOOK, "fb_1"))
                .thenReturn(Optional.empty());
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found: 42");
    }

    @Test
    void createAttachesOwnerWhenUserExists() {
        PostRequest request = new PostRequest("tw_9", SocialProvider.TWITTER, "tweet", null, 42L);
        User owner = new User("social-42", SocialProvider.TWITTER, "Admin");
        setId(owner, 42L);
        when(postRepository.findByProviderAndExternalPostId(SocialProvider.TWITTER, "tw_9"))
                .thenReturn(Optional.empty());
        when(userRepository.findById(42L)).thenReturn(Optional.of(owner));
        when(postRepository.save(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(postService.create(request).ownerId()).isEqualTo(42L);
    }

    @Test
    void findByIdThrowsWhenPostMissing() {
        when(postRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Post not found: 99");
    }

    @Test
    void updateAllowsKeepingOwnExternalId() {
        Post existing = postWithId(5L, "fb_1");
        PostRequest request = new PostRequest("fb_1", SocialProvider.FACEBOOK, "updated", null, null);
        when(postRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(postRepository.findByProviderAndExternalPostId(SocialProvider.FACEBOOK, "fb_1"))
                .thenReturn(Optional.of(existing));
        when(postRepository.save(existing)).thenReturn(existing);

        assertThat(postService.update(5L, request).content()).isEqualTo("updated");
    }

    @Test
    void updateRejectsExternalIdOwnedByAnotherPost() {
        Post existing = postWithId(5L, "fb_1");
        Post other = postWithId(6L, "fb_2");
        PostRequest request = new PostRequest("fb_2", SocialProvider.FACEBOOK, "updated", null, null);
        when(postRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(postRepository.findByProviderAndExternalPostId(SocialProvider.FACEBOOK, "fb_2"))
                .thenReturn(Optional.of(other));

        assertThatThrownBy(() -> postService.update(5L, request))
                .isInstanceOf(DuplicateResourceException.class);
        verify(postRepository, never()).save(any(Post.class));
    }

    @Test
    void deleteRemovesExistingPost() {
        Post existing = postWithId(5L, "fb_1");
        when(postRepository.findById(5L)).thenReturn(Optional.of(existing));

        postService.delete(5L);

        verify(postRepository).delete(existing);
    }

    @Test
    void findAllFiltersByProviderWhenGiven() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Post> page = new PageImpl<>(List.of(postWithId(1L, "fb_1")));
        when(postRepository.findByProvider(SocialProvider.FACEBOOK, pageable)).thenReturn(page);

        assertThat(postService.findAll(SocialProvider.FACEBOOK, pageable)).hasSize(1);
        verify(postRepository, never()).findAll(pageable);
    }

    @Test
    void findAllReturnsEverythingWhenProviderIsNull() {
        Pageable pageable = PageRequest.of(0, 10);
        when(postRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of()));

        assertThat(postService.findAll(null, pageable)).isEmpty();
    }

    private Post postWithId(Long id, String externalPostId) {
        Post post = new Post(externalPostId, SocialProvider.FACEBOOK, "content");
        setId(post, id);
        return post;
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
