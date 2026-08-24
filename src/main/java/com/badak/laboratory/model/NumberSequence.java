package com.badak.laboratory.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * Sequence penomoran yang dapat dikonfigurasi & aman-duplikasi.
 *
 * Satu baris = satu (sequenceGroup, periodYear, periodMonth). Angka berjalan
 * disimpan di {@code lastNumber} dan dinaikkan secara atomik di dalam satu
 * transaction dengan pessimistic row-lock (lihat NumberSequenceRepository /
 * service penomoran). Format nomor diracik dari prefix + tahun (+bulan) + running.
 *
 * Contoh grup: RLS_NON_ROUTINE (prefix "RLS-NR"). Grup ROUTINE / PREVENTIVE
 * memakai baris terpisah sehingga nomornya dibedakan — sesuai keinginan client
 * ("RLS No. Routine & Preventive dibedakan dari Non-Routine"), tanpa dibangun
 * sekarang.
 *
 * Plain JPA (tanpa Lombok) karena build memakai -proc:none.
 */
@Entity
@Table(name = "lab_number_sequence",
        uniqueConstraints = @UniqueConstraint(name = "uk_number_sequence_group_period",
                columnNames = {"seq_group", "period_year", "period_month"}))
public class NumberSequence {
    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="lab_number_sequence_seq")
    @SequenceGenerator(name="lab_number_sequence_seq", sequenceName="SEQ_LAB_NUMBER_SEQUENCE", allocationSize=1)
    private Long id;

    /** Pengenal seri, mis. "RLS_NON_ROUTINE". */
    @Column(name = "seq_group", nullable = false, length = 60)
    private String sequenceGroup;

    /** Prefix tampilan, mis. "RLS-NR". */
    @Column(name = "prefix", length = 30)
    private String prefix;

    @Column(name = "period_year", nullable = false)
    private int periodYear;

    /** 0 bila seri tidak dipisah per bulan. */
    @Column(name = "period_month", nullable = false)
    private int periodMonth = 0;

    @Column(name = "last_number", nullable = false)
    private long lastNumber = 0L;

    /** Lebar zero-pad angka berjalan (mis. 4 -> 0001). */
    @Column(name = "pad_width", nullable = false)
    private int padWidth = 4;

    /**
     * Template format. Token: {prefix} {year} {month} {seq}.
     * Mis. "{prefix}/{year}/{seq}" -> "RLS-NR/2026/0001".
     */
    @Column(name = "format", length = 120)
    private String format = "{prefix}/{year}/{seq}";

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public NumberSequence() {
    }

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public String getSequenceGroup() { return this.sequenceGroup; }
    public void setSequenceGroup(String sequenceGroup) { this.sequenceGroup = sequenceGroup; }

    public String getPrefix() { return this.prefix; }
    public void setPrefix(String prefix) { this.prefix = prefix; }

    public int getPeriodYear() { return this.periodYear; }
    public void setPeriodYear(int periodYear) { this.periodYear = periodYear; }

    public int getPeriodMonth() { return this.periodMonth; }
    public void setPeriodMonth(int periodMonth) { this.periodMonth = periodMonth; }

    public long getLastNumber() { return this.lastNumber; }
    public void setLastNumber(long lastNumber) { this.lastNumber = lastNumber; }

    public int getPadWidth() { return this.padWidth; }
    public void setPadWidth(int padWidth) { this.padWidth = padWidth; }

    public String getFormat() { return this.format; }
    public void setFormat(String format) { this.format = format; }

    public LocalDateTime getUpdatedAt() { return this.updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    /** Susun nomor akhir dari template + angka berjalan. */
    public String render(long number) {
        String seq = String.format("%0" + Math.max(1, this.padWidth) + "d", number);
        String out = this.format == null ? "{prefix}/{year}/{seq}" : this.format;
        out = out.replace("{prefix}", this.prefix == null ? "" : this.prefix);
        out = out.replace("{year}", String.valueOf(this.periodYear));
        out = out.replace("{month}", String.format("%02d", this.periodMonth));
        out = out.replace("{seq}", seq);
        return out;
    }
}
