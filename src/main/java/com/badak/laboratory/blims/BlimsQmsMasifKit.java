package com.badak.laboratory.blims;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Perkakas bersama untuk kelima seeder data dummy masif QMS
 * ({@code BlimsQmsMasif*Seeder}).
 *
 * <p><b>Kenapa ada kelas ini.</b> Kelima seeder menuliskan ~5.900 baris ke
 * {@code blims_master_item} dan ~1.500 di antaranya berupa baris lampiran. Pola
 * barisnya berulang terus: baris versi ({@code name}=nama asli, {@code c1}=nama
 * tersimpan, {@code c6}=Y/N), baris jejak ({@code name}=aksi, {@code c1}=pelaku,
 * {@code c2}=waktu, {@code status}=Logged), penanda, tanggal, dan pengundian.
 * Semua itu tinggal di sini supaya kelima seeder di atasnya tipis dan isinya
 * data, bukan mekanika.
 *
 * <p><b>Penanda {@code c9="UJI-MASIF"}.</b> Setiap baris yang dibuat perkakas ini
 * diberi penanda di {@code c9}. Kolom {@code c7/c8/c9} ditambahkan untuk
 * {@code INV_RAK} dan TIDAK dibaca satu pun controller maupun template QMS -
 * jadi penandanya tidak terlihat di layar, seragam di seluruh module, dan tidak
 * berebut tempat dengan {@code code} yang di banyak module QMS sudah dipakai
 * untuk hal lain (PIC, slot berkas, jenis, kode parameter). Akibatnya
 * pembersihan cukup satu baris:
 * <pre>DELETE FROM blims_master_item WHERE c9 = 'UJI-MASIF';</pre>
 * Lihat {@code sql/dev_hapus_dummy_qms.sql}. Data client asli (178 metode,
 * 4 dokumen legal, jadwal 2024) tidak bertanda sehingga tidak ikut terhapus.
 *
 * <p><b>Kolam PDF.</b> Berkas contoh diambil dari folder yang ditunjuk
 * {@code blims.seed-qms-masif.pdf-dir} (bawaan {@code ./dummy file}), disaring
 * ke ukuran &le; {@code blims.seed-qms-masif.max-pdf-mb} MB. Batas bawaannya 10 MB
 * bukan 25 MB karena {@code spring.servlet.multipart.max-file-size=10MB} di
 * application.properties adalah batas unggah yang benar-benar berlaku - berkas
 * yang lebih besar tidak akan pernah ada di sistem sungguhan.
 *
 * <p>Tiap berkas kolam DISALIN SEKALI ke folder unggahan sebagai
 * {@code uji-masif-NNN.pdf}, lalu ~1.500 baris lampiran memakainya bergilir
 * (satu berkas dirujuk ~14 baris). Disknya jadi ~98 MB, bukan ~4 GB. Yang
 * dilihat pengguna adalah kolom {@code name} - diisi nama berkas yang masuk akal
 * per konteks - sedangkan nama di disk tidak pernah ditampilkan. Penyalinannya
 * melewati berkas yang sudah ada, jadi boot kedua tidak menyalin ulang.
 *
 * <p><b>Pengundian deterministik.</b> {@code new Random(42)} dipakai bersama,
 * bukan {@code Math.random()}: dua kali boot di atas basis data kosong
 * menghasilkan data yang persis sama, sehingga bug yang muncul bisa diulang.
 */
@Component
public class BlimsQmsMasifKit {

    /** Penanda di c9 pada SETIAP baris buatan seeder masif. Kunci pembersihan. */
    public static final String PENANDA = "UJI-MASIF";

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final String AWALAN_BERKAS = "uji-masif-";

    public static final DateTimeFormatter F_TGL = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter F_WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /* ---------------------------------------------------------------- kosakata */

    /**
     * Personel laboratorium. {employeeNo, nama, posisi, unit}.
     *
     * <p>Tiga baris pertama SENGAJA sama persis dengan {@link BlimsMpsSeeder}
     * (UJI-EMP-01..03) supaya seeder personel tidak menduplikasinya dan seeder
     * lama yang sudah merujuk nama-nama itu tetap sinkron.
     */
    public static final String[][] ORANG = {
        {"UJI-EMP-01", "Ahmad Fauzi",        "Analyst",            "Wet Laboratory"},
        {"UJI-EMP-02", "Dewi Anggraini",     "Analyst",            "Gas Laboratory"},
        {"UJI-EMP-03", "Rudi Hartono",       "Supervisor",         "Laboratory"},
        {"UJI-EMP-04", "Siti Rahmawati",     "Analyst",            "Wet Laboratory"},
        {"UJI-EMP-05", "Bagus Prasetyo",     "Analyst",            "Gas Laboratory"},
        {"UJI-EMP-06", "Nurul Hidayah",      "Analyst",            "Environment Control"},
        {"UJI-EMP-07", "Eko Wahyudi",        "Senior Analyst",     "Gas Laboratory"},
        {"UJI-EMP-08", "Lestari Puspita",    "Analyst",            "Wet Laboratory"},
        {"UJI-EMP-09", "Hendra Gunawan",     "Technician",         "Maintenance & Calibration"},
        {"UJI-EMP-10", "Maya Kusumawati",    "Analyst",            "Environment Control"},
        {"UJI-EMP-11", "Fajar Nugroho",      "Senior Analyst",     "Wet Laboratory"},
        {"UJI-EMP-12", "Ratna Sari",         "Analyst",            "Gas Laboratory"},
        {"UJI-EMP-13", "Agus Setiawan",      "Supervisor",         "Gas Laboratory"},
        {"UJI-EMP-14", "Indah Permatasari",  "Analyst",            "Environment Control"},
        {"UJI-EMP-15", "Bambang Suryono",    "Technical Manager",  "Laboratory"},
        {"UJI-EMP-16", "Citra Ayu Lestari",  "Quality Manager",    "Laboratory"},
        {"UJI-EMP-17", "Doni Firmansyah",    "Analyst",            "Wet Laboratory"},
        {"UJI-EMP-18", "Erna Widyastuti",    "Analyst",            "Gas Laboratory"},
        {"UJI-EMP-19", "Galih Pratama",      "Sampling Officer",   "Environment Control"},
        {"UJI-EMP-20", "Hesti Anggraeni",    "Document Controller", "Laboratory"},
        {"UJI-EMP-21", "Irfan Maulana",      "Analyst",            "Wet Laboratory"},
        {"UJI-EMP-22", "Julia Rahmadani",    "Analyst",            "Gas Laboratory"},
        {"UJI-EMP-23", "Krisna Adi Putra",   "Technician",         "Maintenance & Calibration"},
        {"UJI-EMP-24", "Lia Oktaviani",      "Analyst",            "Environment Control"},
        {"UJI-EMP-25", "Mochamad Ridwan",    "Senior Analyst",     "Gas Laboratory"},
        {"UJI-EMP-26", "Nadia Safitri",      "Analyst",            "Wet Laboratory"},
        {"UJI-EMP-27", "Oscar Simanjuntak",  "Supervisor",         "Environment Control"},
        {"UJI-EMP-28", "Putri Handayani",    "Analyst",            "Wet Laboratory"},
    };

    /** Pemegang peran mutu - dipakai sebagai pengesah, auditor, evaluator, asesor. */
    public static final String[] PEJABAT = {
        "Bambang Suryono", "Citra Ayu Lestari", "Rudi Hartono", "Agus Setiawan", "Oscar Simanjuntak",
    };

    /** Akun aplikasi yang masuk akal sebagai pelaku di baris jejak. */
    public static final String[] PELAKU = {"admin", "manager", "reviewer"};

    public static final String[] BAGIAN = {
        "Wet Laboratory", "Gas Laboratory", "Environment Control",
        "Laboratory & Environment Control", "Maintenance & Calibration", "Reception",
    };

    /** Klausul ISO/IEC 17025:2017 yang lazim jadi rujukan temuan. */
    public static final String[] KLAUSUL = {
        "4.1", "5.5", "6.2", "6.3", "6.4", "6.5", "6.6", "7.1", "7.2", "7.3",
        "7.4", "7.5", "7.6", "7.7", "7.8", "7.9", "7.10", "8.5", "8.7", "8.9",
    };

    /* ---------------------------------------------------------------- keadaan */

    private final BlimsService svc;
    private final Random acak = new Random(42L);

    @Value("${blims.seed-qms-masif:false}")
    private boolean aktif;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    @Value("${blims.seed-qms-masif.pdf-dir:./dummy file}")
    private String folderPdf;

    @Value("${blims.seed-qms-masif.max-pdf-mb:10}")
    private int maksPdfMb;

    /** nama berkas tersimpan di folder unggahan; null selama belum disiapkan. */
    private List<String> kolam;
    private int giliran;
    private int barisDibuat;

    public BlimsQmsMasifKit(BlimsService svc) {
        this.svc = svc;
    }

    /* ---------------------------------------------------------------- gerbang */

    /**
     * Kunci ganda yang sama dengan seluruh seeder demo di repo ini: properti
     * harus dinyalakan DAN basis datanya harus benar-benar H2. Dengan begitu
     * berkas properti yang tersalin ke mesin produksi pun tidak bisa menulis
     * apa-apa ke Oracle.
     */
    boolean bolehJalan(String label) {
        if (!this.aktif) {
            return false;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[" + label + "] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return false;
        }
        return true;
    }

    /* ---------------------------------------------------------------- penulisan */

    /** Builder yang sudah bertanda - SEMUA baris seeder masif harus lewat sini. */
    BlimsMasterItem.BlimsMasterItemBuilder b(String module) {
        return BlimsMasterItem.builder().module(module).c9(PENANDA);
    }

    BlimsMasterItem simpan(BlimsMasterItem.BlimsMasterItemBuilder builder) {
        this.barisDibuat++;
        return this.svc.save(builder.build());
    }

    int barisDibuat() {
        return this.barisDibuat;
    }

    /**
     * Baris jejak seragam. Semua {@code QMS_*LOG} berbentuk sama:
     * {@code name}=aksi, {@code c1}=pelaku, {@code c2}=waktu, {@code status}=Logged.
     *
     * <p>{@code QMS_JADWALLOG} dan {@code QMS_KUMLOG} berbeda (status {@code "log"}
     * huruf kecil, plus {@code c3}/{@code c4} status asal/tujuan) - keduanya
     * ditulis {@link #jejakWorkflow} sendiri.
     */
    void jejak(String module, Long indukId, String aksi, String pelaku, LocalDateTime kapan, String catatan) {
        this.simpan(this.b(module).parentId(indukId)
                .name(aksi)
                .c1(pelaku)
                .c2(kapan.format(F_WAKTU))
                .description(catatan)
                .status("Logged"));
    }

    /** Jejak perpindahan status untuk modul beralur (Jadwal &amp; KUM). */
    void jejakWorkflow(String module, Long indukId, String aksi, String pelaku,
                       LocalDateTime kapan, String dari, String ke, String catatan) {
        this.simpan(this.b(module).parentId(indukId)
                .name(aksi)
                .c1(pelaku)
                .c2(kapan.format(F_WAKTU))
                .c3(dari).c4(ke)
                .description(catatan)
                .status("log"));
    }

    /* ---------------------------------------------------------------- kolam PDF */

    /**
     * Nama berkas tersimpan berikutnya, bergilir memutari kolam; {@code null}
     * kalau kolamnya kosong (folder PDF tidak ada / tidak berisi berkas yang
     * lolos saringan ukuran). Pemanggil WAJIB memeriksa null dan tidak membuat
     * baris lampiran - baris lampiran tanpa berkas berarti tombol Preview dan
     * Download yang mati, persis yang dihindari {@link BlimsQmsDocSeeder}.
     */
    String berkasBerikut() {
        List<String> k = this.kolam();
        if (k.isEmpty()) {
            return null;
        }
        String nama = k.get(this.giliran % k.size());
        this.giliran++;
        return nama;
    }

    int ukuranKolam() {
        return this.kolam().size();
    }

    private List<String> kolam() {
        if (this.kolam != null) {
            return this.kolam;
        }
        this.kolam = new ArrayList<String>();
        try {
            Path sumber = Paths.get(this.folderPdf);
            if (!Files.isDirectory(sumber)) {
                System.out.println("[seed-qms-masif] folder PDF tidak ditemukan: " + sumber.toAbsolutePath()
                        + " - seluruh baris lampiran DILEWATI (baris data tetap dibuat).");
                return this.kolam;
            }
            Files.createDirectories(Paths.get(DIR));
            long maks = (long) this.maksPdfMb * 1024L * 1024L;
            List<Path> terpilih = new ArrayList<Path>();
            try (DirectoryStream<Path> isi = Files.newDirectoryStream(sumber, "*.pdf")) {
                for (Path p : isi) {
                    if (Files.isRegularFile(p) && Files.size(p) <= maks) {
                        terpilih.add(p);
                    }
                }
            }
            /* urutkan supaya nomor uji-masif-NNN stabil antar boot dan antar mesin */
            Collections.sort(terpilih);
            int n = 0;
            long byteDisalin = 0L;
            for (Path p : terpilih) {
                n++;
                String tujuanNama = String.format(AWALAN_BERKAS + "%03d.pdf", Integer.valueOf(n));
                Path tujuan = Paths.get(DIR).resolve(tujuanNama);
                if (!Files.exists(tujuan)) {
                    Files.copy(p, tujuan);
                    byteDisalin += Files.size(tujuan);
                }
                this.kolam.add(tujuanNama);
            }
            System.out.println("[seed-qms-masif] kolam PDF siap: " + this.kolam.size()
                    + " berkas (<= " + this.maksPdfMb + " MB), " + (byteDisalin / 1048576L) + " MB disalin.");
        } catch (IOException e) {
            System.out.println("[seed-qms-masif] kolam PDF gagal disiapkan: " + e.getMessage()
                    + " - baris lampiran dilewati.");
        }
        return this.kolam;
    }

    /**
     * Menulis berkas teks (CSV jawaban survei, HTML isi laporan bulanan) ke
     * folder unggahan dan mengembalikan namanya, atau {@code null} kalau gagal.
     *
     * <p>Perlu terpisah dari kolam PDF karena {@code QMS_SURVEYSHEET} di-parse
     * ulang setiap halaman dibuka dan hanya menerima xlsx/xls/csv, sedangkan
     * {@code QMS_MREPORTBODY} menunjuk berkas HTML dengan nama yang sudah
     * ditentukan controller-nya.
     */
    String tulisBerkas(String namaBerkas, String isi) {
        try {
            Files.createDirectories(Paths.get(DIR));
            Files.write(Paths.get(DIR).resolve(namaBerkas), isi.getBytes(StandardCharsets.UTF_8));
            return namaBerkas;
        } catch (IOException e) {
            System.out.println("[seed-qms-masif] gagal menulis " + namaBerkas + ": " + e.getMessage());
            return null;
        }
    }

    /* ---------------------------------------------------------------- pengundian */

    int acakInt(int batasAtasEksklusif) {
        return this.acak.nextInt(batasAtasEksklusif);
    }

    /** bilangan bulat dalam [min, maks] inklusif. */
    int antara(int min, int maks) {
        return min + this.acak.nextInt(maks - min + 1);
    }

    String pilih(String[] pilihan) {
        return pilihan[this.acak.nextInt(pilihan.length)];
    }

    <T> T pilih(List<T> pilihan) {
        return pilihan.get(this.acak.nextInt(pilihan.size()));
    }

    boolean peluang(int persen) {
        return this.acak.nextInt(100) < persen;
    }

    LocalDate tglAntara(LocalDate dari, LocalDate sampai) {
        long rentang = sampai.toEpochDay() - dari.toEpochDay();
        if (rentang <= 0) {
            return dari;
        }
        return dari.plusDays((long) this.acak.nextInt((int) rentang + 1));
    }

    /** Stempel waktu jam kerja pada tanggal tertentu - jejak jam 3 pagi tidak meyakinkan. */
    LocalDateTime waktuKerja(LocalDate tgl) {
        return tgl.atTime(this.antara(7, 16), this.antara(0, 59));
    }

    /**
     * Daftar status sepanjang total, dibentuk dari pasangan {nilai, jumlah} lalu
     * diacak. Dipakai tiap seeder untuk menyebar status sesuai distribusi yang
     * masuk akal - bukan rata - sambil menjamin setiap nilai yang sah benar-benar
     * muncul, supaya tiap dropdown penyaring di layar ada isinya waktu dipilih.
     */
    List<String> sebar(String[][] spesifikasi) {
        List<String> keluar = new ArrayList<String>();
        for (String[] s : spesifikasi) {
            int n = Integer.parseInt(s[1]);
            for (int i = 0; i < n; i++) {
                keluar.add(s[0]);
            }
        }
        Collections.shuffle(keluar, this.acak);
        return keluar;
    }
}
