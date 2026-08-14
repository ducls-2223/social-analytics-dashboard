package com.socialanalytics.dashboard.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.ObjectMapper;
import com.socialanalytics.dashboard.config.SecurityConfig;
import com.socialanalytics.dashboard.dto.PostRequest;
import com.socialanalytics.dashboard.dto.PostResponse;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.exception.DuplicateResourceException;
import com.socialanalytics.dashboard.exception.ResourceNotFoundException;
import com.socialanalytics.dashboard.service.PostService;

@WebMvcTest(PostController.class)
@Import(SecurityConfig.class)
@WithMockUser
class PostControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PostService postService;

    private final PostResponse sample =
            new PostResponse(1L, "fb_1", SocialProvider.FACEBOOK, "hello", Instant.EPOCH, null, Instant.EPOCH);

    @Test
    void listReturnsPagedPosts() throws Exception {
        when(postService.findAll(eq(null), any()))
                .thenReturn(new PageImpl<>(List.of(sample), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].externalPostId").value("fb_1"))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void listPassesProviderFilterToService() throws Exception {
        when(postService.findAll(eq(SocialProvider.TWITTER), any())).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/posts").param("provider", "TWITTER"))
                .andExpect(status().isOk());

        verify(postService).findAll(eq(SocialProvider.TWITTER), any());
    }

    @Test
    void getByIdReturns404WhenServiceThrows() throws Exception {
        when(postService.findById(99L)).thenThrow(new ResourceNotFoundException("Post", 99L));

        mockMvc.perform(get("/posts/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.detail").value("Post not found: 99"));
    }

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        PostRequest request = new PostRequest("fb_1", SocialProvider.FACEBOOK, "hello", Instant.EPOCH, null);
        when(postService.create(any(PostRequest.class))).thenReturn(sample);

        mockMvc.perform(post("/posts").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/posts/1"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createReturns400AndFieldErrorsWhenBodyInvalid() throws Exception {
        mockMvc.perform(post("/posts").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"provider\":\"FACEBOOK\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation error"))
                .andExpect(jsonPath("$.errors.externalPostId").exists())
                .andExpect(jsonPath("$.errors.content").exists());

        verify(postService, never()).create(any(PostRequest.class));
    }

    @Test
    void createReturns409WhenExternalIdDuplicated() throws Exception {
        PostRequest request = new PostRequest("fb_1", SocialProvider.FACEBOOK, "hello", null, null);
        when(postService.create(any(PostRequest.class))).thenThrow(new DuplicateResourceException("already exists"));

        mockMvc.perform(post("/posts").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate resource"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/posts/1").with(csrf()))
                .andExpect(status().isNoContent());

        verify(postService).delete(1L);
    }
}
