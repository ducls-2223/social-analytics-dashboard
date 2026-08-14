package com.socialanalytics.dashboard.dto;

import java.time.Instant;

import com.socialanalytics.dashboard.entity.SocialProvider;
import com.socialanalytics.dashboard.excel.ExcelColumn;

public record PostReportRow(
        @ExcelColumn(name = "Post ID", order = 1) Long postId,
        @ExcelColumn(name = "External Post ID", order = 2) String externalPostId,
        @ExcelColumn(name = "Provider", order = 3) SocialProvider provider,
        @ExcelColumn(name = "Content", order = 4) String content,
        @ExcelColumn(name = "Posted At", order = 5) Instant postedAt,
        @ExcelColumn(name = "Likes", order = 6) Long likes,
        @ExcelColumn(name = "Shares", order = 7) Long shares,
        @ExcelColumn(name = "Followers", order = 8) Long followers,
        @ExcelColumn(name = "Collected At", order = 9) Instant collectedAt) {
}
