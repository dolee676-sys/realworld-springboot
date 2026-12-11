package com.example.demo.Entity;

import java.time.LocalDateTime;
import java.util.List;

public class Article {
    // 文章 id，对应 articles.id。
    private long id;

    // URL 里使用的唯一标识，对应 articles.slug。
    private String slug;

    // 标题，对应 articles.title。
    private String title;

    // 摘要，对应 articles.description。
    private String description;

    // 正文，对应 articles.body。
    private String body;

    // 作者 id，对应 articles.author_id。
    private long authorId;

    // 创建时间，对应 articles.created_at。
    private LocalDateTime createdAt;

    // 更新时间，对应 articles.updated_at。
    private LocalDateTime updatedAt;

    // 标签列表。它不是 articles 表的字段，查询后再单独塞进来。
    private List<String> tagList;

    // 读取 id。
    public long getId() {
        return id;
    }

    // 设置 id，JdbcTemplate 映射结果集时会调用。
    public void setId(long id) {
        this.id = id;
    }

    // 读取 slug。
    public String getSlug() {
        return slug;
    }

    // 设置 slug。
    public void setSlug(String slug) {
        this.slug = slug;
    }

    // 读取标题。
    public String getTitle() {
        return title;
    }

    // 设置标题。
    public void setTitle(String title) {
        this.title = title;
    }

    // 读取摘要。
    public String getDescription() {
        return description;
    }

    // 设置摘要。
    public void setDescription(String description) {
        this.description = description;
    }

    // 读取正文。
    public String getBody() {
        return body;
    }

    // 设置正文。
    public void setBody(String body) {
        this.body = body;
    }

    // 读取作者 id。
    public long getAuthorId() {
        return authorId;
    }

    // 设置作者 id。
    public void setAuthorId(long authorId) {
        this.authorId = authorId;
    }

    // 读取创建时间。
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // 设置创建时间。
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    // 读取更新时间。
    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    // 设置更新时间。
    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    // 读取标签列表。
    public List<String> getTagList() {
        return tagList;
    }

    // 设置标签列表。
    public void setTagList(List<String> tagList) {
        this.tagList = tagList;
    }
    private long favoritesCount;
    private boolean favorited;
    private boolean authorFollowing;

    public long getFavoritesCount() { return favoritesCount; }
    public void setFavoritesCount(long favoritesCount) { this.favoritesCount = favoritesCount; }

    public boolean isFavorited() { return favorited; }
    public void setFavorited(boolean favorited) { this.favorited = favorited; }

    public boolean isAuthorFollowing() { return authorFollowing; }
    public void setAuthorFollowing(boolean authorFollowing) { this.authorFollowing = authorFollowing; }
}
