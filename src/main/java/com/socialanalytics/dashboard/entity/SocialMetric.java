package com.socialanalytics.dashboard.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(
        name = "social_metrics",
        indexes = @Index(name = "idx_social_metrics_post_collected", columnList = "post_id, collected_at"))
public class SocialMetric {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false, foreignKey = @ForeignKey(name = "fk_social_metrics_post"))
    private Post post;

    @Column(nullable = false)
    private long likes;

    @Column(nullable = false)
    private long shares;

    @Column(nullable = false)
    private long followers;

    @Column(name = "collected_at", nullable = false)
    private Instant collectedAt;

    protected SocialMetric() {
    }

    public SocialMetric(Post post, long likes, long shares, long followers, Instant collectedAt) {
        this.post = post;
        this.likes = likes;
        this.shares = shares;
        this.followers = followers;
        this.collectedAt = collectedAt;
    }

    public Long getId() {
        return id;
    }

    public Post getPost() {
        return post;
    }

    public void setPost(Post post) {
        this.post = post;
    }

    public long getLikes() {
        return likes;
    }

    public void setLikes(long likes) {
        this.likes = likes;
    }

    public long getShares() {
        return shares;
    }

    public void setShares(long shares) {
        this.shares = shares;
    }

    public long getFollowers() {
        return followers;
    }

    public void setFollowers(long followers) {
        this.followers = followers;
    }

    public Instant getCollectedAt() {
        return collectedAt;
    }

    public void setCollectedAt(Instant collectedAt) {
        this.collectedAt = collectedAt;
    }
}
