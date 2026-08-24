/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.persistence.Transient;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="lab_module_record", indexes={@Index(name="idx_lmr_slug_date", columnList="module_slug,shift_date"), @Index(name="idx_lmr_sample", columnList="sample_code"), @Index(name="idx_lmr_status", columnList="status")})
public class LabModuleRecord {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_module_record_seq")
    @SequenceGenerator(name="lab_module_record_seq", sequenceName="SEQ_LAB_MODULE_RECORD", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(name="module_slug", nullable=false, length=80)
    private String moduleSlug;
    @Column(name="sample_code", length=40)
    private String sampleCode;
    @Column(name="sample_source", length=200)
    private String sampleSource;
    @Column(name="sampled_at")
    private LocalDateTime sampledAt;
    @Column(name="sampled_by", length=80)
    private String sampledBy;
    @Column(name="received_at")
    private LocalDateTime receivedAt;
    @NotNull
    @Column(name="shift_date", nullable=false)
    private LocalDate shiftDate;
    @Column(length=10)
    private String shift;
    @Column(length=50)
    private String plant;
    @Column(length=50)
    private String train;
    @Column(name="sub_unit", length=80)
    private String subUnit;
    @Column(name="test_method", length=60)
    private String testMethod;
    @Column(name="method_reference", length=100)
    private String methodReference;
    @Column(name="parameter_name", length=120)
    private String parameterName;
    @Column(name="value_min")
    private Double valueMin;
    @Column(name="value_max")
    private Double valueMax;
    @Column(name="value_actual")
    private Double valueActual;
    @Column(name="value_unit", length=30)
    private String valueUnit;
    @Column(name="measurement_uncertainty")
    private Double measurementUncertainty;
    @Column(length=1000)
    private String notes;
    @Column(length=80)
    private String analyst;
    @Column(name="analyzed_at")
    private LocalDateTime analyzedAt;
    @Column(length=80)
    private String reviewer;
    @Column(name="reviewed_at")
    private LocalDateTime reviewedAt;
    @Column(name="approved_by", length=80)
    private String approvedBy;
    @Column(name="approved_at")
    private LocalDateTime approvedAt;
    @Enumerated(value=EnumType.STRING)
    @Column(nullable=false, length=20)
    private Status status;
    @Column(name="rejection_reason", length=500)
    private String rejectionReason;
    @Column(name="created_at")
    private LocalDateTime createdAt;
    @Column(name="created_by", length=80)
    private String createdBy;

    @Transient
    public boolean isOutOfSpec() {
        if (this.valueActual == null) {
            return false;
        }
        if (this.valueMin != null && this.valueActual < this.valueMin) {
            return true;
        }
        return this.valueMax != null && this.valueActual > this.valueMax;
    }

    @Transient
    public String getSpecText() {
        if (this.valueMin != null && this.valueMax != null) {
            return this.valueMin + " \u2013 " + this.valueMax;
        }
        if (this.valueMin != null) {
            return "\u2265 " + this.valueMin;
        }
        if (this.valueMax != null) {
            return "\u2264 " + this.valueMax;
        }
        return "\u2014";
    }

    @Transient
    public String getStatusBadgeClass() {
        if (this.status == null) {
            return "bg-secondary";
        }
        switch (this.status) {
            case DRAFT:    return "bg-secondary";
            case ANALYZED: return "bg-info text-dark";
            case REVIEWED: return "bg-primary";
            case APPROVED: return "bg-success";
            case REPORTED: return "bg-dark";
            case REJECTED: return "bg-danger";
            default:       return "bg-secondary";
        }
    }

    private static Status $default$status() {
        return Status.DRAFT;
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static LabModuleRecordBuilder builder() {
        return new LabModuleRecordBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getModuleSlug() {
        return this.moduleSlug;
    }

    public String getSampleCode() {
        return this.sampleCode;
    }

    public String getSampleSource() {
        return this.sampleSource;
    }

    public LocalDateTime getSampledAt() {
        return this.sampledAt;
    }

    public String getSampledBy() {
        return this.sampledBy;
    }

    public LocalDateTime getReceivedAt() {
        return this.receivedAt;
    }

    public LocalDate getShiftDate() {
        return this.shiftDate;
    }

    public String getShift() {
        return this.shift;
    }

    public String getPlant() {
        return this.plant;
    }

    public String getTrain() {
        return this.train;
    }

    public String getSubUnit() {
        return this.subUnit;
    }

    public String getTestMethod() {
        return this.testMethod;
    }

    public String getMethodReference() {
        return this.methodReference;
    }

    public String getParameterName() {
        return this.parameterName;
    }

    public Double getValueMin() {
        return this.valueMin;
    }

    public Double getValueMax() {
        return this.valueMax;
    }

    public Double getValueActual() {
        return this.valueActual;
    }

    public String getValueUnit() {
        return this.valueUnit;
    }

    public Double getMeasurementUncertainty() {
        return this.measurementUncertainty;
    }

    public String getNotes() {
        return this.notes;
    }

    public String getAnalyst() {
        return this.analyst;
    }

    public LocalDateTime getAnalyzedAt() {
        return this.analyzedAt;
    }

    public String getReviewer() {
        return this.reviewer;
    }

    public LocalDateTime getReviewedAt() {
        return this.reviewedAt;
    }

    public String getApprovedBy() {
        return this.approvedBy;
    }

    public LocalDateTime getApprovedAt() {
        return this.approvedAt;
    }

    public Status getStatus() {
        return this.status;
    }

    public String getRejectionReason() {
        return this.rejectionReason;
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

    public void setModuleSlug(String moduleSlug) {
        this.moduleSlug = moduleSlug;
    }

    public void setSampleCode(String sampleCode) {
        this.sampleCode = sampleCode;
    }

    public void setSampleSource(String sampleSource) {
        this.sampleSource = sampleSource;
    }

    public void setSampledAt(LocalDateTime sampledAt) {
        this.sampledAt = sampledAt;
    }

    public void setSampledBy(String sampledBy) {
        this.sampledBy = sampledBy;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public void setShiftDate(LocalDate shiftDate) {
        this.shiftDate = shiftDate;
    }

    public void setShift(String shift) {
        this.shift = shift;
    }

    public void setPlant(String plant) {
        this.plant = plant;
    }

    public void setTrain(String train) {
        this.train = train;
    }

    public void setSubUnit(String subUnit) {
        this.subUnit = subUnit;
    }

    public void setTestMethod(String testMethod) {
        this.testMethod = testMethod;
    }

    public void setMethodReference(String methodReference) {
        this.methodReference = methodReference;
    }

    public void setParameterName(String parameterName) {
        this.parameterName = parameterName;
    }

    public void setValueMin(Double valueMin) {
        this.valueMin = valueMin;
    }

    public void setValueMax(Double valueMax) {
        this.valueMax = valueMax;
    }

    public void setValueActual(Double valueActual) {
        this.valueActual = valueActual;
    }

    public void setValueUnit(String valueUnit) {
        this.valueUnit = valueUnit;
    }

    public void setMeasurementUncertainty(Double measurementUncertainty) {
        this.measurementUncertainty = measurementUncertainty;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setAnalyst(String analyst) {
        this.analyst = analyst;
    }

    public void setAnalyzedAt(LocalDateTime analyzedAt) {
        this.analyzedAt = analyzedAt;
    }

    public void setReviewer(String reviewer) {
        this.reviewer = reviewer;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public void setApprovedBy(String approvedBy) {
        this.approvedBy = approvedBy;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void setRejectionReason(String rejectionReason) {
        this.rejectionReason = rejectionReason;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public LabModuleRecord() {
        this.status = LabModuleRecord.$default$status();
        this.createdAt = LabModuleRecord.$default$createdAt();
    }

    public LabModuleRecord(Long id, String moduleSlug, String sampleCode, String sampleSource, LocalDateTime sampledAt, String sampledBy, LocalDateTime receivedAt, LocalDate shiftDate, String shift, String plant, String train, String subUnit, String testMethod, String methodReference, String parameterName, Double valueMin, Double valueMax, Double valueActual, String valueUnit, Double measurementUncertainty, String notes, String analyst, LocalDateTime analyzedAt, String reviewer, LocalDateTime reviewedAt, String approvedBy, LocalDateTime approvedAt, Status status, String rejectionReason, LocalDateTime createdAt, String createdBy) {
        this.id = id;
        this.moduleSlug = moduleSlug;
        this.sampleCode = sampleCode;
        this.sampleSource = sampleSource;
        this.sampledAt = sampledAt;
        this.sampledBy = sampledBy;
        this.receivedAt = receivedAt;
        this.shiftDate = shiftDate;
        this.shift = shift;
        this.plant = plant;
        this.train = train;
        this.subUnit = subUnit;
        this.testMethod = testMethod;
        this.methodReference = methodReference;
        this.parameterName = parameterName;
        this.valueMin = valueMin;
        this.valueMax = valueMax;
        this.valueActual = valueActual;
        this.valueUnit = valueUnit;
        this.measurementUncertainty = measurementUncertainty;
        this.notes = notes;
        this.analyst = analyst;
        this.analyzedAt = analyzedAt;
        this.reviewer = reviewer;
        this.reviewedAt = reviewedAt;
        this.approvedBy = approvedBy;
        this.approvedAt = approvedAt;
        this.status = status;
        this.rejectionReason = rejectionReason;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    public static enum Status {
        DRAFT,
        ANALYZED,
        REVIEWED,
        APPROVED,
        REPORTED,
        REJECTED;

    }

    public static class LabModuleRecordBuilder {
        private Long id;
        private String moduleSlug;
        private String sampleCode;
        private String sampleSource;
        private LocalDateTime sampledAt;
        private String sampledBy;
        private LocalDateTime receivedAt;
        private LocalDate shiftDate;
        private String shift;
        private String plant;
        private String train;
        private String subUnit;
        private String testMethod;
        private String methodReference;
        private String parameterName;
        private Double valueMin;
        private Double valueMax;
        private Double valueActual;
        private String valueUnit;
        private Double measurementUncertainty;
        private String notes;
        private String analyst;
        private LocalDateTime analyzedAt;
        private String reviewer;
        private LocalDateTime reviewedAt;
        private String approvedBy;
        private LocalDateTime approvedAt;
        private boolean status$set;
        private Status status$value;
        private String rejectionReason;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;
        private String createdBy;

        LabModuleRecordBuilder() {
        }

        public LabModuleRecordBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public LabModuleRecordBuilder moduleSlug(String moduleSlug) {
            this.moduleSlug = moduleSlug;
            return this;
        }

        public LabModuleRecordBuilder sampleCode(String sampleCode) {
            this.sampleCode = sampleCode;
            return this;
        }

        public LabModuleRecordBuilder sampleSource(String sampleSource) {
            this.sampleSource = sampleSource;
            return this;
        }

        public LabModuleRecordBuilder sampledAt(LocalDateTime sampledAt) {
            this.sampledAt = sampledAt;
            return this;
        }

        public LabModuleRecordBuilder sampledBy(String sampledBy) {
            this.sampledBy = sampledBy;
            return this;
        }

        public LabModuleRecordBuilder receivedAt(LocalDateTime receivedAt) {
            this.receivedAt = receivedAt;
            return this;
        }

        public LabModuleRecordBuilder shiftDate(LocalDate shiftDate) {
            this.shiftDate = shiftDate;
            return this;
        }

        public LabModuleRecordBuilder shift(String shift) {
            this.shift = shift;
            return this;
        }

        public LabModuleRecordBuilder plant(String plant) {
            this.plant = plant;
            return this;
        }

        public LabModuleRecordBuilder train(String train) {
            this.train = train;
            return this;
        }

        public LabModuleRecordBuilder subUnit(String subUnit) {
            this.subUnit = subUnit;
            return this;
        }

        public LabModuleRecordBuilder testMethod(String testMethod) {
            this.testMethod = testMethod;
            return this;
        }

        public LabModuleRecordBuilder methodReference(String methodReference) {
            this.methodReference = methodReference;
            return this;
        }

        public LabModuleRecordBuilder parameterName(String parameterName) {
            this.parameterName = parameterName;
            return this;
        }

        public LabModuleRecordBuilder valueMin(Double valueMin) {
            this.valueMin = valueMin;
            return this;
        }

        public LabModuleRecordBuilder valueMax(Double valueMax) {
            this.valueMax = valueMax;
            return this;
        }

        public LabModuleRecordBuilder valueActual(Double valueActual) {
            this.valueActual = valueActual;
            return this;
        }

        public LabModuleRecordBuilder valueUnit(String valueUnit) {
            this.valueUnit = valueUnit;
            return this;
        }

        public LabModuleRecordBuilder measurementUncertainty(Double measurementUncertainty) {
            this.measurementUncertainty = measurementUncertainty;
            return this;
        }

        public LabModuleRecordBuilder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public LabModuleRecordBuilder analyst(String analyst) {
            this.analyst = analyst;
            return this;
        }

        public LabModuleRecordBuilder analyzedAt(LocalDateTime analyzedAt) {
            this.analyzedAt = analyzedAt;
            return this;
        }

        public LabModuleRecordBuilder reviewer(String reviewer) {
            this.reviewer = reviewer;
            return this;
        }

        public LabModuleRecordBuilder reviewedAt(LocalDateTime reviewedAt) {
            this.reviewedAt = reviewedAt;
            return this;
        }

        public LabModuleRecordBuilder approvedBy(String approvedBy) {
            this.approvedBy = approvedBy;
            return this;
        }

        public LabModuleRecordBuilder approvedAt(LocalDateTime approvedAt) {
            this.approvedAt = approvedAt;
            return this;
        }

        public LabModuleRecordBuilder status(Status status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public LabModuleRecordBuilder rejectionReason(String rejectionReason) {
            this.rejectionReason = rejectionReason;
            return this;
        }

        public LabModuleRecordBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public LabModuleRecordBuilder createdBy(String createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public LabModuleRecord build() {
            Status status$value = this.status$value;
            if (!this.status$set) {
                status$value = LabModuleRecord.$default$status();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = LabModuleRecord.$default$createdAt();
            }
            return new LabModuleRecord(this.id, this.moduleSlug, this.sampleCode, this.sampleSource, this.sampledAt, this.sampledBy, this.receivedAt, this.shiftDate, this.shift, this.plant, this.train, this.subUnit, this.testMethod, this.methodReference, this.parameterName, this.valueMin, this.valueMax, this.valueActual, this.valueUnit, this.measurementUncertainty, this.notes, this.analyst, this.analyzedAt, this.reviewer, this.reviewedAt, this.approvedBy, this.approvedAt, status$value, this.rejectionReason, createdAt$value, this.createdBy);
        }

        public String toString() {
            return "LabModuleRecord.LabModuleRecordBuilder(id=" + this.id + ", moduleSlug=" + this.moduleSlug + ", sampleCode=" + this.sampleCode + ", sampleSource=" + this.sampleSource + ", sampledAt=" + String.valueOf(this.sampledAt) + ", sampledBy=" + this.sampledBy + ", receivedAt=" + String.valueOf(this.receivedAt) + ", shiftDate=" + String.valueOf(this.shiftDate) + ", shift=" + this.shift + ", plant=" + this.plant + ", train=" + this.train + ", subUnit=" + this.subUnit + ", testMethod=" + this.testMethod + ", methodReference=" + this.methodReference + ", parameterName=" + this.parameterName + ", valueMin=" + this.valueMin + ", valueMax=" + this.valueMax + ", valueActual=" + this.valueActual + ", valueUnit=" + this.valueUnit + ", measurementUncertainty=" + this.measurementUncertainty + ", notes=" + this.notes + ", analyst=" + this.analyst + ", analyzedAt=" + String.valueOf(this.analyzedAt) + ", reviewer=" + this.reviewer + ", reviewedAt=" + String.valueOf(this.reviewedAt) + ", approvedBy=" + this.approvedBy + ", approvedAt=" + String.valueOf(this.approvedAt) + ", status$value=" + String.valueOf((Object)this.status$value) + ", rejectionReason=" + this.rejectionReason + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ", createdBy=" + this.createdBy + ")";
        }
    }
}

