/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.LhuForm;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name="lhu_details")
public class LhuDetail {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lhu_details_seq")
    @SequenceGenerator(name="lhu_details_seq", sequenceName="SEQ_LHU_DETAILS", allocationSize=1)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="lhu_form_id", nullable=false)
    private LhuForm lhuForm;
    @Column(name="parameter_code", nullable=false, length=30)
    private String parameterCode;
    @Column(name="parameter_name", nullable=false, length=200)
    private String parameterName;
    @Column(name="test_result", length=100)
    private String testResult;
    @Column(length=50)
    private String unit;
    @Column(name="standard_value", length=100)
    private String standardValue;
    @Column(name="min_value", precision=15, scale=6)
    private BigDecimal minValue;
    @Column(name="max_value", precision=15, scale=6)
    private BigDecimal maxValue;
    @Enumerated(value=EnumType.STRING)
    @Column(name="result_status", length=20)
    private ResultStatus resultStatus;
    @Column(name="notes", length=500)
    private String notes;
    @Column(name="sort_order")
    private Integer sortOrder;

    public static LhuDetailBuilder builder() {
        return new LhuDetailBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public LhuForm getLhuForm() {
        return this.lhuForm;
    }

    public String getParameterCode() {
        return this.parameterCode;
    }

    public String getParameterName() {
        return this.parameterName;
    }

    public String getTestResult() {
        return this.testResult;
    }

    public String getUnit() {
        return this.unit;
    }

    public String getStandardValue() {
        return this.standardValue;
    }

    public BigDecimal getMinValue() {
        return this.minValue;
    }

    public BigDecimal getMaxValue() {
        return this.maxValue;
    }

    public ResultStatus getResultStatus() {
        return this.resultStatus;
    }

    public String getNotes() {
        return this.notes;
    }

    public Integer getSortOrder() {
        return this.sortOrder;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setLhuForm(LhuForm lhuForm) {
        this.lhuForm = lhuForm;
    }

    public void setParameterCode(String parameterCode) {
        this.parameterCode = parameterCode;
    }

    public void setParameterName(String parameterName) {
        this.parameterName = parameterName;
    }

    public void setTestResult(String testResult) {
        this.testResult = testResult;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public void setStandardValue(String standardValue) {
        this.standardValue = standardValue;
    }

    public void setMinValue(BigDecimal minValue) {
        this.minValue = minValue;
    }

    public void setMaxValue(BigDecimal maxValue) {
        this.maxValue = maxValue;
    }

    public void setResultStatus(ResultStatus resultStatus) {
        this.resultStatus = resultStatus;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public LhuDetail() {
    }

    public LhuDetail(Long id, LhuForm lhuForm, String parameterCode, String parameterName, String testResult, String unit, String standardValue, BigDecimal minValue, BigDecimal maxValue, ResultStatus resultStatus, String notes, Integer sortOrder) {
        this.id = id;
        this.lhuForm = lhuForm;
        this.parameterCode = parameterCode;
        this.parameterName = parameterName;
        this.testResult = testResult;
        this.unit = unit;
        this.standardValue = standardValue;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.resultStatus = resultStatus;
        this.notes = notes;
        this.sortOrder = sortOrder;
    }

    public static class LhuDetailBuilder {
        private Long id;
        private LhuForm lhuForm;
        private String parameterCode;
        private String parameterName;
        private String testResult;
        private String unit;
        private String standardValue;
        private BigDecimal minValue;
        private BigDecimal maxValue;
        private ResultStatus resultStatus;
        private String notes;
        private Integer sortOrder;

        LhuDetailBuilder() {
        }

        public LhuDetailBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public LhuDetailBuilder lhuForm(LhuForm lhuForm) {
            this.lhuForm = lhuForm;
            return this;
        }

        public LhuDetailBuilder parameterCode(String parameterCode) {
            this.parameterCode = parameterCode;
            return this;
        }

        public LhuDetailBuilder parameterName(String parameterName) {
            this.parameterName = parameterName;
            return this;
        }

        public LhuDetailBuilder testResult(String testResult) {
            this.testResult = testResult;
            return this;
        }

        public LhuDetailBuilder unit(String unit) {
            this.unit = unit;
            return this;
        }

        public LhuDetailBuilder standardValue(String standardValue) {
            this.standardValue = standardValue;
            return this;
        }

        public LhuDetailBuilder minValue(BigDecimal minValue) {
            this.minValue = minValue;
            return this;
        }

        public LhuDetailBuilder maxValue(BigDecimal maxValue) {
            this.maxValue = maxValue;
            return this;
        }

        public LhuDetailBuilder resultStatus(ResultStatus resultStatus) {
            this.resultStatus = resultStatus;
            return this;
        }

        public LhuDetailBuilder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public LhuDetailBuilder sortOrder(Integer sortOrder) {
            this.sortOrder = sortOrder;
            return this;
        }

        public LhuDetail build() {
            return new LhuDetail(this.id, this.lhuForm, this.parameterCode, this.parameterName, this.testResult, this.unit, this.standardValue, this.minValue, this.maxValue, this.resultStatus, this.notes, this.sortOrder);
        }

        public String toString() {
            return "LhuDetail.LhuDetailBuilder(id=" + this.id + ", lhuForm=" + String.valueOf(this.lhuForm) + ", parameterCode=" + this.parameterCode + ", parameterName=" + this.parameterName + ", testResult=" + this.testResult + ", unit=" + this.unit + ", standardValue=" + this.standardValue + ", minValue=" + String.valueOf(this.minValue) + ", maxValue=" + String.valueOf(this.maxValue) + ", resultStatus=" + String.valueOf((Object)this.resultStatus) + ", notes=" + this.notes + ", sortOrder=" + this.sortOrder + ")";
        }
    }

    public static enum ResultStatus {
        PASS,
        FAIL,
        INCONCLUSIVE,
        NOT_TESTED;

    }
}

