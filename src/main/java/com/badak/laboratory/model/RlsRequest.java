/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.RlsParameter;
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
@Table(name="rls_requests")
public class RlsRequest {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="rls_requests_seq")
    @SequenceGenerator(name="rls_requests_seq", sequenceName="SEQ_RLS_REQUESTS", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(name="request_code", unique=true, nullable=false, length=50)
    private String requestCode;
    @Column(name="request_date", nullable=false)
    private LocalDate requestDate;
    @Column(name="type_of_sample", nullable=false, length=100)
    private String typeOfSample;
    @Column(name="amount_of_sample", length=50)
    private String amountOfSample;
    @Enumerated(value=EnumType.STRING)
    @Column(name="sample_source_type", length=20)
    private SampleSourceType sampleSourceType;
    @Column(name="sample_source_detail", length=100)
    private String sampleSourceDetail;
    @Column(name="taken_by", length=100)
    private String takenBy;
    @Column(name="sampling_date_time")
    private LocalDateTime samplingDateTime;
    @Column(name="parameter", length=500)
    private String parameter;
    @Enumerated(value=EnumType.STRING)
    @Column(name="priority", nullable=false, length=20)
    private Priority priority;
    @Column(name="contact_person", length=100)
    private String contactPerson;
    @Column(name="contact_phone_email", length=100)
    private String contactPhoneEmail;
    @Column(name="attachment_path", length=255)
    private String attachmentPath;
    @Column(name="file_description", length=255)
    private String fileDescription;
    @Enumerated(value=EnumType.STRING)
    @Column(name="status", nullable=false, length=30)
    private RlsStatus status;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="manager_approver_id")
    private User managerApprover;
    @Column(name="manager_approve_date")
    private LocalDateTime managerApproveDate;
    @Column(name="manager_notes", length=500)
    private String managerNotes;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="lab_approver_id")
    private User labApprover;
    @Column(name="lab_approve_date")
    private LocalDateTime labApproveDate;
    @Column(name="lab_notes", length=500)
    private String labNotes;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="analyst_id")
    private User analyst;
    @Column(name="analyst_notes", length=500)
    private String analystNotes;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="validator_id")
    private User validator;
    @Column(name="validation_date")
    private LocalDateTime validationDate;
    @Column(name="validation_notes", length=500)
    private String validationNotes;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="verifier_id")
    private User verifier;
    @Column(name="verification_date")
    private LocalDateTime verificationDate;
    @Column(name="verification_notes", length=500)
    private String verificationNotes;
    @Column(name="completed_date")
    private LocalDateTime completedDate;
    @Column(name="conclusion", length=1000)
    private String conclusion;
    @OneToMany(mappedBy="rlsRequest", cascade={CascadeType.ALL}, orphanRemoval=true)
    private List<RlsParameter> parameters;
    @Column(name="created_at")
    private LocalDateTime createdAt;
    @Column(name="updated_at")
    private LocalDateTime updatedAt;

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    private static LocalDate $default$requestDate() {
        return LocalDate.now();
    }

    private static Priority $default$priority() {
        return Priority.NORMAL;
    }

    private static RlsStatus $default$status() {
        return RlsStatus.NEW;
    }

    private static List<RlsParameter> $default$parameters() {
        return new ArrayList<RlsParameter>();
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static RlsRequestBuilder builder() {
        return new RlsRequestBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getRequestCode() {
        return this.requestCode;
    }

    public LocalDate getRequestDate() {
        return this.requestDate;
    }

    public String getTypeOfSample() {
        return this.typeOfSample;
    }

    public String getAmountOfSample() {
        return this.amountOfSample;
    }

    public SampleSourceType getSampleSourceType() {
        return this.sampleSourceType;
    }

    public String getSampleSourceDetail() {
        return this.sampleSourceDetail;
    }

    public String getTakenBy() {
        return this.takenBy;
    }

    public LocalDateTime getSamplingDateTime() {
        return this.samplingDateTime;
    }

    public String getParameter() {
        return this.parameter;
    }

    public Priority getPriority() {
        return this.priority;
    }

    public String getContactPerson() {
        return this.contactPerson;
    }

    public String getContactPhoneEmail() {
        return this.contactPhoneEmail;
    }

    public String getAttachmentPath() {
        return this.attachmentPath;
    }

    public String getFileDescription() {
        return this.fileDescription;
    }

    public RlsStatus getStatus() {
        return this.status;
    }

    public User getManagerApprover() {
        return this.managerApprover;
    }

    public LocalDateTime getManagerApproveDate() {
        return this.managerApproveDate;
    }

    public String getManagerNotes() {
        return this.managerNotes;
    }

    public User getLabApprover() {
        return this.labApprover;
    }

    public LocalDateTime getLabApproveDate() {
        return this.labApproveDate;
    }

    public String getLabNotes() {
        return this.labNotes;
    }

    public User getAnalyst() {
        return this.analyst;
    }

    public String getAnalystNotes() {
        return this.analystNotes;
    }

    public User getValidator() {
        return this.validator;
    }

    public LocalDateTime getValidationDate() {
        return this.validationDate;
    }

    public String getValidationNotes() {
        return this.validationNotes;
    }

    public User getVerifier() {
        return this.verifier;
    }

    public LocalDateTime getVerificationDate() {
        return this.verificationDate;
    }

    public String getVerificationNotes() {
        return this.verificationNotes;
    }

    public LocalDateTime getCompletedDate() {
        return this.completedDate;
    }

    public String getConclusion() {
        return this.conclusion;
    }

    public List<RlsParameter> getParameters() {
        return this.parameters;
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

    public void setRequestCode(String requestCode) {
        this.requestCode = requestCode;
    }

    public void setRequestDate(LocalDate requestDate) {
        this.requestDate = requestDate;
    }

    public void setTypeOfSample(String typeOfSample) {
        this.typeOfSample = typeOfSample;
    }

    public void setAmountOfSample(String amountOfSample) {
        this.amountOfSample = amountOfSample;
    }

    public void setSampleSourceType(SampleSourceType sampleSourceType) {
        this.sampleSourceType = sampleSourceType;
    }

    public void setSampleSourceDetail(String sampleSourceDetail) {
        this.sampleSourceDetail = sampleSourceDetail;
    }

    public void setTakenBy(String takenBy) {
        this.takenBy = takenBy;
    }

    public void setSamplingDateTime(LocalDateTime samplingDateTime) {
        this.samplingDateTime = samplingDateTime;
    }

    public void setParameter(String parameter) {
        this.parameter = parameter;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
    }

    public void setContactPhoneEmail(String contactPhoneEmail) {
        this.contactPhoneEmail = contactPhoneEmail;
    }

    public void setAttachmentPath(String attachmentPath) {
        this.attachmentPath = attachmentPath;
    }

    public void setFileDescription(String fileDescription) {
        this.fileDescription = fileDescription;
    }

    public void setStatus(RlsStatus status) {
        this.status = status;
    }

    public void setManagerApprover(User managerApprover) {
        this.managerApprover = managerApprover;
    }

    public void setManagerApproveDate(LocalDateTime managerApproveDate) {
        this.managerApproveDate = managerApproveDate;
    }

    public void setManagerNotes(String managerNotes) {
        this.managerNotes = managerNotes;
    }

    public void setLabApprover(User labApprover) {
        this.labApprover = labApprover;
    }

    public void setLabApproveDate(LocalDateTime labApproveDate) {
        this.labApproveDate = labApproveDate;
    }

    public void setLabNotes(String labNotes) {
        this.labNotes = labNotes;
    }

    public void setAnalyst(User analyst) {
        this.analyst = analyst;
    }

    public void setAnalystNotes(String analystNotes) {
        this.analystNotes = analystNotes;
    }

    public void setValidator(User validator) {
        this.validator = validator;
    }

    public void setValidationDate(LocalDateTime validationDate) {
        this.validationDate = validationDate;
    }

    public void setValidationNotes(String validationNotes) {
        this.validationNotes = validationNotes;
    }

    public void setVerifier(User verifier) {
        this.verifier = verifier;
    }

    public void setVerificationDate(LocalDateTime verificationDate) {
        this.verificationDate = verificationDate;
    }

    public void setVerificationNotes(String verificationNotes) {
        this.verificationNotes = verificationNotes;
    }

    public void setCompletedDate(LocalDateTime completedDate) {
        this.completedDate = completedDate;
    }

    public void setConclusion(String conclusion) {
        this.conclusion = conclusion;
    }

    public void setParameters(List<RlsParameter> parameters) {
        this.parameters = parameters;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public RlsRequest() {
        this.requestDate = RlsRequest.$default$requestDate();
        this.priority = RlsRequest.$default$priority();
        this.status = RlsRequest.$default$status();
        this.parameters = RlsRequest.$default$parameters();
        this.createdAt = RlsRequest.$default$createdAt();
    }

    public RlsRequest(Long id, String requestCode, LocalDate requestDate, String typeOfSample, String amountOfSample, SampleSourceType sampleSourceType, String sampleSourceDetail, String takenBy, LocalDateTime samplingDateTime, String parameter, Priority priority, String contactPerson, String contactPhoneEmail, String attachmentPath, String fileDescription, RlsStatus status, User managerApprover, LocalDateTime managerApproveDate, String managerNotes, User labApprover, LocalDateTime labApproveDate, String labNotes, User analyst, String analystNotes, User validator, LocalDateTime validationDate, String validationNotes, User verifier, LocalDateTime verificationDate, String verificationNotes, LocalDateTime completedDate, String conclusion, List<RlsParameter> parameters, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.requestCode = requestCode;
        this.requestDate = requestDate;
        this.typeOfSample = typeOfSample;
        this.amountOfSample = amountOfSample;
        this.sampleSourceType = sampleSourceType;
        this.sampleSourceDetail = sampleSourceDetail;
        this.takenBy = takenBy;
        this.samplingDateTime = samplingDateTime;
        this.parameter = parameter;
        this.priority = priority;
        this.contactPerson = contactPerson;
        this.contactPhoneEmail = contactPhoneEmail;
        this.attachmentPath = attachmentPath;
        this.fileDescription = fileDescription;
        this.status = status;
        this.managerApprover = managerApprover;
        this.managerApproveDate = managerApproveDate;
        this.managerNotes = managerNotes;
        this.labApprover = labApprover;
        this.labApproveDate = labApproveDate;
        this.labNotes = labNotes;
        this.analyst = analyst;
        this.analystNotes = analystNotes;
        this.validator = validator;
        this.validationDate = validationDate;
        this.validationNotes = validationNotes;
        this.verifier = verifier;
        this.verificationDate = verificationDate;
        this.verificationNotes = verificationNotes;
        this.completedDate = completedDate;
        this.conclusion = conclusion;
        this.parameters = parameters;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static enum Priority {
        VERY_URGENT,
        HIGH,
        NORMAL,
        LOW;

    }

    public static enum RlsStatus {
        NEW,
        TO_BE_APPROVED_MANAGER,
        TO_BE_APPROVED_LAB,
        APPROVED,
        REJECTED,
        DELIVER_SAMPLE,
        SAMPLE_RECEIVE,
        IN_PROGRESS_ANALYSIS,
        VALIDATION_PROCESS,
        VERIFICATION,
        COMPLETED;

    }

    public static class RlsRequestBuilder {
        private Long id;
        private String requestCode;
        private boolean requestDate$set;
        private LocalDate requestDate$value;
        private String typeOfSample;
        private String amountOfSample;
        private SampleSourceType sampleSourceType;
        private String sampleSourceDetail;
        private String takenBy;
        private LocalDateTime samplingDateTime;
        private String parameter;
        private boolean priority$set;
        private Priority priority$value;
        private String contactPerson;
        private String contactPhoneEmail;
        private String attachmentPath;
        private String fileDescription;
        private boolean status$set;
        private RlsStatus status$value;
        private User managerApprover;
        private LocalDateTime managerApproveDate;
        private String managerNotes;
        private User labApprover;
        private LocalDateTime labApproveDate;
        private String labNotes;
        private User analyst;
        private String analystNotes;
        private User validator;
        private LocalDateTime validationDate;
        private String validationNotes;
        private User verifier;
        private LocalDateTime verificationDate;
        private String verificationNotes;
        private LocalDateTime completedDate;
        private String conclusion;
        private boolean parameters$set;
        private List<RlsParameter> parameters$value;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;
        private LocalDateTime updatedAt;

        RlsRequestBuilder() {
        }

        public RlsRequestBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public RlsRequestBuilder requestCode(String requestCode) {
            this.requestCode = requestCode;
            return this;
        }

        public RlsRequestBuilder requestDate(LocalDate requestDate) {
            this.requestDate$value = requestDate;
            this.requestDate$set = true;
            return this;
        }

        public RlsRequestBuilder typeOfSample(String typeOfSample) {
            this.typeOfSample = typeOfSample;
            return this;
        }

        public RlsRequestBuilder amountOfSample(String amountOfSample) {
            this.amountOfSample = amountOfSample;
            return this;
        }

        public RlsRequestBuilder sampleSourceType(SampleSourceType sampleSourceType) {
            this.sampleSourceType = sampleSourceType;
            return this;
        }

        public RlsRequestBuilder sampleSourceDetail(String sampleSourceDetail) {
            this.sampleSourceDetail = sampleSourceDetail;
            return this;
        }

        public RlsRequestBuilder takenBy(String takenBy) {
            this.takenBy = takenBy;
            return this;
        }

        public RlsRequestBuilder samplingDateTime(LocalDateTime samplingDateTime) {
            this.samplingDateTime = samplingDateTime;
            return this;
        }

        public RlsRequestBuilder parameter(String parameter) {
            this.parameter = parameter;
            return this;
        }

        public RlsRequestBuilder priority(Priority priority) {
            this.priority$value = priority;
            this.priority$set = true;
            return this;
        }

        public RlsRequestBuilder contactPerson(String contactPerson) {
            this.contactPerson = contactPerson;
            return this;
        }

        public RlsRequestBuilder contactPhoneEmail(String contactPhoneEmail) {
            this.contactPhoneEmail = contactPhoneEmail;
            return this;
        }

        public RlsRequestBuilder attachmentPath(String attachmentPath) {
            this.attachmentPath = attachmentPath;
            return this;
        }

        public RlsRequestBuilder fileDescription(String fileDescription) {
            this.fileDescription = fileDescription;
            return this;
        }

        public RlsRequestBuilder status(RlsStatus status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public RlsRequestBuilder managerApprover(User managerApprover) {
            this.managerApprover = managerApprover;
            return this;
        }

        public RlsRequestBuilder managerApproveDate(LocalDateTime managerApproveDate) {
            this.managerApproveDate = managerApproveDate;
            return this;
        }

        public RlsRequestBuilder managerNotes(String managerNotes) {
            this.managerNotes = managerNotes;
            return this;
        }

        public RlsRequestBuilder labApprover(User labApprover) {
            this.labApprover = labApprover;
            return this;
        }

        public RlsRequestBuilder labApproveDate(LocalDateTime labApproveDate) {
            this.labApproveDate = labApproveDate;
            return this;
        }

        public RlsRequestBuilder labNotes(String labNotes) {
            this.labNotes = labNotes;
            return this;
        }

        public RlsRequestBuilder analyst(User analyst) {
            this.analyst = analyst;
            return this;
        }

        public RlsRequestBuilder analystNotes(String analystNotes) {
            this.analystNotes = analystNotes;
            return this;
        }

        public RlsRequestBuilder validator(User validator) {
            this.validator = validator;
            return this;
        }

        public RlsRequestBuilder validationDate(LocalDateTime validationDate) {
            this.validationDate = validationDate;
            return this;
        }

        public RlsRequestBuilder validationNotes(String validationNotes) {
            this.validationNotes = validationNotes;
            return this;
        }

        public RlsRequestBuilder verifier(User verifier) {
            this.verifier = verifier;
            return this;
        }

        public RlsRequestBuilder verificationDate(LocalDateTime verificationDate) {
            this.verificationDate = verificationDate;
            return this;
        }

        public RlsRequestBuilder verificationNotes(String verificationNotes) {
            this.verificationNotes = verificationNotes;
            return this;
        }

        public RlsRequestBuilder completedDate(LocalDateTime completedDate) {
            this.completedDate = completedDate;
            return this;
        }

        public RlsRequestBuilder conclusion(String conclusion) {
            this.conclusion = conclusion;
            return this;
        }

        public RlsRequestBuilder parameters(List<RlsParameter> parameters) {
            this.parameters$value = parameters;
            this.parameters$set = true;
            return this;
        }

        public RlsRequestBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public RlsRequestBuilder updatedAt(LocalDateTime updatedAt) {
            this.updatedAt = updatedAt;
            return this;
        }

        public RlsRequest build() {
            LocalDate requestDate$value = this.requestDate$value;
            if (!this.requestDate$set) {
                requestDate$value = RlsRequest.$default$requestDate();
            }
            Priority priority$value = this.priority$value;
            if (!this.priority$set) {
                priority$value = RlsRequest.$default$priority();
            }
            RlsStatus status$value = this.status$value;
            if (!this.status$set) {
                status$value = RlsRequest.$default$status();
            }
            List<RlsParameter> parameters$value = this.parameters$value;
            if (!this.parameters$set) {
                parameters$value = RlsRequest.$default$parameters();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = RlsRequest.$default$createdAt();
            }
            return new RlsRequest(this.id, this.requestCode, requestDate$value, this.typeOfSample, this.amountOfSample, this.sampleSourceType, this.sampleSourceDetail, this.takenBy, this.samplingDateTime, this.parameter, priority$value, this.contactPerson, this.contactPhoneEmail, this.attachmentPath, this.fileDescription, status$value, this.managerApprover, this.managerApproveDate, this.managerNotes, this.labApprover, this.labApproveDate, this.labNotes, this.analyst, this.analystNotes, this.validator, this.validationDate, this.validationNotes, this.verifier, this.verificationDate, this.verificationNotes, this.completedDate, this.conclusion, parameters$value, createdAt$value, this.updatedAt);
        }

        public String toString() {
            return "RlsRequest.RlsRequestBuilder(id=" + this.id + ", requestCode=" + this.requestCode + ", requestDate$value=" + String.valueOf(this.requestDate$value) + ", typeOfSample=" + this.typeOfSample + ", amountOfSample=" + this.amountOfSample + ", sampleSourceType=" + String.valueOf((Object)this.sampleSourceType) + ", sampleSourceDetail=" + this.sampleSourceDetail + ", takenBy=" + this.takenBy + ", samplingDateTime=" + String.valueOf(this.samplingDateTime) + ", parameter=" + this.parameter + ", priority$value=" + String.valueOf((Object)this.priority$value) + ", contactPerson=" + this.contactPerson + ", contactPhoneEmail=" + this.contactPhoneEmail + ", attachmentPath=" + this.attachmentPath + ", fileDescription=" + this.fileDescription + ", status$value=" + String.valueOf((Object)this.status$value) + ", managerApprover=" + String.valueOf(this.managerApprover) + ", managerApproveDate=" + String.valueOf(this.managerApproveDate) + ", managerNotes=" + this.managerNotes + ", labApprover=" + String.valueOf(this.labApprover) + ", labApproveDate=" + String.valueOf(this.labApproveDate) + ", labNotes=" + this.labNotes + ", analyst=" + String.valueOf(this.analyst) + ", analystNotes=" + this.analystNotes + ", validator=" + String.valueOf(this.validator) + ", validationDate=" + String.valueOf(this.validationDate) + ", validationNotes=" + this.validationNotes + ", verifier=" + String.valueOf(this.verifier) + ", verificationDate=" + String.valueOf(this.verificationDate) + ", verificationNotes=" + this.verificationNotes + ", completedDate=" + String.valueOf(this.completedDate) + ", conclusion=" + this.conclusion + ", parameters$value=" + String.valueOf(this.parameters$value) + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ", updatedAt=" + String.valueOf(this.updatedAt) + ")";
        }
    }

    public static enum SampleSourceType {
        TRAIN,
        PLANT_NO,
        VESSEL,
        OTHER;

    }
}

