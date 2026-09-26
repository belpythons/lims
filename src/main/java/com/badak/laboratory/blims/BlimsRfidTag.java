package com.badak.laboratory.blims;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import javax.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * Registry tag RFID (EPC UHF) untuk modul RFID Gate & Movement (/rfid).
 *
 * SATU tabel untuk SEMUA jenis objek yang bisa ditag -- alat (blims_master_item
 * modul MNT_ASSET), kemasan bahan/reagen (blims_master_item modul INV_ITEM), dan
 * wadah contoh uji (blims_sample) -- supaya logika gerbang tetap satu jalur
 * (cari EPC -> ketemu/tidak), persis seperti aplikasi warehouse RFID (.190:8093)
 * yang menjadi acuan. Kolom rfid SENGAJA tidak ditambahkan ke tabel-tabel
 * legacy: modul ini murni aditif.
 *
 * objectId menunjuk baris di tabel jangkar sesuai objectType; resolusinya di
 * lapisan service (BlimsRfidService), bukan relasi JPA. Kolom label adalah
 * cache teks ("EQ-01 -- pH Meter") supaya layar dan log gerbang tidak perlu
 * join polimorfik; diperbarui setiap tag disimpan.
 */
@Entity
@Table(name="rfid_tag",
        uniqueConstraints={@UniqueConstraint(name="uk_rfid_tag_epc", columnNames={"epc"})},
        indexes={@Index(name="idx_rfid_tag_objek", columnList="object_type, object_id")})
public class BlimsRfidTag {

    /** Jenis objek yang ditag. ALAT/BAHAN = baris blims_master_item; SAMPEL = baris blims_sample. */
    public static enum Tipe {
        ALAT("Alat / Instrumen"),
        BAHAN("Bahan / Reagen (kemasan)"),
        SAMPEL("Wadah Contoh Uji");

        private final String label;

        Tipe(String label) { this.label = label; }

        public String getLabel() { return this.label; }
    }

    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="rfid_tag_seq")
    @SequenceGenerator(name="rfid_tag_seq", sequenceName="SEQ_RFID_TAG", allocationSize=1)
    private Long id;

    /** EPC tag UHF persis seperti yang dibaca reader gerbang. */
    @Column(nullable=false, length=64)
    private String epc;

    @Enumerated(EnumType.STRING)
    @Column(name="object_type", nullable=false, length=10)
    private Tipe objectType;

    @Column(name="object_id", nullable=false)
    private Long objectId;

    /** Cache teks tampilan, mis. "GC-01 -- Gas Chromatograph". */
    @Column(length=250)
    private String label;

    @Column(length=500)
    private String note;

    /** Tag nonaktif tidak dianggap terdaftar oleh gerbang (scan -> UNKNOWN_TAG). */
    @Column(nullable=false)
    private boolean active = true;

    @Column(name="created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name="created_by", length=120)
    private String createdBy;

    public BlimsRfidTag() {
    }

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public String getEpc() { return this.epc; }
    public void setEpc(String epc) { this.epc = epc; }

    public Tipe getObjectType() { return this.objectType; }
    public void setObjectType(Tipe objectType) { this.objectType = objectType; }

    public Long getObjectId() { return this.objectId; }
    public void setObjectId(Long objectId) { this.objectId = objectId; }

    public String getLabel() { return this.label; }
    public void setLabel(String label) { this.label = label; }

    public String getNote() { return this.note; }
    public void setNote(String note) { this.note = note; }

    public boolean isActive() { return this.active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return this.createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getCreatedBy() { return this.createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
}
