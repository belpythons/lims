/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Sample;
import com.badak.laboratory.model.Shift;
import com.badak.laboratory.model.Worker;
import javax.persistence.CascadeType;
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
import javax.persistence.OneToMany;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="lab_sample_batch")
public class SampleBatch {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_sample_batch_seq")
    @SequenceGenerator(name="lab_sample_batch_seq", sequenceName="SEQ_LAB_SAMPLE_BATCH", allocationSize=1)
    private Long id;
    @Column(name="batch_code", unique=true, length=40)
    private String batchCode;
    @Column(length=20)
    private String category;
    @Enumerated(value=EnumType.STRING)
    @Column(length=12)
    private Shift shift;
    @Column(name="sample_date")
    private LocalDate sampleDate;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="submitter_id")
    private Worker submitter;
    @OneToMany(mappedBy="batch", cascade={CascadeType.ALL}, orphanRemoval=true)
    private List<Sample> samples;
    @Column(name="created_at")
    private LocalDateTime createdAt;
    @Column(name="created_by", length=60)
    private String createdBy;
    // --- Register Non-Routine Sample: header RLS (nullable, additive) ---
    @Column(name="rls_number", length=40)
    private String rlsNumber;
    @Column(name="request_type", length=20)
    private String requestType;
    @Column(name="issue_date")
    private LocalDate issueDate;

    public String getRlsNumber() { return this.rlsNumber; }
    public void setRlsNumber(String rlsNumber) { this.rlsNumber = rlsNumber; }
    public String getRequestType() { return this.requestType; }
    public void setRequestType(String requestType) { this.requestType = requestType; }
    public LocalDate getIssueDate() { return this.issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }

    private static String $default$category() {
        return "ROUTINE";
    }

    private static List<Sample> $default$samples() {
        return new ArrayList<Sample>();
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static SampleBatchBuilder builder() {
        return new SampleBatchBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getBatchCode() {
        return this.batchCode;
    }

    public String getCategory() {
        return this.category;
    }

    public Shift getShift() {
        return this.shift;
    }

    public LocalDate getSampleDate() {
        return this.sampleDate;
    }

    public Worker getSubmitter() {
        return this.submitter;
    }

    public List<Sample> getSamples() {
        return this.samples;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public String getCreatedBy() {
        return this.createdBy;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setBatchCode(String batchCode) {
        this.batchCode = batchCode;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setShift(Shift shift) {
        this.shift = shift;
    }

    public void setSampleDate(LocalDate sampleDate) {
        this.sampleDate = sampleDate;
    }

    public void setSubmitter(Worker submitter) {
        this.submitter = submitter;
    }

    public void setSamples(List<Sample> samples) {
        this.samples = samples;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public SampleBatch() {
        this.category = SampleBatch.$default$category();
        this.samples = SampleBatch.$default$samples();
        this.createdAt = SampleBatch.$default$createdAt();
    }

    public SampleBatch(Long id, String batchCode, String category, Shift shift, LocalDate sampleDate, Worker submitter, List<Sample> samples, LocalDateTime createdAt, String createdBy) {
        this.id = id;
        this.batchCode = batchCode;
        this.category = category;
        this.shift = shift;
        this.sampleDate = sampleDate;
        this.submitter = submitter;
        this.samples = samples;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    public static class SampleBatchBuilder {
        private Long id;
        private String batchCode;
        private boolean category$set;
        private String category$value;
        private Shift shift;
        private LocalDate sampleDate;
        private Worker submitter;
        private boolean samples$set;
        private List<Sample> samples$value;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;
        private String createdBy;

        SampleBatchBuilder() {
        }

        public SampleBatchBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public SampleBatchBuilder batchCode(String batchCode) {
            this.batchCode = batchCode;
            return this;
        }

        public SampleBatchBuilder category(String category) {
            this.category$value = category;
            this.category$set = true;
            return this;
        }

        public SampleBatchBuilder shift(Shift shift) {
            this.shift = shift;
            return this;
        }

        public SampleBatchBuilder sampleDate(LocalDate sampleDate) {
            this.sampleDate = sampleDate;
            return this;
        }

        public SampleBatchBuilder submitter(Worker submitter) {
            this.submitter = submitter;
            return this;
        }

        public SampleBatchBuilder samples(List<Sample> samples) {
            this.samples$value = samples;
            this.samples$set = true;
            return this;
        }

        public SampleBatchBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public SampleBatchBuilder createdBy(String createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public SampleBatch build() {
            String category$value = this.category$value;
            if (!this.category$set) {
                category$value = SampleBatch.$default$category();
            }
            List<Sample> samples$value = this.samples$value;
            if (!this.samples$set) {
                samples$value = SampleBatch.$default$samples();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = SampleBatch.$default$createdAt();
            }
            return new SampleBatch(this.id, this.batchCode, category$value, this.shift, this.sampleDate, this.submitter, samples$value, createdAt$value, this.createdBy);
        }

        public String toString() {
            return "SampleBatch.SampleBatchBuilder(id=" + this.id + ", batchCode=" + this.batchCode + ", category$value=" + this.category$value + ", shift=" + String.valueOf((Object)this.shift) + ", sampleDate=" + String.valueOf(this.sampleDate) + ", submitter=" + String.valueOf(this.submitter) + ", samples$value=" + String.valueOf(this.samples$value) + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ", createdBy=" + this.createdBy + ")";
        }
    }
}

