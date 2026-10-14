package com.badak.laboratory.blims;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name="blims_sample")
public class BlimsSample {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="blims_sample_seq")
    @SequenceGenerator(name="blims_sample_seq", sequenceName="SEQ_BLIMS_SAMPLE", allocationSize=1)
    private Long id;
    @Column(nullable=false, unique=true, length=30)
    private String sampleCode;
    private String batchCode;
    private String substanceCode;
    private String sampleType;
    private String submitterCode;
    private String submitterPhone;
    private String submitterEmail;
    private String analyst;
    private boolean highPriority;
    private boolean selectiveTesting;
    private Double sampleSize;
    private String sizeUnit;
    private String containerType;
    private String storageLocation;
    private String site;
    private LocalDate dateOfSampling;
    private String timeSampled;
    private LocalDate dueDate;
    private LocalDate availableDate;
    private LocalDate targetCompletionDate;
    private String courier;
    private String lotNumber;
    @Column(length=2000)
    private String description;
    private String quoteReference;
    private String attachmentName;
    private String attachmentPath;
    private String source;
    private String status;
    private LocalDateTime registeredAt;
    private String registeredBy;
    private LocalDateTime receivedAt;
    private LocalDateTime preparedAt;
    private LocalDateTime approvedAt;
    private String approvedBy;
    private String location;
    /**
     * Jejak otomatis sample: persetujuan atasan, "REGISTER RUTIN: ...",
     * "IMPOR GC: rata-rata dari injeksi ...".
     *
     * <p>Dilebarkan dari 2000 (21 Agu 2026). Satu baris jejak impor GC memuat
     * nama berkas keluaran alat yang panjang, jadi 2000 karakter cuma cukup
     * untuk sekitar sepuluh impor. Sesudah itu penyimpanan GAGAL dengan
     * "Value too long for column NOTES" dan tombol Terapkan balas 500 - bukan
     * pesan yang bisa dimengerti analis, dan hasil ujinya tidak jadi tersimpan.
     *
     * <p><b>Kenapa 4000 dan bukan lebih.</b> Sempat 8000, lalu diturunkan waktu
     * DDL Oracle-nya dibuat: {@code VARCHAR2} di Oracle 11g dibatasi <b>4000
     * bita</b>, dan Hibernate memetakan apa pun di atas itu ke tipe
     * {@code LONG} - tipe usang yang cuma boleh satu per tabel dan tidak bisa
     * dipakai di kebanyakan ekspresi SQL. 4000 membuat kolomnya tetap
     * {@code VARCHAR2} biasa di Oracle sekaligus {@code VARCHAR} di H2.
     *
     * <p>Perhatikan satuannya: <b>bita, bukan karakter</b>. Basis data Oracle-nya
     * AL32UTF8, dan em-dash pada setiap baris jejak makan 3 bita. Karena itu
     * {@code BlimsService.rapikanCatatan} memangkas berdasarkan panjang UTF-8,
     * bukan {@code String.length()}, dengan sisa ruang sebagai pengaman.
     */
    @Column(length=4000)
    private String notes;
    // === Register Non-Routine Sample: field tambahan (additive; di-set via setter) ===
    private String analysisType;
    private Integer amountOfSample;
    private String plant;
    @Column(name="unit_name")
    private String unitName;
    @Column(name="sub_unit")
    private String subUnit;
    private LocalDate issueDate;
    private String targetCompletionTime;

    // === Alur persetujuan atasan: field tambahan (additive; di-set via setter) ===
    /* Menggantikan kotak centang High Priority. Nilai: "Normal", "High Priority",
       "Critical". Field boolean highPriority di atas TETAP diisi (turunan dari
       priority) supaya kode lama yang membacanya tidak berubah perilaku. */
    private String priority;
    private LocalDateTime submittedAt;
    private String submittedBy;
    private LocalDateTime superiorApprovedAt;
    private String superiorApprovedBy;
    @Column(length=500)
    private String superiorNote;
    /* Employee Number submitter, diambil dari pemilih karyawan di form Register.
       Dipakai mencari atasan lewat POS_REPORT_TO di Oracle HR. Sample lama tidak
       punya ini, jadi pencarian atasan jatuh ke pencocokan nama. */
    private String submitterNik;
    /* Atasan yang harus menyetujui, DIBEKUKAN saat submit. Sengaja disalin ke
       sini, bukan dicari ulang tiap kali halaman dibuka: kalau orangnya pindah
       jabatan atau HR tidak terjangkau, riwayat persetujuan tetap terbaca. */
    private String superiorNik;
    private String superiorName;
    private String superiorEmail;
    private String superiorPosition;
    /* Satu jabatan atasan bisa dipegang lebih dari satu orang, dan SEMUANYA
       dikirimi surel permintaan persetujuan. Karena itu hak menyetujui juga
       harus dipegang mereka semua, bukan cuma superiorNik yang kebetulan
       pertama secara alfabet. Disimpan sebagai daftar NIK dipisah koma. */
    @Column(length=200)
    private String superiorNikList;
    /* Hasil pengiriman surel pemberitahuan ke atasan: TERKIRIM / GAGAL: <sebab> /
       MATI (fitur dimatikan) / TANPA ALAMAT. Kegagalan surel TIDAK boleh
       menggagalkan submit - statusnya cuma dicatat di sini dan ditampilkan. */
    @Column(length=300)
    private String approvalMailStatus;

    /* ---- Approval AKHIR (setelah Validation) ----
       Penyetujunya BUKAN atasan langsung pendaftar, melainkan manajer
       laboratorium di atasnya -- ini persetujuan pelepasan hasil uji, bukan
       persetujuan pengambilan sample, jadi wewenangnya beda. Sama seperti
       persetujuan atasan, identitasnya DIBEKUKAN saat sample masuk tahap ini
       supaya riwayatnya tetap terbaca kalau orangnya pindah jabatan. */
    private String finalApproverNik;
    private String finalApproverName;
    private String finalApproverEmail;
    private String finalApproverPosition;
    @Column(length=200)
    private String finalApproverNikList;
    @Column(length=300)
    private String finalMailStatus;

    public String getSubmitterNik() { return this.submitterNik; }
    public void setSubmitterNik(String submitterNik) { this.submitterNik = submitterNik; }
    public String getSuperiorNik() { return this.superiorNik; }
    public void setSuperiorNik(String superiorNik) { this.superiorNik = superiorNik; }
    public String getSuperiorName() { return this.superiorName; }
    public void setSuperiorName(String superiorName) { this.superiorName = superiorName; }
    public String getSuperiorEmail() { return this.superiorEmail; }
    public void setSuperiorEmail(String superiorEmail) { this.superiorEmail = superiorEmail; }
    public String getSuperiorPosition() { return this.superiorPosition; }
    public void setSuperiorPosition(String superiorPosition) { this.superiorPosition = superiorPosition; }
    public String getSuperiorNikList() { return this.superiorNikList; }
    public void setSuperiorNikList(String superiorNikList) { this.superiorNikList = superiorNikList; }
    public String getFinalApproverNik() { return this.finalApproverNik; }
    public void setFinalApproverNik(String v) { this.finalApproverNik = v; }
    public String getFinalApproverName() { return this.finalApproverName; }
    public void setFinalApproverName(String v) { this.finalApproverName = v; }
    public String getFinalApproverEmail() { return this.finalApproverEmail; }
    public void setFinalApproverEmail(String v) { this.finalApproverEmail = v; }
    public String getFinalApproverPosition() { return this.finalApproverPosition; }
    public void setFinalApproverPosition(String v) { this.finalApproverPosition = v; }
    public String getFinalApproverNikList() { return this.finalApproverNikList; }
    public void setFinalApproverNikList(String v) { this.finalApproverNikList = v; }
    public String getFinalMailStatus() { return this.finalMailStatus; }
    public void setFinalMailStatus(String v) { this.finalMailStatus = v; }
    public String getApprovalMailStatus() { return this.approvalMailStatus; }
    public void setApprovalMailStatus(String approvalMailStatus) { this.approvalMailStatus = approvalMailStatus; }

    public String getPriority() { return this.priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public LocalDateTime getSubmittedAt() { return this.submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
    public String getSubmittedBy() { return this.submittedBy; }
    public void setSubmittedBy(String submittedBy) { this.submittedBy = submittedBy; }
    public LocalDateTime getSuperiorApprovedAt() { return this.superiorApprovedAt; }
    public void setSuperiorApprovedAt(LocalDateTime superiorApprovedAt) { this.superiorApprovedAt = superiorApprovedAt; }
    public String getSuperiorApprovedBy() { return this.superiorApprovedBy; }
    public void setSuperiorApprovedBy(String superiorApprovedBy) { this.superiorApprovedBy = superiorApprovedBy; }
    public String getSuperiorNote() { return this.superiorNote; }
    public void setSuperiorNote(String superiorNote) { this.superiorNote = superiorNote; }

    public String getAnalysisType() { return this.analysisType; }
    public void setAnalysisType(String analysisType) { this.analysisType = analysisType; }
    public Integer getAmountOfSample() { return this.amountOfSample; }
    public void setAmountOfSample(Integer amountOfSample) { this.amountOfSample = amountOfSample; }
    public String getPlant() { return this.plant; }
    public void setPlant(String plant) { this.plant = plant; }
    public String getUnitName() { return this.unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }
    public String getSubUnit() { return this.subUnit; }
    public void setSubUnit(String subUnit) { this.subUnit = subUnit; }
    public LocalDate getIssueDate() { return this.issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }
    public String getTargetCompletionTime() { return this.targetCompletionTime; }
    public void setTargetCompletionTime(String targetCompletionTime) { this.targetCompletionTime = targetCompletionTime; }

    private static boolean $default$highPriority() {
        return false;
    }

    private static boolean $default$selectiveTesting() {
        return false;
    }

    private static String $default$sizeUnit() {
        return "ml";
    }

    private static String $default$site() {
        return "Lakeville";
    }

    private static String $default$source() {
        return "Manual";
    }

    private static String $default$status() {
        return "Registered";
    }

    public static BlimsSampleBuilder builder() {
        return new BlimsSampleBuilder();
    }

    public Long getId() {
        return this.id;
    }

    public String getSampleCode() {
        return this.sampleCode;
    }

    /** Awalan kode sementara: sample code resmi (B26-304-0001) baru dibuat saat
        sample diterima lab di Reception (permintaan Lab 14-10). */
    public static final String AWALAN_SEMENTARA = "TMP-";

    public static String kodeSementara() {
        return AWALAN_SEMENTARA + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    /** true = belum diterima lab, sample code resmi belum dibuat. */
    public boolean isKodeSementara() {
        return this.sampleCode != null && this.sampleCode.startsWith(AWALAN_SEMENTARA);
    }

    /** Untuk tampilan: kode resmi, atau kosong selama masih kode sementara. */
    public String getKodeTampil() {
        return this.isKodeSementara() ? "" : this.sampleCode;
    }

    public String getBatchCode() {
        return this.batchCode;
    }

    /**
     * Sample rutin atau bukan. Bukan kolom baru: dibaca dari nomor RLS-nya,
     * karena jatah nomornya memang sudah dipisah sejak awal - 1..5000
     * non-rutin, 5001 ke atas rutin (lihat {@code BlimsService.nextRlsNumber}).
     * Menambah kolom untuk sesuatu yang sudah tersimpan berarti dua sumber
     * kebenaran yang bisa berselisih.
     *
     * <p>Hibernate memakai akses FIELD di kelas ini (@Id ada di field), jadi
     * getter turunan seperti ini tidak ikut dipetakan - penting, karena
     * {@code ddl-auto=validate} akan menolak kolom yang tidak ada di Oracle.
     */
    public boolean isRutin() {
        if (this.batchCode == null) {
            return false;
        }
        int garis = this.batchCode.lastIndexOf(45);
        if (garis < 0 || garis + 1 >= this.batchCode.length()) {
            return false;
        }
        try {
            return Integer.parseInt(this.batchCode.substring(garis + 1).trim()) > 5000;
        }
        catch (NumberFormatException e) {
            return false;
        }
    }

    public String getSubstanceCode() {
        return this.substanceCode;
    }

    public String getSampleType() {
        return this.sampleType;
    }

    public String getSubmitterCode() {
        return this.submitterCode;
    }

    public String getSubmitterPhone() {
        return this.submitterPhone;
    }

    public String getSubmitterEmail() {
        return this.submitterEmail;
    }

    public String getAnalyst() {
        return this.analyst;
    }

    public boolean isHighPriority() {
        return this.highPriority;
    }

    public boolean isSelectiveTesting() {
        return this.selectiveTesting;
    }

    public Double getSampleSize() {
        return this.sampleSize;
    }

    public String getSizeUnit() {
        return this.sizeUnit;
    }

    public String getContainerType() {
        return this.containerType;
    }

    public String getStorageLocation() {
        return this.storageLocation;
    }

    public String getSite() {
        return this.site;
    }

    public LocalDate getDateOfSampling() {
        return this.dateOfSampling;
    }

    public String getTimeSampled() {
        return this.timeSampled;
    }

    public LocalDate getDueDate() {
        return this.dueDate;
    }

    public LocalDate getAvailableDate() {
        return this.availableDate;
    }

    public LocalDate getTargetCompletionDate() {
        return this.targetCompletionDate;
    }

    public String getCourier() {
        return this.courier;
    }

    public String getLotNumber() {
        return this.lotNumber;
    }

    public String getDescription() {
        return this.description;
    }

    public String getQuoteReference() {
        return this.quoteReference;
    }

    public String getAttachmentName() {
        return this.attachmentName;
    }

    public String getAttachmentPath() {
        return this.attachmentPath;
    }

    public String getSource() {
        return this.source;
    }

    public String getStatus() {
        return this.status;
    }

    public LocalDateTime getRegisteredAt() {
        return this.registeredAt;
    }

    public String getRegisteredBy() {
        return this.registeredBy;
    }

    public LocalDateTime getReceivedAt() {
        return this.receivedAt;
    }

    public LocalDateTime getPreparedAt() {
        return this.preparedAt;
    }

    public LocalDateTime getApprovedAt() {
        return this.approvedAt;
    }

    public String getApprovedBy() {
        return this.approvedBy;
    }

    public String getLocation() {
        return this.location;
    }

    public String getNotes() {
        return this.notes;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setSampleCode(String sampleCode) {
        this.sampleCode = sampleCode;
    }

    public void setBatchCode(String batchCode) {
        this.batchCode = batchCode;
    }

    public void setSubstanceCode(String substanceCode) {
        this.substanceCode = substanceCode;
    }

    public void setSampleType(String sampleType) {
        this.sampleType = sampleType;
    }

    public void setSubmitterCode(String submitterCode) {
        this.submitterCode = submitterCode;
    }

    public void setSubmitterPhone(String submitterPhone) {
        this.submitterPhone = submitterPhone;
    }

    public void setAnalyst(String analyst) {
        this.analyst = analyst;
    }

    public void setSubmitterEmail(String submitterEmail) {
        this.submitterEmail = submitterEmail;
    }

    public void setHighPriority(boolean highPriority) {
        this.highPriority = highPriority;
    }

    public void setSelectiveTesting(boolean selectiveTesting) {
        this.selectiveTesting = selectiveTesting;
    }

    public void setSampleSize(Double sampleSize) {
        this.sampleSize = sampleSize;
    }

    public void setSizeUnit(String sizeUnit) {
        this.sizeUnit = sizeUnit;
    }

    public void setContainerType(String containerType) {
        this.containerType = containerType;
    }

    public void setStorageLocation(String storageLocation) {
        this.storageLocation = storageLocation;
    }

    public void setSite(String site) {
        this.site = site;
    }

    public void setDateOfSampling(LocalDate dateOfSampling) {
        this.dateOfSampling = dateOfSampling;
    }

    public void setTimeSampled(String timeSampled) {
        this.timeSampled = timeSampled;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public void setAvailableDate(LocalDate availableDate) {
        this.availableDate = availableDate;
    }

    public void setTargetCompletionDate(LocalDate targetCompletionDate) {
        this.targetCompletionDate = targetCompletionDate;
    }

    public void setCourier(String courier) {
        this.courier = courier;
    }

    public void setLotNumber(String lotNumber) {
        this.lotNumber = lotNumber;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setQuoteReference(String quoteReference) {
        this.quoteReference = quoteReference;
    }

    public void setAttachmentName(String attachmentName) {
        this.attachmentName = attachmentName;
    }

    public void setAttachmentPath(String attachmentPath) {
        this.attachmentPath = attachmentPath;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setRegisteredAt(LocalDateTime registeredAt) {
        this.registeredAt = registeredAt;
    }

    public void setRegisteredBy(String registeredBy) {
        this.registeredBy = registeredBy;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    public void setPreparedAt(LocalDateTime preparedAt) {
        this.preparedAt = preparedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public void setApprovedBy(String approvedBy) {
        this.approvedBy = approvedBy;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public BlimsSample() {
        this.highPriority = BlimsSample.$default$highPriority();
        this.selectiveTesting = BlimsSample.$default$selectiveTesting();
        this.sizeUnit = BlimsSample.$default$sizeUnit();
        this.site = BlimsSample.$default$site();
        this.source = BlimsSample.$default$source();
        this.status = BlimsSample.$default$status();
    }

    public BlimsSample(Long id, String sampleCode, String batchCode, String substanceCode, String sampleType, String submitterCode, boolean highPriority, boolean selectiveTesting, Double sampleSize, String sizeUnit, String containerType, String storageLocation, String site, LocalDate dateOfSampling, String timeSampled, LocalDate dueDate, LocalDate availableDate, LocalDate targetCompletionDate, String courier, String lotNumber, String description, String quoteReference, String source, String status, LocalDateTime registeredAt, String registeredBy, LocalDateTime receivedAt, LocalDateTime preparedAt, LocalDateTime approvedAt, String approvedBy, String location, String notes) {
        this.id = id;
        this.sampleCode = sampleCode;
        this.batchCode = batchCode;
        this.substanceCode = substanceCode;
        this.sampleType = sampleType;
        this.submitterCode = submitterCode;
        this.highPriority = highPriority;
        this.selectiveTesting = selectiveTesting;
        this.sampleSize = sampleSize;
        this.sizeUnit = sizeUnit;
        this.containerType = containerType;
        this.storageLocation = storageLocation;
        this.site = site;
        this.dateOfSampling = dateOfSampling;
        this.timeSampled = timeSampled;
        this.dueDate = dueDate;
        this.availableDate = availableDate;
        this.targetCompletionDate = targetCompletionDate;
        this.courier = courier;
        this.lotNumber = lotNumber;
        this.description = description;
        this.quoteReference = quoteReference;
        this.source = source;
        this.status = status;
        this.registeredAt = registeredAt;
        this.registeredBy = registeredBy;
        this.receivedAt = receivedAt;
        this.preparedAt = preparedAt;
        this.approvedAt = approvedAt;
        this.approvedBy = approvedBy;
        this.location = location;
        this.notes = notes;
    }

    public static class BlimsSampleBuilder {
        private Long id;
        private String sampleCode;
        private String batchCode;
        private String substanceCode;
        private String sampleType;
        private String submitterCode;
        private boolean highPriority$set;
        private boolean highPriority$value;
        private boolean selectiveTesting$set;
        private boolean selectiveTesting$value;
        private Double sampleSize;
        private boolean sizeUnit$set;
        private String sizeUnit$value;
        private String containerType;
        private String storageLocation;
        private boolean site$set;
        private String site$value;
        private LocalDate dateOfSampling;
        private String timeSampled;
        private LocalDate dueDate;
        private LocalDate availableDate;
        private LocalDate targetCompletionDate;
        private String courier;
        private String lotNumber;
        private String description;
        private String quoteReference;
        private boolean source$set;
        private String source$value;
        private boolean status$set;
        private String status$value;
        private LocalDateTime registeredAt;
        private String registeredBy;
        private LocalDateTime receivedAt;
        private LocalDateTime preparedAt;
        private LocalDateTime approvedAt;
        private String approvedBy;
        private String location;
        private String notes;

        BlimsSampleBuilder() {
        }

        public BlimsSampleBuilder id(Long id) {
            this.id = id;
            return this;
        }

        public BlimsSampleBuilder sampleCode(String sampleCode) {
            this.sampleCode = sampleCode;
            return this;
        }

        public BlimsSampleBuilder batchCode(String batchCode) {
            this.batchCode = batchCode;
            return this;
        }

        public BlimsSampleBuilder substanceCode(String substanceCode) {
            this.substanceCode = substanceCode;
            return this;
        }

        public BlimsSampleBuilder sampleType(String sampleType) {
            this.sampleType = sampleType;
            return this;
        }

        public BlimsSampleBuilder submitterCode(String submitterCode) {
            this.submitterCode = submitterCode;
            return this;
        }

        public BlimsSampleBuilder highPriority(boolean highPriority) {
            this.highPriority$value = highPriority;
            this.highPriority$set = true;
            return this;
        }

        public BlimsSampleBuilder selectiveTesting(boolean selectiveTesting) {
            this.selectiveTesting$value = selectiveTesting;
            this.selectiveTesting$set = true;
            return this;
        }

        public BlimsSampleBuilder sampleSize(Double sampleSize) {
            this.sampleSize = sampleSize;
            return this;
        }

        public BlimsSampleBuilder sizeUnit(String sizeUnit) {
            this.sizeUnit$value = sizeUnit;
            this.sizeUnit$set = true;
            return this;
        }

        public BlimsSampleBuilder containerType(String containerType) {
            this.containerType = containerType;
            return this;
        }

        public BlimsSampleBuilder storageLocation(String storageLocation) {
            this.storageLocation = storageLocation;
            return this;
        }

        public BlimsSampleBuilder site(String site) {
            this.site$value = site;
            this.site$set = true;
            return this;
        }

        public BlimsSampleBuilder dateOfSampling(LocalDate dateOfSampling) {
            this.dateOfSampling = dateOfSampling;
            return this;
        }

        public BlimsSampleBuilder timeSampled(String timeSampled) {
            this.timeSampled = timeSampled;
            return this;
        }

        public BlimsSampleBuilder dueDate(LocalDate dueDate) {
            this.dueDate = dueDate;
            return this;
        }

        public BlimsSampleBuilder availableDate(LocalDate availableDate) {
            this.availableDate = availableDate;
            return this;
        }

        public BlimsSampleBuilder targetCompletionDate(LocalDate targetCompletionDate) {
            this.targetCompletionDate = targetCompletionDate;
            return this;
        }

        public BlimsSampleBuilder courier(String courier) {
            this.courier = courier;
            return this;
        }

        public BlimsSampleBuilder lotNumber(String lotNumber) {
            this.lotNumber = lotNumber;
            return this;
        }

        public BlimsSampleBuilder description(String description) {
            this.description = description;
            return this;
        }

        public BlimsSampleBuilder quoteReference(String quoteReference) {
            this.quoteReference = quoteReference;
            return this;
        }

        public BlimsSampleBuilder source(String source) {
            this.source$value = source;
            this.source$set = true;
            return this;
        }

        public BlimsSampleBuilder status(String status) {
            this.status$value = status;
            this.status$set = true;
            return this;
        }

        public BlimsSampleBuilder registeredAt(LocalDateTime registeredAt) {
            this.registeredAt = registeredAt;
            return this;
        }

        public BlimsSampleBuilder registeredBy(String registeredBy) {
            this.registeredBy = registeredBy;
            return this;
        }

        public BlimsSampleBuilder receivedAt(LocalDateTime receivedAt) {
            this.receivedAt = receivedAt;
            return this;
        }

        public BlimsSampleBuilder preparedAt(LocalDateTime preparedAt) {
            this.preparedAt = preparedAt;
            return this;
        }

        public BlimsSampleBuilder approvedAt(LocalDateTime approvedAt) {
            this.approvedAt = approvedAt;
            return this;
        }

        public BlimsSampleBuilder approvedBy(String approvedBy) {
            this.approvedBy = approvedBy;
            return this;
        }

        public BlimsSampleBuilder location(String location) {
            this.location = location;
            return this;
        }

        public BlimsSampleBuilder notes(String notes) {
            this.notes = notes;
            return this;
        }

        public BlimsSample build() {
            boolean highPriority$value = this.highPriority$value;
            if (!this.highPriority$set) {
                highPriority$value = BlimsSample.$default$highPriority();
            }
            boolean selectiveTesting$value = this.selectiveTesting$value;
            if (!this.selectiveTesting$set) {
                selectiveTesting$value = BlimsSample.$default$selectiveTesting();
            }
            String sizeUnit$value = this.sizeUnit$value;
            if (!this.sizeUnit$set) {
                sizeUnit$value = BlimsSample.$default$sizeUnit();
            }
            String site$value = this.site$value;
            if (!this.site$set) {
                site$value = BlimsSample.$default$site();
            }
            String source$value = this.source$value;
            if (!this.source$set) {
                source$value = BlimsSample.$default$source();
            }
            String status$value = this.status$value;
            if (!this.status$set) {
                status$value = BlimsSample.$default$status();
            }
            return new BlimsSample(this.id, this.sampleCode, this.batchCode, this.substanceCode, this.sampleType, this.submitterCode, highPriority$value, selectiveTesting$value, this.sampleSize, sizeUnit$value, this.containerType, this.storageLocation, site$value, this.dateOfSampling, this.timeSampled, this.dueDate, this.availableDate, this.targetCompletionDate, this.courier, this.lotNumber, this.description, this.quoteReference, source$value, status$value, this.registeredAt, this.registeredBy, this.receivedAt, this.preparedAt, this.approvedAt, this.approvedBy, this.location, this.notes);
        }

        public String toString() {
            return "BlimsSample.BlimsSampleBuilder(id=" + this.id + ", sampleCode=" + this.sampleCode + ", batchCode=" + this.batchCode + ", substanceCode=" + this.substanceCode + ", sampleType=" + this.sampleType + ", submitterCode=" + this.submitterCode + ", highPriority$value=" + this.highPriority$value + ", selectiveTesting$value=" + this.selectiveTesting$value + ", sampleSize=" + this.sampleSize + ", sizeUnit$value=" + this.sizeUnit$value + ", containerType=" + this.containerType + ", storageLocation=" + this.storageLocation + ", site$value=" + this.site$value + ", dateOfSampling=" + String.valueOf(this.dateOfSampling) + ", timeSampled=" + this.timeSampled + ", dueDate=" + String.valueOf(this.dueDate) + ", availableDate=" + String.valueOf(this.availableDate) + ", targetCompletionDate=" + String.valueOf(this.targetCompletionDate) + ", courier=" + this.courier + ", lotNumber=" + this.lotNumber + ", description=" + this.description + ", quoteReference=" + this.quoteReference + ", source$value=" + this.source$value + ", status$value=" + this.status$value + ", registeredAt=" + String.valueOf(this.registeredAt) + ", registeredBy=" + this.registeredBy + ", receivedAt=" + String.valueOf(this.receivedAt) + ", preparedAt=" + String.valueOf(this.preparedAt) + ", approvedAt=" + String.valueOf(this.approvedAt) + ", approvedBy=" + this.approvedBy + ", location=" + this.location + ", notes=" + this.notes + ")";
        }
    }
}

