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
import java.time.DayOfWeek;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name="lab_routine_schedule")
public class RoutineSchedule {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_routine_schedule_seq")
    @SequenceGenerator(name="lab_routine_schedule_seq", sequenceName="SEQ_LAB_ROUTINE_SCHEDULE", allocationSize=1)
    private Long id;
    @Enumerated(value=EnumType.STRING)
    @Column(name="day_of_week", nullable=false, length=12)
    private DayOfWeek dayOfWeek;
    @Enumerated(value=EnumType.STRING)
    @Column(nullable=false, length=12)
    private Shift shift;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="substance_id", nullable=false)
    private Substance substance;
    @ManyToMany(fetch=FetchType.EAGER)
    @JoinTable(name="lab_routine_schedule_param", joinColumns={@JoinColumn(name="schedule_id")}, inverseJoinColumns={@JoinColumn(name="parameter_id")})
    private Set<Parameter> parameters;
    @Column(name="is_active")
    private boolean active;

    private static Set<Parameter> $default$parameters() {
        return new HashSet<Parameter>();
    }

    private static boolean $default$active() {
        return true;
    }

    public static RoutineScheduleBuilder builder() {
        return new RoutineScheduleBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public DayOfWeek getDayOfWeek() {
        return this.dayOfWeek;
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

    public void setDayOfWeek(DayOfWeek dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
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

    public RoutineSchedule() {
        this.parameters = RoutineSchedule.$default$parameters();
        this.active = RoutineSchedule.$default$active();
    }

    public RoutineSchedule(Long id, DayOfWeek dayOfWeek, Shift shift, Substance substance, Set<Parameter> parameters, boolean active) {
        this.id = id;
        this.dayOfWeek = dayOfWeek;
        this.shift = shift;
        this.substance = substance;
        this.parameters = parameters;
        this.active = active;
    }

    public static class RoutineScheduleBuilder {
        private Long id;
        private DayOfWeek dayOfWeek;
        private Shift shift;
        private Substance substance;
        private boolean parameters$set;
        private Set<Parameter> parameters$value;
        private boolean active$set;
        private boolean active$value;

        RoutineScheduleBuilder() {
        }

        public RoutineScheduleBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public RoutineScheduleBuilder dayOfWeek(DayOfWeek dayOfWeek) {
            this.dayOfWeek = dayOfWeek;
            return this;
        }

        public RoutineScheduleBuilder shift(Shift shift) {
            this.shift = shift;
            return this;
        }

        public RoutineScheduleBuilder substance(Substance substance) {
            this.substance = substance;
            return this;
        }

        public RoutineScheduleBuilder parameters(Set<Parameter> parameters) {
            this.parameters$value = parameters;
            this.parameters$set = true;
            return this;
        }

        public RoutineScheduleBuilder active(boolean active) {
            this.active$value = active;
            this.active$set = true;
            return this;
        }

        public RoutineSchedule build() {
            Set<Parameter> parameters$value = this.parameters$value;
            if (!this.parameters$set) {
                parameters$value = RoutineSchedule.$default$parameters();
            }
            boolean active$value = this.active$value;
            if (!this.active$set) {
                active$value = RoutineSchedule.$default$active();
            }
            return new RoutineSchedule(this.id, this.dayOfWeek, this.shift, this.substance, parameters$value, active$value);
        }

        public String toString() {
            return "RoutineSchedule.RoutineScheduleBuilder(id=" + this.id + ", dayOfWeek=" + String.valueOf(this.dayOfWeek) + ", shift=" + String.valueOf((Object)this.shift) + ", substance=" + String.valueOf(this.substance) + ", parameters$value=" + String.valueOf(this.parameters$value) + ", active$value=" + this.active$value + ")";
        }
    }
}

