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
@Table(name="lab_worker")
public class Worker {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_worker_seq")
    @SequenceGenerator(name="lab_worker_seq", sequenceName="SEQ_LAB_WORKER", allocationSize=1)
    private Long id;
    @Column(nullable=false, length=120)
    private String name;
    @Column(length=30)
    private String nopeg;
    @Column(length=120)
    private String section;
    @Column(length=120)
    private String department;
    @Column(length=120)
    private String jabatan;
    @Column(name="is_active")
    private boolean active;

    public String getLabel() {
        return this.name + (String)(this.nopeg != null ? " (" + this.nopeg + ")" : "");
    }

    private static boolean $default$active() {
        return true;
    }

    public static WorkerBuilder builder() {
        return new WorkerBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getName() {
        return this.name;
    }

    public String getNopeg() {
        return this.nopeg;
    }

    public String getSection() {
        return this.section;
    }

    public String getDepartment() {
        return this.department;
    }

    public String getJabatan() {
        return this.jabatan;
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

    public void setNopeg(String nopeg) {
        this.nopeg = nopeg;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public void setJabatan(String jabatan) {
        this.jabatan = jabatan;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Worker() {
        this.active = Worker.$default$active();
    }

    public Worker(Long id, String name, String nopeg, String section, String department, String jabatan, boolean active) {
        this.id = id;
        this.name = name;
        this.nopeg = nopeg;
        this.section = section;
        this.department = department;
        this.jabatan = jabatan;
        this.active = active;
    }

    public static class WorkerBuilder {
        private Long id;
        private String name;
        private String nopeg;
        private String section;
        private String department;
        private String jabatan;
        private boolean active$set;
        private boolean active$value;

        WorkerBuilder() {
        }

        public WorkerBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public WorkerBuilder name(String name) {
            this.name = name;
            return this;
        }

        public WorkerBuilder nopeg(String nopeg) {
            this.nopeg = nopeg;
            return this;
        }

        public WorkerBuilder section(String section) {
            this.section = section;
            return this;
        }

        public WorkerBuilder department(String department) {
            this.department = department;
            return this;
        }

        public WorkerBuilder jabatan(String jabatan) {
            this.jabatan = jabatan;
            return this;
        }

        public WorkerBuilder active(boolean active) {
            this.active$value = active;
            this.active$set = true;
            return this;
        }

        public Worker build() {
            boolean active$value = this.active$value;
            if (!this.active$set) {
                active$value = Worker.$default$active();
            }
            return new Worker(this.id, this.name, this.nopeg, this.section, this.department, this.jabatan, active$value);
        }

        public String toString() {
            return "Worker.WorkerBuilder(id=" + this.id + ", name=" + this.name + ", nopeg=" + this.nopeg + ", section=" + this.section + ", department=" + this.department + ", jabatan=" + this.jabatan + ", active$value=" + this.active$value + ")";
        }
    }
}

