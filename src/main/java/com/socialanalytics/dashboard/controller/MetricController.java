package com.socialanalytics.dashboard.controller;

import java.net.URI;
import java.time.Instant;
import java.util.Collections;
import java.util.Map;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.socialanalytics.dashboard.dto.MetricRefreshSummary;
import com.socialanalytics.dashboard.dto.MetricRequest;
import com.socialanalytics.dashboard.dto.MetricResponse;
import com.socialanalytics.dashboard.service.MetricRefreshService;
import com.socialanalytics.dashboard.service.MetricService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/metrics")
@Tag(name = "Metrics", description = "Chi so tuong tac theo tung moc thoi gian")
public class MetricController {

    private final MetricService metricService;
    private final MetricRefreshService metricRefreshService;

    public MetricController(MetricService metricService, MetricRefreshService metricRefreshService) {
        this.metricService = metricService;
        this.metricRefreshService = metricRefreshService;
    }

    @GetMapping
    @Operation(summary = "Danh sach metric, loc theo postId")
    public PagedModel<MetricResponse> list(
            @RequestParam(required = false) Long postId,
            @PageableDefault(size = 20, sort = "collectedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return new PagedModel<>(metricService.findAll(postId, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Chi tiet 1 metric")
    public MetricResponse getById(@PathVariable Long id) {
        return metricService.findById(id);
    }

    @GetMapping("/latest")
    @Operation(summary = "Snapshot moi nhat cua 1 bai viet")
    public MetricResponse latest(@RequestParam Long postId) {
        return metricService.findLatestByPost(postId);
    }

    @GetMapping("/last-updated")
    @Operation(summary = "Thoi diem crawl gan nhat cho man hinh dashboard")
    public Map<String, Instant> lastUpdated() {
        return metricService.findLastUpdatedAt()
                .map(instant -> Map.of("lastUpdatedAt", instant))
                .orElseGet(Collections::emptyMap);
    }

    @PostMapping
    @Operation(summary = "Ghi nhan mot snapshot metric moi")
    public ResponseEntity<MetricResponse> create(@Valid @RequestBody MetricRequest request) {
        MetricResponse created = metricService.create(request);
        return ResponseEntity.created(URI.create("/metrics/" + created.id())).body(created);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Chay ngay job crawl metrics thay vi doi lich")
    public MetricRefreshSummary refresh() {
        return metricRefreshService.refreshAll();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xoa metric")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        metricService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
