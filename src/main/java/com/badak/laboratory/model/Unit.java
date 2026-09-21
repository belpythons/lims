package com.badak.laboratory.model;

import com.badak.laboratory.model.DetailArea;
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
 * Master "Unit" dalam hierarki lokasi sampel:
 *   Area (Source Location) -> DetailArea (Plant) -> Unit -> SubUnit
 *
 * Ditambahkan untuk Register Non-Routine Sample. Data resmi (mis. "Community
 * Water" di Plant #48) menunggu dari client; tabel & UI disiapkan lebih dulu.
 * Plain JPA (tanpa Lombok) karena build memakai -proc:none.
 */
@Entity
@Table(name = "lab_unit")
public class Unit {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_unit_seq")
    @SequenceGenerator(name="lab_unit_seq", sequenceName="SEQ_LAB_UNIT", allocationSize=1)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 40)
    private String code;

    /** Induk: Plant (DetailArea). */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "detail_area_id", nullable = false)
    private DetailArea detailArea;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;

    @Column(name = "is_active")
    private boolean active = true;

    public Unit() {
    }

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return this.name; }
    public void setName(String name) { this.name = name; }

    public String getCode() { return this.code; }
    public void setCode(String code) { this.code = code; }

    public DetailArea getDetailArea() { return this.detailArea; }
    public void setDetailArea(DetailArea detailArea) { this.detailArea = detailArea; }

    public Integer getSortOrder() { return this.sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }

    public boolean isActive() { return this.active; }
    public void setActive(boolean active) { this.active = active; }
}
