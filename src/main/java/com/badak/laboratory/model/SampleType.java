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
@Table(name="lab_sample_type")
public class SampleType {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_sample_type_seq")
    @SequenceGenerator(name="lab_sample_type_seq", sequenceName="SEQ_LAB_SAMPLE_TYPE", allocationSize=1)
    private Long id;
    @Column(nullable=false, length=120)
    private String name;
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

    public static SampleTypeBuilder builder() {
        return new SampleTypeBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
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

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public SampleType() {
        this.sortOrder = SampleType.$default$sortOrder();
        this.active = SampleType.$default$active();
    }

    public SampleType(Long id, String name, Integer sortOrder, boolean active) {
        this.id = id;
        this.name = name;
        this.sortOrder = sortOrder;
        this.active = active;
    }

    public static class SampleTypeBuilder {
        private Long id;
        private String name;
        private boolean sortOrder$set;
        private Integer sortOrder$value;
        private boolean active$set;
        private boolean active$value;

        SampleTypeBuilder() {
        }

        public SampleTypeBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public SampleTypeBuilder name(String name) {
            this.name = name;
            return this;
        }

        public SampleTypeBuilder sortOrder(Integer sortOrder) {
            this.sortOrder$value = sortOrder;
            this.sortOrder$set = true;
            return this;
        }

        public SampleTypeBuilder active(boolean active) {
            this.active$value = active;
            this.active$set = true;
            return this;
        }

        public SampleType build() {
            Integer sortOrder$value = this.sortOrder$value;
            if (!this.sortOrder$set) {
                sortOrder$value = SampleType.$default$sortOrder();
            }
            boolean active$value = this.active$value;
            if (!this.active$set) {
                active$value = SampleType.$default$active();
            }
            return new SampleType(this.id, this.name, sortOrder$value, active$value);
        }

        public String toString() {
            return "SampleType.SampleTypeBuilder(id=" + this.id + ", name=" + this.name + ", sortOrder$value=" + this.sortOrder$value + ", active$value=" + this.active$value + ")";
        }
    }
}

