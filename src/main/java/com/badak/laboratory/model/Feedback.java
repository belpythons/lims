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
@Table(name="lab_feedback")
public class Feedback {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_feedback_seq")
    @SequenceGenerator(name="lab_feedback_seq", sequenceName="SEQ_LAB_FEEDBACK", allocationSize=1)
    private Long id;
    @Column(length=120)
    private String name;
    @Column(length=120)
    private String email;
    @Column(length=120)
    private String subject;
    @Lob
    @Column(columnDefinition="CLOB")
    private String message;
    @Column(name="created_at")
    private LocalDateTime createdAt;
    @Column(name="is_read")
    private boolean read;

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    private static boolean $default$read() {
        return false;
    }

    public static FeedbackBuilder builder() {
        return new FeedbackBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public String getEmail() {
        return this.email;
    }

    public String getSubject() {
        return this.subject;
    }

    public String getMessage() {
        return this.message;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public boolean isRead() {
        return this.read;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public Feedback() {
        this.createdAt = Feedback.$default$createdAt();
        this.read = Feedback.$default$read();
    }

    public Feedback(Long id, String name, String email, String subject, String message, LocalDateTime createdAt, boolean read) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.subject = subject;
        this.message = message;
        this.createdAt = createdAt;
        this.read = read;
    }

    public static class FeedbackBuilder {
        private Long id;
        private String name;
        private String email;
        private String subject;
        private String message;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;
        private boolean read$set;
        private boolean read$value;

        FeedbackBuilder() {
        }

        public FeedbackBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public FeedbackBuilder name(String name) {
            this.name = name;
            return this;
        }

        public FeedbackBuilder email(String email) {
            this.email = email;
            return this;
        }

        public FeedbackBuilder subject(String subject) {
            this.subject = subject;
            return this;
        }

        public FeedbackBuilder message(String message) {
            this.message = message;
            return this;
        }

        public FeedbackBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public FeedbackBuilder read(boolean read) {
            this.read$value = read;
            this.read$set = true;
            return this;
        }

        public Feedback build() {
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = Feedback.$default$createdAt();
            }
            boolean read$value = this.read$value;
            if (!this.read$set) {
                read$value = Feedback.$default$read();
            }
            return new Feedback(this.id, this.name, this.email, this.subject, this.message, createdAt$value, read$value);
        }

        public String toString() {
            return "Feedback.FeedbackBuilder(id=" + this.id + ", name=" + this.name + ", email=" + this.email + ", subject=" + this.subject + ", message=" + this.message + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ", read$value=" + this.read$value + ")";
        }
    }
}

