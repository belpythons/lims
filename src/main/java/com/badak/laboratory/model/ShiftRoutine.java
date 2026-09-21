/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Parameter;
import com.badak.laboratory.model.Shift;
import com.badak.laboratory.model.Substance;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.JoinTable;
import javax.persistence.ManyToMany;
import javax.persistence.ManyToOne;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="lab_shift_routine")
public class ShiftRoutine {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_shift_routine_seq")
    @SequenceGenerator(name="lab_shift_routine_seq", sequenceName="SEQ_LAB_SHIFT_ROUTINE", allocationSize=1)
    private Long id;
    @Enumerated(value=EnumType.STRING)
    @Column(nullable=false, length=12)
    private Shift shift;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="substance_id", nullable=false)
    private Substance substance;
    @ManyToMany(fetch=FetchType.EAGER)
    @JoinTable(name="lab_shift_routine_param", joinColumns={@JoinColumn(name="shift_routine_id")}, inverseJoinColumns={@JoinColumn(name="parameter_id")})
    private Set<Parameter> parameters;
    @Column(name="is_active")
    private boolean active;

    private static Set<Parameter> $default$parameters() {
        return new HashSet<Parameter>();
    }

    private static boolean $default$active() {
        return true;
    }

    public static ShiftRoutineBuilder builder() {
        return new ShiftRoutineBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public Shift getShift() {
        return this.shift;
    }

    public Substance getSubstance() {
        return this.substance;
    }

    public Set<Parameter> getParameters() {
        return this.parameters;
    }

    public boolean isActive() {
        return this.active;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setShift(Shift shift) {
        this.shift = shift;
    }

    public void setSubstance(Substance substance) {
        this.substance = substance;
    }

    public void setParameters(Set<Parameter> parameters) {
        this.parameters = parameters;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public ShiftRoutine() {
        this.parameters = ShiftRoutine.$default$parameters();
        this.active = ShiftRoutine.$default$active();
    }

    public ShiftRoutine(Long id, Shift shift, Substance substance, Set<Parameter> parameters, boolean active) {
        this.id = id;
        this.shift = shift;
        this.substance = substance;
        this.parameters = parameters;
        this.active = active;
    }

    public static class ShiftRoutineBuilder {
        private Long id;
        private Shift shift;
        private Substance substance;
        private boolean parameters$set;
        private Set<Parameter> parameters$value;
        private boolean active$set;
        private boolean active$value;

        ShiftRoutineBuilder() {
        }

        public ShiftRoutineBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public ShiftRoutineBuilder shift(Shift shift) {
            this.shift = shift;
            return this;
        }

        public ShiftRoutineBuilder substance(Substance substance) {
            this.substance = substance;
            return this;
        }

        public ShiftRoutineBuilder parameters(Set<Parameter> parameters) {
            this.parameters$value = parameters;
            this.parameters$set = true;
            return this;
        }

        public ShiftRoutineBuilder active(boolean active) {
            this.active$value = active;
            this.active$set = true;
            return this;
        }

        public ShiftRoutine build() {
            Set<Parameter> parameters$value = this.parameters$value;
            if (!this.parameters$set) {
                parameters$value = ShiftRoutine.$default$parameters();
            }
            boolean active$value = this.active$value;
            if (!this.active$set) {
                active$value = ShiftRoutine.$default$active();
            }
            return new ShiftRoutine(this.id, this.shift, this.substance, parameters$value, active$value);
        }

        public String toString() {
            return "ShiftRoutine.ShiftRoutineBuilder(id=" + this.id + ", shift=" + String.valueOf((Object)this.shift) + ", substance=" + String.valueOf(this.substance) + ", parameters$value=" + String.valueOf(this.parameters$value) + ", active$value=" + this.active$value + ")";
        }
    }
}

