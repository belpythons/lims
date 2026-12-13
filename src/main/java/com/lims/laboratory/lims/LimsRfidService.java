package com.lims.laboratory.lims;

import com.lims.laboratory.lims.LimsRfidGateEvent.Arah;
import com.lims.laboratory.lims.LimsRfidGateEvent.Hasil;
import com.lims.laboratory.lims.LimsRfidMovement.Status;
import com.lims.laboratory.lims.LimsRfidTag.Tipe;
import com.lims.laboratory.service.ActivityLogService;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logika modul RFID Gate & Movement (/rfid) -- porting dari aplikasi warehouse
 * RFID (it-inventory .190:8093: GateService + MovementService) dengan satu
 * penyesuaian besar: objek yang ditag bukan satu tabel Asset, melainkan tiga
 * jangkar berbeda (alat MNT_ASSET, kemasan bahan INV_ITEM, contoh uji
 * lims_sample) lewat registry {@link LimsRfidTag}.
 *
 * Aturan gerbang (sama persis dengan aplikasi acuan):
 *  - EPC tak terdaftar / tag nonaktif  -> UNKNOWN_TAG (alarm)
 *  - EXIT tanpa movement ACTIVE        -> ALARM_UNAUTHORIZED (alarm)
 *  - EXIT dengan movement ACTIVE       -> AUTHORIZED_EXIT
 *  - ENTRY                             -> ENTRY_OK + movement ACTIVE otomatis
 *                                         ditutup (returnVia = "GATE")
 *
 * Modul ini TIDAK mengubah status/stok di tabel jangkar -- "posisi RFID"
 * sepenuhnya milik rfid_movement (lihat catatan di LimsRfidMovement).
 */
@Service
@Transactional
public class LimsRfidService {

    @PersistenceContext
    private EntityManager em;

    private final ActivityLogService activityLog;

    public LimsRfidService(ActivityLogService activityLog) {
        this.activityLog = activityLog;
    }

    /* ==================================================================
       registry tag
       ================================================================== */

    @Transactional(readOnly = true)
    public List<LimsRfidTag> tags(String q) {
        String cari = kosong(q);
        if (cari == null) {
            return this.em.createQuery(
                    "select t from LimsRfidTag t order by t.id desc", LimsRfidTag.class)
                    .setMaxResults(200).getResultList();
        }
        return this.em.createQuery(
                "select t from LimsRfidTag t where lower(t.epc) like :q or lower(t.label) like :q"
                        + " order by t.id desc", LimsRfidTag.class)
                .setParameter("q", "%" + cari.toLowerCase() + "%")
                .setMaxResults(200).getResultList();
    }

    @Transactional(readOnly = true)
    public long tagCount() {
        return this.em.createQuery("select count(t) from LimsRfidTag t", Long.class).getSingleResult();
    }

    @Transactional(readOnly = true)
    public LimsRfidTag tag(Long id) {
        return this.em.find(LimsRfidTag.class, id);
    }

    /** Tag aktif untuk picker check-out, opsional difilter teks (epc/label). */
    @Transactional(readOnly = true)
    public List<LimsRfidTag> tagAktif(String q) {
        String cari = kosong(q);
        String jpql = "select t from LimsRfidTag t where t.active = true"
                + (cari != null ? " and (lower(t.epc) like :q or lower(t.label) like :q)" : "")
                + " order by t.label";
        TypedQuery<LimsRfidTag> query = this.em.createQuery(jpql, LimsRfidTag.class).setMaxResults(300);
        if (cari != null) query.setParameter("q", "%" + cari.toLowerCase() + "%");
        return query.getResultList();
    }

    /**
     * Pencarian objek jangkar untuk formulir penugasan tag.
     * Hasil: peta {id, label} maksimal 20 baris.
     * ALAT/BAHAN dari lims_master_item (modul MNT_ASSET / INV_ITEM);
     * SAMPEL dari lims_sample (200 contoh uji terbaru, bisa dicari per kode).
     */
    @Transactional(readOnly = true)
    public List<Map<String, Object>> cariObjek(String tipeStr, String q) {
        Tipe tipe = Tipe.valueOf(tipeStr);
        String cari = kosong(q);
        List<Map<String, Object>> hasil = new ArrayList<Map<String, Object>>();
        if (tipe == Tipe.SAMPEL) {
            String jpql = "select s from LimsSample s"
                    + (cari != null ? " where lower(s.sampleCode) like :q" : "")
                    + " order by s.id desc";
            TypedQuery<LimsSample> query = this.em.createQuery(jpql, LimsSample.class).setMaxResults(20);
            if (cari != null) query.setParameter("q", "%" + cari.toLowerCase() + "%");
            for (LimsSample s : query.getResultList()) {
                hasil.add(pilih(s.getId(), labelSampel(s)));
            }
            return hasil;
        }
        String modul = tipe == Tipe.ALAT ? "MNT_ASSET" : "INV_ITEM";
        String jpql = "select m from LimsMasterItem m where m.module = :mod"
                + (cari != null ? " and (lower(m.code) like :q or lower(m.name) like :q)" : "")
                + " order by m.code, m.name";
        TypedQuery<LimsMasterItem> query = this.em.createQuery(jpql, LimsMasterItem.class).setMaxResults(20);
        query.setParameter("mod", modul);
        if (cari != null) query.setParameter("q", "%" + cari.toLowerCase() + "%");
        for (LimsMasterItem m : query.getResultList()) {
            hasil.add(pilih(m.getId(), labelMaster(m)));
        }
        return hasil;
    }

    /** Simpan tag baru. EPC wajib unik; label di-resolve dari objek jangkar. */
    public LimsRfidTag simpanTag(String epc, String tipeStr, Long objectId, String note, String actor) {
        String bersih = kosong(epc);
        if (bersih == null) throw new IllegalArgumentException("EPC tag wajib diisi.");
        Tipe tipe;
        try {
            tipe = Tipe.valueOf(tipeStr);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Jenis objek tidak dikenal: " + tipeStr);
        }
        if (objectId == null) throw new IllegalArgumentException("Objek yang ditag wajib dipilih.");
        Long duplikat = this.em.createQuery(
                "select count(t) from LimsRfidTag t where t.epc = :e", Long.class)
                .setParameter("e", bersih).getSingleResult();
        if (duplikat > 0) {
            throw new IllegalStateException("EPC " + bersih + " sudah terdaftar pada tag lain.");
        }
        String label = labelObjek(tipe, objectId);
        if (label == null) {
            throw new IllegalArgumentException("Objek " + tipe + " dengan id " + objectId + " tidak ditemukan.");
        }
        LimsRfidTag tag = new LimsRfidTag();
        tag.setEpc(bersih);
        tag.setObjectType(tipe);
        tag.setObjectId(objectId);
        tag.setLabel(label);
        tag.setNote(kosong(note));
        tag.setActive(true);
        tag.setCreatedAt(LocalDateTime.now());
        tag.setCreatedBy(actor);
        this.em.persist(tag);
        audit(actor, "RFID_TAG_SAVE", "Tag " + bersih + " -> " + label);
        return tag;
    }

    public void nonaktifkanTag(Long id, String actor) {
        LimsRfidTag tag = this.em.find(LimsRfidTag.class, id);
        if (tag == null) throw new IllegalArgumentException("Tag tidak ditemukan: " + id);
        tag.setActive(false);
        audit(actor, "RFID_TAG_OFF", "Tag " + tag.getEpc() + " dinonaktifkan");
    }

    /* ==================================================================
       movement (keluar/masuk)
       ================================================================== */

    @Transactional(readOnly = true)
    public List<LimsRfidMovement> loansAktif() {
        return this.em.createQuery(
                "select m from LimsRfidMovement m join fetch m.tag"
                        + " where m.status = :s order by m.checkoutAt desc", LimsRfidMovement.class)
                .setParameter("s", Status.ACTIVE).getResultList();
    }

    @Transactional(readOnly = true)
    public long activeCount() {
        return this.em.createQuery(
                "select count(m) from LimsRfidMovement m where m.status = :s", Long.class)
                .setParameter("s", Status.ACTIVE).getSingleResult();
    }

    @Transactional(readOnly = true)
    public List<LimsRfidMovement> riwayat(int page, int size) {
        return this.em.createQuery(
                "select m from LimsRfidMovement m join fetch m.tag"
                        + " order by m.checkoutAt desc", LimsRfidMovement.class)
                .setFirstResult(page * size).setMaxResults(size).getResultList();
    }

    @Transactional(readOnly = true)
    public long riwayatCount() {
        return this.em.createQuery("select count(m) from LimsRfidMovement m", Long.class).getSingleResult();
    }

    /** Check-out manual di meja petugas. Menolak bila tag masih tercatat di luar. */
    public LimsRfidMovement checkOut(Long tagId, String holderName, String holderBadge,
                                      String purpose, LocalDate expectedReturn, String notes, String actor) {
        LimsRfidTag tag = this.em.find(LimsRfidTag.class, tagId);
        if (tag == null || !tag.isActive()) {
            throw new IllegalArgumentException("Tag tidak ditemukan atau sudah nonaktif: " + tagId);
        }
        if (kosong(holderName) == null) throw new IllegalArgumentException("Nama pembawa wajib diisi.");
        Long sedangDiLuar = this.em.createQuery(
                "select count(m) from LimsRfidMovement m where m.tag = :t and m.status = :s", Long.class)
                .setParameter("t", tag).setParameter("s", Status.ACTIVE).getSingleResult();
        if (sedangDiLuar > 0) {
            throw new IllegalStateException("Barang " + tag.getLabel()
                    + " sudah dalam status keluar (belum dikembalikan).");
        }
        LimsRfidMovement m = new LimsRfidMovement();
        m.setTag(tag);
        m.setHolderName(holderName.trim());
        m.setHolderBadge(kosong(holderBadge));
        m.setPurpose(kosong(purpose));
        m.setAuthorizedBy(actor);
        m.setCheckoutAt(LocalDateTime.now());
        m.setExpectedReturn(expectedReturn);
        m.setStatus(Status.ACTIVE);
        m.setCheckoutVia("MANUAL");
        m.setNotes(kosong(notes));
        this.em.persist(m);
        audit(actor, "RFID_CHECKOUT", "Keluar: " + tag.getLabel() + " oleh " + holderName.trim()
                + (m.getHolderBadge() != null ? " (" + m.getHolderBadge() + ")" : ""));
        return m;
    }

    /**
     * Izin keluar otomatis dari transaksi Stock Out modul Laboratory Inventory
     * (gerbang-stockout-29sep): begitu bahan dikeluarkan LEWAT SISTEM, kemasan
     * bertag miliknya dibuatkan movement ACTIVE sehingga lolos gerbang
     * (AUTHORIZED_EXIT). Tanpa transaksi ini tag yang lewat gerbang tetap
     * membunyikan alarm -- itulah inti pengamannya.
     *
     * <p>Satu tag = satu kemasan, jadi jumlah tag yang diizinkan = jumlah yang
     * dikeluarkan dibulatkan ke atas. Yang dipilih hanya tag aktif yang sedang
     * berada di dalam (belum punya movement ACTIVE). Bahan tanpa tag -> 0.
     *
     * @return jumlah kemasan bertag yang diizinkan keluar
     */
    public int otorisasiKeluarStok(Long itemId, double jumlah, String pembawa,
                                   String keperluan, String actor) {
        if (itemId == null || jumlah <= 0d) return 0;
        List<LimsRfidTag> tags = this.em.createQuery(
                "select t from LimsRfidTag t where t.objectType = :tp and t.objectId = :oid"
                        + " and t.active = true order by t.id", LimsRfidTag.class)
                .setParameter("tp", Tipe.BAHAN).setParameter("oid", itemId).getResultList();
        int perlu = (int) Math.ceil(jumlah - 0.000001d);
        String pembawaBersih = kosong(pembawa) != null ? pembawa.trim() : (actor != null ? actor : "-");
        int dibuat = 0;
        for (LimsRfidTag tag : tags) {
            if (dibuat >= perlu) break;
            Long aktif = this.em.createQuery(
                    "select count(m) from LimsRfidMovement m where m.tag = :t and m.status = :s", Long.class)
                    .setParameter("t", tag).setParameter("s", Status.ACTIVE).getSingleResult();
            if (aktif > 0) continue;
            LimsRfidMovement m = new LimsRfidMovement();
            m.setTag(tag);
            m.setHolderName(pembawaBersih);
            m.setPurpose(kosong(keperluan));
            m.setAuthorizedBy(actor);
            m.setCheckoutAt(LocalDateTime.now());
            m.setStatus(Status.ACTIVE);
            m.setCheckoutVia("STOCKOUT");
            this.em.persist(m);
            dibuat++;
        }
        if (dibuat > 0) {
            audit(actor, "RFID_STOCKOUT", dibuat + " kemasan bertag diizinkan keluar lewat Stock Out: "
                    + (kosong(keperluan) != null ? keperluan : "-") + " (pembawa " + pembawaBersih + ")");
        }
        return dibuat;
    }

    /* ==================================================================
       unit-rfid-30sep: 1 barang fisik = 1 chip RFID (Laboratory Inventory)
       ================================================================== */

    @Transactional(readOnly = true)
    public LimsRfidTag tagByEpc(String epc) {
        String bersih = kosong(epc);
        if (bersih == null) return null;
        List<LimsRfidTag> ketemu = this.em.createQuery(
                "select t from LimsRfidTag t where upper(t.epc) = :e", LimsRfidTag.class)
                .setParameter("e", bersih.toUpperCase()).setMaxResults(1).getResultList();
        return ketemu.isEmpty() ? null : ketemu.get(0);
    }

    /** EPC dari daftar yang masih AKTIF dipakai tag lain -- tidak boleh dipasang ke unit baru. */
    @Transactional(readOnly = true)
    public List<String> epcSedangDipakai(List<String> epcs) {
        List<String> bentrok = new ArrayList<String>();
        for (String e : epcs) {
            LimsRfidTag t = tagByEpc(e);
            if (t != null && t.isActive()) bentrok.add(e + " (" + t.getLabel() + ")");
        }
        return bentrok;
    }

    /**
     * Pasang chip ke satu unit bahan saat Stock In. EPC baru -> tag baru; EPC yang
     * pernah dipakai lalu dinonaktifkan (unit sebelumnya habis) boleh dipakai ulang:
     * tag lamanya diaktifkan kembali dan dipindah ke bahan ini, riwayatnya tetap.
     */
    public LimsRfidTag pasangTagUnit(String epc, Long itemId, String note, String actor) {
        LimsRfidTag lama = tagByEpc(epc);
        if (lama == null) return simpanTag(epc, Tipe.BAHAN.name(), itemId, note, actor);
        if (lama.isActive()) {
            throw new IllegalStateException("EPC " + lama.getEpc() + " masih aktif dipakai " + lama.getLabel() + ".");
        }
        String label = labelObjek(Tipe.BAHAN, itemId);
        if (label == null) throw new IllegalArgumentException("Bahan dengan id " + itemId + " tidak ditemukan.");
        lama.setObjectType(Tipe.BAHAN);
        lama.setObjectId(itemId);
        lama.setLabel(label);
        lama.setNote(kosong(note));
        lama.setActive(true);
        audit(actor, "RFID_TAG_REUSE", "Tag " + lama.getEpc() + " dipakai ulang -> " + label);
        return lama;
    }

    /** Izin keluar gerbang untuk SATU chip tertentu (Stock Out per unit). */
    public void otorisasiKeluarTag(String epc, String pembawa, String keperluan, String actor) {
        LimsRfidTag tag = tagByEpc(epc);
        if (tag == null || !tag.isActive()) return;
        Long aktif = this.em.createQuery(
                "select count(m) from LimsRfidMovement m where m.tag = :t and m.status = :s", Long.class)
                .setParameter("t", tag).setParameter("s", Status.ACTIVE).getSingleResult();
        if (aktif > 0) return;
        LimsRfidMovement m = new LimsRfidMovement();
        m.setTag(tag);
        m.setHolderName(kosong(pembawa) != null ? pembawa.trim() : (actor != null ? actor : "-"));
        m.setPurpose(kosong(keperluan));
        m.setAuthorizedBy(actor);
        m.setCheckoutAt(LocalDateTime.now());
        m.setStatus(Status.ACTIVE);
        m.setCheckoutVia("STOCKOUT");
        this.em.persist(m);
        audit(actor, "RFID_STOCKOUT", "Unit " + tag.getLabel() + " [" + tag.getEpc() + "] diizinkan keluar"
                + " (pembawa " + m.getHolderName() + ")");
    }

    /** Tutup izin keluar yang masih terbuka untuk satu chip (unit dikembalikan ke rak). */
    public void tutupIzinTag(String epc, String via) {
        LimsRfidTag tag = tagByEpc(epc);
        if (tag == null) return;
        for (LimsRfidMovement m : this.em.createQuery(
                "select m from LimsRfidMovement m where m.tag = :t and m.status = :s", LimsRfidMovement.class)
                .setParameter("t", tag).setParameter("s", Status.ACTIVE).getResultList()) {
            markReturned(m, via);
        }
    }

    /**
     * Lepas chip dari unit: tag tanpa riwayat gerbang/movement dihapus (salah
     * input, EPC bisa langsung dipakai lagi); yang sudah punya riwayat hanya
     * dinonaktifkan supaya jejaknya tetap ada.
     */
    public void lepasTagUnit(String epc, String actor) {
        LimsRfidTag tag = tagByEpc(epc);
        if (tag == null) return;
        tutupIzinTag(epc, "MANUAL");
        long mov = this.em.createQuery(
                "select count(m) from LimsRfidMovement m where m.tag = :t", Long.class)
                .setParameter("t", tag).getSingleResult();
        long ev = this.em.createQuery(
                "select count(e) from LimsRfidGateEvent e where e.tag = :t", Long.class)
                .setParameter("t", tag).getSingleResult();
        if (mov == 0 && ev == 0) {
            this.em.remove(tag);
            audit(actor, "RFID_TAG_DEL", "Tag " + tag.getEpc() + " dihapus (unit dihapus)");
        } else {
            tag.setActive(false);
            audit(actor, "RFID_TAG_OFF", "Tag " + tag.getEpc() + " dinonaktifkan (unit habis/dihapus)");
        }
    }

    /** Ringkasan alarm terbuka untuk polling sirene di browser (/rfid/alarm/status). */
    @Transactional(readOnly = true)
    public Map<String, Object> statusAlarm() {
        Map<String, Object> out = new LinkedHashMap<String, Object>();
        List<LimsRfidGateEvent> terbuka = openAlarms();
        out.put("open", terbuka.size());
        List<Map<String, Object>> daftar = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < terbuka.size() && i < 3; i++) {
            LimsRfidGateEvent e = terbuka.get(i);
            Map<String, Object> r = new LinkedHashMap<String, Object>();
            r.put("id", e.getId());
            r.put("label", e.getObjectLabel() != null ? e.getObjectLabel() : "Tag tak dikenal " + e.getEpc());
            r.put("hasil", e.getResult().getLabel());
            r.put("waktu", e.getOccurredAt() == null ? "" : e.getOccurredAt().toString().replace('T', ' '));
            daftar.add(r);
        }
        out.put("latest", daftar);
        return out;
    }

    /** Check-in manual di meja petugas. */
    public LimsRfidMovement checkIn(Long movementId, String actor) {
        LimsRfidMovement m = this.em.find(LimsRfidMovement.class, movementId);
        if (m == null) throw new IllegalArgumentException("Movement tidak ditemukan: " + movementId);
        markReturned(m, "MANUAL");
        audit(actor, "RFID_CHECKIN", "Kembali: " + m.getTag().getLabel() + " dari " + m.getHolderName());
        return m;
    }

    /** Menutup loan yang masih terbuka; dipakai check-in manual dan gerbang (ENTRY). */
    public void markReturned(LimsRfidMovement m, String via) {
        if (m.getStatus() == Status.RETURNED) return;
        m.setStatus(Status.RETURNED);
        m.setReturnedAt(LocalDateTime.now());
        m.setReturnVia(via);
    }

    /* ==================================================================
       gerbang
       ================================================================== */

    /** Dipanggil endpoint /api/gate/scan untuk setiap pembacaan tag oleh reader. */
    public LimsRfidGateEvent scan(String epc, Arah arah, String readerId) {
        String bersih = kosong(epc);
        LimsRfidTag tag = null;
        if (bersih != null) {
            List<LimsRfidTag> ketemu = this.em.createQuery(
                    "select t from LimsRfidTag t where t.epc = :e and t.active = true", LimsRfidTag.class)
                    .setParameter("e", bersih).setMaxResults(1).getResultList();
            if (!ketemu.isEmpty()) tag = ketemu.get(0);
        }

        Hasil hasil;
        if (tag == null) {
            hasil = Hasil.UNKNOWN_TAG;
        } else if (arah == Arah.EXIT) {
            Long aktif = this.em.createQuery(
                    "select count(m) from LimsRfidMovement m where m.tag = :t and m.status = :s", Long.class)
                    .setParameter("t", tag).setParameter("s", Status.ACTIVE).getSingleResult();
            hasil = aktif > 0 ? Hasil.AUTHORIZED_EXIT : Hasil.ALARM_UNAUTHORIZED;
        } else {
            hasil = Hasil.ENTRY_OK;
            List<LimsRfidMovement> terbuka = this.em.createQuery(
                    "select m from LimsRfidMovement m where m.tag = :t and m.status = :s"
                            + " order by m.checkoutAt desc", LimsRfidMovement.class)
                    .setParameter("t", tag).setParameter("s", Status.ACTIVE)
                    .setMaxResults(1).getResultList();
            if (!terbuka.isEmpty()) markReturned(terbuka.get(0), "GATE");
        }

        LimsRfidGateEvent event = new LimsRfidGateEvent();
        event.setEpc(bersih);
        event.setTag(tag);
        event.setObjectType(tag != null ? tag.getObjectType().name() : null);
        event.setObjectLabel(tag != null ? tag.getLabel() : null);
        event.setDirection(arah);
        event.setResult(hasil);
        event.setReaderId(kosong(readerId));
        event.setOccurredAt(LocalDateTime.now());
        event.setAlarm(hasil.isAlarm());
        event.setAcknowledged(!hasil.isAlarm());
        event.setNote(tag == null ? "Tag tidak terdaftar di registry RFID" : null);
        this.em.persist(event);
        return event;
    }

    @Transactional(readOnly = true)
    public List<LimsRfidGateEvent> openAlarms() {
        return this.em.createQuery(
                "select e from LimsRfidGateEvent e where e.alarm = true and e.acknowledged = false"
                        + " order by e.occurredAt desc", LimsRfidGateEvent.class).getResultList();
    }

    @Transactional(readOnly = true)
    public long openAlarmCount() {
        return this.em.createQuery(
                "select count(e) from LimsRfidGateEvent e where e.alarm = true and e.acknowledged = false",
                Long.class).getSingleResult();
    }

    public void acknowledge(Long eventId, String actor, String note) {
        LimsRfidGateEvent e = this.em.find(LimsRfidGateEvent.class, eventId);
        if (e == null) throw new IllegalArgumentException("Gate event tidak ditemukan: " + eventId);
        e.setAcknowledged(true);
        e.setAcknowledgedBy(actor);
        e.setAcknowledgedAt(LocalDateTime.now());
        String bersih = kosong(note);
        if (bersih != null) e.setNote(bersih);
        audit(actor, "RFID_ACK", "Alarm " + e.getResult().name() + " tag " + e.getEpc() + " di-ack");
    }

    @Transactional(readOnly = true)
    public List<LimsRfidGateEvent> gateLog(int page, int size) {
        return this.em.createQuery(
                "select e from LimsRfidGateEvent e order by e.occurredAt desc", LimsRfidGateEvent.class)
                .setFirstResult(page * size).setMaxResults(size).getResultList();
    }

    @Transactional(readOnly = true)
    public long gateLogCount() {
        return this.em.createQuery("select count(e) from LimsRfidGateEvent e", Long.class).getSingleResult();
    }

    @Transactional(readOnly = true)
    public List<LimsRfidGateEvent> gateTerbaru(int batas) {
        return this.em.createQuery(
                "select e from LimsRfidGateEvent e order by e.occurredAt desc", LimsRfidGateEvent.class)
                .setMaxResults(batas).getResultList();
    }

    @Transactional(readOnly = true)
    public long eventHariIni() {
        return this.em.createQuery(
                "select count(e) from LimsRfidGateEvent e where e.occurredAt >= :awal", Long.class)
                .setParameter("awal", LocalDate.now().atStartOfDay()).getSingleResult();
    }

    /* ==================================================================
       util
       ================================================================== */

    /** Label tampilan untuk objek jangkar; null bila objek tidak ada. */
    @Transactional(readOnly = true)
    public String labelObjek(Tipe tipe, Long objectId) {
        if (tipe == Tipe.SAMPEL) {
            LimsSample s = this.em.find(LimsSample.class, objectId);
            return s != null ? labelSampel(s) : null;
        }
        String modul = tipe == Tipe.ALAT ? "MNT_ASSET" : "INV_ITEM";
        LimsMasterItem m = this.em.find(LimsMasterItem.class, objectId);
        if (m == null || !modul.equals(m.getModule())) return null;
        return labelMaster(m);
    }

    private static String labelMaster(LimsMasterItem m) {
        String code = m.getCode() != null ? m.getCode() : "?";
        String name = m.getName() != null ? m.getName() : "";
        return (code + " -- " + name).trim();
    }

    private static String labelSampel(LimsSample s) {
        StringBuilder sb = new StringBuilder(s.getSampleCode() != null ? s.getSampleCode() : "?");
        if (s.getSubstanceCode() != null && !s.getSubstanceCode().trim().isEmpty()) {
            sb.append(" -- ").append(s.getSubstanceCode());
        } else if (s.getSampleType() != null && !s.getSampleType().trim().isEmpty()) {
            sb.append(" -- ").append(s.getSampleType());
        }
        return sb.toString();
    }

    private static Map<String, Object> pilih(Long id, String label) {
        Map<String, Object> p = new LinkedHashMap<String, Object>();
        p.put("id", id);
        p.put("label", label);
        return p;
    }

    private void audit(String actor, String action, String description) {
        try {
            this.activityLog.log(actor, action, description, null, "/rfid");
        } catch (Exception ex) {
            /* audit tidak boleh menggagalkan transaksi utama */
        }
    }

    private static String kosong(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
}
