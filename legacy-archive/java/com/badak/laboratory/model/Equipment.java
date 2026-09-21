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
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="equipment")
public class Equipment {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="equipment_seq")
    @SequenceGenerator(name="equipment_seq", sequenceName="SEQ_EQUIPMENT", allocationSize=1)
    private Long id;
    @NotBlank
    @Column(name="equipment_code", unique=true, nullable=false, length=50)
    private String equipmentCode;
    @NotBlank
    @Column(name="equipment_name", nullable=false, length=200)
    private String equipmentName;
    @Column(length=100)
    private String brand;
    @Column(length=100)
    private String model;
    @Column(name="serial_number", length=100)
    private String serialNumber;
    @Column(name="asset_number", length=50)
    private String assetNumber;
    @Column(length=100)
    private String location;
    @Enumerated(value=EnumType.STRING)
    @Column(nullable=false, length=20)
    private EquipmentStatus status;
    @Column(name="calibration_date")
    private LocalDate calibrationDate;
    @Column(name="next_calibration_date")
    private LocalDate nextCalibrationDate;
    @Column(name="calibration_certificate", length=100)
    private String calibrationCertificate;
    @Column(name="created_at")
    private LocalDateTime createdAt;

    private static EquipmentStatus $default$status() {
        return EquipmentStatus.ACTIVE;
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static EquipmentBuilder builder() {
        return new EquipmentBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getEquipmentCode() {
        return this.equipmentCode;
    }

    public String getEquipmentName() {
        return this.equipmentName;
    }

    public String getBrand() {
        return this.brand;
    }

    public String getModel() {
        return this.model;
    }

    public String getSerialNumber() {
        return this.serialNumber;
    }

    public String getAssetNumber() {
        return this.assetNumber;
    }

    public String getLocation() {
        return this.location;
    }

    public EquipmentStatus getStatus() {
        return this.status;
    }

    public LocalDate getCalibrationDate() {
        return this.calibrationDate;
    }

    public LocalDate getNextCalibrationDate() {
        return this.nextCalibrationDate;
    }

    public String getCalibrationCertificate() {
        return this.calibrationCertificate;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setEquipmentCode(String equipmentCode) {
        this.equipmentCode = equipmentCode;
    }

    public void setEquipmentName(String equipmentName) {
        this.equipmentName = equipmentName;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public void setAssetNumber(String assetNumber) {
        this.assetNumber = assetNumber;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setStatus(EquipmentStatus status) {
        this.status = status;
    }

    public void setCalibrationDate(LocalDate calibrationDate) {
        this.calibrationDate = calibrationDate;
    }

    public void setNextCalibrationDate(LocalDate nextCalibrationDate) {
        this.nextCalibrationDate = nextCalibrationDate;
    }

    public void setCalibrationCertificate(String calibrationCertificate) {
        this.calibrationCertificate = calibrationCertificate;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Equipment() {
        this.status = Equipment.$default$status();
        this.createdAt = Equipment.$default$createdAt();
    }

    public Equipment(Long id, String equipmentCode, String equipmentName, String brand, String model, String serialNumber, String assetNumber, String location, EquipmentStatus status, LocalDate calibrationDate, LocalDate nextCalibrationDate, String calibrationCertificate, LocalDateTime createdAt) {
        this.id = id;
        this.equipmentCode = equipmentCode;
        this.equipmentName = equipmentName;
        this.brand = brand;
        this.model = model;
        this.serialNumber = serialNumber;
        this.assetNumber = assetNumber;
        this.location = location;
        this.status = status;
        this.calibrationDate = calibrationDate;
        this.nextCalibrationDate = nextCalibrationDate;
        this.calibrationCertificate = calibrationCertificate;
        this.createdAt = createdAt;
    }

    public static enum EquipmentStatus {
        ACTIVE,
        MAINTENANCE,
        CALIBRATION,
        RETIRED,
        DAMAGED;

    }

    public static class EquipmentBuilder {
        private Long id;
        private String equipmentCode;
        private String equipmentName;
        private String brand;
        private String model;
        private String serialNumber;
        private String assetNumber;
        private String location;
        private boolean status$set;
        private EquipmentStatus status$value;
        private LocalDate calibrationDate;
        private LocalDate nextCalibrationDate;
        private String calibrationCertificate;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;

        EquipmentBuilder() {
        }

        public EquipmentBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public EquipmentBuilder equipmentCode(String equipmentCode) {
            this.equipmentCode = equipmentCode;
            return this;
        }

        public EquipmentBuilder equipmentName(String equipmentName) {
            this.equipmentName = equipmentName;
            return this;
        }

        public EquipmentBuilder brand(String brand) {
            this.brand = brand;
            return this;
        }

        public EquipmentBuilder model(String model) {
            this.model = model;
            return this;
        }

        public EquipmentBuilder serialNumber(String serialNumber) {
            this.serialNumber = serialNumber;
            return this;
        }

        public EquipmentBuilder assetNumber(String assetNumber) {
            this.assetNumber = assetNumber;
            return this;
        }

        public EquipmentBuilder location(String location) {
            this.location = location;
            return this;
        }

        public EquipmentBuilder status(EquipmentStatus status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public EquipmentBuilder calibrationDate(LocalDate calibrationDate) {
            this.calibrationDate = calibrationDate;
            return this;
        }

        public EquipmentBuilder nextCalibrationDate(LocalDate nextCalibrationDate) {
            this.nextCalibrationDate = nextCalibrationDate;
            return this;
        }

        public EquipmentBuilder calibrationCertificate(String calibrationCertificate) {
            this.calibrationCertificate = calibrationCertificate;
            return this;
        }

        public EquipmentBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public Equipment build() {
            EquipmentStatus status$value = this.status$value;
            if (!this.status$set) {
                status$value = Equipment.$default$status();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = Equipment.$default$createdAt();
            }
            return new Equipment(this.id, this.equipmentCode, this.equipmentName, this.brand, this.model, this.serialNumber, this.assetNumber, this.location, status$value, this.calibrationDate, this.nextCalibrationDate, this.calibrationCertificate, createdAt$value);
        }

        public String toString() {
            return "Equipment.EquipmentBuilder(id=" + this.id + ", equipmentCode=" + this.equipmentCode + ", equipmentName=" + this.equipmentName + ", brand=" + this.brand + ", model=" + this.model + ", serialNumber=" + this.serialNumber + ", assetNumber=" + this.assetNumber + ", location=" + this.location + ", status$value=" + String.valueOf((Object)this.status$value) + ", calibrationDate=" + String.valueOf(this.calibrationDate) + ", nextCalibrationDate=" + String.valueOf(this.nextCalibrationDate) + ", calibrationCertificate=" + this.calibrationCertificate + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ")";
        }
    }
}

