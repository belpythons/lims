package com.badak.laboratory.model;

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

/**
 * Master "Sub Unit" dalam hierarki lokasi sampel:
 *   Area (Source Location) -> DetailArea (Plant) -> Unit -> SubUnit
 *
 * Ditambahkan untuk Register Non-Routine Sample. Data resmi menunggu client.
 * Plain JPA (tanpa Lombok) karena build memakai -proc:none.
 */
@Entity
@Table(name = "lab_sub_unit")
public class SubUnit {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_sub_unit_seq")
    @SequenceGenerator(name="lab_sub_unit_seq", sequenceName="SEQ_LAB_SUB_UNIT", allocationSize=1)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 40)
    private String code;

    /** Induk: Unit. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "unit_id", nullable = false)
    private Unit unit;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(name = "is_active")
    private boolean active = true;

    public SubUnit() {
    }

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return this.name; }
    public void setName(String name) { this.name = name; }

    public String getCode() { return this.code; }
    public void setCode(String code) { this.code = code; }

    public Unit getUnit() { return this.unit; }
    public void setUnit(Unit unit) { this.unit = unit; }

    public Integer getSortOrder() { return this.sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public boolean isActive() { return this.active; }
    public void setActive(boolean active) { this.active = active; }
}
