package com.socialanalytics.dashboard.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.socialanalytics.dashboard.config.SecurityConfig;
import com.socialanalytics.dashboard.dto.ImportResultResponse;
import com.socialanalytics.dashboard.excel.ExcelParseException;
import com.socialanalytics.dashboard.service.PostImportService;
import com.socialanalytics.dashboard.service.ReportExportService;
import com.socialanalytics.dashboard.support.ExcelTestSupport;

@WebMvcTest(ImportExportController.class)
@Import(SecurityConfig.class)
@WithMockUser
class ImportExportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PostImportService postImportService;

    @MockitoBean
    private ReportExportService reportExportService;

    @Test
    void importPostsReturnsCountsFromService() throws Exception {
        when(postImportService.importPosts(any())).thenReturn(new ImportResultResponse(3, 2, 1));

        mockMvc.perform(multipart("/import-posts").file(validUpload()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRows").value(3))
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.updated").value(1));
    }

    @Test
    void importPostsReturns400WhenFileIsRejectedByService() throws Exception {
        when(postImportService.importPosts(any()))
                .thenThrow(new ExcelParseException("Missing required column(s): Content"));

        mockMvc.perform(multipart("/import-posts").file(validUpload()).with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Excel file"))
                .andExpect(jsonPath("$.detail").value("Missing required column(s): Content"));
    }

    @Test
    void importPostsReturns400WhenFilePartIsMissing() throws Exception {
        mockMvc.perform(multipart("/import-posts").with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Missing upload"));

        verify(postImportService, never()).importPosts(any());
    }

    @Test
    void exportReportStreamsXlsxAsAttachment() throws Exception {
        byte[] workbook = ExcelTestSupport.workbookOf(List.of("Post ID"), List.of(List.of("1")));
        when(reportExportService.exportReport()).thenReturn(workbook);

        mockMvc.perform(get("/export-report"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("attachment; filename=\"social-report-")))
                .andExpect(content().bytes(workbook));
    }

    private MockMultipartFile validUpload() {
        return new MockMultipartFile("file", "posts.xlsx", null,
                ExcelTestSupport.workbookOf(ExcelTestSupport.POST_HEADER, List.of()));
    }
}
