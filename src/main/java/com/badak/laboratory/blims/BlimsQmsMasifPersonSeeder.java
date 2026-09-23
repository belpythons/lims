package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Data dummy masif QMS - kategori <b>Personnel &amp; Competency</b>:
 * Biodata, Job Description, Training Record, Competency Matrix, Authorization.
 *
 * <p>Ikut menambah <b>25 baris {@code MPS_PERSON}</b> meski itu milik modul
 * Manpower &amp; Schedule. Alasannya bukan kelalaian batas modul: keempat layar
 * personel QMS MEMBACA {@code MPS_PERSON} dan tidak menyimpan personel sendiri
 * (lihat javadoc {@link BlimsQmsController}), sementara {@link BlimsMpsSeeder}
 * hanya mengisi 3 orang. Dengan 3 orang, Competency Matrix cuma 3 baris dan
 * Authorization tidak pernah punya cukup variasi status. 3 baris lama TIDAK
 * diduplikasi - dikenali dari {@code code}-nya.
 *
 * <p>Kunci ganda + idempoten seperti seluruh seeder demo di repo ini; lihat
 * {@link BlimsQmsMasifKit}. Semua baris bertanda {@code c9="UJI-MASIF"}.
 */
@Component
@Order(value = 83)
public class BlimsQmsMasifPersonSeeder implements CommandLineRunner {

    private static final String LABEL = "blims.seed-qms-masif/person";

    private static final DateTimeFormatter F_IMPORT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", new Locale("id", "ID"));

    private static final String[] JD_ITEM_JENIS = {
        "Tugas & Tanggung Jawab", "Wewenang", "Persyaratan / Kualifikasi",
    };

    private static final String[] AUTH_JENIS = {
        "Metode Uji", "Operasi Peralatan", "Verifikasi Hasil",
        "Pengesahan Laporan", "Sampling", "Kalibrasi", "Lainnya",
    };

    private static final String[] KOMP_KATEGORI = {
        "Metode Uji", "Peralatan", "Sistem Mutu", "K3 / Keselamatan", "Umum",
    };

    private static final String[] LEVEL = {
        "Belum Kompeten", "Dalam Pelatihan", "Kompeten (Diawasi)", "Mandiri", "Dapat Melatih",
    };

    /** {nama posisi, departemen, melapor kepada, pendidikan min, pengalaman min, kompetensi kunci} */
    private static final String[][] JOBDESC = {
        {"Analis Gas Laboratory", "Gas Laboratory", "Supervisor Gas Laboratory", "D3 Kimia / Teknik Kimia", "2 tahun",
         "Kromatografi gas (GC), ASTM D1945, GPA 2261, perhitungan gross heating value"},
        {"Analis Wet Laboratory", "Wet Laboratory", "Supervisor Wet Laboratory", "D3 Kimia", "2 tahun",
         "Titrimetri, gravimetri, spektrofotometri UV-Vis, ASTM D1298"},
        {"Analis Environment Control", "Environment Control", "Supervisor Environment Control", "D3 Kimia / Teknik Lingkungan", "2 tahun",
         "BOD, COD, TSS, logam berat, SNI 6989, pengoperasian CEMS"},
        {"Senior Analis Gas", "Gas Laboratory", "Supervisor Gas Laboratory", "S1 Kimia", "5 tahun",
         "Validasi metode, estimasi ketidakpastian, troubleshooting GC"},
        {"Supervisor Gas Laboratory", "Gas Laboratory", "Technical Manager", "S1 Teknik Kimia", "8 tahun",
         "Supervisi pengujian, verifikasi hasil, manajemen shift"},
        {"Supervisor Wet Laboratory", "Wet Laboratory", "Technical Manager", "S1 Kimia", "8 tahun",
         "Supervisi pengujian basah, verifikasi hasil, jaminan mutu internal"},
        {"Supervisor Environment Control", "Environment Control", "Technical Manager", "S1 Teknik Lingkungan", "8 tahun",
         "Pemantauan lingkungan, pelaporan RKL-RPL, supervisi sampling"},
        {"Technical Manager", "Laboratory", "Laboratory Manager", "S1 Teknik Kimia", "12 tahun",
         "Kendali teknis ISO/IEC 17025, pengesahan laporan hasil uji, otorisasi personel"},
        {"Quality Manager", "Laboratory", "Laboratory Manager", "S1 Kimia / Teknik", "12 tahun",
         "Sistem manajemen mutu ISO/IEC 17025, audit internal, kaji ulang manajemen"},
        {"Document Controller", "Laboratory", "Quality Manager", "D3 Administrasi", "3 tahun",
         "Pengendalian dokumen dan rekaman, distribusi dokumen terkendali, penarikan dokumen kadaluarsa"},
        {"Sampling Officer", "Environment Control", "Supervisor Environment Control", "D3 Teknik Lingkungan", "2 tahun",
         "Pengambilan contoh uji air dan udara, SNI 6989.59, rantai pengamanan contoh"},
        {"Teknisi Kalibrasi", "Maintenance & Calibration", "Supervisor Maintenance", "D3 Instrumentasi", "3 tahun",
         "Kalibrasi neraca analitik, pH meter, termometer; ketertelusuran ke SI"},
        {"Teknisi Instrumentasi Laboratorium", "Maintenance & Calibration", "Supervisor Maintenance", "D3 Elektro / Instrumentasi", "3 tahun",
         "Pemeliharaan GC, ICP, spektrofotometer; penggantian kolom dan detektor"},
        {"Petugas Penerimaan Contoh", "Reception", "Supervisor Wet Laboratory", "SMA / SMK Analis Kimia", "1 tahun",
         "Penerimaan dan registrasi contoh uji, pemeriksaan kondisi contoh, penomoran"},
        {"Analis Senior Wet Laboratory", "Wet Laboratory", "Supervisor Wet Laboratory", "S1 Kimia", "5 tahun",
         "Verifikasi metode baku, kontrol mutu internal, pembacaan control chart"},
        {"Koordinator Uji Profisiensi", "Laboratory", "Quality Manager", "S1 Kimia", "6 tahun",
         "Perencanaan uji banding dan profisiensi, evaluasi z-score dan En"},
        {"Koordinator Pelatihan Laboratorium", "Laboratory", "Quality Manager", "S1 Segala Jurusan", "5 tahun",
         "Penyusunan TNA, penjadwalan pelatihan, evaluasi efektivitas pelatihan"},
        {"Petugas K3 Laboratorium", "Laboratory", "Laboratory Manager", "D3 K3", "3 tahun",
         "Identifikasi bahaya laboratorium, pengelolaan B3, kesiapsiagaan tanggap darurat"},
        {"Pengelola Inventori Laboratorium", "Laboratory", "Supervisor Wet Laboratory", "D3 Kimia", "2 tahun",
         "Pengelolaan reagen dan bahan kimia, kendali stok, pemantauan masa kedaluwarsa"},
        {"Analis Junior", "Wet Laboratory", "Analis Senior Wet Laboratory", "SMK Analis Kimia", "0 tahun",
         "Preparasi contoh, pembuatan larutan standar, perawatan alat gelas"},
    };

    /** {nama kompetensi, kategori, deskripsi} */
    private static final String[][] KOMPETENSI = {
        {"Analisis Komposisi Gas dengan GC", "Metode Uji", "Penguasaan ASTM D1945 dan GPA 2261 untuk analisis komposisi gas alam dan LNG."},
        {"Perhitungan Gross Heating Value", "Metode Uji", "Perhitungan nilai kalor gas berdasarkan komposisi sesuai GPA 2172."},
        {"Analisis BOD Air Limbah", "Metode Uji", "Penguasaan SNI 6989.72 untuk kebutuhan oksigen biokimia."},
        {"Analisis COD Air Limbah", "Metode Uji", "Penguasaan SNI 6989.2 refluks tertutup secara spektrofotometri."},
        {"Analisis TSS dan TDS", "Metode Uji", "Penguasaan SNI 6989.3 dan 6989.27 secara gravimetri."},
        {"Analisis Logam Berat (AAS)", "Metode Uji", "Penguasaan spektrometri serapan atom untuk Pb, Cd, Cu, Zn."},
        {"Pengukuran pH dan Konduktivitas", "Metode Uji", "Pengukuran pH sesuai SNI 6989.11 termasuk kalibrasi dua titik."},
        {"Analisis Sulfur dalam LNG", "Metode Uji", "Penentuan total sulfur dan H2S pada aliran gas proses."},
        {"Analisis Kadar Air (Moisture)", "Metode Uji", "Penentuan kadar air gas dengan dew point analyzer dan metode Karl Fischer."},
        {"Densitas dan Spesific Gravity", "Metode Uji", "Penentuan densitas produk cair sesuai ASTM D1298."},
        {"Pengoperasian Gas Chromatograph", "Peralatan", "Pengoperasian dan troubleshooting GC Agilent 7890B termasuk penggantian kolom."},
        {"Pengoperasian Spektrofotometer UV-Vis", "Peralatan", "Pengoperasian, verifikasi panjang gelombang, dan perawatan kuvet."},
        {"Pengoperasian Neraca Analitik", "Peralatan", "Penimbangan teliti, verifikasi harian, dan penanganan anak timbangan."},
        {"Pengoperasian CEMS Cerobong", "Peralatan", "Pemantauan emisi kontinu, kalibrasi span dan zero, penanganan drift."},
        {"Pengoperasian Autoclave dan Oven", "Peralatan", "Sterilisasi dan pengeringan contoh dengan kendali suhu terverifikasi."},
        {"Estimasi Ketidakpastian Pengukuran", "Sistem Mutu", "Penyusunan budget ketidakpastian sesuai panduan KAN dan ISO/IEC Guide 98-3."},
        {"Validasi dan Verifikasi Metode", "Sistem Mutu", "Perancangan dan pelaksanaan validasi metode tidak baku dan verifikasi metode baku."},
        {"Audit Mutu Internal", "Sistem Mutu", "Perencanaan, pelaksanaan, dan pelaporan audit internal sesuai PM/008."},
        {"Pengendalian Dokumen dan Rekaman", "Sistem Mutu", "Penomoran, distribusi, revisi, dan penarikan dokumen mutu terkendali."},
        {"Interpretasi Control Chart", "Sistem Mutu", "Pembacaan grafik kendali dan tindakan atas pelanggaran aturan Westgard."},
        {"Penanganan Bahan Kimia B3", "K3 / Keselamatan", "Pengenalan MSDS, penyimpanan terpisah, dan pengelolaan limbah B3."},
        {"Tanggap Darurat Laboratorium", "K3 / Keselamatan", "Penanganan tumpahan bahan kimia, kebakaran, dan paparan personel."},
        {"Penggunaan APD Laboratorium", "K3 / Keselamatan", "Pemilihan dan pemakaian alat pelindung diri sesuai jenis pekerjaan."},
        {"Pengambilan Contoh Uji (Sampling)", "Umum", "Teknik sampling air, gas, dan udara ambien beserta rantai pengamanan contoh."},
    };

    /** {judul pelatihan, topik} */
    private static final String[][] PELATIHAN = {
        {"Awareness ISO/IEC 17025:2017", "QMS-01"},
        {"Internal Auditor ISO/IEC 17025:2017", "QMS-02"},
        {"Estimasi Ketidakpastian Pengukuran", "QMS-03"},
        {"Validasi dan Verifikasi Metode Pengujian", "QMS-04"},
        {"Jaminan Mutu Hasil Pengujian", "QMS-05"},
        {"Pengendalian Dokumen dan Rekaman Mutu", "QMS-06"},
        {"Ketertelusuran Pengukuran dan Kalibrasi", "QMS-07"},
        {"Teknik Sampling Air Limbah", "TEK-01"},
        {"Teknik Sampling Udara Ambien dan Emisi", "TEK-02"},
        {"Operasional Gas Chromatograph Lanjutan", "TEK-03"},
        {"Troubleshooting Gas Chromatograph", "TEK-04"},
        {"Analisis Logam Berat dengan AAS", "TEK-05"},
        {"Spektrofotometri UV-Vis Terapan", "TEK-06"},
        {"Perhitungan Gross Heating Value Gas Alam", "TEK-07"},
        {"Analisis Sulfur pada Gas Proses", "TEK-08"},
        {"Kalibrasi Internal Neraca Analitik", "TEK-09"},
        {"Statistik Terapan untuk Laboratorium", "TEK-10"},
        {"Penanganan Bahan Kimia Berbahaya (B3)", "K3-01"},
        {"Tanggap Darurat dan P3K Laboratorium", "K3-02"},
        {"Basic Fire Fighting", "K3-03"},
        {"Working at Height dan Confined Space", "K3-04"},
        {"Pelaporan RKL-RPL Lingkungan", "LIN-01"},
        {"Pengelolaan Limbah Laboratorium", "LIN-02"},
        {"Bahasa Inggris Teknis Laboratorium", "UMU-01"},
        {"Microsoft Excel Lanjutan untuk Analis", "UMU-02"},
    };

    private final BlimsService svc;
    private final BlimsQmsMasifKit kit;

    public BlimsQmsMasifPersonSeeder(BlimsService svc, BlimsQmsMasifKit kit) {
        this.svc = svc;
        this.kit = kit;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.kit.bolehJalan(LABEL)) {
            return;
        }
        int awal = this.kit.barisDibuat();
        LocalDate kini = LocalDate.now();

        List<BlimsMasterItem> personel = this.personel();
        this.biodata(personel, kini);
        this.jobDesc(kini);
        this.training(personel, kini);
        this.kompetensi(personel, kini);
        this.otorisasi(personel, kini);
        this.sertifikat(personel, kini);

        System.out.println("[" + LABEL + "] " + (this.kit.barisDibuat() - awal)
                + " baris dibuat (personel, biodata, job desc, training, kompetensi, otorisasi, sertifikat).");
    }

    /* =================================================================== personel */

    /**
     * Melengkapi {@code MPS_PERSON} sampai 28 orang lalu mengembalikan seluruhnya.
     * Baris yang {@code code}-nya sudah ada dilewati, jadi 3 orang bawaan
     * {@link BlimsMpsSeeder} tidak terduplikasi dan seeder ini aman diulang.
     */
    private List<BlimsMasterItem> personel() {
        List<String> sudahAda = new ArrayList<String>();
        for (BlimsMasterItem p : this.svc.masters("MPS_PERSON")) {
            sudahAda.add(nz(p.getCode()).toUpperCase(Locale.ROOT));
        }
        int baru = 0;
        for (String[] o : BlimsQmsMasifKit.ORANG) {
            if (sudahAda.contains(o[0].toUpperCase(Locale.ROOT))) {
                continue;
            }
            this.kit.simpan(this.kit.b("MPS_PERSON")
                    .code(o[0]).name(o[1])
                    .c1(o[2]).c2("PT Badak NGL")
                    .c3("Crew " + (char) ('A' + this.kit.acakInt(4)))
                    .c4(o[2].contains("Manager") || o[2].contains("Controller") ? "Day" : "Shift")
                    .c5(o[3])
                    .c6(o[2].contains("Manager") ? "" : "UJI-EMP-15")
                    .status("Active"));
            baru++;
        }
        if (baru > 0) {
            System.out.println("[" + LABEL + "]   + " + baru + " personel MPS_PERSON ditambahkan.");
        }
        return this.svc.masters("MPS_PERSON");
    }

    /* =================================================================== biodata */

    private void biodata(List<BlimsMasterItem> personel, LocalDate kini) {
        String[] pendidikan = {"SMK Analis Kimia", "D3", "D3", "S1", "S1", "S2"};
        String[] jurusan = {"Kimia", "Teknik Kimia", "Teknik Lingkungan", "Analis Kimia", "Instrumentasi", "Biologi"};
        String[] golongan = {"Analis Muda", "Analis Madya", "Analis Utama", "Teknisi Madya", "Staf Mutu"};

        for (BlimsMasterItem p : personel) {
            if (!this.svc.children("QMS_BIOEXT", p.getId()).isEmpty()) {
                continue;
            }
            LocalDate gabung = this.kit.tglAntara(kini.minusYears(22), kini.minusYears(1));
            String nama = nz(p.getName());
            String email = nama.toLowerCase(Locale.ROOT).replace(' ', '.').replaceAll("[^a-z.]", "")
                    + "@badaklng.com";
            this.kit.simpan(this.kit.b("QMS_BIOEXT").parentId(p.getId())
                    .name(nama)
                    .c1(this.kit.pilih(pendidikan))
                    .c2(this.kit.pilih(jurusan))
                    .c3(gabung.format(BlimsQmsMasifKit.F_TGL))
                    .c4(this.kit.pilih(golongan))
                    .c5(this.kit.peluang(70)
                            ? String.format("SKP/%d/%04d", Integer.valueOf(gabung.getYear() + 2),
                                            Integer.valueOf(this.kit.antara(1, 9999)))
                            : "")
                    .c6(email + " / 0542-55" + this.kit.antara(1000, 9999))
                    .description("Bergabung di Laboratory & Environment Control sejak "
                            + gabung.getYear() + ".")
                    .status("Active"));
        }
    }

    /* ============================================================== job description */

    private void jobDesc(LocalDate kini) {
        if (!this.svc.masters("QMS_JOBDESC").isEmpty()) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Berlaku", "13"}, {"Draft", "4"}, {"Ditarik", "3"},
        });

        for (int i = 0; i < JOBDESC.length; i++) {
            String[] jd = JOBDESC[i];
            LocalDate berlaku = this.kit.tglAntara(kini.minusYears(5), kini.minusMonths(1));
            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_JOBDESC")
                    .code(String.format("JD-%02d", Integer.valueOf(i + 1)))
                    .name(jd[0])
                    .c1(jd[1]).c2(jd[2]).c3(jd[3]).c4(jd[4]).c5(jd[5])
                    .c6(berlaku.format(BlimsQmsMasifKit.F_TGL))
                    .description("Menjamin pelaksanaan tugas " + jd[0]
                            + " di " + jd[1] + " sesuai persyaratan ISO/IEC 17025:2017 klausul 6.2.")
                    .status(status.get(i))
                    .orderNo(Integer.valueOf(i + 1)));

            this.jdItem(d.getId(), jd);
            this.jdVersi(d.getId(), jd[0], berlaku);

            LocalDateTime dibuat = this.kit.waktuKerja(berlaku.minusDays(this.kit.antara(3, 30)));
            this.kit.jejak("QMS_JDLOG", d.getId(), "Create", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                    dibuat, "Job description " + jd[0] + " dibuat.");
            int ubah = this.kit.antara(1, 3);
            for (int u = 0; u < ubah; u++) {
                this.kit.jejak("QMS_JDLOG", d.getId(), this.kit.peluang(50) ? "Update" : "Item",
                        this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                        this.kit.waktuKerja(this.kit.tglAntara(berlaku, kini)),
                        "Penyesuaian uraian tugas mengikuti struktur organisasi terbaru.");
            }
        }
    }

    private void jdItem(Long indukId, String[] jd) {
        /* 3 tugas, 2 wewenang, 2 persyaratan -> 7 butir per job description */
        String[][] butir = {
            {JD_ITEM_JENIS[0], "Melaksanakan " + jd[0].toLowerCase(Locale.ROOT)
                    + " sesuai prosedur dan metode yang berlaku di " + jd[1] + "."},
            {JD_ITEM_JENIS[0], "Memastikan rekaman hasil kerja lengkap, terbaca, dan tersimpan sesuai masa retensi."},
            {JD_ITEM_JENIS[0], "Melaporkan setiap ketidaksesuaian pekerjaan kepada " + jd[2] + " pada kesempatan pertama."},
            {JD_ITEM_JENIS[1], "Menghentikan pekerjaan bila kondisi alat, contoh uji, atau keselamatan tidak memenuhi syarat."},
            {JD_ITEM_JENIS[1], "Mengusulkan perbaikan metode dan prosedur kerja kepada " + jd[2] + "."},
            {JD_ITEM_JENIS[2], "Pendidikan minimal " + jd[3] + "."},
            {JD_ITEM_JENIS[2], "Pengalaman kerja minimal " + jd[4] + " pada bidang yang relevan."},
        };
        for (int i = 0; i < butir.length; i++) {
            this.kit.simpan(this.kit.b("QMS_JDITEM").parentId(indukId)
                    .c1(butir[i][0]).name(butir[i][1])
                    .orderNo(Integer.valueOf(i + 1))
                    .status("Active"));
        }
    }

    /**
     * 1-2 versi dokumen JD. Tepat satu yang {@code c6="Y"}; yang lama
     * {@code c6="N"} + {@code status="Superseded"}, persis seperti yang dilakukan
     * {@code BlimsQmsJobDescController.doc()} saat dokumen baru diunggah.
     */
    private void jdVersi(Long indukId, String posisi, LocalDate berlaku) {
        int versi = this.kit.peluang(50) ? 2 : 1;
        for (int v = 1; v <= versi; v++) {
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            boolean terakhir = v == versi;
            LocalDate tgl = berlaku.minusMonths((long) (versi - v) * 18L);
            this.kit.simpan(this.kit.b("QMS_JDVER").parentId(indukId)
                    .code(String.valueOf(v))
                    .name("JD " + posisi + " rev " + String.format("%02d", Integer.valueOf(v)) + ".pdf")
                    .c1(berkas)
                    .c2(tgl.format(BlimsQmsMasifKit.F_TGL))
                    .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c5(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                    .c6(terakhir ? "Y" : "N")
                    .status(terakhir ? "Active" : "Superseded"));
        }
    }

    /* ================================================================== training */

    private void training(List<BlimsMasterItem> personel, LocalDate kini) {
        /* Ambang, bukan isEmpty(): BlimsQmsTrainingSeeder (@Order 74) sudah
           menaruh 3 baris lebih dulu, sehingga isEmpty() membuat seluruh
           bagian ini terlewat diam-diam. */
        if (this.svc.masters("QMS_TRAINING").size() > 10) {
            return;
        }
        /* QMS_TRAINING menolak duplikat pada kunci lower(code|name); pasangan
           orang x pelatihan dijaga unik lewat daftar ini. */
        List<String> dipakai = new ArrayList<String>();
        List<String> status = this.kit.sebar(new String[][]{
            {"Planned", "170"}, {"Completed", "40"}, {"Cancelled", "10"},
        });

        int dibuat = 0;
        int batas = status.size();
        while (dibuat < batas) {
            BlimsMasterItem p = this.kit.pilih(personel);
            String[] kursus = PELATIHAN[this.kit.acakInt(PELATIHAN.length)];
            String kunci = (nz(p.getCode()) + "|" + kursus[0]).toLowerCase(Locale.ROOT);
            if (dipakai.contains(kunci)) {
                continue;
            }
            dipakai.add(kunci);

            String st = status.get(dibuat);
            LocalDate rencana;
            if ("Planned".equals(st) && this.kit.peluang(15)) {
                /* sebagian kecil jatuh dalam 30 hari ke depan -> masuk lonceng notifikasi */
                rencana = kini.plusDays((long) this.kit.antara(1, 29));
            } else if ("Planned".equals(st)) {
                rencana = this.kit.tglAntara(kini.plusMonths(1), kini.plusMonths(14));
            } else {
                rencana = this.kit.tglAntara(kini.minusYears(3), kini.minusDays(10));
            }

            this.kit.simpan(this.kit.b("QMS_TRAINING")
                    .code(nz(p.getCode()))
                    .name(kursus[0])
                    .c1(nz(p.getName()))
                    .c2(kursus[1])
                    .c3(rencana.format(BlimsQmsMasifKit.F_TGL))
                    .c4(String.valueOf(this.kit.antara(1, 3)))
                    .c5("Laboratory & Environment Control")
                    .c6(nz(p.getC5()))
                    .description(nz(p.getC1()))
                    .status(st));
            dibuat++;
        }

        /* jejak impor TNA - satu berkas per semester, angkanya konsisten dengan
           jumlah baris yang benar-benar dibuat di atas. */
        int sisa = dibuat;
        for (int i = 0; i < 6 && sisa > 0; i++) {
            LocalDate saat = kini.minusMonths((long) (i * 6));
            int tersimpan = i == 5 ? sisa : Math.min(sisa, this.kit.antara(25, 45));
            int dilewati = this.kit.antara(2, 12);
            sisa -= tersimpan;
            this.kit.simpan(this.kit.b("QMS_IMPORTLOG")
                    .name("TNA " + saat.getYear() + " Semester "
                            + (saat.getMonthValue() <= 6 ? "I" : "II") + ".xlsx")
                    .c1(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c2(this.kit.waktuKerja(saat).format(F_IMPORT))
                    .c3(String.valueOf(tersimpan + dilewati))
                    .c4(String.valueOf(tersimpan))
                    .c5(String.valueOf(dilewati))
                    .description("Import Training Record (TNA)")
                    .status("Completed"));
        }
    }

    /* =============================================================== kompetensi */

    private void kompetensi(List<BlimsMasterItem> personel, LocalDate kini) {
        /* Ambang: BlimsQmsCompetencySeeder (@Order 75) sudah membuat 1 kompetensi. */
        if (this.svc.masters("QMS_COMPETENCY").size() > 5) {
            return;
        }
        List<String> stKomp = this.kit.sebar(new String[][]{{"Aktif", "21"}, {"Nonaktif", "3"}});
        List<BlimsMasterItem> daftar = new ArrayList<BlimsMasterItem>();
        for (int i = 0; i < KOMPETENSI.length; i++) {
            daftar.add(this.kit.simpan(this.kit.b("QMS_COMPETENCY")
                    .code(String.format("K-%02d", Integer.valueOf(i + 1)))
                    .name(KOMPETENSI[i][0])
                    .c1(KOMPETENSI[i][1])
                    .c2(KOMPETENSI[i][2])
                    .orderNo(Integer.valueOf(i + 1))
                    .status(stKomp.get(i))));
        }

        /* 8 sel per orang: cukup untuk mengisi matriks tanpa meledak jadi 28x24.
           Satu baris per pasangan (employeeNo, id kompetensi) - itulah kunci unik
           yang dijaga BlimsQmsCompetencyController.assess(). */
        int nomor = 1;
        for (BlimsMasterItem p : personel) {
            List<BlimsMasterItem> terpakai = new ArrayList<BlimsMasterItem>();
            int target = Math.min(8, daftar.size());
            while (terpakai.size() < target) {
                BlimsMasterItem k = this.kit.pilih(daftar);
                if (terpakai.contains(k)) {
                    continue;
                }
                terpakai.add(k);

                LocalDate nilai = this.kit.tglAntara(kini.minusYears(3), kini.minusDays(20));
                /* ~20% tanggal tinjaunya jatuh tempo <=90 hari atau sudah lewat ->
                   mengisi kartu "Competency and Training Alerts" dan lonceng. */
                LocalDate tinjau = this.kit.peluang(20)
                        ? kini.plusDays((long) this.kit.antara(-120, 80))
                        : nilai.plusYears(2L);
                String posisi = nz(p.getC1());
                int condong = posisi.contains("Manager") || posisi.contains("Supervisor") ? 3
                        : posisi.contains("Senior") ? 2 : 0;
                int lvl = Math.min(4, condong + this.kit.antara(0, 2));

                this.kit.simpan(this.kit.b("QMS_COMPASSESS")
                        .c1(nz(p.getCode()))
                        .c2(nz(p.getName()))
                        .c3(String.valueOf(k.getId()))
                        .c4(LEVEL[lvl])
                        .c5(nilai.format(BlimsQmsMasifKit.F_TGL))
                        .c6(tinjau.format(BlimsQmsMasifKit.F_TGL))
                        .code(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                        .description("Penilaian kompetensi berdasarkan pengamatan kerja dan uji praktik.")
                        .orderNo(Integer.valueOf(nomor++))
                        .status("Recorded"));
            }
        }

        /* QMS_COMPLOG tidak punya parentId - satu jejak global untuk seluruh matriks. */
        for (int i = 0; i < 40; i++) {
            this.kit.jejak("QMS_COMPLOG", null,
                    this.kit.peluang(30) ? "Competency" : "Assessment",
                    this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                    this.kit.waktuKerja(this.kit.tglAntara(kini.minusYears(3), kini)),
                    "Pemutakhiran matriks kompetensi personel laboratorium.");
        }
    }

    /* ================================================================ otorisasi */

    /* =============================================================== sertifikat */

    /** {jenis, judul, penerbit, masa berlaku (tahun)} */
    private static final String[][] SERTIFIKAT = {
        {"K3", "Sertifikat Ahli K3 Umum", "Kementerian Ketenagakerjaan RI", "3"},
        {"K3", "Sertifikat Petugas P3K di Tempat Kerja", "Kementerian Ketenagakerjaan RI", "3"},
        {"K3", "Sertifikat Basic Fire Fighting", "Dinas Pemadam Kebakaran Bontang", "2"},
        {"K3", "Sertifikat Penanganan Bahan Kimia Berbahaya (B3)", "Kementerian LHK", "3"},
        {"SKP", "Sertifikat Kompetensi Personel Analis Kimia", "BNSP", "3"},
        {"SKP", "Sertifikat Kompetensi Pengambil Contoh Uji", "BNSP", "3"},
        {"SKP", "Sertifikat Kompetensi Penyelia Laboratorium", "BNSP", "5"},
        {"Auditor", "Sertifikat Auditor Internal ISO/IEC 17025:2017", "Komite Akreditasi Nasional", "4"},
        {"Auditor", "Sertifikat Lead Auditor ISO 9001:2015", "Lloyd's Register", "3"},
        {"Operasi Alat", "Sertifikat Pengoperasian Gas Chromatograph", "Agilent Technologies", "4"},
        {"Operasi Alat", "Sertifikat Pengoperasian AAS", "Shimadzu Indonesia", "4"},
        {"Operasi Alat", "Sertifikat Kalibrasi Internal Neraca Analitik", "Mettler-Toledo", "2"},
    };

    /**
     * Sertifikat personel beserta masa berlakunya.
     *
     * <p>Sebarannya sengaja menyalakan KETIGA kartu KPI pada tab "Kompetensi &amp;
     * Sertifikat": mayoritas masih berlaku lama, sebagian jatuh tempo dalam 60
     * hari, dan sebagian sudah kedaluwarsa. Tanpa ekor yang kedaluwarsa itu,
     * kartu merahnya tidak akan pernah terbukti bekerja.
     */
    private void sertifikat(List<BlimsMasterItem> personel, LocalDate kini) {
        if (!this.svc.masters("QMS_PERSONCERT").isEmpty()) {
            return;
        }
        int nomor = 1;
        for (BlimsMasterItem p : personel) {
            int jml = this.kit.antara(1, 3);
            List<String> dipakai = new ArrayList<String>();
            for (int i = 0; i < jml; i++) {
                String[] sk = SERTIFIKAT[this.kit.acakInt(SERTIFIKAT.length)];
                if (dipakai.contains(sk[1])) {
                    continue;
                }
                dipakai.add(sk[1]);

                int masa = Integer.parseInt(sk[3]);
                LocalDate kedaluwarsa;
                int undi = this.kit.antara(1, 100);
                if (undi <= 12) {
                    /* sudah kedaluwarsa */
                    kedaluwarsa = this.kit.tglAntara(kini.minusMonths(14), kini.minusDays(2));
                } else if (undi <= 28) {
                    /* jatuh tempo <= 60 hari */
                    kedaluwarsa = kini.plusDays((long) this.kit.antara(1, 59));
                } else {
                    kedaluwarsa = kini.plusDays((long) this.kit.antara(70, 365 * masa));
                }
                LocalDate terbit = kedaluwarsa.minusYears((long) masa);

                BlimsMasterItem c = this.kit.simpan(this.kit.b("QMS_PERSONCERT").parentId(p.getId())
                        .code(String.format("%s/%d/%04d", sk[0].replace(" ", ""),
                                            Integer.valueOf(terbit.getYear()), Integer.valueOf(nomor++)))
                        .name(sk[1])
                        .c1(sk[0])
                        .c2(sk[2])
                        .c3(terbit.format(BlimsQmsMasifKit.F_TGL))
                        .c4(kedaluwarsa.format(BlimsQmsMasifKit.F_TGL))
                        .description("Diterbitkan " + sk[2] + " dengan masa berlaku " + masa + " tahun.")
                        .status(this.kit.peluang(6) ? "Dicabut" : "Aktif"));

                /* berkas sertifikat untuk sebagian - sisanya sengaja tanpa berkas,
                   supaya kolom Preview yang kosong juga teruji. */
                if (this.kit.peluang(70)) {
                    String berkas = this.kit.berkasBerikut();
                    if (berkas != null) {
                        this.kit.simpan(this.kit.b("QMS_PERSONCERTFILE").parentId(c.getId())
                                .name(sk[1] + " - " + nz(p.getName()) + ".pdf")
                                .c1(berkas)
                                .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                                .c5(this.kit.waktuKerja(terbit).format(BlimsQmsMasifKit.F_WAKTU))
                                .c6("Y").status("Active"));
                    }
                }
            }
        }
    }

    private void otorisasi(List<BlimsMasterItem> personel, LocalDate kini) {
        if (!this.svc.masters("QMS_AUTH").isEmpty()) {
            return;
        }
        String[] lingkup = {
            "Pengujian komposisi gas alam (ASTM D1945)",
            "Pengujian gross heating value (GPA 2172)",
            "Pengujian BOD, COD, dan TSS air limbah",
            "Pengujian logam berat dengan AAS",
            "Pengujian pH, konduktivitas, dan salinitas",
            "Pengoperasian Gas Chromatograph Agilent 7890B",
            "Pengoperasian spektrofotometer UV-Vis",
            "Pengoperasian dan verifikasi neraca analitik",
            "Verifikasi hasil uji laboratorium gas",
            "Verifikasi hasil uji laboratorium basah",
            "Pengesahan Laporan Hasil Uji (LHU)",
            "Pengambilan contoh uji air limbah dan badan air",
            "Pengambilan contoh uji udara emisi cerobong",
            "Kalibrasi internal termometer dan pH meter",
        };
        List<String> status = this.kit.sebar(new String[][]{
            {"Aktif", "42"}, {"Kadaluarsa", "8"}, {"Ditangguhkan", "6"}, {"Dicabut", "4"},
        });

        for (int i = 0; i < status.size(); i++) {
            BlimsMasterItem p = this.kit.pilih(personel);
            String st = status.get(i);
            LocalDate efektif = this.kit.tglAntara(kini.minusYears(5), kini.minusMonths(2));

            LocalDate tinjau;
            if ("Kadaluarsa".equals(st)) {
                tinjau = this.kit.tglAntara(kini.minusYears(1), kini.minusDays(5));
            } else if ("Aktif".equals(st) && this.kit.peluang(33)) {
                /* jatuh tempo <=90 hari atau baru lewat -> masuk lonceng & dashboard */
                tinjau = kini.plusDays((long) this.kit.antara(-45, 85));
            } else {
                tinjau = efektif.plusYears(3L);
            }

            BlimsMasterItem a = this.kit.simpan(this.kit.b("QMS_AUTH")
                    .code(String.format("AUTH-%03d", Integer.valueOf(i + 1)))
                    .name(nz(p.getName()))
                    .c1(nz(p.getCode()))
                    .c2(this.kit.pilih(lingkup))
                    .c3(this.kit.pilih(AUTH_JENIS))
                    .c4(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .c5(efektif.format(BlimsQmsMasifKit.F_TGL))
                    .c6(tinjau.format(BlimsQmsMasifKit.F_TGL))
                    .description("Otorisasi diberikan setelah penilaian kompetensi dan pelatihan terkait dinyatakan memadai.")
                    .status(st)
                    .orderNo(Integer.valueOf(i + 1)));

            /* SK / surat penunjukan: 1-2 versi, tepat satu c6="Y". */
            int versi = this.kit.peluang(30) ? 2 : 1;
            for (int v = 1; v <= versi; v++) {
                String berkas = this.kit.berkasBerikut();
                if (berkas == null) {
                    break;
                }
                boolean terakhir = v == versi;
                LocalDate tgl = efektif.minusMonths((long) (versi - v) * 24L);
                this.kit.simpan(this.kit.b("QMS_AUTHVER").parentId(a.getId())
                        .code(String.valueOf(v))
                        .name("SK Otorisasi " + nz(p.getName()) + ".pdf")
                        .c1(berkas)
                        .c2(tgl.format(BlimsQmsMasifKit.F_TGL))
                        .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                        .c5(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                        .c6(terakhir ? "Y" : "N")
                        .status(terakhir ? "Active" : "Superseded"));
            }

            this.kit.jejak("QMS_AUTHLOG", a.getId(), "Create", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                    this.kit.waktuKerja(efektif), "Otorisasi diterbitkan.");
            if (!"Aktif".equals(st)) {
                this.kit.jejak("QMS_AUTHLOG", a.getId(), "Status", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                        this.kit.waktuKerja(this.kit.tglAntara(efektif, kini)),
                        "Status otorisasi diubah menjadi " + st + ".");
            }
            if (this.kit.peluang(45)) {
                this.kit.jejak("QMS_AUTHLOG", a.getId(), "Update", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                        this.kit.waktuKerja(this.kit.tglAntara(efektif, kini)),
                        "Ruang lingkup otorisasi disesuaikan.");
            }
        }
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
