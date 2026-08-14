package com.socialanalytics.dashboard.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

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
import com.socialanalytics.dashboard.dto.MetricRequest;
import com.socialanalytics.dashboard.dto.MetricResponse;
import com.socialanalytics.dashboard.exception.ResourceNotFoundException;
import com.socialanalytics.dashboard.service.MetricRefreshService;
import com.socialanalytics.dashboard.service.MetricService;

@WebMvcTest(MetricController.class)
@Import(SecurityConfig.class)
@WithMockUser
class MetricControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MetricService metricService;

    @MockitoBean
    private MetricRefreshService metricRefreshService;

    private final MetricResponse sample = new MetricResponse(1L, 1L, 120, 15, 5300, Instant.EPOCH);

    @Test
    void listReturnsPagedMetrics() throws Exception {
        when(metricService.findAll(eq(1L), any()))
                .thenReturn(new PageImpl<>(List.of(sample), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/metrics").param("postId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].likes").value(120));
    }

    @Test
    void latestReturnsMostRecentSnapshot() throws Exception {
        when(metricService.findLatestByPost(1L)).thenReturn(sample);

        mockMvc.perform(get("/metrics/latest").param("postId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.followers").value(5300));
    }

    @Test
    void latestReturns404WhenPostHasNoSnapshot() throws Exception {
        when(metricService.findLatestByPost(7L))
                .thenThrow(new ResourceNotFoundException("SocialMetric for post", 7L));

        mockMvc.perform(get("/metrics/latest").param("postId", "7"))
                .andExpect(status().isNotFound());
    }

    @Test
    void lastUpdatedReturnsTimestampWhenPresent() throws Exception {
        when(metricService.findLastUpdatedAt()).thenReturn(Optional.of(Instant.parse("2026-08-13T09:00:00Z")));

        mockMvc.perform(get("/metrics/last-updated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastUpdatedAt").value("2026-08-13T09:00:00Z"));
    }

    @Test
    void lastUpdatedReturnsEmptyObjectWhenNoMetricYet() throws Exception {
        when(metricService.findLastUpdatedAt()).thenReturn(Optional.empty());

        mockMvc.perform(get("/metrics/last-updated"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastUpdatedAt").doesNotExist());
    }

    @Test
    void createReturns201() throws Exception {
        MetricRequest request = new MetricRequest(1L, 120, 15, 5300, Instant.EPOCH);
        when(metricService.create(any(MetricRequest.class))).thenReturn(sample);

        mockMvc.perform(post("/metrics").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.postId").value(1));
    }

    @Test
    void createRejectsNegativeCountersAndMissingPostId() throws Exception {
        mockMvc.perform(post("/metrics").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"likes\":-5,\"shares\":0,\"followers\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation error"))
                .andExpect(jsonPath("$.errors.postId").exists())
                .andExpect(jsonPath("$.errors.likes").exists());

        verify(metricService, never()).create(any(MetricRequest.class));
    }

    @Test
    void createReturnsProblemDetailWhenBodyCannotBeParsed() throws Exception {
        mockMvc.perform(post("/metrics").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"likes\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request body"));

        verify(metricService, never()).create(any(MetricRequest.class));
    }
}
