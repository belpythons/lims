/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name="activity_logs")
public class ActivityLog {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="activity_logs_seq")
    @SequenceGenerator(name="activity_logs_seq", sequenceName="SEQ_ACTIVITY_LOGS", allocationSize=1)
    private Long id;
    @Column(nullable=false, length=50)
    private String username;
    @Column(nullable=false, length=50)
    private String action;
    @Column(length=500)
    private String description;
    @Column(name="ip_address", length=45)
    private String ipAddress;
    @Column(name="page_url", length=500)
    private String pageUrl;
    @Column(name="created_at", nullable=false)
    private LocalDateTime createdAt;

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static ActivityLogBuilder builder() {
        return new ActivityLogBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getUsername() {
        return this.username;
    }

    public String getAction() {
        return this.action;
    }

    public String getDescription() {
        return this.description;
    }

    public String getIpAddress() {
        return this.ipAddress;
    }

    public String getPageUrl() {
        return this.pageUrl;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }

    public void setPageUrl(String pageUrl) {
        this.pageUrl = pageUrl;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public ActivityLog() {
        this.createdAt = ActivityLog.$default$createdAt();
    }

    public ActivityLog(Long id, String username, String action, String description, String ipAddress, String pageUrl, LocalDateTime createdAt) {
        this.id = id;
        this.username = username;
        this.action = action;
        this.description = description;
        this.ipAddress = ipAddress;
        this.pageUrl = pageUrl;
        this.createdAt = createdAt;
    }

    public static class ActivityLogBuilder {
        private Long id;
        private String username;
        private String action;
        private String description;
        private String ipAddress;
        private String pageUrl;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;

        ActivityLogBuilder() {
        }

        public ActivityLogBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public ActivityLogBuilder username(String username) {
            this.username = username;
            return this;
        }

        public ActivityLogBuilder action(String action) {
            this.action = action;
            return this;
        }

        public ActivityLogBuilder description(String description) {
            this.description = description;
            return this;
        }

        public ActivityLogBuilder ipAddress(String ipAddress) {
            this.ipAddress = ipAddress;
            return this;
        }

        public ActivityLogBuilder pageUrl(String pageUrl) {
            this.pageUrl = pageUrl;
            return this;
        }

        public ActivityLogBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public ActivityLog build() {
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = ActivityLog.$default$createdAt();
            }
            return new ActivityLog(this.id, this.username, this.action, this.description, this.ipAddress, this.pageUrl, createdAt$value);
        }

        public String toString() {
            return "ActivityLog.ActivityLogBuilder(id=" + this.id + ", username=" + this.username + ", action=" + this.action + ", description=" + this.description + ", ipAddress=" + this.ipAddress + ", pageUrl=" + this.pageUrl + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ")";
        }
    }
}

