/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Area;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name="lab_detail_area")
public class DetailArea {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false, length=120)
    private String name;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="area_id", nullable=false)
    private Area area;
    @Column(name="sort_order")
    private Integer sortOrder;
    @Column(name="is_active")
    private boolean active;

    private static Integer $default$sortOrder() {
        return 0;
    }

    private static boolean $default$active() {
        return true;
    }

    public static DetailAreaBuilder builder() {
        return new DetailAreaBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public Area getArea() {
        return this.area;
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

    public void setArea(Area area) {
        this.area = area;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public DetailArea() {
        this.sortOrder = DetailArea.$default$sortOrder();
        this.active = DetailArea.$default$active();
    }

    public DetailArea(Long id, String name, Area area, Integer sortOrder, boolean active) {
        this.id = id;
        this.name = name;
        this.area = area;
        this.sortOrder = sortOrder;
        this.active = active;
    }

    public static class DetailAreaBuilder {
        private Long id;
        private String name;
        private Area area;
        private boolean sortOrder$set;
        private Integer sortOrder$value;
        private boolean active$set;
        private boolean active$value;

        DetailAreaBuilder() {
        }

        public DetailAreaBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public DetailAreaBuilder name(String name) {
            this.name = name;
            return this;
        }

        public DetailAreaBuilder area(Area area) {
            this.area = area;
            return this;
        }

        public DetailAreaBuilder sortOrder(Integer sortOrder) {
            this.sortOrder$value = sortOrder;
            this.sortOrder$set = true;
            return this;
        }

        public DetailAreaBuilder active(boolean active) {
            this.active$value = active;
            this.active$set = true;
            return this;
        }

        public DetailArea build() {
            Integer sortOrder$value = this.sortOrder$value;
            if (!this.sortOrder$set) {
                sortOrder$value = DetailArea.$default$sortOrder();
            }
            boolean active$value = this.active$value;
            if (!this.active$set) {
                active$value = DetailArea.$default$active();
            }
            return new DetailArea(this.id, this.name, this.area, sortOrder$value, active$value);
        }

        public String toString() {
            return "DetailArea.DetailAreaBuilder(id=" + this.id + ", name=" + this.name + ", area=" + String.valueOf(this.area) + ", sortOrder$value=" + this.sortOrder$value + ", active$value=" + this.active$value + ")";
        }
    }
}

