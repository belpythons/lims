/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.dto;

import java.util.List;

public class SampleRegisterForm {
    private Long batchId;
    private Long submitterId;
    private String submitterNik;
    private String submitterName;
    private String submitterDept;
    private String submitterSection;
    private String submitterJabatan;
    private Long substanceId;
    private Long sampleTypeId;
    private String shift;
    private boolean highPriority;
    private boolean autoReceive;
    private boolean autoPrepare;
    private Double sampleSize;
    private String sampleUnit;
    private String containerType;
    private String storageLocation;
    private String site;
    private String dateOfSampling;
    private String timeSampled;
    private String dueDate;
    private String availableDate;
    private String targetCompletionDate;
    private String courier;
    private String lotNumber;
    private String description;
    private List<Long> parameterIds;
    // --- Register Non-Routine Sample: field baru (additive) ---
    private Long sourceLocationId;
    private Long plantId;
    private Long unitId;
    private Long subUnitId;
    private Integer amountOfSample;
    private String samplingDateTime;          // ISO local datetime "yyyy-MM-ddTHH:mm"
    private String targetCompletionDateTime;  // ISO local datetime "yyyy-MM-ddTHH:mm"

    public Long getSourceLocationId() { return this.sourceLocationId; }
    public void setSourceLocationId(Long sourceLocationId) { this.sourceLocationId = sourceLocationId; }
    public Long getPlantId() { return this.plantId; }
    public void setPlantId(Long plantId) { this.plantId = plantId; }
    public Long getUnitId() { return this.unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public Long getSubUnitId() { return this.subUnitId; }
    public void setSubUnitId(Long subUnitId) { this.subUnitId = subUnitId; }
    public Integer getAmountOfSample() { return this.amountOfSample; }
    public void setAmountOfSample(Integer amountOfSample) { this.amountOfSample = amountOfSample; }
    public String getSamplingDateTime() { return this.samplingDateTime; }
    public void setSamplingDateTime(String samplingDateTime) { this.samplingDateTime = samplingDateTime; }
    public String getTargetCompletionDateTime() { return this.targetCompletionDateTime; }
    public void setTargetCompletionDateTime(String targetCompletionDateTime) { this.targetCompletionDateTime = targetCompletionDateTime; }
    private String attachmentPath;
    public String getAttachmentPath() { return this.attachmentPath; }
    public void setAttachmentPath(String attachmentPath) { this.attachmentPath = attachmentPath; }

    public Long getBatchId() {
        return this.batchId;
    }

    public Long getSubmitterId() {
        return this.submitterId;
    }

    public String getSubmitterNik() {
        return this.submitterNik;
    }

    public String getSubmitterName() {
        return this.submitterName;
    }

    public String getSubmitterDept() {
        return this.submitterDept;
    }

    public String getSubmitterSection() {
        return this.submitterSection;
    }

    public String getSubmitterJabatan() {
        return this.submitterJabatan;
    }

    public Long getSubstanceId() {
        return this.substanceId;
    }

    public Long getSampleTypeId() {
        return this.sampleTypeId;
    }

    public String getShift() {
        return this.shift;
    }

    public boolean isHighPriority() {
        return this.highPriority;
    }

    public boolean isAutoReceive() {
        return this.autoReceive;
    }

    public boolean isAutoPrepare() {
        return this.autoPrepare;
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

    public String getDateOfSampling() {
        return this.dateOfSampling;
    }

    public String getTimeSampled() {
        return this.timeSampled;
    }

    public String getDueDate() {
        return this.dueDate;
    }

    public String getAvailableDate() {
        return this.availableDate;
    }

    public String getTargetCompletionDate() {
        return this.targetCompletionDate;
    }

    public String getCourier() {
        return this.courier;
    }

    public String getLotNumber() {
        return this.lotNumber;
    }

    public String getDescription() {
        return this.description;
    }

    public List<Long> getParameterIds() {
        return this.parameterIds;
    }

    public void setBatchId(Long batchId) {
        this.batchId = batchId;
    }

    public void setSubmitterId(Long submitterId) {
        this.submitterId = submitterId;
    }

    public void setSubmitterNik(String submitterNik) {
        this.submitterNik = submitterNik;
    }

    public void setSubmitterName(String submitterName) {
        this.submitterName = submitterName;
    }

    public void setSubmitterDept(String submitterDept) {
        this.submitterDept = submitterDept;
    }

    public void setSubmitterSection(String submitterSection) {
        this.submitterSection = submitterSection;
    }

    public void setSubmitterJabatan(String submitterJabatan) {
        this.submitterJabatan = submitterJabatan;
    }

    public void setSubstanceId(Long substanceId) {
        this.substanceId = substanceId;
    }

    public void setSampleTypeId(Long sampleTypeId) {
        this.sampleTypeId = sampleTypeId;
    }

    public void setShift(String shift) {
        this.shift = shift;
    }

    public void setHighPriority(boolean highPriority) {
        this.highPriority = highPriority;
    }

    public void setAutoReceive(boolean autoReceive) {
        this.autoReceive = autoReceive;
    }

    public void setAutoPrepare(boolean autoPrepare) {
        this.autoPrepare = autoPrepare;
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

    public void setDateOfSampling(String dateOfSampling) {
        this.dateOfSampling = dateOfSampling;
    }

    public void setTimeSampled(String timeSampled) {
        this.timeSampled = timeSampled;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public void setAvailableDate(String availableDate) {
        this.availableDate = availableDate;
    }

    public void setTargetCompletionDate(String targetCompletionDate) {
        this.targetCompletionDate = targetCompletionDate;
    }

    public void setCourier(String courier) {
        this.courier = courier;
    }

    public void setLotNumber(String lotNumber) {
        this.lotNumber = lotNumber;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setParameterIds(List<Long> parameterIds) {
        this.parameterIds = parameterIds;
    }
}

