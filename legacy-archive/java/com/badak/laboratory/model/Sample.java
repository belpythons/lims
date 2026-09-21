/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Area;
import com.badak.laboratory.model.DetailArea;
import com.badak.laboratory.model.SubUnit;
import com.badak.laboratory.model.Unit;
import com.badak.laboratory.model.SampleBatch;
import com.badak.laboratory.model.SampleTest;
import com.badak.laboratory.model.SampleType;
import com.badak.laboratory.model.Substance;
import com.badak.laboratory.model.User;
import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.OneToMany;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="lab_sample")
public class Sample {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_sample_seq")
    @SequenceGenerator(name="lab_sample_seq", sequenceName="SEQ_LAB_SAMPLE", allocationSize=1)
    private Long id;
    @Column(name="sample_code", unique=true, length=40)
    private String sampleCode;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="batch_id")
    private SampleBatch batch;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="substance_id")
    private Substance substance;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="sample_type_id")
    private SampleType sampleType;
    @Column(length=20)
    private String urgency;
    @Column(name="date_of_sampling")
    private LocalDate dateOfSampling;
    @Column(name="time_of_sampling")
    private LocalTime timeOfSampling;
    @Column(name="target_completion")
    private LocalDateTime targetCompletion;
    @Column(length=500)
    private String description;
    @Column(length=20)
    private String status;
    @Column(name="condition_ok")
    private boolean conditionOk;
    @Column(name="condition_note", length=300)
    private String conditionNote;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="analyst_id")
    private User analyst;
    @Column(name="instrument", length=120)
    private String instrument;
    @Column(name="sample_size")
    private Double sampleSize;
    @Column(name="sample_unit", length=20)
    private String sampleUnit;
    @Column(name="container_type", length=80)
    private String containerType;
    @Column(name="storage_location", length=150)
    private String storageLocation;
    @Column(length=80)
    private String site;
    @Column(name="auto_receive")
    private boolean autoReceive;
    @Column(name="auto_prepare")
    private boolean autoPrepare;
    @Column(name="due_date")
    private LocalDate dueDate;
    @Column(name="available_date")
    private LocalDate availableDate;
    @Column(length=80)
    private String courier;
    @Column(name="lot_number", length=60)
    private String lotNumber;
    @Column(name="reported_at")
    private LocalDateTime reportedAt;
    @Column(name="report_sent")
    private boolean reportSent;
    @OneToMany(mappedBy="sample", cascade={CascadeType.ALL}, orphanRemoval=true)
    private List<SampleTest> tests;
    @Column(name="created_at")
    private LocalDateTime createdAt;
    // --- Register Non-Routine Sample: lokasi eksplisit & amount (nullable, additive) ---
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="source_location_id")
    private Area sourceLocation;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="plant_id")
    private DetailArea plant;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="unit_id")
    private Unit unit;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="sub_unit_id")
    private SubUnit subUnit;
    @Column(name="amount_of_sample")
    private Integer amountOfSample;

    public Area getSourceLocation() { return this.sourceLocation; }
    public void setSourceLocation(Area sourceLocation) { this.sourceLocation = sourceLocation; }
    public DetailArea getPlant() { return this.plant; }
    public void setPlant(DetailArea plant) { this.plant = plant; }
    public Unit getUnit() { return this.unit; }
    public void setUnit(Unit unit) { this.unit = unit; }
    public SubUnit getSubUnit() { return this.subUnit; }
    public void setSubUnit(SubUnit subUnit) { this.subUnit = subUnit; }
    public Integer getAmountOfSample() { return this.amountOfSample; }
    public void setAmountOfSample(Integer amountOfSample) { this.amountOfSample = amountOfSample; }
    @javax.persistence.Column(name="attachment_path", length=300)
    private String attachmentPath;
    public String getAttachmentPath() { return this.attachmentPath; }
    public void setAttachmentPath(String attachmentPath) { this.attachmentPath = attachmentPath; }

    public String getAreaName() {
        return this.substance != null && this.substance.getDetailArea() != null && this.substance.getDetailArea().getArea() != null ? this.substance.getDetailArea().getArea().getName() : "";
    }

    public String getDetailAreaName() {
        return this.substance != null && this.substance.getDetailArea() != null ? this.substance.getDetailArea().getName() : "";
    }

    public String getSubstanceName() {
        return this.substance != null ? this.substance.getName() : "";
    }

    @Transient
    public int getStepIndex() {
        String[] order = new String[]{"REGISTERED", "RECEIVED", "ALLOCATED", "PREPARED", "DATA_ENTRY", "VALIDATED", "APPROVED", "REPORTED"};
        for (int i = 0; i < order.length; ++i) {
            if (!order[i].equals(this.status)) continue;
            return i;
        }
        return -1;
    }

    private static String $default$urgency() {
        return "NORMAL";
    }

    private static String $default$status() {
        return "REGISTERED";
    }

    private static boolean $default$conditionOk() {
        return true;
    }

    private static boolean $default$autoReceive() {
        return false;
    }

    private static boolean $default$autoPrepare() {
        return false;
    }

    private static boolean $default$reportSent() {
        return false;
    }

    private static List<SampleTest> $default$tests() {
        return new ArrayList<SampleTest>();
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static SampleBuilder builder() {
        return new SampleBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getSampleCode() {
        return this.sampleCode;
    }

    public SampleBatch getBatch() {
        return this.batch;
    }

    public Substance getSubstance() {
        return this.substance;
    }

    public SampleType getSampleType() {
        return this.sampleType;
    }

    public String getUrgency() {
        return this.urgency;
    }

    public LocalDate getDateOfSampling() {
        return this.dateOfSampling;
    }

    public LocalTime getTimeOfSampling() {
        return this.timeOfSampling;
    }

    public LocalDateTime getTargetCompletion() {
        return this.targetCompletion;
    }

    public String getDescription() {
        return this.description;
    }

    public String getStatus() {
        return this.status;
    }

    public boolean isConditionOk() {
        return this.conditionOk;
    }

    public String getConditionNote() {
        return this.conditionNote;
    }

    public User getAnalyst() {
        return this.analyst;
    }

    public String getInstrument() {
        return this.instrument;
    }

    public Double getSampleSize() {
        return this.sampleSize;
    }

    public String getSampleUnit() {
        return this.sampleUnit;
    }

    public String getContainerType() {
        return this.containerType;
    }

    public String getStorageLocation() {
        return this.storageLocation;
    }

    public String getSite() {
        return this.site;
    }

    public boolean isAutoReceive() {
        return this.autoReceive;
    }

    public boolean isAutoPrepare() {
        return this.autoPrepare;
    }

    public LocalDate getDueDate() {
        return this.dueDate;
    }

    public LocalDate getAvailableDate() {
        return this.availableDate;
    }

    public String getCourier() {
        return this.courier;
    }

    public String getLotNumber() {
        return this.lotNumber;
    }

    public LocalDateTime getReportedAt() {
        return this.reportedAt;
    }

    public boolean isReportSent() {
        return this.reportSent;
    }

    public List<SampleTest> getTests() {
        return this.tests;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSampleCode(String sampleCode) {
        this.sampleCode = sampleCode;
    }

    public void setBatch(SampleBatch batch) {
        this.batch = batch;
    }

    public void setSubstance(Substance substance) {
        this.substance = substance;
    }

    public void setSampleType(SampleType sampleType) {
        this.sampleType = sampleType;
    }

    public void setUrgency(String urgency) {
        this.urgency = urgency;
    }

    public void setDateOfSampling(LocalDate dateOfSampling) {
        this.dateOfSampling = dateOfSampling;
    }

    public void setTimeOfSampling(LocalTime timeOfSampling) {
        this.timeOfSampling = timeOfSampling;
    }

    public void setTargetCompletion(LocalDateTime targetCompletion) {
        this.targetCompletion = targetCompletion;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setConditionOk(boolean conditionOk) {
        this.conditionOk = conditionOk;
    }

    public void setConditionNote(String conditionNote) {
        this.conditionNote = conditionNote;
    }

    public void setAnalyst(User analyst) {
        this.analyst = analyst;
    }

    public void setInstrument(String instrument) {
        this.instrument = instrument;
    }

    public void setSampleSize(Double sampleSize) {
        this.sampleSize = sampleSize;
    }

    public void setSampleUnit(String sampleUnit) {
        this.sampleUnit = sampleUnit;
    }

    public void setContainerType(String containerType) {
        this.containerType = containerType;
    }

    public void setStorageLocation(String storageLocation) {
        this.storageLocation = storageLocation;
    }

    public void setSite(String site) {
        this.site = site;
    }

    public void setAutoReceive(boolean autoReceive) {
        this.autoReceive = autoReceive;
    }

    public void setAutoPrepare(boolean autoPrepare) {
        this.autoPrepare = autoPrepare;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public void setAvailableDate(LocalDate availableDate) {
        this.availableDate = availableDate;
    }

    public void setCourier(String courier) {
        this.courier = courier;
    }

    public void setLotNumber(String lotNumber) {
        this.lotNumber = lotNumber;
    }

    public void setReportedAt(LocalDateTime reportedAt) {
        this.reportedAt = reportedAt;
    }

    public void setReportSent(boolean reportSent) {
        this.reportSent = reportSent;
    }

    public void setTests(List<SampleTest> tests) {
        this.tests = tests;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Sample() {
        this.urgency = Sample.$default$urgency();
        this.status = Sample.$default$status();
        this.conditionOk = Sample.$default$conditionOk();
        this.autoReceive = Sample.$default$autoReceive();
        this.autoPrepare = Sample.$default$autoPrepare();
        this.reportSent = Sample.$default$reportSent();
        this.tests = Sample.$default$tests();
        this.createdAt = Sample.$default$createdAt();
    }

    public Sample(Long id, String sampleCode, SampleBatch batch, Substance substance, SampleType sampleType, String urgency, LocalDate dateOfSampling, LocalTime timeOfSampling, LocalDateTime targetCompletion, String description, String status, boolean conditionOk, String conditionNote, User analyst, String instrument, Double sampleSize, String sampleUnit, String containerType, String storageLocation, String site, boolean autoReceive, boolean autoPrepare, LocalDate dueDate, LocalDate availableDate, String courier, String lotNumber, LocalDateTime reportedAt, boolean reportSent, List<SampleTest> tests, LocalDateTime createdAt) {
        this.id = id;
        this.sampleCode = sampleCode;
        this.batch = batch;
        this.substance = substance;
        this.sampleType = sampleType;
        this.urgency = urgency;
        this.dateOfSampling = dateOfSampling;
        this.timeOfSampling = timeOfSampling;
        this.targetCompletion = targetCompletion;
        this.description = description;
        this.status = status;
        this.conditionOk = conditionOk;
        this.conditionNote = conditionNote;
        this.analyst = analyst;
        this.instrument = instrument;
        this.sampleSize = sampleSize;
        this.sampleUnit = sampleUnit;
        this.containerType = containerType;
        this.storageLocation = storageLocation;
        this.site = site;
        this.autoReceive = autoReceive;
        this.autoPrepare = autoPrepare;
        this.dueDate = dueDate;
        this.availableDate = availableDate;
        this.courier = courier;
        this.lotNumber = lotNumber;
        this.reportedAt = reportedAt;
        this.reportSent = reportSent;
        this.tests = tests;
        this.createdAt = createdAt;
    }

    public static class SampleBuilder {
        private Long id;
        private String sampleCode;
        private SampleBatch batch;
        private Substance substance;
        private SampleType sampleType;
        private boolean urgency$set;
        private String urgency$value;
        private LocalDate dateOfSampling;
        private LocalTime timeOfSampling;
        private LocalDateTime targetCompletion;
        private String description;
        private boolean status$set;
        private String status$value;
        private boolean conditionOk$set;
        private boolean conditionOk$value;
        private String conditionNote;
        private User analyst;
        private String instrument;
        private Double sampleSize;
        private String sampleUnit;
        private String containerType;
        private String storageLocation;
        private String site;
        private boolean autoReceive$set;
        private boolean autoReceive$value;
        private boolean autoPrepare$set;
        private boolean autoPrepare$value;
        private LocalDate dueDate;
        private LocalDate availableDate;
        private String courier;
        private String lotNumber;
        private LocalDateTime reportedAt;
        private boolean reportSent$set;
        private boolean reportSent$value;
        private boolean tests$set;
        private List<SampleTest> tests$value;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;

        SampleBuilder() {
        }

        public SampleBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public SampleBuilder sampleCode(String sampleCode) {
            this.sampleCode = sampleCode;
            return this;
        }

        public SampleBuilder batch(SampleBatch batch) {
            this.batch = batch;
            return this;
        }

        public SampleBuilder substance(Substance substance) {
            this.substance = substance;
            return this;
        }

        public SampleBuilder sampleType(SampleType sampleType) {
            this.sampleType = sampleType;
            return this;
        }

        public SampleBuilder urgency(String urgency) {
            this.urgency$value = urgency;
            this.urgency$set = true;
            return this;
        }

        public SampleBuilder dateOfSampling(LocalDate dateOfSampling) {
            this.dateOfSampling = dateOfSampling;
            return this;
        }

        public SampleBuilder timeOfSampling(LocalTime timeOfSampling) {
            this.timeOfSampling = timeOfSampling;
            return this;
        }

        public SampleBuilder targetCompletion(LocalDateTime targetCompletion) {
            this.targetCompletion = targetCompletion;
            return this;
        }

        public SampleBuilder description(String description) {
            this.description = description;
            return this;
        }

        public SampleBuilder status(String status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public SampleBuilder conditionOk(boolean conditionOk) {
            this.conditionOk$value = conditionOk;
            this.conditionOk$set = true;
            return this;
        }

        public SampleBuilder conditionNote(String conditionNote) {
            this.conditionNote = conditionNote;
            return this;
        }

        public SampleBuilder analyst(User analyst) {
            this.analyst = analyst;
            return this;
        }

        public SampleBuilder instrument(String instrument) {
            this.instrument = instrument;
            return this;
        }

        public SampleBuilder sampleSize(Double sampleSize) {
            this.sampleSize = sampleSize;
            return this;
        }

        public SampleBuilder sampleUnit(String sampleUnit) {
            this.sampleUnit = sampleUnit;
            return this;
        }

        public SampleBuilder containerType(String containerType) {
            this.containerType = containerType;
            return this;
        }

        public SampleBuilder storageLocation(String storageLocation) {
            this.storageLocation = storageLocation;
            return this;
        }

        public SampleBuilder site(String site) {
            this.site = site;
            return this;
        }

        public SampleBuilder autoReceive(boolean autoReceive) {
            this.autoReceive$value = autoReceive;
            this.autoReceive$set = true;
            return this;
        }

        public SampleBuilder autoPrepare(boolean autoPrepare) {
            this.autoPrepare$value = autoPrepare;
            this.autoPrepare$set = true;
            return this;
        }

        public SampleBuilder dueDate(LocalDate dueDate) {
            this.dueDate = dueDate;
            return this;
        }

        public SampleBuilder availableDate(LocalDate availableDate) {
            this.availableDate = availableDate;
            return this;
        }

        public SampleBuilder courier(String courier) {
            this.courier = courier;
            return this;
        }

        public SampleBuilder lotNumber(String lotNumber) {
            this.lotNumber = lotNumber;
            return this;
        }

        public SampleBuilder reportedAt(LocalDateTime reportedAt) {
            this.reportedAt = reportedAt;
            return this;
        }

        public SampleBuilder reportSent(boolean reportSent) {
            this.reportSent$value = reportSent;
            this.reportSent$set = true;
            return this;
        }

        public SampleBuilder tests(List<SampleTest> tests) {
            this.tests$value = tests;
            this.tests$set = true;
            return this;
        }

        public SampleBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public Sample build() {
            String urgency$value = this.urgency$value;
            if (!this.urgency$set) {
                urgency$value = Sample.$default$urgency();
            }
            String status$value = this.status$value;
            if (!this.status$set) {
                status$value = Sample.$default$status();
            }
            boolean conditionOk$value = this.conditionOk$value;
            if (!this.conditionOk$set) {
                conditionOk$value = Sample.$default$conditionOk();
            }
            boolean autoReceive$value = this.autoReceive$value;
            if (!this.autoReceive$set) {
                autoReceive$value = Sample.$default$autoReceive();
            }
            boolean autoPrepare$value = this.autoPrepare$value;
            if (!this.autoPrepare$set) {
                autoPrepare$value = Sample.$default$autoPrepare();
            }
            boolean reportSent$value = this.reportSent$value;
            if (!this.reportSent$set) {
                reportSent$value = Sample.$default$reportSent();
            }
            List<SampleTest> tests$value = this.tests$value;
            if (!this.tests$set) {
                tests$value = Sample.$default$tests();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = Sample.$default$createdAt();
            }
            return new Sample(this.id, this.sampleCode, this.batch, this.substance, this.sampleType, urgency$value, this.dateOfSampling, this.timeOfSampling, this.targetCompletion, this.description, status$value, conditionOk$value, this.conditionNote, this.analyst, this.instrument, this.sampleSize, this.sampleUnit, this.containerType, this.storageLocation, this.site, autoReceive$value, autoPrepare$value, this.dueDate, this.availableDate, this.courier, this.lotNumber, this.reportedAt, reportSent$value, tests$value, createdAt$value);
        }

        public String toString() {
            return "Sample.SampleBuilder(id=" + this.id + ", sampleCode=" + this.sampleCode + ", batch=" + String.valueOf(this.batch) + ", substance=" + String.valueOf(this.substance) + ", sampleType=" + String.valueOf(this.sampleType) + ", urgency$value=" + this.urgency$value + ", dateOfSampling=" + String.valueOf(this.dateOfSampling) + ", timeOfSampling=" + String.valueOf(this.timeOfSampling) + ", targetCompletion=" + String.valueOf(this.targetCompletion) + ", description=" + this.description + ", status$value=" + this.status$value + ", conditionOk$value=" + this.conditionOk$value + ", conditionNote=" + this.conditionNote + ", analyst=" + String.valueOf(this.analyst) + ", instrument=" + this.instrument + ", sampleSize=" + this.sampleSize + ", sampleUnit=" + this.sampleUnit + ", containerType=" + this.containerType + ", storageLocation=" + this.storageLocation + ", site=" + this.site + ", autoReceive$value=" + this.autoReceive$value + ", autoPrepare$value=" + this.autoPrepare$value + ", dueDate=" + String.valueOf(this.dueDate) + ", availableDate=" + String.valueOf(this.availableDate) + ", courier=" + this.courier + ", lotNumber=" + this.lotNumber + ", reportedAt=" + String.valueOf(this.reportedAt) + ", reportSent$value=" + this.reportSent$value + ", tests$value=" + String.valueOf(this.tests$value) + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ")";
        }
    }
}

