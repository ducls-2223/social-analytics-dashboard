package com.socialanalytics.dashboard.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.socialanalytics.dashboard.dto.PostReportRow;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialMetric;
import com.socialanalytics.dashboard.excel.ExcelWriter;
import com.socialanalytics.dashboard.repository.PostRepository;
import com.socialanalytics.dashboard.repository.SocialMetricRepository;

@Service
@Transactional(readOnly = true)
public class ReportExportService {

    private static final String SHEET_NAME = "Report";

    private final PostRepository postRepository;
    private final SocialMetricRepository metricRepository;
    private final ExcelWriter excelWriter;

    public ReportExportService(PostRepository postRepository, SocialMetricRepository metricRepository,
            ExcelWriter excelWriter) {
        this.postRepository = postRepository;
        this.metricRepository = metricRepository;
        this.excelWriter = excelWriter;
    }

    public byte[] exportReport() {
        Map<Long, SocialMetric> latestByPostId = latestMetricsByPostId();
        List<PostReportRow> rows = postRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(post -> toRow(post, latestByPostId.get(post.getId())))
                .toList();
        return excelWriter.write(SHEET_NAME, PostReportRow.class, rows);
    }

    private Map<Long, SocialMetric> latestMetricsByPostId() {
        Map<Long, SocialMetric> latest = new HashMap<>();
        for (SocialMetric metric : metricRepository.findLatestPerPost()) {
            latest.putIfAbsent(metric.getPost().getId(), metric);
        }
        return latest;
    }

    private PostReportRow toRow(Post post, SocialMetric metric) {
        return new PostReportRow(
                post.getId(),
                post.getExternalPostId(),
                post.getProvider(),
                post.getContent(),
                post.getPostedAt(),
                metric == null ? null : metric.getLikes(),
                metric == null ? null : metric.getShares(),
                metric == null ? null : metric.getFollowers(),
                metric == null ? null : metric.getCollectedAt());
    }
}
