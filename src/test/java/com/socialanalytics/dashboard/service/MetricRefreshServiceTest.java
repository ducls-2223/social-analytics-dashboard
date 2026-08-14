package com.socialanalytics.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.socialanalytics.dashboard.dto.AccountCrawlResult;
import com.socialanalytics.dashboard.dto.MetricRefreshSummary;
import com.socialanalytics.dashboard.dto.PostRef;
import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.repository.PostRepository;

@ExtendWith(MockitoExtension.class)
class MetricRefreshServiceTest {

    @Mock
    private PostRepository postRepository;

    @Mock
    private AccountMetricsCrawler crawler;

    private MetricRefreshService service() {
        return new MetricRefreshService(postRepository, crawler, Duration.ofSeconds(5));
    }

    @Test
    void refreshDispatchesOneAsyncTaskPerAccount() {
        when(postRepository.findAllRefs()).thenReturn(List.of(
                new PostRef(1L, "fb_1", SocialProvider.FACEBOOK, 10L),
                new PostRef(2L, "fb_2", SocialProvider.FACEBOOK, 10L),
                new PostRef(3L, "tw_1", SocialProvider.TWITTER, 20L)));
        when(crawler.crawlAccount(anyString(), any()))
                .thenAnswer(invocation -> CompletableFuture.completedFuture(
                        new AccountCrawlResult(invocation.getArgument(0), listArg(invocation.getArgument(1)), 0)));

        MetricRefreshSummary summary = service().refreshAll();

        verify(crawler, times(2)).crawlAccount(anyString(), any());
        assertThat(summary).isEqualTo(new MetricRefreshSummary(2, 3, 3, 0));
    }

    @Test
    void postsWithoutOwnerAreGroupedIntoUnassignedAccount() {
        when(postRepository.findAllRefs()).thenReturn(List.of(
                new PostRef(1L, "fb_1", SocialProvider.FACEBOOK, null),
                new PostRef(2L, "fb_2", SocialProvider.FACEBOOK, null)));
        when(crawler.crawlAccount(anyString(), any()))
                .thenReturn(CompletableFuture.completedFuture(new AccountCrawlResult("unassigned", 2, 0)));

        MetricRefreshSummary summary = service().refreshAll();

        ArgumentCaptor<String> account = ArgumentCaptor.forClass(String.class);
        verify(crawler).crawlAccount(account.capture(), any());
        assertThat(account.getValue()).isEqualTo("unassigned");
        assertThat(summary.accounts()).isEqualTo(1);
    }

    @Test
    void emptyDatabaseSkipsCrawlingEntirely() {
        when(postRepository.findAllRefs()).thenReturn(List.of());

        assertThat(service().refreshAll()).isEqualTo(new MetricRefreshSummary(0, 0, 0, 0));
        verify(crawler, never()).crawlAccount(anyString(), any());
    }

    @Test
    void failedAccountDoesNotStopTheOtherAccounts() {
        when(postRepository.findAllRefs()).thenReturn(List.of(
                new PostRef(1L, "fb_1", SocialProvider.FACEBOOK, 10L),
                new PostRef(2L, "tw_1", SocialProvider.TWITTER, 20L)));
        when(crawler.crawlAccount(eq("account-10"), any()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("provider down")));
        when(crawler.crawlAccount(eq("account-20"), any()))
                .thenReturn(CompletableFuture.completedFuture(new AccountCrawlResult("account-20", 1, 0)));

        MetricRefreshSummary summary = service().refreshAll();

        assertThat(summary.published()).isEqualTo(1);
        assertThat(summary.failed()).isEqualTo(1);
    }

    @Test
    void accountStillRunningAfterTimeoutIsCountedAsFailed() {
        when(postRepository.findAllRefs())
                .thenReturn(List.of(new PostRef(1L, "fb_1", SocialProvider.FACEBOOK, 10L)));
        when(crawler.crawlAccount(anyString(), any())).thenReturn(new CompletableFuture<>());

        MetricRefreshSummary summary =
                new MetricRefreshService(postRepository, crawler, Duration.ofMillis(100)).refreshAll();

        assertThat(summary).isEqualTo(new MetricRefreshSummary(1, 1, 0, 1));
    }

    private int listArg(Object posts) {
        return ((List<?>) posts).size();
    }
}
