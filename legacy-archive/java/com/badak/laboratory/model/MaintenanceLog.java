/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Equipment;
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
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="maintenance_logs")
public class MaintenanceLog {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="maintenance_logs_seq")
    @SequenceGenerator(name="maintenance_logs_seq", sequenceName="SEQ_MAINTENANCE_LOGS", allocationSize=1)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="equipment_id", nullable=false)
    private Equipment equipment;
    @Enumerated(value=EnumType.STRING)
    @Column(name="maintenance_type", nullable=false, length=20)
    private MaintenanceType maintenanceType;
    @Column(name="maintenance_date", nullable=false)
    private LocalDate maintenanceDate;
    @Column(name="next_maintenance_date")
    private LocalDate nextMaintenanceDate;
    @Column(length=500)
    private String description;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="performed_by")
    private User performedBy;
    @Enumerated(value=EnumType.STRING)
    @Column(nullable=false, length=15)
    private MaintenanceStatus status;
    @Column(name="created_at")
    private LocalDateTime createdAt;

    private static MaintenanceStatus $default$status() {
        return MaintenanceStatus.PLANNED;
    }

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static MaintenanceLogBuilder builder() {
        return new MaintenanceLogBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public Equipment getEquipment() {
        return this.equipment;
    }

    public MaintenanceType getMaintenanceType() {
        return this.maintenanceType;
    }

    public LocalDate getMaintenanceDate() {
        return this.maintenanceDate;
    }

    public LocalDate getNextMaintenanceDate() {
        return this.nextMaintenanceDate;
    }

    public String getDescription() {
        return this.description;
    }

    public User getPerformedBy() {
        return this.performedBy;
    }

    public MaintenanceStatus getStatus() {
        return this.status;
    }

    public LocalDateTime getCreatedAt() {
        return this.createdAt;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setEquipment(Equipment equipment) {
        this.equipment = equipment;
    }

    public void setMaintenanceType(MaintenanceType maintenanceType) {
        this.maintenanceType = maintenanceType;
    }

    public void setMaintenanceDate(LocalDate maintenanceDate) {
        this.maintenanceDate = maintenanceDate;
    }

    public void setNextMaintenanceDate(LocalDate nextMaintenanceDate) {
        this.nextMaintenanceDate = nextMaintenanceDate;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setPerformedBy(User performedBy) {
        this.performedBy = performedBy;
    }

    public void setStatus(MaintenanceStatus status) {
        this.status = status;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public MaintenanceLog() {
        this.status = MaintenanceLog.$default$status();
        this.createdAt = MaintenanceLog.$default$createdAt();
    }

    public MaintenanceLog(Long id, Equipment equipment, MaintenanceType maintenanceType, LocalDate maintenanceDate, LocalDate nextMaintenanceDate, String description, User performedBy, MaintenanceStatus status, LocalDateTime createdAt) {
        this.id = id;
        this.equipment = equipment;
        this.maintenanceType = maintenanceType;
        this.maintenanceDate = maintenanceDate;
        this.nextMaintenanceDate = nextMaintenanceDate;
        this.description = description;
        this.performedBy = performedBy;
        this.status = status;
        this.createdAt = createdAt;
    }

    public static enum MaintenanceStatus {
        PLANNED,
        IN_PROGRESS,
        COMPLETED,
        CANCELLED;

    }

    public static class MaintenanceLogBuilder {
        private Long id;
        private Equipment equipment;
        private MaintenanceType maintenanceType;
        private LocalDate maintenanceDate;
        private LocalDate nextMaintenanceDate;
        private String description;
        private User performedBy;
        private boolean status$set;
        private MaintenanceStatus status$value;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;

        MaintenanceLogBuilder() {
        }

        public MaintenanceLogBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public MaintenanceLogBuilder equipment(Equipment equipment) {
            this.equipment = equipment;
            return this;
        }

        public MaintenanceLogBuilder maintenanceType(MaintenanceType maintenanceType) {
            this.maintenanceType = maintenanceType;
            return this;
        }

        public MaintenanceLogBuilder maintenanceDate(LocalDate maintenanceDate) {
            this.maintenanceDate = maintenanceDate;
            return this;
        }

        public MaintenanceLogBuilder nextMaintenanceDate(LocalDate nextMaintenanceDate) {
            this.nextMaintenanceDate = nextMaintenanceDate;
            return this;
        }

        public MaintenanceLogBuilder description(String description) {
            this.description = description;
            return this;
        }

        public MaintenanceLogBuilder performedBy(User performedBy) {
            this.performedBy = performedBy;
            return this;
        }

        public MaintenanceLogBuilder status(MaintenanceStatus status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public MaintenanceLogBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public MaintenanceLog build() {
            MaintenanceStatus status$value = this.status$value;
            if (!this.status$set) {
                status$value = MaintenanceLog.$default$status();
            }
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = MaintenanceLog.$default$createdAt();
            }
            return new MaintenanceLog(this.id, this.equipment, this.maintenanceType, this.maintenanceDate, this.nextMaintenanceDate, this.description, this.performedBy, status$value, createdAt$value);
        }

        public String toString() {
            return "MaintenanceLog.MaintenanceLogBuilder(id=" + this.id + ", equipment=" + String.valueOf(this.equipment) + ", maintenanceType=" + String.valueOf((Object)this.maintenanceType) + ", maintenanceDate=" + String.valueOf(this.maintenanceDate) + ", nextMaintenanceDate=" + String.valueOf(this.nextMaintenanceDate) + ", description=" + this.description + ", performedBy=" + String.valueOf(this.performedBy) + ", status$value=" + String.valueOf((Object)this.status$value) + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ")";
        }
    }

    public static enum MaintenanceType {
        PREVENTIVE,
        CORRECTIVE,
        CALIBRATION,
        INSPECTION;

    }
}

