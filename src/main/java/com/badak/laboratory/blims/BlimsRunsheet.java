/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.blims;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name="blims_runsheet")
public class BlimsRunsheet {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="blims_runsheet_seq")
    @SequenceGenerator(name="blims_runsheet_seq", sequenceName="SEQ_BLIMS_RUNSHEET", allocationSize=1)
    private Long id;
    @Column(nullable=false, unique=true, length=40)
    private String runCode;
    private String analyst;
    private String instrument;
    private String testCode;
    private LocalDate dateCreated;
    private String runsheetType;
    private String status;

    private static String $default$runsheetType() {
        return "Manual";
    }

    private static String $default$status() {
        return "Not Started";
    }

    public static BlimsRunsheetBuilder builder() {
        return new BlimsRunsheetBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getRunCode() {
        return this.runCode;
    }

    public String getAnalyst() {
        return this.analyst;
    }

    public String getInstrument() {
        return this.instrument;
    }

    public String getTestCode() {
        return this.testCode;
    }

    public LocalDate getDateCreated() {
        return this.dateCreated;
    }

    public String getRunsheetType() {
        return this.runsheetType;
    }

    public String getStatus() {
        return this.status;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setRunCode(String runCode) {
        this.runCode = runCode;
    }

    public void setAnalyst(String analyst) {
        this.analyst = analyst;
    }

    public void setInstrument(String instrument) {
        this.instrument = instrument;
    }

    public void setTestCode(String testCode) {
        this.testCode = testCode;
    }

    public void setDateCreated(LocalDate dateCreated) {
        this.dateCreated = dateCreated;
    }

    public void setRunsheetType(String runsheetType) {
        this.runsheetType = runsheetType;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BlimsRunsheet() {
        this.runsheetType = BlimsRunsheet.$default$runsheetType();
        this.status = BlimsRunsheet.$default$status();
    }

    public BlimsRunsheet(Long id, String runCode, String analyst, String instrument, String testCode, LocalDate dateCreated, String runsheetType, String status) {
        this.id = id;
        this.runCode = runCode;
        this.analyst = analyst;
        this.instrument = instrument;
        this.testCode = testCode;
        this.dateCreated = dateCreated;
        this.runsheetType = runsheetType;
        this.status = status;
    }

    public static class BlimsRunsheetBuilder {
        private Long id;
        private String runCode;
        private String analyst;
        private String instrument;
        private String testCode;
        private LocalDate dateCreated;
        private boolean runsheetType$set;
        private String runsheetType$value;
        private boolean status$set;
        private String status$value;

        BlimsRunsheetBuilder() {
        }

        public BlimsRunsheetBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public BlimsRunsheetBuilder runCode(String runCode) {
            this.runCode = runCode;
            return this;
        }

        public BlimsRunsheetBuilder analyst(String analyst) {
            this.analyst = analyst;
            return this;
        }

        public BlimsRunsheetBuilder instrument(String instrument) {
            this.instrument = instrument;
            return this;
        }

        public BlimsRunsheetBuilder testCode(String testCode) {
            this.testCode = testCode;
            return this;
        }

        public BlimsRunsheetBuilder dateCreated(LocalDate dateCreated) {
            this.dateCreated = dateCreated;
            return this;
        }

        public BlimsRunsheetBuilder runsheetType(String runsheetType) {
            this.runsheetType$value = runsheetType;
            this.runsheetType$set = true;
            return this;
        }

        public BlimsRunsheetBuilder status(String status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public BlimsRunsheet build() {
            String runsheetType$value = this.runsheetType$value;
            if (!this.runsheetType$set) {
                runsheetType$value = BlimsRunsheet.$default$runsheetType();
            }
            String status$value = this.status$value;
            if (!this.status$set) {
                status$value = BlimsRunsheet.$default$status();
            }
            return new BlimsRunsheet(this.id, this.runCode, this.analyst, this.instrument, this.testCode, this.dateCreated, runsheetType$value, status$value);
        }

        public String toString() {
            return "BlimsRunsheet.BlimsRunsheetBuilder(id=" + this.id + ", runCode=" + this.runCode + ", analyst=" + this.analyst + ", instrument=" + this.instrument + ", testCode=" + this.testCode + ", dateCreated=" + String.valueOf(this.dateCreated) + ", runsheetType$value=" + this.runsheetType$value + ", status$value=" + this.status$value + ")";
        }
    }
}

