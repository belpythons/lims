/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Substance;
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
@Table(name="lab_parameter")
public class Parameter {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_parameter_seq")
    @SequenceGenerator(name="lab_parameter_seq", sequenceName="SEQ_LAB_PARAMETER", allocationSize=1)
    private Long id;
    @Column(nullable=false, length=150)
    private String name;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="substance_id", nullable=false)
    private Substance substance;
    @Column(length=30)
    private String unit;
    @Column(name="lower_limit")
    private Double lowerLimit;
    @Column(name="upper_limit")
    private Double upperLimit;
    @Column(name="test_method", length=120)
    private String testMethod;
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

    public static ParameterBuilder builder() {
        return new ParameterBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public Substance getSubstance() {
        return this.substance;
    }

    public String getUnit() {
        return this.unit;
    }

    public Double getLowerLimit() {
        return this.lowerLimit;
    }

    public Double getUpperLimit() {
        return this.upperLimit;
    }

    public String getTestMethod() {
        return this.testMethod;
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

    public void setSubstance(Substance substance) {
        this.substance = substance;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public void setLowerLimit(Double lowerLimit) {
        this.lowerLimit = lowerLimit;
    }

    public void setUpperLimit(Double upperLimit) {
        this.upperLimit = upperLimit;
    }

    public void setTestMethod(String testMethod) {
        this.testMethod = testMethod;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Parameter() {
        this.sortOrder = Parameter.$default$sortOrder();
        this.active = Parameter.$default$active();
    }

    public Parameter(Long id, String name, Substance substance, String unit, Double lowerLimit, Double upperLimit, String testMethod, Integer sortOrder, boolean active) {
        this.id = id;
        this.name = name;
        this.substance = substance;
        this.unit = unit;
        this.lowerLimit = lowerLimit;
        this.upperLimit = upperLimit;
        this.testMethod = testMethod;
        this.sortOrder = sortOrder;
        this.active = active;
    }

    public static class ParameterBuilder {
        private Long id;
        private String name;
        private Substance substance;
        private String unit;
        private Double lowerLimit;
        private Double upperLimit;
        private String testMethod;
        private boolean sortOrder$set;
        private Integer sortOrder$value;
        private boolean active$set;
        private boolean active$value;

        ParameterBuilder() {
        }

        public ParameterBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public ParameterBuilder name(String name) {
            this.name = name;
            return this;
        }

        public ParameterBuilder substance(Substance substance) {
            this.substance = substance;
            return this;
        }

        public ParameterBuilder unit(String unit) {
            this.unit = unit;
            return this;
        }

        public ParameterBuilder lowerLimit(Double lowerLimit) {
            this.lowerLimit = lowerLimit;
            return this;
        }

        public ParameterBuilder upperLimit(Double upperLimit) {
            this.upperLimit = upperLimit;
            return this;
        }

        public ParameterBuilder testMethod(String testMethod) {
            this.testMethod = testMethod;
            return this;
        }

        public ParameterBuilder sortOrder(Integer sortOrder) {
            this.sortOrder$value = sortOrder;
            this.sortOrder$set = true;
            return this;
        }

        public ParameterBuilder active(boolean active) {
            this.active$value = active;
            this.active$set = true;
            return this;
        }

        public Parameter build() {
            Integer sortOrder$value = this.sortOrder$value;
            if (!this.sortOrder$set) {
                sortOrder$value = Parameter.$default$sortOrder();
            }
            boolean active$value = this.active$value;
            if (!this.active$set) {
                active$value = Parameter.$default$active();
            }
            return new Parameter(this.id, this.name, this.substance, this.unit, this.lowerLimit, this.upperLimit, this.testMethod, sortOrder$value, active$value);
        }

        public String toString() {
            return "Parameter.ParameterBuilder(id=" + this.id + ", name=" + this.name + ", substance=" + String.valueOf(this.substance) + ", unit=" + this.unit + ", lowerLimit=" + this.lowerLimit + ", upperLimit=" + this.upperLimit + ", testMethod=" + this.testMethod + ", sortOrder$value=" + this.sortOrder$value + ", active$value=" + this.active$value + ")";
        }
    }
}

