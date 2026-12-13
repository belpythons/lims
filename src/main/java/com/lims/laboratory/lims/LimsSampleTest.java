package com.lims.laboratory.lims;

import com.lims.laboratory.lims.LimsSample;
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
import java.time.LocalDateTime;

@Entity
@Table(name="lims_sample_test")
public class LimsSampleTest {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lims_sample_test_seq")
    @SequenceGenerator(name="lims_sample_test_seq", sequenceName="SEQ_BLIMS_SAMPLE_TEST", allocationSize=1)
    private Long id;
    @ManyToOne(fetch=FetchType.EAGER, optional=false)
    @JoinColumn(name="sample_id")
    private LimsSample sample;
    private String testCode;
    private String description;
    private Integer orderNo;
    private String status;
    private String result;
    private String resultInitial;
    private String resultResampling;
    @Column(length=1000)
    private String remark;
    private String attachmentName;
    private String attachmentPath;
    private String resultUnits;
    private String instrument;
    /** Metode uji yang dipakai - kode dokumen di master {@code QMS_METODE}.
     *  Satu parameter boleh punya banyak metode (R-17), jadi metodenya melekat
     *  pada HASIL UJI, bukan pada definisi parameternya: dua sample dengan
     *  parameter yang sama boleh diukur dengan metode berbeda. */
    private String metodeUji;
    private boolean inService;
    private boolean validationRequired;
    private String enteredBy;
    private LocalDateTime enteredAt;
    private String validatedBy;
    private LocalDateTime validatedAt;
    @Column(length=2000)
    private String rawDataHistory;

    private static Integer $default$orderNo() {
        return 1;
    }

    private static String $default$status() {
        return "Not Started";
    }

    private static boolean $default$inService() {
        return true;
    }

    private static boolean $default$validationRequired() {
        return true;
    }

    public static LimsSampleTestBuilder builder() {
        return new LimsSampleTestBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public LimsSample getSample() {
        return this.sample;
    }

    public String getTestCode() {
        return this.testCode;
    }

    public String getDescription() {
        return this.description;
    }

    public Integer getOrderNo() {
        return this.orderNo;
    }

    public String getStatus() {
        return this.status;
    }

    public String getResult() {
        return this.result;
    }

    public String getResultInitial() {
        return this.resultInitial;
    }

    public String getResultResampling() {
        return this.resultResampling;
    }

    public String getRemark() {
        return this.remark;
    }

    public String getAttachmentName() {
        return this.attachmentName;
    }

    public String getAttachmentPath() {
        return this.attachmentPath;
    }

    public String getResultUnits() {
        return this.resultUnits;
    }

    public String getInstrument() {
        return this.instrument;
    }

    public String getMetodeUji() {
        return this.metodeUji;
    }

    public boolean isInService() {
        return this.inService;
    }

    public boolean isValidationRequired() {
        return this.validationRequired;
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

    public String getRawDataHistory() {
        return this.rawDataHistory;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSample(LimsSample sample) {
        this.sample = sample;
    }

    public void setTestCode(String testCode) {
        this.testCode = testCode;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setOrderNo(Integer orderNo) {
        this.orderNo = orderNo;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public void setResultInitial(String resultInitial) {
        this.resultInitial = resultInitial;
    }

    public void setResultResampling(String resultResampling) {
        this.resultResampling = resultResampling;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public void setAttachmentName(String attachmentName) {
        this.attachmentName = attachmentName;
    }

    public void setAttachmentPath(String attachmentPath) {
        this.attachmentPath = attachmentPath;
    }

    public void setResultUnits(String resultUnits) {
        this.resultUnits = resultUnits;
    }

    public void setInstrument(String instrument) {
        this.instrument = instrument;
    }

    public void setMetodeUji(String metodeUji) {
        this.metodeUji = metodeUji;
    }

    public void setInService(boolean inService) {
        this.inService = inService;
    }

    public void setValidationRequired(boolean validationRequired) {
        this.validationRequired = validationRequired;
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

    public void setRawDataHistory(String rawDataHistory) {
        this.rawDataHistory = rawDataHistory;
    }

    public LimsSampleTest() {
        this.orderNo = LimsSampleTest.$default$orderNo();
        this.status = LimsSampleTest.$default$status();
        this.inService = LimsSampleTest.$default$inService();
        this.validationRequired = LimsSampleTest.$default$validationRequired();
    }

    public LimsSampleTest(Long id, LimsSample sample, String testCode, String description, Integer orderNo, String status, String result, String resultUnits, String instrument, boolean inService, boolean validationRequired, String enteredBy, LocalDateTime enteredAt, String validatedBy, LocalDateTime validatedAt, String rawDataHistory) {
        this.id = id;
        this.sample = sample;
        this.testCode = testCode;
        this.description = description;
        this.orderNo = orderNo;
        this.status = status;
        this.result = result;
        this.resultUnits = resultUnits;
        this.instrument = instrument;
        this.inService = inService;
        this.validationRequired = validationRequired;
        this.enteredBy = enteredBy;
        this.enteredAt = enteredAt;
        this.validatedBy = validatedBy;
        this.validatedAt = validatedAt;
        this.rawDataHistory = rawDataHistory;
    }

    public static class LimsSampleTestBuilder {
        private Long id;
        private LimsSample sample;
        private String testCode;
        private String description;
        private boolean orderNo$set;
        private Integer orderNo$value;
        private boolean status$set;
        private String status$value;
        private String result;
        private String resultUnits;
        private String instrument;
        private boolean inService$set;
        private boolean inService$value;
        private boolean validationRequired$set;
        private boolean validationRequired$value;
        private String enteredBy;
        private LocalDateTime enteredAt;
        private String validatedBy;
        private LocalDateTime validatedAt;
        private String rawDataHistory;

        LimsSampleTestBuilder() {
        }

        public LimsSampleTestBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public LimsSampleTestBuilder sample(LimsSample sample) {
            this.sample = sample;
            return this;
        }

        public LimsSampleTestBuilder testCode(String testCode) {
            this.testCode = testCode;
            return this;
        }

        public LimsSampleTestBuilder description(String description) {
            this.description = description;
            return this;
        }

        public LimsSampleTestBuilder orderNo(Integer orderNo) {
            this.orderNo$value = orderNo;
            this.orderNo$set = true;
            return this;
        }

        public LimsSampleTestBuilder status(String status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public LimsSampleTestBuilder result(String result) {
            this.result = result;
            return this;
        }

        public LimsSampleTestBuilder resultUnits(String resultUnits) {
            this.resultUnits = resultUnits;
            return this;
        }

        public LimsSampleTestBuilder instrument(String instrument) {
            this.instrument = instrument;
            return this;
        }

        public LimsSampleTestBuilder inService(boolean inService) {
            this.inService$value = inService;
            this.inService$set = true;
            return this;
        }

        public LimsSampleTestBuilder validationRequired(boolean validationRequired) {
            this.validationRequired$value = validationRequired;
            this.validationRequired$set = true;
            return this;
        }

        public LimsSampleTestBuilder enteredBy(String enteredBy) {
            this.enteredBy = enteredBy;
            return this;
        }

        public LimsSampleTestBuilder enteredAt(LocalDateTime enteredAt) {
            this.enteredAt = enteredAt;
            return this;
        }

        public LimsSampleTestBuilder validatedBy(String validatedBy) {
            this.validatedBy = validatedBy;
            return this;
        }

        public LimsSampleTestBuilder validatedAt(LocalDateTime validatedAt) {
            this.validatedAt = validatedAt;
            return this;
        }

        public LimsSampleTestBuilder rawDataHistory(String rawDataHistory) {
            this.rawDataHistory = rawDataHistory;
            return this;
        }

        public LimsSampleTest build() {
            Integer orderNo$value = this.orderNo$value;
            if (!this.orderNo$set) {
                orderNo$value = LimsSampleTest.$default$orderNo();
            }
            String status$value = this.status$value;
            if (!this.status$set) {
                status$value = LimsSampleTest.$default$status();
            }
            boolean inService$value = this.inService$value;
            if (!this.inService$set) {
                inService$value = LimsSampleTest.$default$inService();
            }
            boolean validationRequired$value = this.validationRequired$value;
            if (!this.validationRequired$set) {
                validationRequired$value = LimsSampleTest.$default$validationRequired();
            }
            return new LimsSampleTest(this.id, this.sample, this.testCode, this.description, orderNo$value, status$value, this.result, this.resultUnits, this.instrument, inService$value, validationRequired$value, this.enteredBy, this.enteredAt, this.validatedBy, this.validatedAt, this.rawDataHistory);
        }

        public String toString() {
            return "LimsSampleTest.LimsSampleTestBuilder(id=" + this.id + ", sample=" + String.valueOf(this.sample) + ", testCode=" + this.testCode + ", description=" + this.description + ", orderNo$value=" + this.orderNo$value + ", status$value=" + this.status$value + ", result=" + this.result + ", resultUnits=" + this.resultUnits + ", instrument=" + this.instrument + ", inService$value=" + this.inService$value + ", validationRequired$value=" + this.validationRequired$value + ", enteredBy=" + this.enteredBy + ", enteredAt=" + String.valueOf(this.enteredAt) + ", validatedBy=" + this.validatedBy + ", validatedAt=" + String.valueOf(this.validatedAt) + ", rawDataHistory=" + this.rawDataHistory + ")";
        }
    }
}

