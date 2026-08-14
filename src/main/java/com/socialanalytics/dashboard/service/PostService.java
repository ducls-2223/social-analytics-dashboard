package com.socialanalytics.dashboard.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

@Service
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final PostMapper postMapper;

    public PostService(PostRepository postRepository, UserRepository userRepository, PostMapper postMapper) {
        this.postRepository = postRepository;
        this.userRepository = userRepository;
        this.postMapper = postMapper;
    }

    public Page<PostResponse> findAll(SocialProvider provider, Pageable pageable) {
        Page<Post> posts = provider == null
                ? postRepository.findAll(pageable)
                : postRepository.findByProvider(provider, pageable);
        return posts.map(postMapper::toResponse);
    }

    public PostResponse findById(Long id) {
        return postMapper.toResponse(getPostOrThrow(id));
    }

    @Transactional
    public PostResponse create(PostRequest request) {
        requireUniqueExternalId(request.provider(), request.externalPostId(), null);
        Post post = postMapper.toEntity(request, resolveOwner(request.ownerId()));
        return postMapper.toResponse(postRepository.save(post));
    }

    @Transactional
    public PostResponse update(Long id, PostRequest request) {
        Post post = getPostOrThrow(id);
        requireUniqueExternalId(request.provider(), request.externalPostId(), id);
        postMapper.updateEntity(post, request, resolveOwner(request.ownerId()));
        return postMapper.toResponse(postRepository.save(post));
    }

    @Transactional
    public void delete(Long id) {
        Post post = getPostOrThrow(id);
        postRepository.delete(post);
    }

    private Post getPostOrThrow(Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Post", id));
    }

    private User resolveOwner(Long ownerId) {
        if (ownerId == null) {
            return null;
        }
        return userRepository.findById(ownerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", ownerId));
    }

    private void requireUniqueExternalId(SocialProvider provider, String externalPostId, Long currentId) {
        postRepository.findByProviderAndExternalPostId(provider, externalPostId)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException(
                            "Post already exists for %s / %s".formatted(provider, externalPostId));
                });
    }
}
