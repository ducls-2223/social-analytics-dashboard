package com.socialanalytics.dashboard.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.socialanalytics.dashboard.dto.ImportResultResponse;
import com.socialanalytics.dashboard.entity.Post;
import com.socialanalytics.dashboard.excel.ExcelParseException;
import com.socialanalytics.dashboard.excel.ExcelReader;
import com.socialanalytics.dashboard.excel.ExcelRow;
import com.socialanalytics.dashboard.repository.PostRepository;

@Service
public class PostImportService {

    private final ExcelReader excelReader;
    private final PostRepository postRepository;

    public PostImportService(ExcelReader excelReader, PostRepository postRepository) {
        this.excelReader = excelReader;
        this.postRepository = postRepository;
    }

    @Transactional
    public ImportResultResponse importPosts(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ExcelParseException("Uploaded file is empty");
        }
        List<ExcelRow<Post>> rows = readRows(file);
        int created = 0;
        int updated = 0;
        for (ExcelRow<Post> row : rows) {
            requireMandatoryValues(row);
            if (upsert(row.value())) {
                updated++;
            } else {
                created++;
            }
        }
        return new ImportResultResponse(rows.size(), created, updated);
    }

    private List<ExcelRow<Post>> readRows(MultipartFile file) {
        try (InputStream input = file.getInputStream()) {
            return excelReader.read(input, Post.class);
        } catch (IOException e) {
            throw new ExcelParseException("Cannot open uploaded file", e);
        }
    }

    private boolean upsert(Post parsed) {
        Optional<Post> existing = postRepository
                .findByProviderAndExternalPostId(parsed.getProvider(), parsed.getExternalPostId());
        if (existing.isEmpty()) {
            postRepository.save(parsed);
            return false;
        }
        Post post = existing.get();
        post.setContent(parsed.getContent());
        post.setPostedAt(parsed.getPostedAt());
        postRepository.save(post);
        return true;
    }

    private void requireMandatoryValues(ExcelRow<Post> row) {
        Post post = row.value();
        requireText(post.getExternalPostId(), "External Post ID", row.rowNumber());
        requireText(post.getContent(), "Content", row.rowNumber());
        if (post.getProvider() == null) {
            throw new ExcelParseException("Row %d: column 'Provider' is required".formatted(row.rowNumber()));
        }
    }

    private void requireText(String value, String column, int rowNumber) {
        if (value == null || value.isBlank()) {
            throw new ExcelParseException("Row %d: column '%s' is required".formatted(rowNumber, column));
        }
    }
}
