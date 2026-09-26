package com.badak.laboratory.blims;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Index;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.SequenceGenerator;
import javax.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Catatan keluar/masuk barang ber-tag RFID (peminjaman): siapa membawa apa
 * keluar ruangan, untuk apa, dan apakah sudah kembali. Ini satu-satunya sumber
 * kebenaran "posisi RFID" sebuah tag; modul ini SENGAJA tidak mengubah status
 * di tabel jangkar (status alat milik modul Maintenance, stok bahan milik
 * modul Inventory, status contoh uji milik alur approval LIMS).
 *
 * Gerbang RFID memeriksa tabel ini sebelum memutuskan sebuah EXIT sah
 * (ada movement ACTIVE) atau alarm (tidak ada).
 */
@Entity
@Table(name="rfid_movement", indexes={
        @Index(name="idx_rfid_mov_tag", columnList="tag_id"),
        @Index(name="idx_rfid_mov_status", columnList="status")})
public class BlimsRfidMovement {

    public static enum Status {
        ACTIVE("Sedang di luar"),
        RETURNED("Sudah kembali");

        private final String label;

        Status(String label) { this.label = label; }

        public String getLabel() { return this.label; }
    }

    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="rfid_movement_seq")
    @SequenceGenerator(name="rfid_movement_seq", sequenceName="SEQ_RFID_MOVEMENT", allocationSize=1)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="tag_id", nullable=false)
    private BlimsRfidTag tag;

    @Column(name="holder_name", nullable=false, length=150)
    private String holderName;

    @Column(name="holder_badge", length=60)
    private String holderBadge;

    @Column(length=500)
    private String purpose;

    /** User login yang mencatat check-out (manual di meja petugas). */
    @Column(name="authorized_by", length=120)
    private String authorizedBy;

    @Column(name="checkout_at", nullable=false)
    private LocalDateTime checkoutAt = LocalDateTime.now();

    @Column(name="expected_return")
    private LocalDate expectedReturn;

    @Column(name="returned_at")
    private LocalDateTime returnedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=20)
    private Status status = Status.ACTIVE;

    /** MANUAL (dicatat petugas) -- tidak ada check-out otomatis dari gerbang. */
    @Column(name="checkout_via", length=20)
    private String checkoutVia;

    /** MANUAL (tombol check-in) atau GATE (tag terbaca masuk oleh reader). */
    @Column(name="return_via", length=20)
    private String returnVia;

    @Column(length=1000)
    private String notes;

    public BlimsRfidMovement() {
    }

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public BlimsRfidTag getTag() { return this.tag; }
    public void setTag(BlimsRfidTag tag) { this.tag = tag; }

    public String getHolderName() { return this.holderName; }
    public void setHolderName(String holderName) { this.holderName = holderName; }

    public String getHolderBadge() { return this.holderBadge; }
    public void setHolderBadge(String holderBadge) { this.holderBadge = holderBadge; }

    public String getPurpose() { return this.purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public String getAuthorizedBy() { return this.authorizedBy; }
    public void setAuthorizedBy(String authorizedBy) { this.authorizedBy = authorizedBy; }

    public LocalDateTime getCheckoutAt() { return this.checkoutAt; }
    public void setCheckoutAt(LocalDateTime checkoutAt) { this.checkoutAt = checkoutAt; }

    public LocalDate getExpectedReturn() { return this.expectedReturn; }
    public void setExpectedReturn(LocalDate expectedReturn) { this.expectedReturn = expectedReturn; }

    public LocalDateTime getReturnedAt() { return this.returnedAt; }
    public void setReturnedAt(LocalDateTime returnedAt) { this.returnedAt = returnedAt; }

    public Status getStatus() { return this.status; }
    public void setStatus(Status status) { this.status = status; }

    public String getCheckoutVia() { return this.checkoutVia; }
    public void setCheckoutVia(String checkoutVia) { this.checkoutVia = checkoutVia; }

    public String getReturnVia() { return this.returnVia; }
    public void setReturnVia(String returnVia) { this.returnVia = returnVia; }

    public String getNotes() { return this.notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
