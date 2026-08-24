/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.blims;

import com.badak.laboratory.blims.BlimsMasterItem;
import com.badak.laboratory.blims.BlimsRunsheet;
import com.badak.laboratory.blims.BlimsSample;
import com.badak.laboratory.blims.BlimsSampleTest;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import javax.persistence.TypedQuery;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@Transactional
public class BlimsService {
    @PersistenceContext
    private EntityManager em;

    public List<BlimsMasterItem> masters(String module) {
        return this.em.createQuery("select m from BlimsMasterItem m where m.module = :mod order by m.orderNo, m.code, m.name", BlimsMasterItem.class).setParameter("mod", (Object)module).getResultList();
    }

    public List<BlimsMasterItem> children(String module, Long parentId) {
        return this.em.createQuery("select m from BlimsMasterItem m where m.module = :mod and m.parentId = :pid order by m.orderNo, m.name", BlimsMasterItem.class).setParameter("mod", (Object)module).setParameter("pid", (Object)parentId).getResultList();
    }

    public BlimsMasterItem master(Long id) {
        return this.em.find(BlimsMasterItem.class, id);
    }

    public BlimsMasterItem save(BlimsMasterItem item) {
        if (item.getId() == null) {
            this.em.persist(item);
            return item;
        }
        return this.em.merge(item);
    }

    public void deleteMaster(Long id) {
        BlimsMasterItem m = this.em.find(BlimsMasterItem.class, id);
        if (m != null) {
            this.em.remove(m);
        }
    }

    public long countMasters() {
        return this.em.createQuery("select count(m) from BlimsMasterItem m", Long.class).getSingleResult();
    }

    public String nextSampleCode() {
        String prefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyMM"));
        List latest = this.em.createQuery("select s.sampleCode from BlimsSample s where s.sampleCode like :p order by s.sampleCode desc", String.class).setParameter("p", (Object)(prefix + "-%")).setMaxResults(1).getResultList();
        int next = 1;
        if (!latest.isEmpty()) {
            try {
                next = Integer.parseInt(((String)latest.get(0)).substring(5)) + 1;
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
        return String.format("%s-%04d", prefix, next);
    }

    /* ==================================================================
       NOMOR RLS  (R-01 + R-02, Gelombang D, 21 Agu 2026)

       Bentuknya "RLS-<tahun>-<5 digit>", berurut, satu seri per tahun --
       sesuai rapat [48]: "RLS strip tahun ... strip unique number", lima digit,
       continuous.

       SATU RUANG NOMOR untuk rutin dan non-rutin, dibedakan hanya oleh jatah
       angkanya: non-rutin 1..5000, rutin mulai 5001. Itu sebabnya nomornya
       TIDAK lagi memakai awalan NR-: awalan yang berbeda berarti dua ruang
       nomor yang berbeda, dan yang diminta justru satu.

       Nomor lama berbentuk "NR-yyMM-####" pada sample yang sudah ada SENGAJA
       tidak diubah. Menomori ulang RLS yang sudah pernah dikirim ke pemohon
       berarti dua kertas berbeda menyebut nomor berbeda untuk pekerjaan yang
       sama. Yang lama dibiarkan sebagai riwayat; yang baru pakai seri baru.
       ================================================================== */

    /** Batas atas jatah non-rutin. Rutin mulai satu di atasnya. */
    private static final int RLS_BATAS_NON_RUTIN = 5000;

    private static final org.slf4j.Logger LOG_RLS =
            org.slf4j.LoggerFactory.getLogger(BlimsService.class);

    /** Nomor RLS non-rutin berikutnya (jatah 1..5000). */
    public String nextRlsNumber() {
        return this.nextRlsNumber(false);
    }

    /**
     * Nomor RLS berikutnya dalam seri tahunan bersama.
     *
     * @param rutin true untuk mengambil dari jatah rutin (mulai 5001)
     */
    public String nextRlsNumber(boolean rutin) {
        int tahun = LocalDate.now().getYear();
        String prefix = "RLS-" + tahun + "-";
        int mulai = rutin ? RLS_BATAS_NON_RUTIN + 1 : 1;
        int batas = rutin ? 99999 : RLS_BATAS_NON_RUTIN;

        /* Seluruh nomor seri tahun ini dibaca, bukan cuma yang tertinggi:
           urutan teks "RLS-2026-10000" > "RLS-2026-05001" kebetulan benar untuk
           lebar digit tetap, tapi jatah rutin dan non-rutin berbaur di satu seri
           sehingga yang dicari adalah tertinggi DI DALAM jatah, bukan tertinggi
           secara keseluruhan. */
        List<String> ada = this.em.createQuery(
                "select s.batchCode from BlimsSample s where s.batchCode like :p", String.class)
                .setParameter("p", (Object)(prefix + "%")).getResultList();

        int tertinggi = mulai - 1;
        int tertinggiSeri = 0;
        for (String kode : ada) {
            if (kode == null || kode.length() <= prefix.length()) {
                continue;
            }
            int n;
            try {
                n = Integer.parseInt(kode.substring(prefix.length()).trim());
            }
            catch (NumberFormatException e) {
                continue;
            }
            if (n > tertinggiSeri) {
                tertinggiSeri = n;
            }
            if (n >= mulai && n <= batas && n > tertinggi) {
                tertinggi = n;
            }
        }

        int next = tertinggi + 1;
        if (next > batas) {
            /* Jatahnya habis. Nomor yang bentrok jauh lebih berbahaya daripada
               nomor yang keluar dari jatahnya, jadi penomoran DITERUSKAN di atas
               nomor tertinggi seri ini -- tapi dicatat keras-keras supaya
               ketahuan dan jatahnya bisa diatur ulang. */
            next = Math.max(tertinggiSeri, batas) + 1;
            LOG_RLS.warn("Jatah nomor RLS {} tahun {} sudah habis di {}. "
                    + "Nomor diteruskan ke {} supaya tidak bentrok — atur ulang jatahnya.",
                    rutin ? "rutin" : "non-rutin", Integer.valueOf(tahun),
                    Integer.valueOf(batas), Integer.valueOf(next));
        }
        return String.format("%s%05d", prefix, next);
    }

    public String nextRunCode() {
        Long n = this.em.createQuery("select count(r) from BlimsRunsheet r", Long.class).getSingleResult();
        return String.format("RUN-%05d", n + 1L);
    }

    public BlimsSample sample(Long id) {
        return this.em.find(BlimsSample.class, id);
    }

    public BlimsSample sampleByCode(String code) {
        List l = this.em.createQuery("select s from BlimsSample s where s.sampleCode = :c", BlimsSample.class).setParameter("c", (Object)code).getResultList();
        return l.isEmpty() ? null : (BlimsSample)l.get(0);
    }

    public BlimsSample save(BlimsSample s) {
        if (s.getId() == null) {
            this.em.persist(s);
            return s;
        }
        return this.em.merge(s);
    }

    public void deleteSample(Long id) {
        BlimsSample s = this.em.find(BlimsSample.class, id);
        if (s == null) {
            return;
        }
        this.em.createQuery("delete from BlimsSampleTest t where t.sample.id = :id").setParameter("id", (Object)id).executeUpdate();
        this.em.remove(s);
    }

    public List<BlimsSample> findSamples(String codeLike, String substance, String status, List<String> statusIn, String lotNumber, LocalDate from, LocalDate to, String batchCode) {
        StringBuilder q = new StringBuilder("select s from BlimsSample s where 1=1");
        if (BlimsService.real(codeLike)) {
            q.append(" and lower(s.sampleCode) like :code");
        }
        if (BlimsService.real(substance)) {
            q.append(" and s.substanceCode = :sub");
        }
        if (BlimsService.real(status)) {
            q.append(" and s.status = :st");
        }
        if (statusIn != null && !statusIn.isEmpty()) {
            q.append(" and s.status in :stIn");
        }
        if (BlimsService.real(lotNumber)) {
            q.append(" and lower(s.lotNumber) like :lot");
        }
        if (from != null) {
            q.append(" and s.dateOfSampling >= :from");
        }
        if (to != null) {
            q.append(" and s.dateOfSampling <= :to");
        }
        if (BlimsService.real(batchCode)) {
            q.append(" and lower(s.batchCode) like :batch");
        }
        /* Terbaru di paling atas. Dulu "order by s.sampleCode" (menaik), sehingga
           sample yang baru saja didaftarkan/diterima/disiapkan tenggelam di bawah.
           Diurutkan menurut id, bukan sampleCode: id mengikuti urutan pembuatan
           yang sebenarnya, sedangkan sampleCode bisa diubah lewat menu Edit. */
        q.append(" order by s.id desc");
        TypedQuery<BlimsSample> tq = this.em.createQuery(q.toString(), BlimsSample.class);
        if (BlimsService.real(codeLike)) {
            tq.setParameter("code", (Object)BlimsService.like(codeLike));
        }
        if (BlimsService.real(substance)) {
            tq.setParameter("sub", (Object)substance);
        }
        if (BlimsService.real(status)) {
            tq.setParameter("st", (Object)status);
        }
        if (statusIn != null && !statusIn.isEmpty()) {
            tq.setParameter("stIn", statusIn);
        }
        if (BlimsService.real(lotNumber)) {
            tq.setParameter("lot", (Object)BlimsService.like(lotNumber));
        }
        if (from != null) {
            tq.setParameter("from", (Object)from);
        }
        if (to != null) {
            tq.setParameter("to", (Object)to);
        }
        if (BlimsService.real(batchCode)) {
            tq.setParameter("batch", (Object)BlimsService.like(batchCode));
        }
        return tq.getResultList();
    }

    public List<BlimsSample> samplesByBatch(String batchCode) {
        return this.em.createQuery("select s from BlimsSample s where s.batchCode = :b order by s.id desc", BlimsSample.class).setParameter("b", (Object)batchCode).getResultList();
    }

    public BlimsSampleTest sampleTest(Long id) {
        return this.em.find(BlimsSampleTest.class, id);
    }

    public BlimsSampleTest save(BlimsSampleTest t) {
        if (t.getId() == null) {
            this.em.persist(t);
            return t;
        }
        return this.em.merge(t);
    }

    public void deleteSampleTest(Long id) {
        BlimsSampleTest t = this.em.find(BlimsSampleTest.class, id);
        if (t != null) {
            this.em.remove(t);
        }
    }

    /* ==================================================================
       INJEKSI GC (blims_gc_run)

       Satu hasil uji gas lahir dari beberapa injeksi yang dirata-ratakan.
       Injeksinya disimpan, bukan cuma ditampilkan sekilas, supaya mengunggah
       berkas kedua MENAMBAH "Running 2" alih-alih menimpa yang pertama --
       dan supaya masih bisa dilihat injeksi mana yang membentuk sebuah angka.
       ================================================================== */

    /** Seluruh injeksi sebuah sample, urut dari Running 1. */
    public List<BlimsGcRun> gcRuns(Long sampleId) {
        return this.em.createQuery(
                "select r from BlimsGcRun r where r.sampleId = :id order by r.urutan, r.id",
                BlimsGcRun.class).setParameter("id", (Object) sampleId).getResultList();
    }

    /** Hanya injeksi yang ikut dirata-ratakan. */
    public List<BlimsGcRun> gcRunsDipakai(Long sampleId) {
        java.util.List<BlimsGcRun> hasil = new java.util.ArrayList<BlimsGcRun>();
        for (BlimsGcRun r : this.gcRuns(sampleId)) {
            if (r.isDipakai()) {
                hasil.add(r);
            }
        }
        return hasil;
    }

    public BlimsGcRun gcRun(Long id) {
        return id == null ? null : this.em.find(BlimsGcRun.class, id);
    }

    /**
     * Nomor Running berikutnya untuk sebuah sample.
     *
     * <p>Dihitung dari urutan TERTINGGI yang pernah ada, bukan dari jumlah
     * baris: kalau Running 2 dihapus, unggahan berikutnya harus jadi Running 4,
     * bukan Running 3 yang menyerupai nomor yang sudah pernah dipakai.
     */
    public int gcRunBerikutnya(Long sampleId) {
        Integer maks = this.em.createQuery(
                "select max(r.urutan) from BlimsGcRun r where r.sampleId = :id", Integer.class)
                .setParameter("id", (Object) sampleId).getSingleResult();
        return maks == null ? 1 : maks.intValue() + 1;
    }

    @Transactional
    public BlimsGcRun simpanGcRun(BlimsGcRun r) {
        if (r.getId() == null) {
            this.em.persist(r);
            return r;
        }
        return this.em.merge(r);
    }

    /** Mengeluarkan/memasukkan satu injeksi dari perhitungan rata-rata. */
    @Transactional
    public void setGcRunDipakai(Long runId, boolean dipakai) {
        BlimsGcRun r = this.gcRun(runId);
        if (r != null) {
            r.setDipakai(dipakai);
            this.em.merge(r);
        }
    }

    /** Menghapus satu injeksi. Dipakai kalau berkasnya memang salah unggah. */
    @Transactional
    public void hapusGcRun(Long runId) {
        BlimsGcRun r = this.gcRun(runId);
        if (r != null) {
            this.em.remove(r);
        }
    }

    public List<BlimsSampleTest> testsOf(Long sampleId) {
        return this.em.createQuery("select t from BlimsSampleTest t where t.sample.id = :id order by t.orderNo, t.id", BlimsSampleTest.class).setParameter("id", (Object)sampleId).getResultList();
    }

    /**
     * Parameter milik BANYAK sample sekaligus, dikelompokkan menurut sample id.
     *
     * <p>Ada supaya daftar di layar Validation bisa menunjukkan "3/5 parameter
     * sudah lolos" pada setiap barisnya tanpa satu query per baris. Setiap id
     * yang diminta selalu dapat entri -- daftar kosong kalau sample-nya memang
     * belum punya parameter -- sehingga pemanggilnya tidak perlu menjaga-jaga
     * terhadap null.
     */
    public Map<Long, List<BlimsSampleTest>> testsOfSamples(List<Long> sampleIds) {
        Map<Long, List<BlimsSampleTest>> hasil = new LinkedHashMap<Long, List<BlimsSampleTest>>();
        if (sampleIds == null || sampleIds.isEmpty()) {
            return hasil;
        }
        for (Long id : sampleIds) {
            hasil.put(id, new ArrayList<BlimsSampleTest>());
        }
        List<BlimsSampleTest> semua = this.em.createQuery(
                "select t from BlimsSampleTest t where t.sample.id in :ids order by t.orderNo, t.id",
                BlimsSampleTest.class).setParameter("ids", sampleIds).getResultList();
        for (BlimsSampleTest t : semua) {
            List<BlimsSampleTest> daftar = hasil.get(t.getSample().getId());
            if (daftar != null) {
                daftar.add(t);
            }
        }
        return hasil;
    }

    public List<BlimsSampleTest> testsByStatus(List<String> statuses) {
        return this.em.createQuery("select t from BlimsSampleTest t where t.status in :st order by t.sample.sampleCode, t.orderNo", BlimsSampleTest.class).setParameter("st", statuses).getResultList();
    }

    public List<BlimsSampleTest> allTests() {
        return this.em.createQuery("select t from BlimsSampleTest t order by t.sample.sampleCode, t.orderNo", BlimsSampleTest.class).getResultList();
    }

    public List<BlimsRunsheet> runsheets() {
        return this.em.createQuery("select r from BlimsRunsheet r order by r.dateCreated desc, r.runCode desc", BlimsRunsheet.class).getResultList();
    }

    public BlimsRunsheet runsheet(Long id) {
        return this.em.find(BlimsRunsheet.class, id);
    }

    public BlimsRunsheet save(BlimsRunsheet r) {
        if (r.getId() == null) {
            this.em.persist(r);
            return r;
        }
        return this.em.merge(r);
    }

    public void deleteRunsheet(Long id) {
        BlimsRunsheet r = this.em.find(BlimsRunsheet.class, id);
        if (r != null) {
            this.em.remove(r);
        }
    }

    /** Submit oleh pendaftar: Registered -> Submitted (menunggu atasan). */
    public void submitSample(Long sampleId, String user) {
        BlimsSample s = this.sample(sampleId);
        if (s == null || !"Registered".equals(s.getStatus())) {
            return;
        }
        s.setStatus("Submitted");
        s.setSubmittedAt(LocalDateTime.now());
        s.setSubmittedBy(user);
        this.save(s);
    }

    /** Persetujuan atasan: Submitted -> Approved by Superior (baru boleh diterima Lab & EC). */
    public void superiorApprove(Long sampleId, String user) {
        BlimsSample s = this.sample(sampleId);
        if (s == null || !"Submitted".equals(s.getStatus())) {
            return;
        }
        s.setStatus("Approved by Superior");
        s.setSuperiorApprovedAt(LocalDateTime.now());
        s.setSuperiorApprovedBy(user);
        s.setSuperiorNote(null);
        this.save(s);
    }

    /**
     * Penolakan atasan: dikembalikan ke Registered supaya pendaftar bisa
     * memperbaiki lalu submit ulang. Sengaja TIDAK memakai status "Rejected"
     * tersendiri agar tidak ada sample yang mandek tanpa jalan keluar.
     */
    public void superiorReject(Long sampleId, String user, String note) {
        BlimsSample s = this.sample(sampleId);
        if (s == null || !"Submitted".equals(s.getStatus())) {
            return;
        }
        s.setStatus("Registered");
        s.setSubmittedAt(null);
        s.setSubmittedBy(null);
        s.setSuperiorApprovedAt(null);
        s.setSuperiorApprovedBy(null);
        s.setSuperiorNote(note == null || note.trim().isEmpty()
                ? "Ditolak oleh " + user : "Ditolak oleh " + user + ": " + note.trim());
        this.appendSampleNote(sampleId, s.getSuperiorNote());
        this.save(s);
    }

    /**
     * Sample RUTIN masuk langsung ke antrean Lab, melewati Submit &amp; persetujuan atasan.
     *
     * <p>Rutin dan non-rutin memang beda alurnya. Non-rutin adalah PERMINTAAN dari
     * unit lain, jadi atasan si pemohon harus menyetujui dulu sebelum Lab
     * mengerjakannya. Rutin bukan permintaan siapa-siapa: pengambilannya sudah
     * dijadwalkan lab sendiri (master {@code ROUTINE_SCHED}), analis tinggal
     * menjalankannya. Menuntut persetujuan atasan untuk pekerjaan yang memang
     * sudah dijadwalkan hanya menambah satu antrean yang selalu di-approve.
     *
     * <p>Status yang dipakai tetap {@code "Approved by Superior"} karena itulah
     * status yang dibaca halaman Reception &amp; Allocation. Tapi
     * {@code superiorApprovedAt} dan {@code superiorApprovedBy} SENGAJA dibiarkan
     * kosong: tidak ada atasan yang menyetujui sample ini, dan mengisinya berarti
     * menaruh persetujuan yang tidak pernah terjadi di dalam jejak audit. Yang
     * membedakannya dari sample yang benar-benar disetujui adalah {@code source}
     * bernilai {@code "Routine"} dan kedua kolom penyetuju yang kosong.
     */
    public void masukAntreanLabRutin(Long sampleId) {
        BlimsSample s = this.sample(sampleId);
        if (s == null || !"Registered".equals(s.getStatus())) {
            return;
        }
        s.setStatus("Approved by Superior");
        this.save(s);
    }

    public void receive(Long sampleId, boolean undo) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return;
        }
        if (undo) {
            // Kembali ke tahap sebelum Received, yaitu sudah disetujui atasan --
            // BUKAN ke "Registered", supaya sample tidak hilang dari Reception dan
            // tidak perlu submit + minta persetujuan ulang.
            s.setStatus("Approved by Superior");
            s.setReceivedAt(null);
        } else {
            s.setStatus("Received");
            s.setReceivedAt(LocalDateTime.now());
        }
    }

    public void assignAnalyst(Long sampleId, String analyst) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return;
        }
        s.setAnalyst(analyst == null || analyst.trim().isEmpty() ? null : analyst.trim());
        if (s.getAnalyst() != null && "Approved by Superior".equals(s.getStatus())) {
            s.setStatus("Received");
            s.setReceivedAt(LocalDateTime.now());
        }
        this.save(s);
    }

    public void prepare(Long sampleId) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return;
        }
        s.setStatus("Prepared");
        s.setPreparedAt(LocalDateTime.now());
    }

    public void enterResult(Long testId, String result, String units, String user) {
        BlimsSampleTest t = this.sampleTest(testId);
        if (t == null) {
            return;
        }
        if (StringUtils.hasText(t.getResult())) {
            t.setRawDataHistory(rapikanCatatan(t.getRawDataHistory(),
                    t.getResult() + " " + (t.getResultUnits() == null ? "" : t.getResultUnits())
                            + " (" + t.getEnteredBy() + " " + String.valueOf(t.getEnteredAt()) + ")",
                    RIWAYAT_MAKS_BITA));
        }
        t.setResult(result);
        t.setResultUnits(units);
        t.setStatus("Entered");
        t.setEnteredBy(user);
        t.setEnteredAt(LocalDateTime.now());
        this.refreshSampleStatus(t.getSample());
    }

    /**
     * Menyimpan satu nilai hasil untuk sebuah parameter.
     *
     * <p>Menggantikan pasangan Initial/Resampling atas permintaan client: layar
     * Result Entry sekarang cuma punya satu kotak nilai. Nilai lama tidak hilang
     * -- sebelum ditimpa ia dipindah ke rawDataHistory lengkap dengan siapa dan
     * kapan, sehingga pengujian ulang tetap punya jejak.
     */
    @Transactional
    public void simpanHasil(Long testId, String nilai, String remark, String user) {
        BlimsSampleTest t = this.sampleTest(testId);
        if (t == null) {
            return;
        }
        if (remark != null) {
            t.setRemark(StringUtils.hasText(remark) ? remark.trim() : null);
        }
        if (!StringUtils.hasText(nilai)) {
            return;   // hanya remark yang diubah
        }
        String baru = nilai.trim();
        if (baru.equals(t.getResult())) {
            return;   // tidak ada perubahan, jangan mengotori riwayat
        }
        if (StringUtils.hasText(t.getResult())) {
            t.setRawDataHistory(rapikanCatatan(t.getRawDataHistory(),
                    t.getResult() + " "
                            + (t.getResultUnits() == null ? "" : t.getResultUnits())
                            + " (" + t.getEnteredBy() + " " + String.valueOf(t.getEnteredAt()) + ")",
                    RIWAYAT_MAKS_BITA));
        }
        t.setResult(baru);
        if (!StringUtils.hasText(t.getResultUnits())) {
            final String code = t.getTestCode();
            this.masters("TEST").stream()
                    .filter(m -> java.util.Objects.equals(m.getCode(), code))
                    .map(BlimsMasterItem::getC4)
                    .filter(u -> u != null && !u.trim().isEmpty())
                    .findFirst().ifPresent(t::setResultUnits);
        }
        t.setStatus("Entered");
        t.setEnteredBy(user);
        t.setEnteredAt(LocalDateTime.now());
        this.refreshSampleStatus(t.getSample());
    }

    /** Menyetel satuan kalau berkas impor membawanya dan parameter belum punya. */
    @Transactional
    public void setSatuanBilaKosong(Long testId, String satuan) {
        BlimsSampleTest t = this.sampleTest(testId);
        if (t != null && StringUtils.hasText(satuan) && !StringUtils.hasText(t.getResultUnits())) {
            t.setResultUnits(satuan.trim());
        }
    }

    public void enterResultDual(Long testId, String initialValue, String resamplingValue, String remark, String user) {
        BlimsSampleTest t = this.sampleTest(testId);
        if (t == null) {
            return;
        }
        if (StringUtils.hasText(initialValue) && !StringUtils.hasText(t.getResultInitial())) {
            t.setResultInitial(initialValue.trim());
        }
        if (StringUtils.hasText(resamplingValue) && !StringUtils.hasText(t.getResultResampling())) {
            t.setResultResampling(resamplingValue.trim());
        }
        if (remark != null) {
            t.setRemark(StringUtils.hasText(remark) ? remark.trim() : null);
        }
        if (!StringUtils.hasText(t.getResultUnits())) {
            String code = t.getTestCode();
            this.masters("TEST").stream().filter(m -> java.util.Objects.equals(m.getCode(), code)).map(BlimsMasterItem::getC4).filter(u -> u != null && !u.trim().isEmpty()).findFirst().ifPresent(t::setResultUnits);
        }
        String eff = StringUtils.hasText(t.getResultResampling()) ? t.getResultResampling() : t.getResultInitial();
        if (StringUtils.hasText(eff)) {
            t.setResult(eff);
            t.setStatus("Entered");
            t.setEnteredBy(user);
            t.setEnteredAt(LocalDateTime.now());
        }
        this.refreshSampleStatus(t.getSample());
    }

    /**
     * Batas isi kolom {@code notes}, dalam <b>BITA UTF-8</b> — bukan karakter.
     *
     * <p>Kolomnya {@code VARCHAR2(4000)} di Oracle, dan Oracle 11g menghitung
     * batas itu dalam bita. Basis datanya AL32UTF8, jadi em-dash pada setiap
     * baris jejak makan 3 bita: 4000 karakter bisa jadi lebih dari 4000 bita
     * dan gagal {@code ORA-12899} padahal lolos di H2 yang menghitung karakter.
     * Sisa 100 bita dibiarkan sebagai pengaman.
     *
     * @see BlimsSample#getNotes()
     */
    private static final int NOTES_MAKS_BITA = 3900;

    /**
     * Batas jejak nilai per parameter ({@code blims_sample_test.raw_data_history},
     * {@code VARCHAR2(2000)}), disisakan 100 bita seperti catatan sample.
     *
     * <p>Sebelum ini jejaknya tidak pernah dipangkas: setiap penimpaan nilai
     * menambah satu baris berisi nilai lama, satuan, nama pengisi, dan waktu
     * lengkap. Parameter GC yang nilainya dihitung ulang setiap kali satu
     * injeksi ditambah atau dikeluarkan melewati 2000 bita dalam hitungan
     * puluhan kali, dan sesudah itu SETIAP penyimpanan hasil untuk parameter
     * itu gagal dengan 500 -- Result Entry sample tersebut mati permanen.
     */
    private static final int RIWAYAT_MAKS_BITA = 1900;

    /**
     * Menambahkan satu baris jejak ke catatan sample.
     *
     * <p>Isinya DIPANGKAS supaya tidak pernah melewati daya tampung kolomnya.
     * Sebelum ini tidak dipangkas, dan sesudah kira-kira sepuluh impor GC pada
     * satu sample penyimpanan gagal dengan "Value too long for column NOTES" —
     * yang muncul ke analis sebagai halaman 500 waktu menekan Terapkan, dengan
     * hasil ujinya tidak jadi tersimpan.
     *
     * <p>Yang dibuang adalah baris TERTUA, dan pembuangannya ditulis terang-
     * terangan di baris pertama. Jejak audit yang diam-diam terpotong lebih
     * buruk daripada jejak audit yang mengaku terpotong.
     */
    public void appendSampleNote(Long sampleId, String text) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return;
        }
        s.setNotes(rapikanCatatan(s.getNotes(), LocalDateTime.now() + " — " + text));
        this.save(s);
    }

    /**
     * Menggabungkan catatan lama dengan satu baris baru, dipangkas supaya muat.
     *
     * <p>Dipisah dari {@link #appendSampleNote} supaya bisa diuji sendiri tanpa
     * basis data — lihat {@code BlimsCatatanSampleTest}. Aturannya:
     * <ul>
     *   <li>baris TERBARU selalu dipertahankan, walau sendirian: yang paling
     *       dibutuhkan waktu menelusuri masalah adalah yang barusan terjadi;</li>
     *   <li>yang dibuang baris tertua, dan pembuangannya ditulis terang-terangan
     *       di baris pertama — jejak audit yang diam-diam terpotong lebih buruk
     *       daripada jejak audit yang mengaku terpotong;</li>
     *   <li>penanda dari pemangkasan sebelumnya dibuang dulu supaya tidak
     *       menumpuk tiap kali dipangkas.</li>
     * </ul>
     */
    static String rapikanCatatan(String lama, String baris) {
        return rapikanCatatan(lama, baris, NOTES_MAKS_BITA);
    }

    /**
     * Sama, dengan batas bita yang ditentukan pemanggil.
     *
     * <p>Ada karena kolom jejak per parameter jauh lebih sempit
     * ({@code VARCHAR2(2000)}) daripada kolom catatan sample
     * ({@code VARCHAR2(4000)}), dan keduanya tidak boleh dipangkas dengan angka
     * yang sama.
     */
    static String rapikanCatatan(String lama, String baris, int maksBita) {
        String awal = lama == null ? "" : lama;
        String gabung = awal.isEmpty() ? baris : awal + "\n" + baris;
        if (bita(gabung) <= maksBita) {
            return gabung;
        }
        String penanda = "… (catatan lama dipangkas karena kolomnya penuh)";
        java.util.List<String> tersisa = new java.util.ArrayList<String>(
                java.util.Arrays.asList(gabung.split("\n", -1)));
        while (!tersisa.isEmpty() && tersisa.get(0).startsWith("…")) {
            tersisa.remove(0);
        }
        int panjang = bita(penanda);
        for (String b : tersisa) {
            panjang += bita(b) + 1;
        }
        while (tersisa.size() > 1 && panjang > maksBita) {
            panjang -= bita(tersisa.remove(0)) + 1;
        }
        tersisa.add(0, penanda);
        gabung = String.join("\n", tersisa);
        /* Baris terakhir sendirian pun masih bisa kelewat batas. Dipotong dari
           EKOR per karakter sampai muat — per karakter, bukan per bita, supaya
           tidak pernah memotong di tengah rangkaian UTF-8 dan menghasilkan
           karakter rusak. */
        while (bita(gabung) > maksBita && gabung.length() > 0) {
            gabung = gabung.substring(1);
        }
        return gabung;
    }

    /** Panjang sebuah teks dalam bita UTF-8, satuan yang dipakai Oracle. */
    private static int bita(String teks) {
        return teks == null ? 0 : teks.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
    }

    public void syncSampleTests(Long sampleId, java.util.List<String> wantedCodes) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return;
        }
        java.util.LinkedHashSet<String> wanted = new java.util.LinkedHashSet<String>();
        for (String c : wantedCodes) {
            if (c != null && !c.trim().isEmpty()) wanted.add(c.trim());
        }
        if (wanted.isEmpty()) {
            return;
        }
        java.util.List<BlimsSampleTest> existing = this.testsOf(sampleId);
        java.util.HashSet<String> have = new java.util.HashSet<String>();
        for (BlimsSampleTest t : existing) {
            have.add(t.getTestCode());
            if (!wanted.contains(t.getTestCode()) && !StringUtils.hasText(t.getResult())) {
                this.deleteSampleTest(t.getId());
            }
        }
        int order = existing.size() + 1;
        for (String code : wanted) {
            if (have.contains(code)) continue;
            BlimsMasterItem tm = this.masters("TEST").stream().filter(m -> java.util.Objects.equals(m.getCode(), code)).findFirst().orElse(null);
            String desc = tm != null ? tm.getName() : code;
            String unit = tm != null ? tm.getC4() : null;
            this.save(BlimsSampleTest.builder().sample(s).testCode(code).description(desc).resultUnits(unit).orderNo(order++).build());
        }
        this.refreshSampleStatus(s);
    }

    public void backToAnalyst(Long sampleId, String reason, String user) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return;
        }
        for (BlimsSampleTest t : this.testsOf(sampleId)) {
            if (StringUtils.hasText(t.getResult())) {
                t.setRawDataHistory(rapikanCatatan(t.getRawDataHistory(),
                        "REVISION requested (" + user + "): was " + t.getResult() + " "
                                + (t.getResultUnits() == null ? "" : t.getResultUnits())
                                + " — " + (reason == null ? "" : reason),
                        RIWAYAT_MAKS_BITA));
            }
            t.setResult(null);
            t.setResultInitial(null);
            t.setResultResampling(null);
            t.setStatus("Not Started");
            this.save(t);
        }
        String note = s.getNotes() == null ? "" : s.getNotes() + "\n";
        s.setNotes(note + LocalDateTime.now() + " — BACK TO ANALYST (revision) by " + user + ": " + (reason == null ? "" : reason));
        s.setStatus("Prepared");
        this.save(s);
    }

    public void validateTest(Long testId, boolean reject, String user) {
        BlimsSampleTest t = this.sampleTest(testId);
        if (t == null) {
            return;
        }
        if (reject) {
            t.setStatus("Not Started");
            t.setRawDataHistory(rapikanCatatan(t.getRawDataHistory(),
                    "REJECTED by " + user + " at " + String.valueOf(LocalDateTime.now()),
                    RIWAYAT_MAKS_BITA));
            t.setResult(null);
        } else {
            t.setStatus("Validated");
            t.setValidatedBy(user);
            t.setValidatedAt(LocalDateTime.now());
        }
        this.refreshSampleStatus(t.getSample());
    }

    public void approveSample(Long sampleId, String action, String user) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return;
        }
        if ("Accept".equalsIgnoreCase(action) || "Approve".equalsIgnoreCase(action)) {
            s.setStatus("Approved");
            s.setApprovedAt(LocalDateTime.now());
            s.setApprovedBy(user);
            for (BlimsSampleTest t : this.testsOf(sampleId)) {
                if (!"Validated".equals(t.getStatus()) && !"Tested".equals(t.getStatus())) continue;
                t.setStatus("Approved");
            }
        } else {
            /* Dulu dilempar ke "Prepared" -- itu membuang hasil validasi dan
               memaksa seluruh parameter dikerjakan ulang dari awal. Yang
               sebenarnya diminta manajer adalah PENINJAUAN ULANG, jadi cukup
               turun satu tahap ke antrean Validation. */
            s.setStatus("Tested");
            for (BlimsSampleTest t : this.testsOf(sampleId)) {
                if ("Validated".equals(t.getStatus())) {
                    t.setStatus("Tested");
                }
            }
        }
    }

    public void markReported(Long sampleId) {
        BlimsSample s = this.sample(sampleId);
        if (s != null) {
            s.setStatus("Reported");
        }
    }

    /**
     * Melepas parameter terpilih ke tahap Validation.
     *
     * <p>Sejak permintaan client, mengisi nilai TIDAK lagi langsung mengantar
     * parameter ke Validation: nilai yang baru diisi berhenti di status
     * {@code "Entered"}, dan analis-lah yang mencentang mana yang sudah mantap
     * untuk dilanjutkan. Yang dicentang naik ke {@code "Tested"} â€” status yang
     * sejak dulu dibaca halaman Validation, jadi tidak ada perubahan di hilir.
     *
     * <p>Parameter yang belum ada hasilnya dilewati diam-diam: mencentangnya
     * tidak berarti apa-apa dan tidak boleh membuat sample naik status.
     *
     * @return berapa parameter yang benar-benar dilepas
     */
    @Transactional
    public int lepasKeValidasi(List<Long> testIds, String user) {
        if (testIds == null || testIds.isEmpty()) {
            return 0;
        }
        int n = 0;
        java.util.Set<BlimsSample> tersentuh = new java.util.LinkedHashSet<>();
        for (Long id : testIds) {
            if (id == null) {
                continue;
            }
            BlimsSampleTest t = this.sampleTest(id);
            if (t == null || !"Entered".equals(t.getStatus()) || !StringUtils.hasText(t.getResult())) {
                continue;
            }
            t.setStatus("Tested");
            if (!StringUtils.hasText(t.getEnteredBy())) {
                t.setEnteredBy(user);
            }
            tersentuh.add(t.getSample());
            n++;
        }
        for (BlimsSample s : tersentuh) {
            this.refreshSampleStatus(s);
        }
        return n;
    }

    private void refreshSampleStatus(BlimsSample s) {
        List<BlimsSampleTest> tests = this.testsOf(s.getId());
        if (tests.isEmpty()) {
            return;
        }
        boolean allValidated = tests.stream().allMatch(t -> "Validated".equals(t.getStatus()) || "Approved".equals(t.getStatus()));
        boolean allTested = tests.stream().allMatch(t -> "Tested".equals(t.getStatus()) || "Validated".equals(t.getStatus()) || "Approved".equals(t.getStatus()));
        if ("Approved".equals(s.getStatus()) || "Reported".equals(s.getStatus())) {
            return;
        }
        if (allValidated) {
            s.setStatus("Validated");
        } else if (allTested) {
            s.setStatus("Tested");
        }
    }

    private static boolean real(String v) {
        return StringUtils.hasText(v) && !"*".equals(v.trim());
    }

    private static String like(String v) {
        return "%" + v.trim().toLowerCase().replace('*', '%') + "%";
    }
}

