package com.socialanalytics.dashboard.controller;

import java.net.URI;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.socialanalytics.dashboard.dto.PostRequest;
import com.socialanalytics.dashboard.dto.PostResponse;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.service.PostService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/posts")
@Tag(name = "Posts", description = "Quan ly bai viet can theo doi")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @GetMapping
    @Operation(summary = "Danh sach bai viet, loc theo provider")
    public PagedModel<PostResponse> list(
            @RequestParam(required = false) SocialProvider provider,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(postService.findAll(provider, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiet 1 bai viet")
    public PostResponse getById(@PathVariable Long id) {
        return postService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Tao bai viet moi")
    public ResponseEntity<PostResponse> create(@Valid @RequestBody PostRequest request) {
        PostResponse created = postService.create(request);
        return ResponseEntity.created(URI.create("/posts/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cap nhat bai viet")
    public PostResponse update(@PathVariable Long id, @Valid @RequestBody PostRequest request) {
        return postService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xoa bai viet")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        postService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
