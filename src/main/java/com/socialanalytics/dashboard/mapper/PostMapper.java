package com.socialanalytics.dashboard.mapper;

import org.springframework.stereotype.Component;

import com.socialanalytics.dashboard.dto.PostRequest;
import com.socialanalytics.dashboard.dto.PostResponse;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.User;

@Component
public class PostMapper {

    public Post toEntity(PostRequest request, User owner) {
        Post post = new Post(request.externalPostId(), request.provider(), request.content());
        post.setPostedAt(request.postedAt());
        post.setOwner(owner);
        return post;
    }

    public void updateEntity(Post post, PostRequest request, User owner) {
        post.setExternalPostId(request.externalPostId());
        post.setProvider(request.provider());
        post.setContent(request.content());
        post.setPostedAt(request.postedAt());
        post.setOwner(owner);
    }

    public PostResponse toResponse(Post post) {
        return new PostResponse(
                post.getId(),
                post.getExternalPostId(),
                post.getProvider(),
                post.getContent(),
                post.getPostedAt(),
                post.getOwner() == null ? null : post.getOwner().getId(),
                post.getCreatedAt());
    }
}
