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
import java.time.LocalDateTime;

/**
 * Log setiap pembacaan tag oleh reader gerbang RFID. Setiap scan -- sah maupun
 * alarm -- disimpan; baris ini SEKALIGUS jejak audit gerbang (reader tidak
 * punya sesi login, jadi tidak ada principal untuk activity log).
 *
 * objectType/objectLabel disalin (terdenormalisasi) dari tag saat scan supaya
 * konsol alarm dan riwayat tampil tanpa join polimorfik dan tetap terbaca
 * walau tag kemudian dihapus/dipindah ke objek lain. Event alarm butuh tindak
 * lanjut (acknowledge); event non-alarm langsung dianggap selesai.
 */
@Entity
@Table(name="rfid_gate_event", indexes={
        @Index(name="idx_rfid_gate_alarm", columnList="alarm, acknowledged"),
        @Index(name="idx_rfid_gate_waktu", columnList="occurred_at")})
public class BlimsRfidGateEvent {

    public static enum Arah {
        EXIT, ENTRY
    }

    /** Hasil keputusan gerbang; flag alarm menentukan apakah sirene menyala. */
    public static enum Hasil {
        AUTHORIZED_EXIT("Keluar Sah (tercatat)", false),
        ALARM_UNAUTHORIZED("ALARM -- Keluar Tanpa Catatan", true),
        ENTRY_OK("Masuk / Dikembalikan", false),
        UNKNOWN_TAG("ALARM -- Tag Tidak Dikenal", true);

        private final String label;
        private final boolean alarm;

        Hasil(String label, boolean alarm) {
            this.label = label;
            this.alarm = alarm;
        }

        public String getLabel() { return this.label; }
        public boolean isAlarm() { return this.alarm; }
    }

    @Id
    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="rfid_gate_event_seq")
    @SequenceGenerator(name="rfid_gate_event_seq", sequenceName="SEQ_RFID_GATE_EVENT", allocationSize=1)
    private Long id;

    /** EPC mentah persis seperti dibaca reader (disimpan walau tag tak dikenal). */
    @Column(length=64)
    private String epc;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="tag_id")
    private BlimsRfidTag tag;

    @Column(name="object_type", length=10)
    private String objectType;

    @Column(name="object_label", length=250)
    private String objectLabel;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=10)
    private Arah direction;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false, length=30)
    private Hasil result;

    @Column(name="reader_id", length=60)
    private String readerId;

    @Column(name="occurred_at", nullable=false)
    private LocalDateTime occurredAt = LocalDateTime.now();

    @Column(nullable=false)
    private boolean alarm;

    @Column(nullable=false)
    private boolean acknowledged;

    @Column(name="acknowledged_by", length=120)
    private String acknowledgedBy;

    @Column(name="acknowledged_at")
    private LocalDateTime acknowledgedAt;

    @Column(length=500)
    private String note;

    public BlimsRfidGateEvent() {
    }

    public Long getId() { return this.id; }
    public void setId(Long id) { this.id = id; }

    public String getEpc() { return this.epc; }
    public void setEpc(String epc) { this.epc = epc; }

    public BlimsRfidTag getTag() { return this.tag; }
    public void setTag(BlimsRfidTag tag) { this.tag = tag; }

    public String getObjectType() { return this.objectType; }
    public void setObjectType(String objectType) { this.objectType = objectType; }

    public String getObjectLabel() { return this.objectLabel; }
    public void setObjectLabel(String objectLabel) { this.objectLabel = objectLabel; }

    public Arah getDirection() { return this.direction; }
    public void setDirection(Arah direction) { this.direction = direction; }

    public Hasil getResult() { return this.result; }
    public void setResult(Hasil result) { this.result = result; }

    public String getReaderId() { return this.readerId; }
    public void setReaderId(String readerId) { this.readerId = readerId; }

    public LocalDateTime getOccurredAt() { return this.occurredAt; }
    public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; }

    public boolean isAlarm() { return this.alarm; }
    public void setAlarm(boolean alarm) { this.alarm = alarm; }

    public boolean isAcknowledged() { return this.acknowledged; }
    public void setAcknowledged(boolean acknowledged) { this.acknowledged = acknowledged; }

    public String getAcknowledgedBy() { return this.acknowledgedBy; }
    public void setAcknowledgedBy(String acknowledgedBy) { this.acknowledgedBy = acknowledgedBy; }

    public LocalDateTime getAcknowledgedAt() { return this.acknowledgedAt; }
    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }

    public String getNote() { return this.note; }
    public void setNote(String note) { this.note = note; }
}
