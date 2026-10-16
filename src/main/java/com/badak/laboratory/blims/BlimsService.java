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

    /**
     * "Dikosongkan dulu" (permintaan Lab 13 Okt 2026, uji coba dari awal):
     * sample yang didaftarkan SEBELUM waktu ini disembunyikan dari semua daftar
     * alur kerja (Register, Approval, Reception, Preparation, Result Entry,
     * Validation, laporan). Datanya TIDAK dihapus; kosongkan properti
     * {@code blims.sample.tampil-sejak} (format 2026-10-13T15:45) untuk
     * memunculkannya lagi. Pencarian per id/kode dan penomoran sample tidak
     * disaring, supaya kode baru tidak bentrok dengan yang lama.
     */
    @org.springframework.beans.factory.annotation.Value("${blims.sample.tampil-sejak:}")
    private String tampilSejak;

    LocalDateTime sejak() {
        if (this.tampilSejak == null || this.tampilSejak.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(this.tampilSejak.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }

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

    /* ==================================================================
       RIWAYAT VERSI LAMPIRAN  (R-27, notulensi 43: "tiap revisi tidak boleh
       hilang jejaknya")

       Sebelum ini BlimsSampleTest hanya punya SATU pasang kolom
       attachmentName/attachmentPath. Mengunggah bukti kedua menimpa penunjuk
       ke bukti pertama. Berkas fisiknya sebenarnya masih ada di disk (nama
       simpannya diberi cap waktu, jadi tidak pernah saling menimpa) - yang
       hilang adalah satu-satunya jalan untuk menemukannya lagi. Untuk berkas
       bukti hasil uji itu sama saja dengan hilang.

       Disimpan di tabel generik blims_master_item, BUKAN tabel baru:

         module      "TEST_ATT" (lampiran per parameter) / "SMPL_ATT" (per sample)
         parentId    id BlimsSampleTest / BlimsSample
         orderNo     nomor versi, mulai 1
         code        "v1", "v2", ...
         name        nama berkas asli seperti yang diunggah
         description path simpan absolut
         c1          siapa yang mengunggah
         c2          kapan (ISO)
         c3          ukuran dalam bita
         status      "Active" untuk yang terbaru, "Superseded" untuk yang lama

       Tabel baru berarti DDL di Oracle XE yang dipakai bersama 13 aplikasi
       lain, sementara ddl-auto memang sengaja disetel validate. QMS sudah
       memakai pola kunci-modul yang sama di tabel ini.
       ================================================================== */

    /* ==================================================================
       SUB-PARAMETER  (koreksi client 26 Agu 2026)

       "parameternya itu kayak pH dll, sedangkan komposisi itu kayak oxygen,
       nitrogen dll itu SUB PARAMETER nya."

       Sebagian pengujian menghasilkan SATU angka: pH sebuah sample air adalah
       satu nilai. Sebagian lain menghasilkan BANYAK angka sekaligus: satu
       injeksi GC menghasilkan seluruh komposisi -- N2, C1, CO2, C2, C3, dan
       seterusnya -- dari satu kali analisa, satu metode, satu alat.

       Yang keliru sebelum ini: tiap senyawa didaftarkan sebagai parameter
       tersendiri yang setara dengan pH. Akibatnya mendaftarkan satu sample gas
       berarti mencentang selusin kotak senyawa satu per satu di layar Register,
       berdampingan dengan pH dan Iron seolah sederajat -- persis yang client
       sebut "parameternya nggak nyambung".

       Yang dipakai sekarang: senyawa TETAP satu baris BlimsSampleTest
       masing-masing -- itu yang membuat batas spesifikasi per senyawa,
       penanda di luar spesifikasi, validasi, dan ekspor tetap bekerja apa
       adanya -- tapi master TEST-nya diberi INDUK lewat kolom parentId yang
       memang sudah ada di blims_master_item dan selama ini tidak terpakai untuk
       modul TEST (semua baris parentId-nya null).

       Jadi:
         TEST "GAS-COMP"  Komposisi Gas (GC)      <- induk, yang dicentang orang
           +- TEST "G-N2"   Nitrogen              <- sub-parameter
           +- TEST "G-C1"   Methane
           +- ...

       Tidak ada tabel baru, tidak ada kolom baru, dan tidak ada satu pun
       layar hilir yang harus tahu soal ini kalau ia tidak mau.
       ================================================================== */

    /** Modul master parameter uji. */
    public static final String MOD_TEST = "TEST";

    /**
     * Sub-parameter sebuah induk, urut sesuai orderNo lalu kode.
     *
     * @param kodeInduk kode parameter induk; null/kosong menghasilkan daftar kosong
     */
    public List<BlimsMasterItem> subParameter(String kodeInduk) {
        List<BlimsMasterItem> keluar = new ArrayList<BlimsMasterItem>();
        if (kodeInduk == null || kodeInduk.trim().isEmpty()) {
            return keluar;
        }
        BlimsMasterItem induk = null;
        List<BlimsMasterItem> semua = this.masters(MOD_TEST);
        for (BlimsMasterItem m : semua) {
            if (kodeInduk.trim().equalsIgnoreCase(m.getCode())) {
                induk = m;
                break;
            }
        }
        if (induk == null) {
            return keluar;
        }
        for (BlimsMasterItem m : semua) {
            if (induk.getId().equals(m.getParentId())) {
                keluar.add(m);
            }
        }
        return keluar;
    }

    /**
     * Peta kode parameter &rarr; kode induknya, hanya untuk yang punya induk.
     *
     * <p>Dibaca sekali lalu dipakai berkali-kali: layar Result Entry perlu
     * mengelompokkan belasan baris hasil uji, dan menanyakan induk satu per
     * satu berarti membaca master TEST belasan kali untuk satu halaman.
     */
    public Map<String, String> petaIndukParameter() {
        Map<String, String> peta = new LinkedHashMap<String, String>();
        Map<Long, String> kodeMenurutId = new LinkedHashMap<Long, String>();
        List<BlimsMasterItem> semua = this.masters(MOD_TEST);
        for (BlimsMasterItem m : semua) {
            if (m.getId() != null && m.getCode() != null) {
                kodeMenurutId.put(m.getId(), m.getCode());
            }
        }
        for (BlimsMasterItem m : semua) {
            if (m.getParentId() == null || m.getCode() == null) {
                continue;
            }
            String indukKode = kodeMenurutId.get(m.getParentId());
            if (indukKode != null) {
                peta.put(m.getCode(), indukKode);
            }
        }
        return peta;
    }

    /** Parameter yang PUNYA sub-parameter, yaitu yang layak dicentang di Register. */
    public List<BlimsMasterItem> parameterInduk() {
        List<BlimsMasterItem> keluar = new ArrayList<BlimsMasterItem>();
        java.util.Set<Long> punyaAnak = new java.util.HashSet<Long>();
        List<BlimsMasterItem> semua = this.masters(MOD_TEST);
        for (BlimsMasterItem m : semua) {
            if (m.getParentId() != null) {
                punyaAnak.add(m.getParentId());
            }
        }
        for (BlimsMasterItem m : semua) {
            if (m.getId() != null && punyaAnak.contains(m.getId())) {
                keluar.add(m);
            }
        }
        return keluar;
    }

    /**
     * Menetapkan induk sebuah parameter. {@code indukId} null melepas induknya.
     *
     * @return kalimat sebab kalau ditolak, null kalau berhasil
     */
    public String setIndukParameter(Long paramId, Long indukId) {
        BlimsMasterItem anak = this.master(paramId);
        if (anak == null || !MOD_TEST.equals(anak.getModule())) {
            return "Parameter tidak ditemukan.";
        }
        if (indukId == null) {
            anak.setParentId(null);
            this.save(anak);
            return null;
        }
        if (indukId.equals(paramId)) {
            return "Sebuah parameter tidak bisa jadi induk dirinya sendiri.";
        }
        BlimsMasterItem induk = this.master(indukId);
        if (induk == null || !MOD_TEST.equals(induk.getModule())) {
            return "Parameter induk tidak ditemukan.";
        }
        /* Satu tingkat saja. Induk yang punya induk lagi berarti layar hilir
           harus menelusuri rantai yang panjangnya tidak diketahui, dan tidak
           ada satu pun kebutuhan lab yang meminta itu. */
        if (induk.getParentId() != null) {
            return "Parameter " + induk.getCode() + " sudah jadi sub-parameter,"
                    + " jadi ia tidak bisa sekaligus jadi induk. Pengelompokan hanya satu tingkat.";
        }
        if (!this.subParameter(anak.getCode()).isEmpty()) {
            return "Parameter " + anak.getCode() + " sudah punya sub-parameter sendiri,"
                    + " jadi ia tidak bisa sekaligus jadi sub-parameter. Pengelompokan hanya satu tingkat.";
        }
        anak.setParentId(indukId);
        this.save(anak);
        return null;
    }

    /** Lampiran bukti per parameter uji. */
    public static final String ATT_TEST = "TEST_ATT";
    /** Lampiran per sample (berkas yang menyertai permintaan). */
    public static final String ATT_SAMPLE = "SMPL_ATT";
    /** Berkas CSV mentah per injeksi GC (parentId = id BlimsGcRun). */
    public static final String ATT_GC = "GC_FILE";

    /** Versi terbaru lebih dulu. Kosong kalau belum pernah ada yang tercatat. */
    public List<BlimsMasterItem> versiLampiran(String modul, Long parentId) {
        if (parentId == null) {
            return new ArrayList<BlimsMasterItem>();
        }
        return this.em.createQuery(
                "select m from BlimsMasterItem m where m.module = :mod and m.parentId = :pid"
                        + " order by m.orderNo desc", BlimsMasterItem.class)
                .setParameter("mod", (Object) modul)
                .setParameter("pid", (Object) parentId)
                .getResultList();
    }

    /** Berapa versi yang tercatat - untuk lencana angka di layar. */
    public int jumlahVersiLampiran(String modul, Long parentId) {
        return this.versiLampiran(modul, parentId).size();
    }

    /**
     * Mencatat satu versi lampiran. Yang sebelumnya ditandai "Superseded",
     * tidak dihapus dan tidak ditimpa.
     *
     * @param oleh boleh null untuk unggahan lama yang penggunanya tidak tercatat
     */
    public BlimsMasterItem catatVersiLampiran(String modul, Long parentId, String namaAsli,
                                              String path, String oleh, Long ukuran) {
        List<BlimsMasterItem> lama = this.versiLampiran(modul, parentId);
        for (BlimsMasterItem x : lama) {
            if (!"Superseded".equals(x.getStatus())) {
                x.setStatus("Superseded");
                this.save(x);
            }
        }
        int nomor = lama.isEmpty() ? 1 : (lama.get(0).getOrderNo() == null ? lama.size() : lama.get(0).getOrderNo()) + 1;
        BlimsMasterItem v = BlimsMasterItem.builder()
                .module(modul)
                .parentId(parentId)
                .orderNo(nomor)
                .code("v" + nomor)
                .name(potong(namaAsli, 250))
                .description(potong(path, 1000))
                .c1(potong(oleh, 255))
                .c2(LocalDateTime.now().toString())
                .c3(ukuran == null ? null : String.valueOf(ukuran))
                /* Ukuran yang sudah siap tampil disimpan berdampingan dengan
                   angka bitanya. Aritmetika dan T(java.lang.Long) di dalam
                   ekspresi Thymeleaf memang bisa, tapi ia gagal saat render
                   tanpa melempar apa pun kalau isinya di luar dugaan --
                   dan isinya di sini datang dari basis data. */
                .c4(ukuran == null ? null : ukuranTerbaca(ukuran.longValue()))
                .status("Active")
                .build();
        this.em.persist(v);
        return v;
    }

    /**
     * Menaikkan lampiran yang SUDAH ada ke daftar versi kalau belum tercatat.
     *
     * <p>Dipanggil tepat sebelum unggahan baru. Tanpa ini, bukti yang sudah
     * terlampir sebelum fitur ini dipasang akan hilang penunjuknya begitu
     * seseorang mengunggah bukti kedua - persis cacat yang sedang diperbaiki,
     * cuma sekali saja.
     */
    public void pastikanVersiAwal(String modul, Long parentId, String namaAsli, String path) {
        if (parentId == null || path == null || path.trim().isEmpty()) {
            return;
        }
        if (!this.versiLampiran(modul, parentId).isEmpty()) {
            return;
        }
        this.catatVersiLampiran(modul, parentId, namaAsli, path, null, null);
    }

    /** "834 bita", "12,4 KB", "3,1 MB" -- untuk ditampilkan apa adanya. */
    static String ukuranTerbaca(long bita) {
        if (bita < 1024L) {
            return bita + " bita";
        }
        double kb = bita / 1024.0;
        if (kb < 1024.0) {
            return String.format(java.util.Locale.forLanguageTag("id"), "%.1f KB", kb);
        }
        return String.format(java.util.Locale.forLanguageTag("id"), "%.1f MB", kb / 1024.0);
    }

    private static String potong(String s, int maks) {
        if (s == null) {
            return null;
        }
        return s.length() <= maks ? s : s.substring(0, maks);
    }

    public long countMasters() {
        return this.em.createQuery("select count(m) from BlimsMasterItem m", Long.class).getSingleResult();
    }

    /* ==================================================================
       KODE SAMPLE  (R-03, transkrip [44]-[50])

       Yang diminta rapat: "substance code strip tahunnya berapa tahun analisa,
       tahun sama unik uniknya" [50], dan nomor uniknya BEDA dari nomor unik RLS
       karena "1 RLS ... bisa aja sampelnya 10" [50].

       Jadi bentuknya <SubstanceCode>-<tahun 4 digit>-<urut 4 digit>, dengan
       urutan yang dihitung PER substance PER tahun. WL-P49-FI-2026-0001 adalah
       sample pertama dari titik itu tahun ini, dan penomorannya sama sekali
       tidak bergantung pada nomor RLS yang menaunginya.

       Kode lama berbentuk "yyMM-####" pada sample yang sudah ada SENGAJA tidak
       diubah, alasannya sama dengan nomor RLS: menomori ulang identitas yang
       sudah tercetak di kertas berarti dua dokumen menyebut nomor berbeda untuk
       benda yang sama.
       ================================================================== */

    /** Bentuk lama, dipakai kalau substance-nya tidak diketahui. */
    public String nextSampleCode() {
        return this.nextSampleCode(null);
    }

    /**
     * Kode sample berikutnya (format Lab 14 Okt 2026): B{yy}-{kode sampel}-{nnnn},
     * mis. B26-304-0001. Kode sampel diambil dari jenis sample (Sample Type
     * sample point) lewat tabel KODESAMPEL di Master Parameter; jenis tanpa kode
     * memakai 000. Nomor urut dihitung per kode sampel per tahun.
     *
     * @param substanceCode kode sample point (SUBSTANCE)
     */
    public String nextSampleCode(String substanceCode) {
        return this.nextSampleCode(substanceCode, false);
    }

    /** rutin = nomor urut 5001 ke atas (sama dengan RLS), non-rutin 0001-5000 (15-10). */
    public String nextSampleCode(String substanceCode, boolean rutin) {
        String prefix = "B" + String.format("%02d", LocalDate.now().getYear() % 100) + "-"
                + this.kodeSampelUntukTitik(substanceCode) + "-";
        List<String> ada = this.em.createQuery(
                "select s.sampleCode from BlimsSample s where s.sampleCode like :p", String.class)
                .setParameter("p", (Object) (prefix + "%")).getResultList();
        int tertinggi = 0;
        for (String kode : ada) {
            if (kode == null || kode.length() <= prefix.length()) {
                continue;
            }
            /* Hanya ekor yang seluruhnya angka yang dihitung: kode yang pernah
               diedit tangan bisa saja berbentuk lain. */
            String ekor = kode.substring(prefix.length()).trim();
            int n;
            try {
                n = Integer.parseInt(ekor);
            }
            catch (NumberFormatException e) {
                continue;
            }
            if (rutin != (n > BATAS_RUTIN)) {
                continue;   // deret rutin & non-rutin dihitung terpisah
            }
            if (n > tertinggi) {
                tertinggi = n;
            }
        }
        if (rutin && tertinggi < BATAS_RUTIN) tertinggi = BATAS_RUTIN;
        return String.format("%s%04d", prefix, tertinggi + 1);
    }

    static final int BATAS_RUTIN = 5000;

    public static final String MOD_KODE_SAMPEL = "KODESAMPEL";

    /** Kode sampel (300, 301, ...) untuk jenis sample; tidak terdaftar -> "000". */
    public String kodeSampel(String sampleType) {
        String t = sampleType == null ? "" : sampleType.trim();
        if (!t.isEmpty()) {
            for (BlimsMasterItem m : this.masters(MOD_KODE_SAMPEL)) {
                if (m.getName() != null && m.getName().trim().equalsIgnoreCase(t)
                        && m.getC1() != null && !m.getC1().trim().isEmpty()) {
                    return m.getC1().trim();
                }
            }
        }
        return "000";
    }

    /** Kode sampel menurut Sample Type (c1) sample point. */
    public String kodeSampelUntukTitik(String substanceCode) {
        String sc = substanceCode == null ? "" : substanceCode.trim();
        for (BlimsMasterItem m : this.masters("SUBSTANCE")) {
            if (m.getCode() != null && m.getCode().trim().equalsIgnoreCase(sc)) {
                return this.kodeSampel(m.getC1());
            }
        }
        return "000";
    }

    private String nextSampleCodeLama() {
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
                    + "Nomor diteruskan ke {} supaya tidak bentrok - atur ulang jatahnya.",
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

    /** 16-10: CODE sample point diganti di Master Parameter - sample yang sudah
        terdaftar (termasuk yang disembunyikan tampil-sejak) ikut menunjuk kode baru. */
    public int gantiSubstanceSample(String lama, String baru) {
        return this.em.createQuery("update BlimsSample s set s.substanceCode = :b where s.substanceCode = :l")
                .setParameter("b", (Object)baru).setParameter("l", (Object)lama).executeUpdate();
    }

    public void deleteSample(Long id) {
        BlimsSample s = this.em.find(BlimsSample.class, id);
        if (s == null) {
            return;
        }
        this.em.createQuery("delete from BlimsSampleTest t where t.sample.id = :id").setParameter("id", (Object)id).executeUpdate();
        this.em.remove(s);
    }

    /* ==================================================================
       PENYARING LAPORAN  (R-45)

       findSamples yang lama tidak punya Plant/Unit/Sub Unit sama sekali,
       padahal ketiganya sudah lama jadi kolom di BlimsSample dan justru
       itulah cara orang lab memikirkan laporannya ("semua Boiler Water di
       Plant 31 bulan lalu"). Dibuat sebagai metode tersendiri, bukan dengan
       menambah tiga parameter lagi ke findSamples: metode itu sudah dipanggil
       dari sebelas tempat dengan delapan argumen.
       ================================================================== */

    /**
     * Mencari sample untuk laporan, dengan penyaring Plant/Unit/Sub Unit.
     *
     * <p>Ketiganya dicocokkan persis (bukan LIKE): nilainya datang dari daftar
     * pilihan yang isinya diambil dari basis data itu sendiri, jadi pencocokan
     * separuh justru akan menyatukan "Plant 31" dengan "Plant 31 A".
     */
    public List<BlimsSample> findSamplesLaporan(String codeLike, String substance, List<String> statusIn,
                                                LocalDate from, LocalDate to,
                                                String plant, String unit, String subUnit) {
        StringBuilder q = new StringBuilder("select s from BlimsSample s where 1=1");
        if (real(codeLike)) { q.append(" and lower(s.sampleCode) like :code"); }
        if (real(substance)) { q.append(" and s.substanceCode = :sub"); }
        if (statusIn != null && !statusIn.isEmpty()) { q.append(" and s.status in :stIn"); }
        if (from != null) { q.append(" and s.dateOfSampling >= :from"); }
        if (to != null) { q.append(" and s.dateOfSampling <= :to"); }
        if (real(plant)) { q.append(" and s.plant = :plant"); }
        if (real(unit)) { q.append(" and s.unitName = :unit"); }
        if (real(subUnit)) { q.append(" and s.subUnit = :subUnit"); }
        LocalDateTime sejak = sejak();
        if (sejak != null) { q.append(" and s.registeredAt >= :sejak"); }
        q.append(" order by s.id desc");
        TypedQuery<BlimsSample> tq = this.em.createQuery(q.toString(), BlimsSample.class);
        if (real(codeLike)) { tq.setParameter("code", (Object) like(codeLike)); }
        if (real(substance)) { tq.setParameter("sub", (Object) substance); }
        if (statusIn != null && !statusIn.isEmpty()) { tq.setParameter("stIn", statusIn); }
        if (from != null) { tq.setParameter("from", (Object) from); }
        if (to != null) { tq.setParameter("to", (Object) to); }
        if (real(plant)) { tq.setParameter("plant", (Object) plant.trim()); }
        if (real(unit)) { tq.setParameter("unit", (Object) unit.trim()); }
        if (real(subUnit)) { tq.setParameter("subUnit", (Object) subUnit.trim()); }
        if (sejak != null) { tq.setParameter("sejak", (Object) sejak); }
        return tq.getResultList();
    }

    /**
     * Nilai Plant / Unit / Sub Unit yang BENAR-BENAR ada pada sample.
     *
     * <p>Diambil dari sample, bukan dari master: daftar pilihan yang memuat
     * nilai yang tidak pernah dipakai membuat orang menyaring lalu mendapat
     * tabel kosong tanpa tahu sebabnya. Nama kolomnya dibatasi daftar putih --
     * ia masuk ke JPQL sebagai teks, dan satu-satunya pengaman yang bisa
     * diandalkan untuk itu adalah tidak menerima teks dari luar sama sekali.
     */
    public List<String> nilaiSampleUnik(String namaKolom) {
        String kolom;
        if ("plant".equals(namaKolom)) {
            kolom = "plant";
        } else if ("unitName".equals(namaKolom)) {
            kolom = "unitName";
        } else if ("subUnit".equals(namaKolom)) {
            kolom = "subUnit";
        } else {
            return new ArrayList<String>();
        }
        return this.em.createQuery(
                "select distinct s." + kolom + " from BlimsSample s where s." + kolom
                        + " is not null and s." + kolom + " <> '' order by s." + kolom,
                String.class).getResultList();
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
        LocalDateTime sejak = sejak();
        if (sejak != null) {
            q.append(" and s.registeredAt >= :sejak");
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
        if (sejak != null) {
            tq.setParameter("sejak", (Object)sejak);
        }
        return tq.getResultList();
    }

    public List<BlimsSample> samplesByBatch(String batchCode) {
        LocalDateTime sejak = sejak();
        TypedQuery<BlimsSample> tq = this.em.createQuery("select s from BlimsSample s where s.batchCode = :b"
                + (sejak != null ? " and s.registeredAt >= :sejak" : "") + " order by s.id desc", BlimsSample.class).setParameter("b", (Object)batchCode);
        if (sejak != null) {
            tq.setParameter("sejak", (Object)sejak);
        }
        return tq.getResultList();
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
        LocalDateTime sejak = sejak();
        TypedQuery<BlimsSampleTest> tq = this.em.createQuery("select t from BlimsSampleTest t where t.status in :st"
                + (sejak != null ? " and t.sample.registeredAt >= :sejak" : "") + " order by t.sample.sampleCode, t.orderNo", BlimsSampleTest.class).setParameter("st", statuses);
        if (sejak != null) {
            tq.setParameter("sejak", (Object)sejak);
        }
        return tq.getResultList();
    }

    /** Semua hasil uji TANPA saringan tampil-sejak: untuk hitungan pemakaian
        parameter (Master Parameter), supaya parameter yang masih dipakai data
        lama tidak tampak "belum terpakai" lalu dinonaktifkan. */
    public List<BlimsSampleTest> allTestsSemua() {
        return this.em.createQuery("select t from BlimsSampleTest t", BlimsSampleTest.class).getResultList();
    }

    public List<BlimsSampleTest> allTests() {
        LocalDateTime sejak = sejak();
        TypedQuery<BlimsSampleTest> tq = this.em.createQuery("select t from BlimsSampleTest t"
                + (sejak != null ? " where t.sample.registeredAt >= :sejak" : "") + " order by t.sample.sampleCode, t.orderNo", BlimsSampleTest.class);
        if (sejak != null) {
            tq.setParameter("sejak", (Object)sejak);
        }
        return tq.getResultList();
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

    /** Status sample yang ditolak Lab. Bukan alur normal, jadi diberi nama sendiri. */
    public static final String DITOLAK_LAB = "Rejected by Lab";

    /**
     * Lab menolak sample saat evaluasi atau sesudah diterima (R-25, transkrip [81]:
     * "lab itu boleh menolak sampel ... kita evaluate kita receive kemudian
     * mengevaluasi ini sanggup atau tidak, ini cukup atau tidak").
     *
     * <p>Berlaku untuk DUA status, bukan satu: {@code Approved by Superior}
     * (sample belum disentuh, ditolak saat dievaluasi) dan {@code Received}
     * (sudah diterima, baru ketahuan tidak sanggup atau tidak cukup).
     *
     * <p>Sample yang parameternya SUDAH ada hasilnya tidak bisa ditolak. Menolak
     * pekerjaan yang sudah dikerjakan berarti mengambangkan hasil uji yang sudah
     * tercatat: hasilnya tetap ada di basis data tapi sample-nya tidak ada lagi
     * di antrean mana pun, sehingga tidak akan pernah divalidasi maupun dihapus.
     * Untuk keadaan itu jalannya lewat Validation/Approval, bukan lewat sini.
     *
     * @return null kalau berhasil; kalau gagal, kalimat sebabnya untuk ditampilkan
     */
    public String tolakOlehLab(Long sampleId, String user, String alasan) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return "Sample tidak ditemukan.";
        }
        if (alasan == null || alasan.trim().isEmpty()) {
            /* R-26 (notulensi 43): tiap return/reject WAJIB disertai catatan.
               Dijaga di sini juga, bukan cuma di layar: penolakan tanpa alasan
               yang lolos lewat jalan lain tetap penolakan tanpa alasan. */
            return "Alasan penolakan wajib diisi.";
        }
        if (!"Approved by Superior".equals(s.getStatus()) && !"Received".equals(s.getStatus())) {
            return "Hanya sample yang menunggu diterima lab atau sudah diterima yang bisa ditolak"
                    + " (status sekarang: " + s.getStatus() + ").";
        }
        for (BlimsSampleTest x : this.testsOf(sampleId)) {
            boolean adaHasil = x.getResult() != null && !x.getResult().trim().isEmpty();
            if (adaHasil || !"Not Started".equals(x.getStatus())) {
                return "Sample ini sudah dikerjakan (parameter " + x.getTestCode()
                        + " sudah punya hasil), jadi tidak bisa ditolak dari Reception.";
            }
        }
        s.setStatus(DITOLAK_LAB);
        this.save(s);
        this.appendSampleNote(sampleId, "Ditolak lab oleh " + user + ": " + alasan.trim());
        return null;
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
            this.beriKodeResmi(s);
        }
    }

    /**
     * Sample code resmi (B26-304-0001) dibuat SAAT diterima lab, bukan saat
     * register (permintaan Lab 14-10): sample yang ditolak tidak memakan nomor.
     * Sample yang sudah punya kode resmi tidak diubah.
     */
    void beriKodeResmi(BlimsSample s) {
        if (s != null && s.isKodeSementara()) {
            s.setSampleCode(this.nextSampleCode(s.getSubstanceCode(), s.isRutin()));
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
            this.beriKodeResmi(s);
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
     * Batas isi kolom {@code notes}, dalam <b>BITA UTF-8</b> - bukan karakter.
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
     * satu sample penyimpanan gagal dengan "Value too long for column NOTES" -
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
        s.setNotes(rapikanCatatan(s.getNotes(), LocalDateTime.now() + " - " + text));
        this.save(s);
    }

    /**
     * Menggabungkan catatan lama dengan satu baris baru, dipangkas supaya muat.
     *
     * <p>Dipisah dari {@link #appendSampleNote} supaya bisa diuji sendiri tanpa
     * basis data - lihat {@code BlimsCatatanSampleTest}. Aturannya:
     * <ul>
     *   <li>baris TERBARU selalu dipertahankan, walau sendirian: yang paling
     *       dibutuhkan waktu menelusuri masalah adalah yang barusan terjadi;</li>
     *   <li>yang dibuang baris tertua, dan pembuangannya ditulis terang-terangan
     *       di baris pertama - jejak audit yang diam-diam terpotong lebih buruk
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
           EKOR per karakter sampai muat - per karakter, bukan per bita, supaya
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

    /**
     * Mengembalikan sample SATU tahap ke belakang, dengan alasan yang tercatat.
     *
     * <p>Selama ini alur sample cuma bisa maju. Kalau alat atau analisnya salah
     * ditetapkan, satu-satunya jalan memperbaikinya adalah meneruskan sample
     * sampai Validation lalu meminta supervisor mengembalikannya - yaitu
     * sesudah hasilnya terlanjur diisi dengan alat yang salah, dan sesudah
     * pekerjaan itu terlanjur masuk antrean orang lain.
     *
     * <p><b>Hasil yang sudah diisi TIDAK dihapus.</b> Yang salah alatnya atau
     * analisnya, bukan angkanya; menghapus nilai sebagai efek samping menekan
     * tombol "kembali" berarti membuang pekerjaan yang mungkin masih sah. Kalau
     * pengukurannya memang harus diulang, itu keputusan tersendiri sesudah
     * alatnya betul.
     *
     * @param dari   status yang sample-nya harus punya sekarang
     * @param ke     status tujuan
     * @return kalimat sebab kalau ditolak, null kalau berhasil
     */
    public String kembaliKeTahap(Long sampleId, String dari, String ke,
                                 String alasan, String user, String uraian) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return "Sample tidak ditemukan.";
        }
        if (!dari.equals(s.getStatus())) {
            return "Hanya sample berstatus \"" + dari + "\" yang bisa " + uraian
                    + " (status sekarang: " + s.getStatus() + ").";
        }
        /* Sesudah ada hasil yang DILANJUTKAN ke Validation, mundurnya bukan lagi
           urusan analis: hasil itu sudah masuk antrean supervisor, dan menariknya
           diam-diam dari sana membuat supervisor kehilangan pekerjaan yang sedang
           ia periksa tanpa pemberitahuan apa pun. */
        for (BlimsSampleTest x : this.testsOf(sampleId)) {
            if ("Tested".equals(x.getStatus()) || "Validated".equals(x.getStatus())
                    || "Approved".equals(x.getStatus())) {
                return "Parameter " + x.getTestCode() + " sudah dilanjutkan ke Validation,"
                        + " jadi sample ini tidak bisa " + uraian + " dari sini."
                        + " Mintalah supervisor mengembalikannya lewat Validation.";
            }
        }
        s.setStatus(ke);
        this.save(s);
        this.appendSampleNote(sampleId, "MUNDUR ke " + ke + " oleh " + user
                + (alasan == null || alasan.trim().isEmpty() ? "" : ": " + alasan.trim()));
        return null;
    }

    public void backToAnalyst(Long sampleId, String reason, String user) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return;
        }
        for (BlimsSampleTest t : this.testsOf(sampleId)) {
            if (StringUtils.hasText(t.getResult())) {
                t.setRawDataHistory(rapikanCatatan(t.getRawDataHistory(),
                        "REVISI diminta (" + user + "): nilai saat itu " + t.getResult() + " "
                                + (t.getResultUnits() == null ? "" : t.getResultUnits())
                                + " - " + (reason == null ? "" : reason),
                        RIWAYAT_MAKS_BITA));
            }
            /* NILAINYA DIPERTAHANKAN. Revisi berarti angkanya salah ketik, dan
               salah ketik dibetulkan dengan mengetik ulang -- bukan dengan
               mengosongkan kotaknya lalu menyuruh analis mengukur lagi. Yang
               dulu: setResult(null) di sini, sehingga "revisi" dan "uji ulang"
               melakukan hal yang persis sama dan analis kehilangan angka yang
               cuma perlu diperbaiki satu digit.

               Status kembali ke "Entered" (bukan "Not Started") supaya nilainya
               tetap terbaca sebagai hasil yang sudah ada, tinggal dibetulkan. */
            t.setStatus(StringUtils.hasText(t.getResult()) ? "Entered" : "Not Started");
            this.save(t);
        }
        String note = s.getNotes() == null ? "" : s.getNotes() + "\n";
        s.setNotes(note + LocalDateTime.now() + " - DIKEMBALIKAN untuk REVISI oleh " + user
                + ": " + (reason == null ? "" : reason) + " (nilai lama tetap ada, tinggal dibetulkan)");
        s.setStatus("Prepared");
        this.save(s);
    }

    /**
     * Menurunkan status sample kembali ke {@code Prepared} sesudah seluruh
     * parameternya dikembalikan ke analis.
     *
     * <p>Ada karena {@link #refreshSampleStatus} hanya MENAIKKAN status, tidak
     * pernah menurunkannya. Akibatnya sesudah "uji ulang", sample tetap berstatus
     * {@code Tested} sementara seluruh parameternya sudah kosong: ia tinggal di
     * antrean Validation sebagai "belum divalidasi", dan supervisor melihat
     * pekerjaan yang tidak bisa dikerjakan siapa pun.
     */
    public void turunkanKePrepared(Long sampleId) {
        BlimsSample s = this.sample(sampleId);
        if (s == null) {
            return;
        }
        for (BlimsSampleTest t : this.testsOf(sampleId)) {
            if ("Tested".equals(t.getStatus()) || "Validated".equals(t.getStatus())
                    || "Approved".equals(t.getStatus())) {
                return;   // masih ada yang menunggu supervisor, jangan diturunkan
            }
        }
        s.setStatus("Prepared");
        this.save(s);
    }

    public void validateTest(Long testId, boolean reject, String user) {
        BlimsSampleTest t = this.sampleTest(testId);
        if (t == null) {
            return;
        }
        if (reject) {
            /* Angkanya DICATAT LEBIH DULU, baru dihapus. Yang dulu cuma menulis
               "REJECTED by <user> at <waktu>" lalu setResult(null) -- jadi nilai
               yang ditolak hilang tanpa jejak, sementara layarnya menjanjikan
               "nilai yang sekarang tetap tersimpan di riwayat". */
            if (StringUtils.hasText(t.getResult())) {
                t.setRawDataHistory(rapikanCatatan(t.getRawDataHistory(),
                        "UJI ULANG diminta (" + user + "): nilai yang ditolak " + t.getResult()
                                + " " + (t.getResultUnits() == null ? "" : t.getResultUnits()),
                        RIWAYAT_MAKS_BITA));
            }
            t.setStatus("Not Started");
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

