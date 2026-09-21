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

@Entity
@Table(name="lab_area")
public class Area {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_area_seq")
    @SequenceGenerator(name="lab_area_seq", sequenceName="SEQ_LAB_AREA", allocationSize=1)
    private Long id;
    @Column(nullable=false, length=120)
    private String name;
    @Column(length=300)
    private String description;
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

    public static AreaBuilder builder() {
        return new AreaBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public String getDescription() {
        return this.description;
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

    public void setDescription(String description) {
        this.description = description;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Area() {
        this.sortOrder = Area.$default$sortOrder();
        this.active = Area.$default$active();
    }

    public Area(Long id, String name, String description, Integer sortOrder, boolean active) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.sortOrder = sortOrder;
        this.active = active;
    }

    public static class AreaBuilder {
        private Long id;
        private String name;
        private String description;
        private boolean sortOrder$set;
        private Integer sortOrder$value;
        private boolean active$set;
        private boolean active$value;

        AreaBuilder() {
        }

        public AreaBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public AreaBuilder name(String name) {
            this.name = name;
            return this;
        }

        public AreaBuilder description(String description) {
            this.description = description;
            return this;
        }

        public AreaBuilder sortOrder(Integer sortOrder) {
            this.sortOrder$value = sortOrder;
            this.sortOrder$set = true;
            return this;
        }

        public AreaBuilder active(boolean active) {
            this.active$value = active;
            this.active$set = true;
            return this;
        }

        public Area build() {
            Integer sortOrder$value = this.sortOrder$value;
            if (!this.sortOrder$set) {
                sortOrder$value = Area.$default$sortOrder();
            }
            boolean active$value = this.active$value;
            if (!this.active$set) {
                active$value = Area.$default$active();
            }
            return new Area(this.id, this.name, this.description, sortOrder$value, active$value);
        }

        public String toString() {
            return "Area.AreaBuilder(id=" + this.id + ", name=" + this.name + ", description=" + this.description + ", sortOrder$value=" + this.sortOrder$value + ", active$value=" + this.active$value + ")";
        }
    }
}

