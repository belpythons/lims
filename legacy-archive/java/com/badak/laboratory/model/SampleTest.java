/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.model;

import com.badak.laboratory.model.Parameter;
import com.badak.laboratory.model.Sample;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.Lob;
import javax.persistence.ManyToOne;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.persistence.Transient;
import java.time.LocalDateTime;

@Entity
@Table(name="lab_sample_test")
public class SampleTest {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_sample_test_seq")
    @SequenceGenerator(name="lab_sample_test_seq", sequenceName="SEQ_LAB_SAMPLE_TEST", allocationSize=1)
    private Long id;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="sample_id")
    private Sample sample;
    @ManyToOne(fetch=FetchType.EAGER)
    @JoinColumn(name="parameter_id")
    private Parameter parameter;
    @Column(name="result_value")
    private Double resultValue;
    @Column(name="result_text", length=120)
    private String resultText;
    @Column(length=20)
    private String status;
    @Lob
    @Column(name="raw_data", columnDefinition="CLOB")
    private String rawData;
    @Lob
    @Column(name="raw_data_history", columnDefinition="CLOB")
    private String rawDataHistory;
    @Column(name="entered_by", length=60)
    private String enteredBy;
    @Column(name="entered_at")
    private LocalDateTime enteredAt;
    @Column(name="validated_by", length=60)
    private String validatedBy;
    @Column(name="validated_at")
    private LocalDateTime validatedAt;
    @Column(name="approved_by", length=60)
    private String approvedBy;
    @Column(name="approved_at")
    private LocalDateTime approvedAt;
    @Column(name="remark", length=400)
    private String remark;

    @Transient
    public boolean isWithinSpec() {
        if (this.resultValue == null || this.parameter == null) {
            return true;
        }
        Double lo = this.parameter.getLowerLimit();
        Double hi = this.parameter.getUpperLimit();
        if (lo != null && this.resultValue < lo) {
            return false;
        }
        return hi == null || !(this.resultValue > hi);
    }

    private static String $default$status() {
        return "PENDING";
    }

    public static SampleTestBuilder builder() {
        return new SampleTestBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public Sample getSample() {
        return this.sample;
    }

    public Parameter getParameter() {
        return this.parameter;
    }

    public Double getResultValue() {
        return this.resultValue;
    }

    public String getResultText() {
        return this.resultText;
    }

    public String getStatus() {
        return this.status;
    }

    public String getRawData() {
        return this.rawData;
    }

    public String getRawDataHistory() {
        return this.rawDataHistory;
    }

    public String getEnteredBy() {
        return this.enteredBy;
    }

    public LocalDateTime getEnteredAt() {
        return this.enteredAt;
    }

    public String getValidatedBy() {
        return this.validatedBy;
    }

    public LocalDateTime getValidatedAt() {
        return this.validatedAt;
    }

    public String getApprovedBy() {
        return this.approvedBy;
    }

    public LocalDateTime getApprovedAt() {
        return this.approvedAt;
    }

    public String getRemark() {
        return this.remark;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSample(Sample sample) {
        this.sample = sample;
    }

    public void setParameter(Parameter parameter) {
        this.parameter = parameter;
    }

    public void setResultValue(Double resultValue) {
        this.resultValue = resultValue;
    }

    public void setResultText(String resultText) {
        this.resultText = resultText;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setRawData(String rawData) {
        this.rawData = rawData;
    }

    public void setRawDataHistory(String rawDataHistory) {
        this.rawDataHistory = rawDataHistory;
    }

    public void setEnteredBy(String enteredBy) {
        this.enteredBy = enteredBy;
    }

    public void setEnteredAt(LocalDateTime enteredAt) {
        this.enteredAt = enteredAt;
    }

    public void setValidatedBy(String validatedBy) {
        this.validatedBy = validatedBy;
    }

    public void setValidatedAt(LocalDateTime validatedAt) {
        this.validatedAt = validatedAt;
    }

    public void setApprovedBy(String approvedBy) {
        this.approvedBy = approvedBy;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public SampleTest() {
        this.status = SampleTest.$default$status();
    }

    public SampleTest(Long id, Sample sample, Parameter parameter, Double resultValue, String resultText, String status, String rawData, String rawDataHistory, String enteredBy, LocalDateTime enteredAt, String validatedBy, LocalDateTime validatedAt, String approvedBy, LocalDateTime approvedAt, String remark) {
        this.id = id;
        this.sample = sample;
        this.parameter = parameter;
        this.resultValue = resultValue;
        this.resultText = resultText;
        this.status = status;
        this.rawData = rawData;
        this.rawDataHistory = rawDataHistory;
        this.enteredBy = enteredBy;
        this.enteredAt = enteredAt;
        this.validatedBy = validatedBy;
        this.validatedAt = validatedAt;
        this.approvedBy = approvedBy;
        this.approvedAt = approvedAt;
        this.remark = remark;
    }

    public static class SampleTestBuilder {
        private Long id;
        private Sample sample;
        private Parameter parameter;
        private Double resultValue;
        private String resultText;
        private boolean status$set;
        private String status$value;
        private String rawData;
        private String rawDataHistory;
        private String enteredBy;
        private LocalDateTime enteredAt;
        private String validatedBy;
        private LocalDateTime validatedAt;
        private String approvedBy;
        private LocalDateTime approvedAt;
        private String remark;

        SampleTestBuilder() {
        }

        public SampleTestBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public SampleTestBuilder sample(Sample sample) {
            this.sample = sample;
            return this;
        }

        public SampleTestBuilder parameter(Parameter parameter) {
            this.parameter = parameter;
            return this;
        }

        public SampleTestBuilder resultValue(Double resultValue) {
            this.resultValue = resultValue;
            return this;
        }

        public SampleTestBuilder resultText(String resultText) {
            this.resultText = resultText;
            return this;
        }

        public SampleTestBuilder status(String status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public SampleTestBuilder rawData(String rawData) {
            this.rawData = rawData;
            return this;
        }

        public SampleTestBuilder rawDataHistory(String rawDataHistory) {
            this.rawDataHistory = rawDataHistory;
            return this;
        }

        public SampleTestBuilder enteredBy(String enteredBy) {
            this.enteredBy = enteredBy;
            return this;
        }

        public SampleTestBuilder enteredAt(LocalDateTime enteredAt) {
            this.enteredAt = enteredAt;
            return this;
        }

        public SampleTestBuilder validatedBy(String validatedBy) {
            this.validatedBy = validatedBy;
            return this;
        }

        public SampleTestBuilder validatedAt(LocalDateTime validatedAt) {
            this.validatedAt = validatedAt;
            return this;
        }

        public SampleTestBuilder approvedBy(String approvedBy) {
            this.approvedBy = approvedBy;
            return this;
        }

        public SampleTestBuilder approvedAt(LocalDateTime approvedAt) {
            this.approvedAt = approvedAt;
            return this;
        }

        public SampleTestBuilder remark(String remark) {
            this.remark = remark;
            return this;
        }

        public SampleTest build() {
            String status$value = this.status$value;
            if (!this.status$set) {
                status$value = SampleTest.$default$status();
            }
            return new SampleTest(this.id, this.sample, this.parameter, this.resultValue, this.resultText, status$value, this.rawData, this.rawDataHistory, this.enteredBy, this.enteredAt, this.validatedBy, this.validatedAt, this.approvedBy, this.approvedAt, this.remark);
        }

        public String toString() {
            return "SampleTest.SampleTestBuilder(id=" + this.id + ", sample=" + String.valueOf(this.sample) + ", parameter=" + String.valueOf(this.parameter) + ", resultValue=" + this.resultValue + ", resultText=" + this.resultText + ", status$value=" + this.status$value + ", rawData=" + this.rawData + ", rawDataHistory=" + this.rawDataHistory + ", enteredBy=" + this.enteredBy + ", enteredAt=" + String.valueOf(this.enteredAt) + ", validatedBy=" + this.validatedBy + ", validatedAt=" + String.valueOf(this.validatedAt) + ", approvedBy=" + this.approvedBy + ", approvedAt=" + String.valueOf(this.approvedAt) + ", remark=" + this.remark + ")";
        }
    }
}

