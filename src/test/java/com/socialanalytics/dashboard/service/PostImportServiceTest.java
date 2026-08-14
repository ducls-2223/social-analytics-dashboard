package com.socialanalytics.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import com.socialanalytics.dashboard.dto.ImportResultResponse;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.excel.ExcelParseException;
import com.socialanalytics.dashboard.excel.ExcelReader;
import com.socialanalytics.dashboard.repository.PostRepository;
import com.socialanalytics.dashboard.support.ExcelTestSupport;

@ExtendWith(MockitoExtension.class)
class PostImportServiceTest {

    @Mock
    private PostRepository postRepository;

    private PostImportService postImportService;

    @BeforeEach
    void setUp() {
        postImportService = new PostImportService(new ExcelReader(), postRepository);
    }

    @Test
    void importCreatesPostsThatDoNotExistYet() {
        when(postRepository.findByProviderAndExternalPostId(any(), any())).thenReturn(Optional.empty());
        MultipartFile file = excelFile(List.of(
                List.of("fb_1", "FACEBOOK", "hello", "2026-08-10T03:00:00Z"),
                List.of("tw_1", "TWITTER", "tweet", "2026-08-11T03:00:00Z")));

        ImportResultResponse result = postImportService.importPosts(file);

        assertThat(result).isEqualTo(new ImportResultResponse(2, 2, 0));
        ArgumentCaptor<Post> saved = ArgumentCaptor.forClass(Post.class);
        verify(postRepository, times(2)).save(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(Post::getExternalPostId)
                .containsExactly("fb_1", "tw_1");
        assertThat(saved.getAllValues().getFirst().getPostedAt())
                .isEqualTo(Instant.parse("2026-08-10T03:00:00Z"));
    }

    @Test
    void importUpdatesContentWhenPostAlreadyExists() {
        Post existing = new Post("fb_1", SocialProvider.FACEBOOK, "old content");
        when(postRepository.findByProviderAndExternalPostId(SocialProvider.FACEBOOK, "fb_1"))
                .thenReturn(Optional.of(existing));
        MultipartFile file = excelFile(List.of(List.of("fb_1", "FACEBOOK", "new content", "2026-08-10T03:00:00Z")));

        ImportResultResponse result = postImportService.importPosts(file);

        assertThat(result).isEqualTo(new ImportResultResponse(1, 0, 1));
        assertThat(existing.getContent()).isEqualTo("new content");
        verify(postRepository).save(existing);
    }

    @Test
    void importRejectsEmptyUpload() {
        MultipartFile empty = new MockMultipartFile("file", "posts.xlsx", null, new byte[0]);

        assertThatThrownBy(() -> postImportService.importPosts(empty))
                .isInstanceOf(ExcelParseException.class)
                .hasMessageContaining("empty");
        verify(postRepository, never()).save(any(Post.class));
    }

    @Test
    void importRejectsRowMissingMandatoryContent() {
        MultipartFile file = excelFile(List.of(List.of("fb_1", "FACEBOOK", "", "2026-08-10T03:00:00Z")));

        assertThatThrownBy(() -> postImportService.importPosts(file))
                .isInstanceOf(ExcelParseException.class)
                .hasMessageContaining("Row 2")
                .hasMessageContaining("Content");
        verify(postRepository, never()).save(any(Post.class));
    }

    @Test
    void importRejectsFileWithoutRequiredColumns() {
        MultipartFile file = new MockMultipartFile("file", "posts.xlsx", null, ExcelTestSupport.workbookOf(
                List.of("External Post ID", "Provider"),
                List.of(List.of("fb_1", "FACEBOOK"))));

        assertThatThrownBy(() -> postImportService.importPosts(file))
                .isInstanceOf(ExcelParseException.class)
                .hasMessageContaining("Missing required column(s)");
    }

    private MultipartFile excelFile(List<List<String>> rows) {
        return new MockMultipartFile("file", "posts.xlsx", null,
                ExcelTestSupport.workbookOf(ExcelTestSupport.POST_HEADER, rows));
    }
}
