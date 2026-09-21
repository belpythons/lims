/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.User;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="procedures")
public class Procedure {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="procedures_seq")
    @SequenceGenerator(name="procedures_seq", sequenceName="SEQ_PROCEDURES", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(name="doc_number", unique=true, nullable=false, length=50)
    private String docNumber;
    @NotBlank
    @Column(nullable=false, length=200)
    private String title;
    @Enumerated(value=EnumType.STRING)
    @Column(name="doc_type", nullable=false, length=30)
    private DocType docType;
    @Column(name="revision", length=10)
    private String revision;
    @Column(name="effective_date")
    private LocalDate effectiveDate;
    @Column(name="review_date")
    private LocalDate reviewDate;
    @Column(length=1000)
    private String description;
    @Column(name="file_path", length=255)
    private String filePath;
    @Column(name="is_active")
    private boolean isActive;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="created_by")
    private User createdBy;
    @Column(name="created_at")
    private LocalDateTime createdAt;

    private static String $default$revision() {
        return "0";
    }

    private static boolean $default$isActive() {
        return true;
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static ProcedureBuilder builder() {
        return new ProcedureBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getDocNumber() {
        return this.docNumber;
    }

    public String getTitle() {
        return this.title;
    }

    public DocType getDocType() {
        return this.docType;
    }

    public String getRevision() {
        return this.revision;
    }

    public LocalDate getEffectiveDate() {
        return this.effectiveDate;
    }

    public LocalDate getReviewDate() {
        return this.reviewDate;
    }

    public String getDescription() {
        return this.description;
    }

    public String getFilePath() {
        return this.filePath;
    }

    public boolean isActive() {
        return this.isActive;
    }

    public User getCreatedBy() {
        return this.createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setDocNumber(String docNumber) {
        this.docNumber = docNumber;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDocType(DocType docType) {
        this.docType = docType;
    }

    public void setRevision(String revision) {
        this.revision = revision;
    }

    public void setEffectiveDate(LocalDate effectiveDate) {
        this.effectiveDate = effectiveDate;
    }

    public void setReviewDate(LocalDate reviewDate) {
        this.reviewDate = reviewDate;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public void setActive(boolean isActive) {
        this.isActive = isActive;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Procedure() {
        this.revision = Procedure.$default$revision();
        this.isActive = Procedure.$default$isActive();
        this.createdAt = Procedure.$default$createdAt();
    }

    public Procedure(Long id, String docNumber, String title, DocType docType, String revision, LocalDate effectiveDate, LocalDate reviewDate, String description, String filePath, boolean isActive, User createdBy, LocalDateTime createdAt) {
        this.id = id;
        this.docNumber = docNumber;
        this.title = title;
        this.docType = docType;
        this.revision = revision;
        this.effectiveDate = effectiveDate;
        this.reviewDate = reviewDate;
        this.description = description;
        this.filePath = filePath;
        this.isActive = isActive;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public static class ProcedureBuilder {
        private Long id;
        private String docNumber;
        private String title;
        private DocType docType;
        private boolean revision$set;
        private String revision$value;
        private LocalDate effectiveDate;
        private LocalDate reviewDate;
        private String description;
        private String filePath;
        private boolean isActive$set;
        private boolean isActive$value;
        private User createdBy;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;

        ProcedureBuilder() {
        }

        public ProcedureBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public ProcedureBuilder docNumber(String docNumber) {
            this.docNumber = docNumber;
            return this;
        }

        public ProcedureBuilder title(String title) {
            this.title = title;
            return this;
        }

        public ProcedureBuilder docType(DocType docType) {
            this.docType = docType;
            return this;
        }

        public ProcedureBuilder revision(String revision) {
            this.revision$value = revision;
            this.revision$set = true;
            return this;
        }

        public ProcedureBuilder effectiveDate(LocalDate effectiveDate) {
            this.effectiveDate = effectiveDate;
            return this;
        }

        public ProcedureBuilder reviewDate(LocalDate reviewDate) {
            this.reviewDate = reviewDate;
            return this;
        }

        public ProcedureBuilder description(String description) {
            this.description = description;
            return this;
        }

        public ProcedureBuilder filePath(String filePath) {
            this.filePath = filePath;
            return this;
        }

        public ProcedureBuilder isActive(boolean isActive) {
            this.isActive$value = isActive;
            this.isActive$set = true;
            return this;
        }

        public ProcedureBuilder createdBy(User createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public ProcedureBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public Procedure build() {
            String revision$value = this.revision$value;
            if (!this.revision$set) {
                revision$value = Procedure.$default$revision();
            }
            boolean isActive$value = this.isActive$value;
            if (!this.isActive$set) {
                isActive$value = Procedure.$default$isActive();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = Procedure.$default$createdAt();
            }
            return new Procedure(this.id, this.docNumber, this.title, this.docType, revision$value, this.effectiveDate, this.reviewDate, this.description, this.filePath, isActive$value, this.createdBy, createdAt$value);
        }

        public String toString() {
            return "Procedure.ProcedureBuilder(id=" + this.id + ", docNumber=" + this.docNumber + ", title=" + this.title + ", docType=" + String.valueOf((Object)this.docType) + ", revision$value=" + this.revision$value + ", effectiveDate=" + String.valueOf(this.effectiveDate) + ", reviewDate=" + String.valueOf(this.reviewDate) + ", description=" + this.description + ", filePath=" + this.filePath + ", isActive$value=" + this.isActive$value + ", createdBy=" + String.valueOf(this.createdBy) + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ")";
        }
    }

    public static enum DocType {
        SOP,
        WORK_INSTRUCTION,
        QUALITY_MANUAL,
        ISO_DOCUMENT,
        FORM,
        POLICY,
        OTHER;

    }
}

