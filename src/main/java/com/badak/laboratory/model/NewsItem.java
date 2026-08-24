/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Lob;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name="lab_news")
public class NewsItem {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_news_seq")
    @SequenceGenerator(name="lab_news_seq", sequenceName="SEQ_LAB_NEWS", allocationSize=1)
    private Long id;
    @Column(nullable=false, length=200)
    private String title;
    @Column(length=400)
    private String summary;
    @Lob
    @Column(name="body", columnDefinition="CLOB")
    private String body;
    @Column(name="image_url", length=400)
    private String imageUrl;
    @Column(length=60)
    private String category;
    @Column(name="published_at")
    private LocalDateTime publishedAt;
    @Column(name="sort_order")
    private Integer sortOrder;
    @Column(name="is_active")
    private boolean active;

    private static LocalDateTime $default$publishedAt() {
        return LocalDateTime.now();
    }

    private static Integer $default$sortOrder() {
        return 0;
    }

    private static boolean $default$active() {
        return true;
    }

    public static NewsItemBuilder builder() {
        return new NewsItemBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getTitle() {
        return this.title;
    }

    public String getSummary() {
        return this.summary;
    }

    public String getBody() {
        return this.body;
    }

    public String getImageUrl() {
        return this.imageUrl;
    }

    public String getCategory() {
        return this.category;
    }

    public LocalDateTime getPublishedAt() {
        return this.publishedAt;
    }

    public Integer getSortOrder() {
        return this.sortOrder;
    }

    public boolean isActive() {
        return this.active;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public NewsItem() {
        this.publishedAt = NewsItem.$default$publishedAt();
        this.sortOrder = NewsItem.$default$sortOrder();
        this.active = NewsItem.$default$active();
    }

    public NewsItem(Long id, String title, String summary, String body, String imageUrl, String category, LocalDateTime publishedAt, Integer sortOrder, boolean active) {
        this.id = id;
        this.title = title;
        this.summary = summary;
        this.body = body;
        this.imageUrl = imageUrl;
        this.category = category;
        this.publishedAt = publishedAt;
        this.sortOrder = sortOrder;
        this.active = active;
    }

    public static class NewsItemBuilder {
        private Long id;
        private String title;
        private String summary;
        private String body;
        private String imageUrl;
        private String category;
        private boolean publishedAt$set;
        private LocalDateTime publishedAt$value;
        private boolean sortOrder$set;
        private Integer sortOrder$value;
        private boolean active$set;
        private boolean active$value;

        NewsItemBuilder() {
        }

        public NewsItemBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public NewsItemBuilder title(String title) {
            this.title = title;
            return this;
        }

        public NewsItemBuilder summary(String summary) {
            this.summary = summary;
            return this;
        }

        public NewsItemBuilder body(String body) {
            this.body = body;
            return this;
        }

        public NewsItemBuilder imageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
            return this;
        }

        public NewsItemBuilder category(String category) {
            this.category = category;
            return this;
        }

        public NewsItemBuilder publishedAt(LocalDateTime publishedAt) {
            this.publishedAt$value = publishedAt;
            this.publishedAt$set = true;
            return this;
        }

        public NewsItemBuilder sortOrder(Integer sortOrder) {
            this.sortOrder$value = sortOrder;
            this.sortOrder$set = true;
            return this;
        }

        public NewsItemBuilder active(boolean active) {
            this.active$value = active;
            this.active$set = true;
            return this;
        }

        public NewsItem build() {
            LocalDateTime publishedAt$value = this.publishedAt$value;
            if (!this.publishedAt$set) {
                publishedAt$value = NewsItem.$default$publishedAt();
            }
            Integer sortOrder$value = this.sortOrder$value;
            if (!this.sortOrder$set) {
                sortOrder$value = NewsItem.$default$sortOrder();
            }
            boolean active$value = this.active$value;
            if (!this.active$set) {
                active$value = NewsItem.$default$active();
            }
            return new NewsItem(this.id, this.title, this.summary, this.body, this.imageUrl, this.category, publishedAt$value, sortOrder$value, active$value);
        }

        public String toString() {
            return "NewsItem.NewsItemBuilder(id=" + this.id + ", title=" + this.title + ", summary=" + this.summary + ", body=" + this.body + ", imageUrl=" + this.imageUrl + ", category=" + this.category + ", publishedAt$value=" + String.valueOf(this.publishedAt$value) + ", sortOrder$value=" + this.sortOrder$value + ", active$value=" + this.active$value + ")";
        }
    }
}

