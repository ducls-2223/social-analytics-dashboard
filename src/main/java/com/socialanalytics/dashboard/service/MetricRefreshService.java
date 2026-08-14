package com.socialanalytics.dashboard.service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.socialanalytics.dashboard.dto.AccountCrawlResult;
import com.socialanalytics.dashboard.dto.MetricRefreshSummary;
import com.socialanalytics.dashboard.dto.PostRef;
import com.socialanalytics.dashboard.repository.PostRepository;

@Service
public class MetricRefreshService {

    private static final Logger log = LoggerFactory.getLogger(MetricRefreshService.class);
    private static final String UNASSIGNED_ACCOUNT = "unassigned";

    private final PostRepository postRepository;
    private final AccountMetricsCrawler crawler;
    private final Duration timeout;

    public MetricRefreshService(PostRepository postRepository, AccountMetricsCrawler crawler,
            @Value("${social.metrics.timeout:PT2M}") Duration timeout) {
        this.postRepository = postRepository;
        this.crawler = crawler;
        this.timeout = timeout;
    }

    public MetricRefreshSummary refreshAll() {
        Map<String, List<PostRef>> postsByAccount = groupByAccount(postRepository.findAllRefs());
        if (postsByAccount.isEmpty()) {
            return new MetricRefreshSummary(0, 0, 0, 0);
        }

        List<CompletableFuture<AccountCrawlResult>> futures = postsByAccount.entrySet().stream()
                .map(entry -> crawler.crawlAccount(entry.getKey(), entry.getValue()))
                .toList();

        int posts = postsByAccount.values().stream().mapToInt(List::size).sum();
        List<AccountCrawlResult> results = awaitAll(futures);
        int published = results.stream().mapToInt(AccountCrawlResult::published).sum();
        return new MetricRefreshSummary(postsByAccount.size(), posts, published, posts - published);
    }

    private Map<String, List<PostRef>> groupByAccount(List<PostRef> posts) {
        return posts.stream().collect(Collectors.groupingBy(
                post -> post.ownerId() == null ? UNASSIGNED_ACCOUNT : "account-" + post.ownerId()));
    }

    private List<AccountCrawlResult> awaitAll(List<CompletableFuture<AccountCrawlResult>> futures) {
        try {
            CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new))
                    .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            log.error("Metrics refresh did not finish within {}", timeout, e);
        } catch (ExecutionException e) {
            log.error("Metrics refresh failed", e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Metrics refresh interrupted", e);
        }
        return collectCompleted(futures);
    }

    private List<AccountCrawlResult> collectCompleted(List<CompletableFuture<AccountCrawlResult>> futures) {
        List<AccountCrawlResult> results = new ArrayList<>();
        for (CompletableFuture<AccountCrawlResult> future : futures) {
            if (future.isDone() && !future.isCompletedExceptionally() && !future.isCancelled()) {
                results.add(future.join());
            }
        }
        return results;
    }
}
