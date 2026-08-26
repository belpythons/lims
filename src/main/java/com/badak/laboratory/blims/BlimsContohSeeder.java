package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sample contoh untuk mencoba B-LIMS di laptop.
 *
 * <p>Client 26 Agu 2026: <i>"untuk databasenya pakaikan aja H2 agar bisa saya
 * coba dirumah"</i>. Basis data H2 yang baru dibuat memang kosong: master-nya
 * terisi {@link BlimsDataInitializer}, tapi <b>sample-nya tidak ada satu pun</b>
 * &mdash; helper {@code sample(...)} di kelas itu ternyata tidak pernah
 * dipanggil dari mana pun. Akibatnya seluruh layar alur kerja terbuka dalam
 * keadaan kosong, dan tidak ada yang bisa dicoba.
 *
 * <p>Delapan sample di bawah ini menempati SETIAP tahap alur, dan sengaja
 * separuh rutin separuh non-rutin, supaya penyaring Routine / Non-Routine
 * benar-benar ada isinya untuk disaring.
 *
 * <h3>Kenapa ini tidak berbahaya</h3>
 * <ul>
 *   <li><b>Dua kunci, bukan satu.</b> Ia hanya berjalan kalau properti
 *       {@code blims.seed-contoh=true} DAN basis datanya benar-benar H2. Kalau
 *       propertinya menyala di tempat yang basis datanya bukan H2, ia menolak
 *       dengan kalimat dan tidak menulis apa pun &mdash; produksi tidak bisa
 *       kemasukan sample karangan walau propertinya tidak sengaja terbawa.</li>
 *   <li><b>Berawalan {@code UJI-}</b>, sesuai aturan proyek ini, jadi barisnya
 *       selalu bisa dikenali dan dihapus satu per satu.</li>
 *   <li><b>Idempoten.</b> Kalau sudah ada sample {@code UJI-}, ia berhenti.
 *       Jadi restart tidak menumpuk data.</li>
 * </ul>
 *
 * <p>Nomor batch-nya memakai seri RLS yang sesungguhnya, karena di situlah
 * "rutin" tersimpan: 1..5000 non-rutin, 5001 ke atas rutin. Memberi nomor
 * asal-asalan di sini akan membuat lencana dan penyaringnya tampak rusak
 * padahal yang salah datanya.
 */
@Component
/* SESUDAH BlimsGasSeeder (@Order 62): sample gas contoh butuh titik sample gas
   sudah ada. Waktu urutannya masih 55, sample gasnya dilewati setiap kali
   dengan pesan "titik sample gas belum ada" -- benar isi pesannya, salah
   waktunya. */
@Order(value = 65)
public class BlimsContohSeeder implements CommandLineRunner {

    /** {kode, status sample, status hasil, nilai, rutin?} */
    private static final Object[][] CONTOH = {
        {"UJI-CONTOH-01", "Registered",           "Not Started", null,   Boolean.FALSE},
        {"UJI-CONTOH-02", "Submitted",            "Not Started", null,   Boolean.TRUE},
        {"UJI-CONTOH-03", "Approved by Superior", "Not Started", null,   Boolean.FALSE},
        {"UJI-CONTOH-04", "Received",             "Not Started", null,   Boolean.TRUE},
        {"UJI-CONTOH-05", "Prepared",             "Entered",     "7.12", Boolean.FALSE},
        {"UJI-CONTOH-06", "Tested",               "Tested",      "7.20", Boolean.TRUE},
        {"UJI-CONTOH-07", "Validated",            "Validated",   "6.98", Boolean.FALSE},
        {"UJI-CONTOH-08", "Approved",             "Approved",    "7.05", Boolean.TRUE},
    };

    private final BlimsService svc;

    @Value("${blims.seed-contoh:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsContohSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        /* Kunci kedua. Properti bisa terbawa tanpa sengaja lewat berkas
           konfigurasi yang disalin; basis datanya tidak bisa. */
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-contoh] DILEWATI: basis datanya bukan H2 ("
                    + this.urlBasisData + "). Sample contoh hanya untuk mencoba di laptop.");
            return;
        }
        /* Dua penjaga TERPISAH. Kalau digabung, sample gas tidak akan pernah
           dibuat begitu delapan contoh umum sudah ada -- persis yang terjadi
           waktu urutannya masih salah. */
        boolean adaContoh = false;
        boolean adaGas = false;
        for (BlimsSample s : this.svc.findSamples(null, null, null, null, null, null, null, null)) {
            String k = s.getSampleCode();
            if (k == null) {
                continue;
            }
            if (k.startsWith("UJI-CONTOH-")) {
                adaContoh = true;
            }
            if (k.startsWith("UJI-GAS-")) {
                adaGas = true;
            }
        }
        if (adaContoh && adaGas) {
            return;
        }
        if (adaContoh) {
            List<String> hanyaGas = new ArrayList<>();
            this.sampleGas(LocalDate.now().getYear(), 5900, hanyaGas);
            for (String d : hanyaGas) {
                System.out.println("[blims.seed-contoh]   + " + d);
            }
            return;
        }

        String substansi = this.substansiPertama();
        String parameter = this.parameterPertama();
        if (substansi == null || parameter == null) {
            System.out.println("[blims.seed-contoh] DILEWATI: master SUBSTANCE/TEST belum terisi.");
            return;
        }

        int tahun = LocalDate.now().getYear();
        int nomorNon = 1;
        int nomorRutin = 5001;
        List<String> dibuat = new ArrayList<>();

        for (Object[] c : CONTOH) {
            String kode = (String) c[0];
            String statusSample = (String) c[1];
            String statusHasil = (String) c[2];
            String nilai = (String) c[3];
            boolean rutin = ((Boolean) c[4]).booleanValue();

            String batch = "RLS-" + tahun + "-" + (rutin ? nomorRutin++ : nomorNon++);
            BlimsSample s = BlimsSample.builder()
                    .sampleCode(kode)
                    .batchCode(batch)
                    .substanceCode(substansi)
                    .sampleType("Liquid")
                    .submitterCode("UJI Submitter")
                    .sampleSize(Double.valueOf(100.0))
                    .sizeUnit("ml")
                    .containerType("Bottle")
                    .dateOfSampling(LocalDate.now().minusDays(3L))
                    .dueDate(LocalDate.now().plusDays(7L))
                    .targetCompletionDate(LocalDate.now().plusDays(5L))
                    .description("Sample contoh untuk mencoba di laptop — boleh dihapus.")
                    .status(statusSample)
                    .registeredAt(LocalDateTime.now().minusDays(3L))
                    .registeredBy("admin")
                    .source("Manual")
                    .build();
            if (!"Registered".equals(statusSample) && !"Submitted".equals(statusSample)) {
                s.setReceivedAt(LocalDateTime.now().minusDays(2L));
            }
            if (nilai != null) {
                s.setPreparedAt(LocalDateTime.now().minusDays(1L));
            }
            /* Builder BlimsSample tidak punya .analyst(); disetel sesudahnya.
               Analis hanya diisi untuk yang rutin, supaya batas antar-analis
               (sample tanpa analis boleh dikerjakan siapa saja) ikut terlihat
               waktu dicoba. */
            if (rutin) {
                s.setAnalyst("UJI Analis");
            }
            /* site dibiarkan KOSONG. Builder memberi bawaan "Lakeville" -- nama
               dari data demo produk aslinya, bukan lokasi PT Badak mana pun. */
            s.setSite(null);
            s = this.svc.save(s);

            BlimsSampleTest t = BlimsSampleTest.builder()
                    .sample(s).testCode(parameter).description(parameter)
                    .orderNo(Integer.valueOf(1)).status(statusHasil).result(nilai)
                    .build();
            if (nilai != null) {
                t.setEnteredBy("admin");
                t.setEnteredAt(LocalDateTime.now().minusHours(20L));
            }
            if ("Validated".equals(statusHasil) || "Approved".equals(statusHasil)) {
                t.setValidatedBy("admin");
                t.setValidatedAt(LocalDateTime.now().minusHours(4L));
            }
            this.svc.save(t);
            dibuat.add(kode + " " + batch + " (" + (rutin ? "rutin" : "non-rutin") + ", " + statusSample + ")");
        }

        this.sampleGas(tahun, nomorRutin, dibuat);

        System.out.println("[blims.seed-contoh] " + dibuat.size() + " sample contoh dibuat:");
        for (String d : dibuat) {
            System.out.println("[blims.seed-contoh]   + " + d);
        }
        System.out.println("[blims.seed-contoh] Semuanya berawalan UJI- dan boleh dihapus kapan saja.");
    }

    /**
     * Satu sample GAS ROUTINE yang sudah sampai Preparation.
     *
     * <p>Client: <i>"saya ingin anda membuatkan 1 contoh uji coba sample GAS
     * routine yang udah sampe Preparation, karena disini kan LDAP ga kesambung,
     * jadi otomatis pas saya tes itu cuma mentok di allocation, gabisa di
     * assignt karena ga ada data."</i>
     *
     * <p>Benar: pemilih analis mencari ke akun B-LIMS dan LDAP, dan di laptop
     * LDAP tidak tersambung. Tanpa analis, sample tidak pernah lewat Allocation
     * &mdash; jadi alur gas berhenti sebelum bagian yang justru ingin dilihat.
     * Sample ini melompati langkah itu dengan analis yang sudah terisi.
     *
     * <p>Parameternya SELURUH senyawa titik gas itu, bukan satu, karena yang mau
     * dicoba justru tabel komposisi melintang dan impor berkas GC-nya.
     */
    private void sampleGas(int tahun, int nomorRutin, List<String> dibuat) {
        BlimsMasterItem titik = null;
        for (BlimsMasterItem m : this.svc.masters("SUBSTANCE")) {
            if ("Gas".equalsIgnoreCase(m.getC1()) && !"Inactive".equalsIgnoreCase(m.getStatus())) {
                titik = m;
                break;
            }
        }
        if (titik == null) {
            System.out.println("[blims.seed-contoh] titik sample gas belum ada,"
                    + " sample gas contoh dilewati (setel blims.seed-gas=true).");
            return;
        }
        String kode = "UJI-GAS-01";
        for (BlimsSample ada : this.svc.findSamples(null, null, null, null, null, null, null, null)) {
            if (kode.equals(ada.getSampleCode())) {
                return;
            }
        }
        BlimsSample s = BlimsSample.builder()
                .sampleCode(kode)
                .batchCode("RLS-" + tahun + "-" + nomorRutin)
                .substanceCode(titik.getCode())
                .sampleType("Gas")
                .submitterCode("UJI Submitter")
                .sampleSize(Double.valueOf(1.0))
                .sizeUnit("L")
                .containerType("Gas Cylinder")
                .dateOfSampling(LocalDate.now().minusDays(1L))
                .dueDate(LocalDate.now().plusDays(3L))
                .targetCompletionDate(LocalDate.now().plusDays(2L))
                .description("Contoh gas routine — sudah sampai Preparation, analis sudah ditetapkan.")
                .status("Received")
                .registeredAt(LocalDateTime.now().minusDays(1L))
                .registeredBy("admin")
                .source("Manual")
                .build();
        /* Analis SUDAH terisi. Itu inti sample ini: di laptop, Allocation tidak
           bisa menetapkan analis karena pemilihnya mencari ke LDAP. */
        s.setAnalyst("UJI Analis");
        s.setSite(null);   // lihat catatan di atas soal "Lakeville"
        s.setReceivedAt(LocalDateTime.now().minusHours(6L));
        s = this.svc.save(s);

        int urut = 1;
        String daftar = titik.getC2() == null ? "" : titik.getC2();
        for (String kodeParam : daftar.split(",")) {
            kodeParam = kodeParam.trim();
            if (kodeParam.isEmpty()) {
                continue;
            }
            this.svc.save(BlimsSampleTest.builder()
                    .sample(s).testCode(kodeParam).description(kodeParam)
                    .orderNo(Integer.valueOf(urut++)).status("Not Started")
                    .build());
        }
        dibuat.add(kode + " " + s.getBatchCode() + " (GAS rutin, Received — siap di Preparation, "
                + (urut - 1) + " parameter)");
    }

    private String substansiPertama() {
        for (BlimsMasterItem m : this.svc.masters("SUBSTANCE")) {
            if (m.getCode() != null && !"Inactive".equalsIgnoreCase(m.getStatus())) {
                return m.getCode();
            }
        }
        return null;
    }

    private String parameterPertama() {
        for (BlimsMasterItem m : this.svc.masters("TEST")) {
            /* Parameter INDUK dilewati: yang dipasang ke sample adalah
               sub-parameternya, dan memasang induknya menghasilkan baris hasil
               yang tidak pernah bisa diisi. */
            if (m.getCode() != null && m.getParentId() == null
                    && !"Inactive".equalsIgnoreCase(m.getStatus())) {
                return m.getCode();
            }
        }
        return null;
    }
}
