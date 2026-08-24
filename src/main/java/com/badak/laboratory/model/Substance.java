/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.DetailArea;
import com.badak.laboratory.model.SampleType;
import com.badak.laboratory.model.SubUnit;
import com.badak.laboratory.model.Unit;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;

@Entity
@Table(name="lab_substance")
public class Substance {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_substance_seq")
    @SequenceGenerator(name="lab_substance_seq", sequenceName="SEQ_LAB_SUBSTANCE", allocationSize=1)
    private Long id;
    @Column(nullable=false, length=150)
    private String name;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="detail_area_id", nullable=false)
    private DetailArea detailArea;
    @Column(name="sort_order")
    private Integer sortOrder;
    @Column(name="is_active")
    private boolean active;
    // --- Register Non-Routine Sample: kolom tambahan (nullable, additive) ---
    @Column(name="substance_code", length=60)
    private String code;
    @Column(name="description", length=300)
    private String description;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="sample_type_id")
    private SampleType sampleType;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="unit_id")
    private Unit unit;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="sub_unit_id")
    private SubUnit subUnit;

    private static Integer $default$sortOrder() {
        return 0;
    }

    private static boolean $default$active() {
        return true;
    }

    public static SubstanceBuilder builder() {
        return new SubstanceBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public DetailArea getDetailArea() {
        return this.detailArea;
    }

    public Integer getSortOrder() {
        return this.sortOrder;
    }

    public boolean isActive() {
        return this.active;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDetailArea(DetailArea detailArea) {
        this.detailArea = detailArea;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getCode() { return this.code; }
    public void setCode(String code) { this.code = code; }
    public String getDescription() { return this.description; }
    public void setDescription(String description) { this.description = description; }
    public SampleType getSampleType() { return this.sampleType; }
    public void setSampleType(SampleType sampleType) { this.sampleType = sampleType; }
    public Unit getUnit() { return this.unit; }
    public void setUnit(Unit unit) { this.unit = unit; }
    public SubUnit getSubUnit() { return this.subUnit; }
    public void setSubUnit(SubUnit subUnit) { this.subUnit = subUnit; }

    public Substance() {
        this.sortOrder = Substance.$default$sortOrder();
        this.active = Substance.$default$active();
    }

    public Substance(Long id, String name, DetailArea detailArea, Integer sortOrder, boolean active) {
        this.id = id;
        this.name = name;
        this.detailArea = detailArea;
        this.sortOrder = sortOrder;
        this.active = active;
    }

    public static class SubstanceBuilder {
        private Long id;
        private String name;
        private DetailArea detailArea;
        private boolean sortOrder$set;
        private Integer sortOrder$value;
        private boolean active$set;
        private boolean active$value;

        SubstanceBuilder() {
        }

        public SubstanceBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public SubstanceBuilder name(String name) {
            this.name = name;
            return this;
        }

        public SubstanceBuilder detailArea(DetailArea detailArea) {
            this.detailArea = detailArea;
            return this;
        }

        public SubstanceBuilder sortOrder(Integer sortOrder) {
            this.sortOrder$value = sortOrder;
            this.sortOrder$set = true;
            return this;
        }

        public SubstanceBuilder active(boolean active) {
            this.active$value = active;
            this.active$set = true;
            return this;
        }

        public Substance build() {
            Integer sortOrder$value = this.sortOrder$value;
            if (!this.sortOrder$set) {
                sortOrder$value = Substance.$default$sortOrder();
            }
            boolean active$value = this.active$value;
            if (!this.active$set) {
                active$value = Substance.$default$active();
            }
            return new Substance(this.id, this.name, this.detailArea, sortOrder$value, active$value);
        }

        public String toString() {
            return "Substance.SubstanceBuilder(id=" + this.id + ", name=" + this.name + ", detailArea=" + String.valueOf(this.detailArea) + ", sortOrder$value=" + this.sortOrder$value + ", active$value=" + this.active$value + ")";
        }
    }
}

