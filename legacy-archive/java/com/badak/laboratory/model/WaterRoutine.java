/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.persistence.Transient;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="water_routine")
public class WaterRoutine {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="water_routine_seq")
    @SequenceGenerator(name="water_routine_seq", sequenceName="SEQ_WATER_ROUTINE", allocationSize=1)
    private Long id;
    @NotNull
    @Column(name="shift_date", nullable=false)
    private LocalDate shiftDate;
    @NotBlank
    @Column(nullable=false, length=10)
    private String shift;
    @NotBlank
    @Column(nullable=false, length=50)
    private String plant;
    @NotBlank
    @Column(nullable=false, length=50)
    private String unit;
    @Column(name="sub_unit", length=80)
    private String subUnit;
    @NotBlank
    @Column(name="analyzed_item", nullable=false, length=120)
    private String analyzedItem;
    @Column(name="value_min")
    private Double valueMin;
    @Column(name="value_max")
    private Double valueMax;
    @NotNull
    @Column(name="value_actual", nullable=false)
    private Double valueActual;
    @Column(name="value_unit", length=30)
    private String valueUnit;
    @Column(length=80)
    private String analyst;
    @Column(length=500)
    private String notes;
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

    private static LocalDateTime $default$createdAt() {
        return LocalDateTime.now();
    }

    public static WaterRoutineBuilder builder() {
        return new WaterRoutineBuilder();
    }

    public Long getId() {
        return this.id;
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

    public String getUnit() {
        return this.unit;
    }

    public String getSubUnit() {
        return this.subUnit;
    }

    public String getAnalyzedItem() {
        return this.analyzedItem;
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

    public String getAnalyst() {
        return this.analyst;
    }

    public String getNotes() {
        return this.notes;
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

    public void setShiftDate(LocalDate shiftDate) {
        this.shiftDate = shiftDate;
    }

    public void setShift(String shift) {
        this.shift = shift;
    }

    public void setPlant(String plant) {
        this.plant = plant;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public void setSubUnit(String subUnit) {
        this.subUnit = subUnit;
    }

    public void setAnalyzedItem(String analyzedItem) {
        this.analyzedItem = analyzedItem;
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

    public void setAnalyst(String analyst) {
        this.analyst = analyst;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public WaterRoutine() {
        this.createdAt = WaterRoutine.$default$createdAt();
    }

    public WaterRoutine(Long id, LocalDate shiftDate, String shift, String plant, String unit, String subUnit, String analyzedItem, Double valueMin, Double valueMax, Double valueActual, String valueUnit, String analyst, String notes, LocalDateTime createdAt, String createdBy) {
        this.id = id;
        this.shiftDate = shiftDate;
        this.shift = shift;
        this.plant = plant;
        this.unit = unit;
        this.subUnit = subUnit;
        this.analyzedItem = analyzedItem;
        this.valueMin = valueMin;
        this.valueMax = valueMax;
        this.valueActual = valueActual;
        this.valueUnit = valueUnit;
        this.analyst = analyst;
        this.notes = notes;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
    }

    public static class WaterRoutineBuilder {
        private Long id;
        private LocalDate shiftDate;
        private String shift;
        private String plant;
        private String unit;
        private String subUnit;
        private String analyzedItem;
        private Double valueMin;
        private Double valueMax;
        private Double valueActual;
        private String valueUnit;
        private String analyst;
        private String notes;
        private boolean createdAt$set;
        private LocalDateTime createdAt$value;
        private String createdBy;

        WaterRoutineBuilder() {
        }

        public WaterRoutineBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public WaterRoutineBuilder shiftDate(LocalDate shiftDate) {
            this.shiftDate = shiftDate;
            return this;
        }

        public WaterRoutineBuilder shift(String shift) {
            this.shift = shift;
            return this;
        }

        public WaterRoutineBuilder plant(String plant) {
            this.plant = plant;
            return this;
        }

        public WaterRoutineBuilder unit(String unit) {
            this.unit = unit;
            return this;
        }

        public WaterRoutineBuilder subUnit(String subUnit) {
            this.subUnit = subUnit;
            return this;
        }

        public WaterRoutineBuilder analyzedItem(String analyzedItem) {
            this.analyzedItem = analyzedItem;
            return this;
        }

        public WaterRoutineBuilder valueMin(Double valueMin) {
            this.valueMin = valueMin;
            return this;
        }

        public WaterRoutineBuilder valueMax(Double valueMax) {
            this.valueMax = valueMax;
            return this;
        }

        public WaterRoutineBuilder valueActual(Double valueActual) {
            this.valueActual = valueActual;
            return this;
        }

        public WaterRoutineBuilder valueUnit(String valueUnit) {
            this.valueUnit = valueUnit;
            return this;
        }

        public WaterRoutineBuilder analyst(String analyst) {
            this.analyst = analyst;
            return this;
        }

        public WaterRoutineBuilder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public WaterRoutineBuilder createdAt(LocalDateTime createdAt) {
            this.createdAt$value = createdAt;
            this.createdAt$set = true;
            return this;
        }

        public WaterRoutineBuilder createdBy(String createdBy) {
            this.createdBy = createdBy;
            return this;
        }

        public WaterRoutine build() {
            LocalDateTime createdAt$value = this.createdAt$value;
            if (!this.createdAt$set) {
                createdAt$value = WaterRoutine.$default$createdAt();
            }
            return new WaterRoutine(this.id, this.shiftDate, this.shift, this.plant, this.unit, this.subUnit, this.analyzedItem, this.valueMin, this.valueMax, this.valueActual, this.valueUnit, this.analyst, this.notes, createdAt$value, this.createdBy);
        }

        public String toString() {
            return "WaterRoutine.WaterRoutineBuilder(id=" + this.id + ", shiftDate=" + String.valueOf(this.shiftDate) + ", shift=" + this.shift + ", plant=" + this.plant + ", unit=" + this.unit + ", subUnit=" + this.subUnit + ", analyzedItem=" + this.analyzedItem + ", valueMin=" + this.valueMin + ", valueMax=" + this.valueMax + ", valueActual=" + this.valueActual + ", valueUnit=" + this.valueUnit + ", analyst=" + this.analyst + ", notes=" + this.notes + ", createdAt$value=" + String.valueOf(this.createdAt$value) + ", createdBy=" + this.createdBy + ")";
        }
    }
}

