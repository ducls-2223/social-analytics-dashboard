package com.socialanalytics.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.time.Instant;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialMetric;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.excel.ExcelWriter;
import com.socialanalytics.dashboard.repository.PostRepository;
import com.socialanalytics.dashboard.repository.SocialMetricRepository;

@ExtendWith(MockitoExtension.class)
class ReportExportServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private SocialMetricRepository metricRepository;

    private ReportExportService reportExportService;
    private Post post;

    @BeforeEach
    void setUp() {
        reportExportService = new ReportExportService(postRepository, metricRepository, new ExcelWriter());
        post = new Post("fb_1", SocialProvider.FACEBOOK, "hello");
        post.setPostedAt(Instant.parse("2026-08-10T03:00:00Z"));
        setId(post, 1L);
    }

    @Test
    void exportWritesHeaderAndLatestMetricsForEachPost() {
        SocialMetric latest = new SocialMetric(post, 180, 22, 5390, Instant.parse("2026-08-13T09:00:00Z"));
        when(postRepository.findAll(any(Sort.class))).thenReturn(List.of(post));
        when(metricRepository.findLatestPerPost()).thenReturn(List.of(latest));

        Sheet sheet = firstSheetOf(reportExportService.exportReport());

        assertThat(headerOf(sheet)).containsExactly(
                "Post ID", "External Post ID", "Provider", "Content", "Posted At",
                "Likes", "Shares", "Followers", "Collected At");
        Row row = sheet.getRow(1);
        assertThat(row.getCell(1).getStringCellValue()).isEqualTo("fb_1");
        assertThat(row.getCell(2).getStringCellValue()).isEqualTo("FACEBOOK");
        assertThat(row.getCell(5).getNumericCellValue()).isEqualTo(180d);
        assertThat(row.getCell(7).getNumericCellValue()).isEqualTo(5390d);
    }

    @Test
    void exportLeavesMetricCellsBlankForPostWithoutSnapshot() {
        when(postRepository.findAll(any(Sort.class))).thenReturn(List.of(post));
        when(metricRepository.findLatestPerPost()).thenReturn(List.of());

        Sheet sheet = firstSheetOf(reportExportService.exportReport());

        Row row = sheet.getRow(1);
        assertThat(row.getCell(1).getStringCellValue()).isEqualTo("fb_1");
        assertThat(row.getCell(5).getStringCellValue()).isEmpty();
        assertThat(row.getCell(8).getStringCellValue()).isEmpty();
    }

    @Test
    void exportProducesHeaderOnlyWorkbookWhenThereIsNoPost() {
        when(postRepository.findAll(any(Sort.class))).thenReturn(List.of());
        when(metricRepository.findLatestPerPost()).thenReturn(List.of());

        Sheet sheet = firstSheetOf(reportExportService.exportReport());

        assertThat(sheet.getLastRowNum()).isZero();
    }

    private Sheet firstSheetOf(byte[] content) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(content))) {
            return workbook.getSheetAt(0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private List<String> headerOf(Sheet sheet) {
        Row header = sheet.getRow(0);
        return java.util.stream.StreamSupport.stream(header.spliterator(), false)
                .map(cell -> cell.getStringCellValue())
                .toList();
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
