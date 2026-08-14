package com.socialanalytics.dashboard.controller;

import java.time.LocalDate;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.socialanalytics.dashboard.dto.ImportResultResponse;
import com.socialanalytics.dashboard.service.PostImportService;
import com.socialanalytics.dashboard.service.ReportExportService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Import / Export", description = "Nhap va xuat du lieu bang file Excel")
public class ImportExportController {

    private static final String XLSX_MEDIA_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final PostImportService postImportService;
    private final ReportExportService reportExportService;

    public ImportExportController(PostImportService postImportService, ReportExportService reportExportService) {
        this.postImportService = postImportService;
        this.reportExportService = reportExportService;
    }

    @PostMapping(value = "/import-posts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload file Excel danh sach bai viet")
    public ImportResultResponse importPosts(@RequestParam("file") MultipartFile file) {
        return postImportService.importPosts(file);
    }

    @GetMapping("/export-report")
    @Operation(summary = "Xuat bao cao tuong tac ra file Excel")
    public ResponseEntity<byte[]> exportReport() {
        byte[] content = reportExportService.exportReport();
        String fileName = "social-report-%s.xlsx".formatted(LocalDate.now());
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(fileName).build().toString())
                .contentType(MediaType.parseMediaType(XLSX_MEDIA_TYPE))
                .body(content);
    }
}
