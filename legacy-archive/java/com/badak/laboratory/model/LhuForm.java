/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.LhuDetail;
import com.badak.laboratory.model.User;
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
import javax.persistence.PreUpdate;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="lhu_forms")
public class LhuForm {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lhu_forms_seq")
    @SequenceGenerator(name="lhu_forms_seq", sequenceName="SEQ_LHU_FORMS", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(name="form_number", unique=true, nullable=false, length=50)
    private String formNumber;
    @Column(name="form_date", nullable=false)
    private LocalDate formDate;
    @Column(name="sample_code", nullable=false, length=50)
    private String sampleCode;
    @Column(name="sample_name", nullable=false, length=200)
    private String sampleName;
    @Column(name="sample_type", length=100)
    private String sampleType;
    @Column(name="sample_source", length=200)
    private String sampleSource;
    @Column(name="sampling_date")
    private LocalDate samplingDate;
    @Column(name="sampling_point", length=100)
    private String samplingPoint;
    @Column(name="sampled_by", length=100)
    private String sampledBy;
    @Column(name="received_date")
    private LocalDate receivedDate;
    @Column(name="analysis_start_date")
    private LocalDate analysisStartDate;
    @Column(name="analysis_end_date")
    private LocalDate analysisEndDate;
    @Column(name="test_method", length=200)
    private String testMethod;
    @Column(name="test_standard", length=200)
    private String testStandard;
    @Column(name="equipment_used", length=200)
    private String equipmentUsed;
    @Column(name="environmental_condition", length=200)
    private String environmentalCondition;
    @Enumerated(value=EnumType.STRING)
    @Column(nullable=false, length=20)
    private FormStatus status;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="analyst_id")
    private User analyst;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="reviewer_id")
    private User reviewer;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="approver_id")
    private User approver;
    @Column(name="analyst_sign_date")
    private LocalDateTime analystSignDate;
    @Column(name="reviewer_sign_date")
    private LocalDateTime reviewerSignDate;
    @Column(name="approver_sign_date")
    private LocalDateTime approverSignDate;
    @Column(name="conclusion", length=500)
    private String conclusion;
    @Column(name="notes", length=1000)
    private String notes;
    @OneToMany(mappedBy="lhuForm", cascade={CascadeType.ALL}, orphanRemoval=true)
    private List<LhuDetail> details;
    @Column(name="created_at")
    private LocalDateTime createdAt;
    @Column(name="updated_at")
    private LocalDateTime updatedAt;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    private static LocalDate $default$formDate() {
        return LocalDate.now();
    }

    private static FormStatus $default$status() {
        return FormStatus.DRAFT;
    }

    private static List<LhuDetail> $default$details() {
        return new ArrayList<LhuDetail>();
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static LhuFormBuilder builder() {
        return new LhuFormBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getFormNumber() {
        return this.formNumber;
    }

    public LocalDate getFormDate() {
        return this.formDate;
    }

    public String getSampleCode() {
        return this.sampleCode;
    }

    public String getSampleName() {
        return this.sampleName;
    }

    public String getSampleType() {
        return this.sampleType;
    }

    public String getSampleSource() {
        return this.sampleSource;
    }

    public LocalDate getSamplingDate() {
        return this.samplingDate;
    }

    public String getSamplingPoint() {
        return this.samplingPoint;
    }

    public String getSampledBy() {
        return this.sampledBy;
    }

    public LocalDate getReceivedDate() {
        return this.receivedDate;
    }

    public LocalDate getAnalysisStartDate() {
        return this.analysisStartDate;
    }

    public LocalDate getAnalysisEndDate() {
        return this.analysisEndDate;
    }

    public String getTestMethod() {
        return this.testMethod;
    }

    public String getTestStandard() {
        return this.testStandard;
    }

    public String getEquipmentUsed() {
        return this.equipmentUsed;
    }

    public String getEnvironmentalCondition() {
        return this.environmentalCondition;
    }

    public FormStatus getStatus() {
        return this.status;
    }

    public User getAnalyst() {
        return this.analyst;
    }

    public User getReviewer() {
        return this.reviewer;
    }

    public User getApprover() {
        return this.approver;
    }

    public LocalDateTime getAnalystSignDate() {
        return this.analystSignDate;
    }

    public LocalDateTime getReviewerSignDate() {
        return this.reviewerSignDate;
    }

    public LocalDateTime getApproverSignDate() {
        return this.approverSignDate;
    }

    public String getConclusion() {
        return this.conclusion;
    }

    public String getNotes() {
        return this.notes;
    }

    public List<LhuDetail> getDetails() {
        return this.details;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return this.updatedAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setFormNumber(String formNumber) {
        this.formNumber = formNumber;
    }

    public void setFormDate(LocalDate formDate) {
        this.formDate = formDate;
    }

    public void setSampleCode(String sampleCode) {
        this.sampleCode = sampleCode;
    }

    public void setSampleName(String sampleName) {
        this.sampleName = sampleName;
    }

    public void setSampleType(String sampleType) {
        this.sampleType = sampleType;
    }

    public void setSampleSource(String sampleSource) {
        this.sampleSource = sampleSource;
    }

    public void setSamplingDate(LocalDate samplingDate) {
        this.samplingDate = samplingDate;
    }

    public void setSamplingPoint(String samplingPoint) {
        this.samplingPoint = samplingPoint;
    }

    public void setSampledBy(String sampledBy) {
        this.sampledBy = sampledBy;
    }

    public void setReceivedDate(LocalDate receivedDate) {
        this.receivedDate = receivedDate;
    }

    public void setAnalysisStartDate(LocalDate analysisStartDate) {
        this.analysisStartDate = analysisStartDate;
    }

    public void setAnalysisEndDate(LocalDate analysisEndDate) {
        this.analysisEndDate = analysisEndDate;
    }

    public void setTestMethod(String testMethod) {
        this.testMethod = testMethod;
    }

    public void setTestStandard(String testStandard) {
        this.testStandard = testStandard;
    }

    public void setEquipmentUsed(String equipmentUsed) {
        this.equipmentUsed = equipmentUsed;
    }

    public void setEnvironmentalCondition(String environmentalCondition) {
        this.environmentalCondition = environmentalCondition;
    }

    public void setStatus(FormStatus status) {
        this.status = status;
    }

    public void setAnalyst(User analyst) {
        this.analyst = analyst;
    }

    public void setReviewer(User reviewer) {
        this.reviewer = reviewer;
    }

    public void setApprover(User approver) {
        this.approver = approver;
    }

    public void setAnalystSignDate(LocalDateTime analystSignDate) {
        this.analystSignDate = analystSignDate;
    }

    public void setReviewerSignDate(LocalDateTime reviewerSignDate) {
        this.reviewerSignDate = reviewerSignDate;
    }

    public void setApproverSignDate(LocalDateTime approverSignDate) {
        this.approverSignDate = approverSignDate;
    }

    public void setConclusion(String conclusion) {
        this.conclusion = conclusion;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setDetails(List<LhuDetail> details) {
        this.details = details;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public LhuForm() {
        this.formDate = LhuForm.$default$formDate();
        this.status = LhuForm.$default$status();
        this.details = LhuForm.$default$details();
        this.createdAt = LhuForm.$default$createdAt();
    }

    public LhuForm(Long id, String formNumber, LocalDate formDate, String sampleCode, String sampleName, String sampleType, String sampleSource, LocalDate samplingDate, String samplingPoint, String sampledBy, LocalDate receivedDate, LocalDate analysisStartDate, LocalDate analysisEndDate, String testMethod, String testStandard, String equipmentUsed, String environmentalCondition, FormStatus status, User analyst, User reviewer, User approver, LocalDateTime analystSignDate, LocalDateTime reviewerSignDate, LocalDateTime approverSignDate, String conclusion, String notes, List<LhuDetail> details, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.formNumber = formNumber;
        this.formDate = formDate;
        this.sampleCode = sampleCode;
        this.sampleName = sampleName;
        this.sampleType = sampleType;
        this.sampleSource = sampleSource;
        this.samplingDate = samplingDate;
        this.samplingPoint = samplingPoint;
        this.sampledBy = sampledBy;
        this.receivedDate = receivedDate;
        this.analysisStartDate = analysisStartDate;
        this.analysisEndDate = analysisEndDate;
        this.testMethod = testMethod;
        this.testStandard = testStandard;
        this.equipmentUsed = equipmentUsed;
        this.environmentalCondition = environmentalCondition;
        this.status = status;
        this.analyst = analyst;
        this.reviewer = reviewer;
        this.approver = approver;
        this.analystSignDate = analystSignDate;
        this.reviewerSignDate = reviewerSignDate;
        this.approverSignDate = approverSignDate;
        this.conclusion = conclusion;
        this.notes = notes;
        this.details = details;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static enum FormStatus {
        DRAFT,
        IN_PROGRESS,
        REVIEW,
        APPROVED,
        REJECTED,
        REVISED;

    }

    public static class LhuFormBuilder {
        private Long id;
        private String formNumber;
        private boolean formDate$set;
        private LocalDate formDate$value;
        private String sampleCode;
        private String sampleName;
        private String sampleType;
        private String sampleSource;
        private LocalDate samplingDate;
        private String samplingPoint;
        private String sampledBy;
        private LocalDate receivedDate;
        private LocalDate analysisStartDate;
        private LocalDate analysisEndDate;
        private String testMethod;
        private String testStandard;
        private String equipmentUsed;
        private String environmentalCondition;
        private boolean status$set;
        private FormStatus status$value;
        private User analyst;
        private User reviewer;
        private User approver;
        private LocalDateTime analystSignDate;
        private LocalDateTime reviewerSignDate;
        private LocalDateTime approverSignDate;
        private String conclusion;
        private String notes;
        private boolean details$set;
        private List<LhuDetail> details$value;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;
        private LocalDateTime updatedAt;

        LhuFormBuilder() {
        }

        public LhuFormBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public LhuFormBuilder formNumber(String formNumber) {
            this.formNumber = formNumber;
            return this;
        }

        public LhuFormBuilder formDate(LocalDate formDate) {
            this.formDate$value = formDate;
            this.formDate$set = true;
            return this;
        }

        public LhuFormBuilder sampleCode(String sampleCode) {
            this.sampleCode = sampleCode;
            return this;
        }

        public LhuFormBuilder sampleName(String sampleName) {
            this.sampleName = sampleName;
            return this;
        }

        public LhuFormBuilder sampleType(String sampleType) {
            this.sampleType = sampleType;
            return this;
        }

        public LhuFormBuilder sampleSource(String sampleSource) {
            this.sampleSource = sampleSource;
            return this;
        }

        public LhuFormBuilder samplingDate(LocalDate samplingDate) {
            this.samplingDate = samplingDate;
            return this;
        }

        public LhuFormBuilder samplingPoint(String samplingPoint) {
            this.samplingPoint = samplingPoint;
            return this;
        }

        public LhuFormBuilder sampledBy(String sampledBy) {
            this.sampledBy = sampledBy;
            return this;
        }

        public LhuFormBuilder receivedDate(LocalDate receivedDate) {
            this.receivedDate = receivedDate;
            return this;
        }

        public LhuFormBuilder analysisStartDate(LocalDate analysisStartDate) {
            this.analysisStartDate = analysisStartDate;
            return this;
        }

        public LhuFormBuilder analysisEndDate(LocalDate analysisEndDate) {
            this.analysisEndDate = analysisEndDate;
            return this;
        }

        public LhuFormBuilder testMethod(String testMethod) {
            this.testMethod = testMethod;
            return this;
        }

        public LhuFormBuilder testStandard(String testStandard) {
            this.testStandard = testStandard;
            return this;
        }

        public LhuFormBuilder equipmentUsed(String equipmentUsed) {
            this.equipmentUsed = equipmentUsed;
            return this;
        }

        public LhuFormBuilder environmentalCondition(String environmentalCondition) {
            this.environmentalCondition = environmentalCondition;
            return this;
        }

        public LhuFormBuilder status(FormStatus status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public LhuFormBuilder analyst(User analyst) {
            this.analyst = analyst;
            return this;
        }

        public LhuFormBuilder reviewer(User reviewer) {
            this.reviewer = reviewer;
            return this;
        }

        public LhuFormBuilder approver(User approver) {
            this.approver = approver;
            return this;
        }

        public LhuFormBuilder analystSignDate(LocalDateTime analystSignDate) {
            this.analystSignDate = analystSignDate;
            return this;
        }

        public LhuFormBuilder reviewerSignDate(LocalDateTime reviewerSignDate) {
            this.reviewerSignDate = reviewerSignDate;
            return this;
        }

        public LhuFormBuilder approverSignDate(LocalDateTime approverSignDate) {
            this.approverSignDate = approverSignDate;
            return this;
        }

        public LhuFormBuilder conclusion(String conclusion) {
            this.conclusion = conclusion;
            return this;
        }

        public LhuFormBuilder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public LhuFormBuilder details(List<LhuDetail> details) {
            this.details$value = details;
            this.details$set = true;
            return this;
        }

        public LhuFormBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public LhuFormBuilder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public LhuForm build() {
            LocalDate formDate$value = this.formDate$value;
            if (!this.formDate$set) {
                formDate$value = LhuForm.$default$formDate();
            }
            FormStatus status$value = this.status$value;
            if (!this.status$set) {
                status$value = LhuForm.$default$status();
            }
            List<LhuDetail> details$value = this.details$value;
            if (!this.details$set) {
                details$value = LhuForm.$default$details();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = LhuForm.$default$createdAt();
            }
            return new LhuForm(this.id, this.formNumber, formDate$value, this.sampleCode, this.sampleName, this.sampleType, this.sampleSource, this.samplingDate, this.samplingPoint, this.sampledBy, this.receivedDate, this.analysisStartDate, this.analysisEndDate, this.testMethod, this.testStandard, this.equipmentUsed, this.environmentalCondition, status$value, this.analyst, this.reviewer, this.approver, this.analystSignDate, this.reviewerSignDate, this.approverSignDate, this.conclusion, this.notes, details$value, createdAt$value, this.updatedAt);
        }

        public String toString() {
            return "LhuForm.LhuFormBuilder(id=" + this.id + ", formNumber=" + this.formNumber + ", formDate$value=" + String.valueOf(this.formDate$value) + ", sampleCode=" + this.sampleCode + ", sampleName=" + this.sampleName + ", sampleType=" + this.sampleType + ", sampleSource=" + this.sampleSource + ", samplingDate=" + String.valueOf(this.samplingDate) + ", samplingPoint=" + this.samplingPoint + ", sampledBy=" + this.sampledBy + ", receivedDate=" + String.valueOf(this.receivedDate) + ", analysisStartDate=" + String.valueOf(this.analysisStartDate) + ", analysisEndDate=" + String.valueOf(this.analysisEndDate) + ", testMethod=" + this.testMethod + ", testStandard=" + this.testStandard + ", equipmentUsed=" + this.equipmentUsed + ", environmentalCondition=" + this.environmentalCondition + ", status$value=" + String.valueOf((Object)this.status$value) + ", analyst=" + String.valueOf(this.analyst) + ", reviewer=" + String.valueOf(this.reviewer) + ", approver=" + String.valueOf(this.approver) + ", analystSignDate=" + String.valueOf(this.analystSignDate) + ", reviewerSignDate=" + String.valueOf(this.reviewerSignDate) + ", approverSignDate=" + String.valueOf(this.approverSignDate) + ", conclusion=" + this.conclusion + ", notes=" + this.notes + ", details$value=" + String.valueOf(this.details$value) + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ", updatedAt=" + String.valueOf(this.updatedAt) + ")";
        }
    }
}

