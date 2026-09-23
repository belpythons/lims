package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Data dummy masif QMS - kategori <b>Quality Assurance</b>: Internal Audit,
 * External Audit, Customer Feedback, dan Survey Kepuasan Pelanggan.
 *
 * <p><b>Konsistensi yang sengaja dijaga.</b> {@code BlimsQmsAuditController}
 * menolak status {@code Closed} selama masih ada temuan yang
 * {@code c4 != "Closed"}. Data di sini mematuhinya. Alasannya bukan kerapian:
 * baris yang melanggar guard adalah keadaan yang TIDAK MUNGKIN dicapai lewat UI,
 * jadi layar akan menampilkan sesuatu yang tidak pernah bisa direproduksi -
 * justru menyesatkan waktu dipakai mencoba alur.
 *
 * <p><b>Status temuan ada di {@code c4}, bukan {@code status}.</b> Sama untuk
 * {@code QMS_EXTFINDING}. Kolom {@code status} pada keduanya dibiarkan pada
 * nilai bawaan entity.
 */
@Component
@Order(value = 81)
public class BlimsQmsMasifQaSeeder implements CommandLineRunner {

    private static final String LABEL = "blims.seed-qms-masif/qa";

    private static final int TAHUN_MUNDUR = 7;

    private static final String[] KLASIFIKASI = {
        "Ketidaksesuaian Major", "Ketidaksesuaian Minor", "Observasi", "Peluang Perbaikan (OFI)",
    };

    /** {slot, referensi FL} - Internal Audit, sesuai BlimsQmsAuditController.SLOTS (PM/008) */
    private static final String[][] SLOT_IA = {
        {"undangan", "FL/ADK.05"}, {"checklist", "FL/ADK.02"}, {"temuan", "FL/ADK.01"},
        {"tindakan", "FL/ADK.03"}, {"notulen", "FL/FIL.01"},
    };

    private static final String[] SLOT_IA_LABEL = {
        "Surat Undangan Audit Internal", "Check List Internal Audit Mutu Laboratorium",
        "Laporan Temuan Ketidaksesuaian", "Daftar Status Tindakan Perbaikan dan Pencegahan",
        "Notulen Rapat dan Daftar Hadir Audit",
    };

    /** Audit eksternal tidak punya nomor formulir resmi client - referensinya kosong. */
    private static final String[][] SLOT_EA = {
        {"undangan", ""}, {"checklist", ""}, {"temuan", ""}, {"tindakan", ""}, {"notulen", ""},
    };

    private static final String[] SLOT_EA_LABEL = {
        "Surat Pemberitahuan Asesmen", "Checklist Kriteria Asesmen Eksternal",
        "Laporan Temuan Ketidaksesuaian Asesmen", "Daftar Status Tindakan Perbaikan Asesmen",
        "Notulen Rapat Pembukaan dan Penutupan Asesmen",
    };

    private static final String[] AREA = {
        "Wet Laboratory", "Gas Laboratory", "Environment Control", "Reception",
        "Maintenance & Calibration", "Pengendalian Dokumen", "Pengelolaan Contoh Uji",
    };

    /** {uraian temuan, bukti objektif} */
    private static final String[][] TEMUAN = {
        {"Rekaman kalibrasi peralatan belum diarsipkan lengkap",
         "2 dari 10 sertifikat kalibrasi tahun berjalan belum tersimpan di berkas peralatan."},
        {"Prosedur penerimaan contoh uji tidak diikuti secara konsisten",
         "3 formulir penerimaan contoh tidak mencantumkan kondisi contoh saat diterima."},
        {"Larutan standar tidak mencantumkan tanggal pembuatan dan masa berlaku",
         "Ditemukan 4 botol larutan standar tanpa label lengkap di Wet Laboratory."},
        {"Control chart parameter COD tidak dimutakhirkan sejak dua bulan terakhir",
         "Grafik kendali terakhir diperbarui dua bulan sebelum tanggal audit."},
        {"Personel melakukan pengujian tanpa rekaman otorisasi yang masih berlaku",
         "Satu analis melakukan analisis GC sementara otorisasinya sudah kadaluarsa."},
        {"Suhu ruang penyimpanan contoh uji tidak dipantau secara harian",
         "Logbook pemantauan suhu kosong pada 6 hari kerja berturut-turut."},
        {"Dokumen instruksi kerja yang beredar bukan revisi terbaru",
         "Ditemukan IK-WET-02 revisi lama di meja kerja padahal revisi baru sudah terbit."},
        {"Limbah B3 hasil pengujian belum dipisahkan sesuai karakteristiknya",
         "Limbah asam dan basa ditemukan dalam satu wadah penampungan sementara."},
        {"Estimasi ketidakpastian belum ditinjau ulang setelah perubahan metode",
         "Metode analisis TSS direvisi namun budget ketidakpastian masih versi lama."},
        {"Verifikasi harian neraca analitik tidak dilakukan pada beberapa hari kerja",
         "Logbook verifikasi kosong pada 4 hari kerja dalam periode audit."},
        {"Laporan hasil uji diterbitkan tanpa tanda tangan personel yang berwenang",
         "Dua LHU ditemukan hanya berparaf tanpa pengesahan Manajer Teknis."},
        {"Bahan kimia kadaluarsa masih tersimpan bersama bahan yang masih berlaku",
         "Tiga botol reagen dengan masa berlaku terlampaui berada di rak aktif."},
        {"Pelatihan personel baru belum dievaluasi efektivitasnya",
         "Rekaman evaluasi efektivitas pelatihan tidak tersedia untuk dua personel baru."},
        {"Tindak lanjut keluhan pelanggan melewati batas waktu yang ditetapkan",
         "Satu keluhan ditanggapi 21 hari kerja, melebihi target 10 hari kerja."},
        {"Peluang perbaikan: digitalisasi logbook pemantauan suhu",
         "Pencatatan manual berpotensi terlewat; disarankan integrasi dengan B-LIMS."},
        {"Peluang perbaikan: penambahan rak penyimpanan arsip rekaman mutu",
         "Kapasitas rak arsip mendekati penuh menjelang akhir periode retensi."},
        {"Observasi: penataan alat gelas di area preparasi belum seragam",
         "Penempatan alat gelas berbeda antar shift sehingga menyulitkan pencarian."},
        {"Observasi: label identifikasi contoh uji mudah luntur terkena air",
         "Beberapa label pada contoh uji air limbah terbaca samar setelah penyimpanan."},
    };

    /** Asesor yang menandatangani temuan - dipakai kolom c7. */
    private static final String[] ASESOR = {
        "Ratu Ulfiati", "Dr. Rina Kusumastuti", "Ir. Bambang Priyono", "Hendri Saputra, M.T.",
        "Dewi Larasati", "Agung Nugroho", "Sri Wahyuni, M.Si",
    };

    /** Jenis temuan pada formulir asesmen client - kolom c8, bukan klasifikasi. */
    private static final String[] JENIS_TEMUAN = {
        "Ruang Lingkup", "Dokumentasi", "Personel", "Peralatan", "Metode Uji",
        "Rekaman", "Ketertelusuran", "Jaminan Mutu", "Pelaporan Hasil",
    };

    /** {tindakan perbaikan, jenis} */
    private static final String[][] LANGKAH = {
        {"Mengumpulkan dan mengarsipkan seluruh sertifikat kalibrasi yang belum lengkap", "Korektif"},
        {"Melakukan sosialisasi ulang prosedur kepada seluruh personel terkait", "Korektif"},
        {"Merevisi formulir agar kolom yang terlewat menjadi wajib diisi", "Preventif"},
        {"Menetapkan pemeriksaan silang mingguan oleh supervisor", "Preventif"},
        {"Melakukan pelabelan ulang seluruh larutan standar yang beredar", "Korektif"},
        {"Menambahkan pengingat otomatis masa berlaku di sistem B-LIMS", "Preventif"},
        {"Menarik dokumen revisi lama dari seluruh titik distribusi", "Korektif"},
        {"Melakukan verifikasi efektivitas tindakan pada audit berikutnya", "Preventif"},
        {"Memperbarui budget ketidakpastian mengikuti metode terbaru", "Korektif"},
        {"Menyelenggarakan pelatihan penyegaran bagi personel terkait", "Preventif"},
    };

    /* ---- kuesioner kepuasan pelanggan: bentuk ekspor Google Form yang nyata ----
       {nama parameter, keluarga label, sub-pertanyaan dipisah "|"}
       Jumlah sub-pertanyaan (4/3/3/3/4/3/3) mengikuti kuesioner client 2025. */
    private static final String[][] CS_PARAM = {
        {"Ketidakberpihakan dan Kerahasiaan (Impartiality and Confidentiality)", "setuju",
         "Laboratorium & EC telah bersikap netral|Laboratorium & EC tidak menerima tekanan pihak mana pun"
         + "|Laboratorium & EC telah memiliki kebijakan kerahasiaan|Laboratorium & EC menyampaikan hasil secara objektif"},
        {"Kualitas Hasil Uji (Validity & Accuracy of Results)", "setuju",
         "Hasil pengujian akurat dan dapat dipercaya|Hasil uji dilengkapi data pendukung yang jelas"
         + "|Responden puas dengan kualitas layanan yang diberikan"},
        {"Kesesuaian Layanan (Service Conformity)", "sesuai",
         "Hasil pengujian sesuai standar atau spesifikasi|Ketepatan waktu laporan hasil uji sesuai kesepakatan"
         + "|Format dan isi laporan mudah dipahami dan lengkap"},
        {"Keluhan dan Ketidaksesuaian (Complain & Unconformity)", "setuju",
         "Ketidaksesuaian segera ditindaklanjuti|Proses penanganan keluhan berjalan baik"
         + "|Dokumen laporan hasil uji sesuai standar"},
        {"Kompetensi & Sikap Personel (Personnel Competence & Attitude)", "setuju",
         "Personel menunjukkan penguasaan teknis|Personel bekerja secara profesional"
         + "|Personel mampu menjawab pertanyaan teknis|Personel bersikap ramah dan membantu"},
        {"Keandalan Peralatan (Equipment Reliability)", "sesuai",
         "Peralatan memadai untuk pengujian|Peralatan terkalibrasi dan terjaga kualitasnya"
         + "|Peralatan mendukung akurasi hasil uji"},
        {"Komunikasi dan Responsif (Communication & Responsive)", "setuju",
         "Laboratorium & EC mudah dihubungi|Informasi layanan disampaikan dengan jelas"
         + "|Permintaan klarifikasi ditanggapi cepat"},
    };

    /** Urut menurun: Sangat Setuju .. Sangat Tidak Setuju. */
    private static final String[] CS_SKALA_SETUJU = {
        "Sangat Setuju", "Setuju", "Cukup Setuju", "Tidak Setuju", "Sangat Tidak Setuju",
    };
    private static final String[] CS_SKALA_SESUAI = {
        "Sangat Sesuai", "Sesuai", "Cukup Sesuai", "Tidak Sesuai", "Sangat Tidak Sesuai",
    };

    /** Sengaja kotor: variasi besar-kecil, salah ketik, dan pemisah - menguji normalisasi. */
    private static final String[] CS_DEPT = {
        "Operation/Trains", "Operations / Utilities", "Operation / Trains", "OPR / SLM",
        "Operation/Utilities", "operation", "OPERATION", "Opeation", "OPR/UTL", "Trains",
        "Operation / Storage Loading and Marine", "Operation /utl",
        "Maintenance / Electrical & Instrument", "Maint. / ELINS", "maintenance / elins",
        "Maintenance / Mechanical", "Maintenance/MP&TA",
        "Technical / PE&EC", "TECHNICAL/PROJECT", "Technical / Plant Support Engineering",
        "TECHNICAL/PSE", "Technology",
        "Supply chain/warehouse", "Warehouse / Supply Chain", "supplychain/warehouse",
        "Surveyor", "Sustainability", "EMT / Fieldwork",
    };

    private static final String[] CS_NAMA = {
        "Hanung", "Yudho", "Reza", "Aulia", "Ferry", "Bagus", "Nurul", "Eko", "Lestari",
        "Hendra", "Maya", "Fajar", "Ratna", "Agung", "Indah", "Doni", "Erna", "Galih",
    };

    private static final String[] CS_FREKUENSI = {
        "1-3x per tahun", "1-3x per bulan", "1-3x per minggu",
    };

    private static final String[] CS_LAYANAN = {
        "LNG", "Natural gas (Feed Gas)", "LPG, LNG", "Raw Water",
        "Chemical (Amine, Asam Sulfat, dll)", "Natural gas (Feed Gas), LPG, LNG",
        "Air Limbah (Industri/Perumahan)", "Produk korosi",
    };

    private static final String[] CS_PERBAIKAN = {
        "Tidak ada, great job!", "Perlu campaign peran lab di perusahaan",
        "Mohon pelaporan hasil offspec dipercepat", "Komunikasi hasil uji lewat surel lebih rutin",
        "Peralatan pendukung perlu diremajakan", "", "",
    };

    private static final String[] CS_SARAN = {
        "belum ada", "Tidak ada", "Mohon notifikasi bila pengujian selesai lebih awal",
        "Perlu petugas piket pada shift malam", "Pertahankan kecepatan layanan saat ini", "",
    };

    /** {subjek umpan balik, pelanggan} */
    private static final String[][] FEEDBACK = {
        {"Permintaan percepatan penerbitan CoA LNG Cargo", "Operations Dept - LNG Loading"},
        {"Keterlambatan penerbitan laporan hasil uji air limbah", "Utilities Dept - Water Treatment"},
        {"Permintaan penambahan parameter uji logam berat", "HSE Dept - Environment"},
        {"Apresiasi atas kecepatan analisis komposisi gas", "Operations Dept - Process Train"},
        {"Usulan penambahan grafik tren harian pH air buangan", "Utilities Dept - Water Treatment"},
        {"Keluhan perbedaan hasil uji dengan laboratorium pembanding", "Marine Dept - Cargo Surveyor"},
        {"Permintaan penjadwalan ulang pengambilan contoh uji emisi", "Maintenance Dept - Boiler"},
        {"Apresiasi atas dukungan analisis saat unit upset", "Operations Dept - Process Train"},
        {"Usulan format laporan hasil uji yang lebih ringkas", "HSE Dept - Environment"},
        {"Keluhan contoh uji tertukar antar titik sampling", "Utilities Dept - Water Treatment"},
        {"Permintaan salinan sertifikat kalibrasi peralatan uji", "Procurement Dept"},
        {"Survei kepuasan layanan pengujian lingkungan semester berjalan", "Environment Control Section"},
        {"Survei kepuasan layanan pengujian gas semester berjalan", "Gas Laboratory Customer"},
        {"Usulan layanan pengujian di luar jam kerja untuk kondisi darurat", "Operations Dept - Shift"},
        {"Keluhan kesulitan menghubungi petugas laboratorium saat shift malam", "Marine Dept - Cargo Surveyor"},
    };

    private static final String[] FB_JENIS = {"Keluhan", "Saran", "Pujian", "Survei Kepuasan"};
    private static final String[] FB_KANAL = {"Email", "Telepon", "Surat", "Langsung", "Survei", "Lainnya"};

    private final BlimsService svc;
    private final BlimsQmsMasifKit kit;
    private final BlimsQmsCsat csat;

    /** Pemutar status temuan pada audit yang belum selesai; lihat {@code temuan()}. */
    private int terbuka;

    public BlimsQmsMasifQaSeeder(BlimsService svc, BlimsQmsMasifKit kit, BlimsQmsCsat csat) {
        this.svc = svc;
        this.kit = kit;
        this.csat = csat;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.kit.bolehJalan(LABEL)) {
            return;
        }
        int awal = this.kit.barisDibuat();
        LocalDate kini = LocalDate.now();

        this.auditInternal(kini);
        this.auditEksternal(kini);
        this.umpanBalik(kini);
        this.survei(kini);

        System.out.println("[" + LABEL + "] " + (this.kit.barisDibuat() - awal)
                + " baris dibuat (audit internal, audit eksternal, customer feedback, survey).");
    }

    /* =========================================================== audit internal */

    private void auditInternal(LocalDate kini) {
        if (this.svc.masters("QMS_AUDIT").size() > 2) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Closed", "7"}, {"Completed", "4"}, {"In Progress", "3"}, {"Planned", "2"},
        });
        Map<Integer, Integer> urut = new HashMap<Integer, Integer>();

        for (int i = 0; i < status.size(); i++) {
            String st = status.get(i);
            LocalDate tanggal = "Planned".equals(st)
                    ? kini.plusDays((long) this.kit.antara(5, 120))
                    : this.kit.tglAntara(kini.minusYears(TAHUN_MUNDUR), kini.minusDays(20));
            int tahun = tanggal.getYear();
            Integer n = urut.get(Integer.valueOf(tahun));
            int seq = n == null ? 1 : n.intValue() + 1;
            urut.put(Integer.valueOf(tahun), Integer.valueOf(seq));
            String kode = String.format("IA-%d-%02d", Integer.valueOf(tahun), Integer.valueOf(seq));
            String area = this.kit.pilih(AREA);

            BlimsMasterItem a = this.kit.simpan(this.kit.b("QMS_AUDIT")
                    .code(kode)
                    .name("Audit Mutu Internal " + area + " Tahun " + tahun)
                    .c1(String.valueOf(tahun))
                    .c2(tanggal.format(BlimsQmsMasifKit.F_TGL))
                    .c3(area)
                    .c4(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .c5("ISO/IEC 17025:2017")
                    .c6("")
                    .description("Audit mutu internal sesuai PM/008 mencakup proses pengujian, "
                            + "pengendalian dokumen, dan kompetensi personel di " + area + ".")
                    .status(st)
                    .orderNo(Integer.valueOf(tahun * 100 + seq)));

            if (!"Planned".equals(st)) {
                this.temuan("QMS_FINDING", a.getId(), kode, st, tanggal, kini);
                this.laporanAudit("QMS_AUDITVER", a.getId(), kode, tanggal);
            }
            this.slotBerkas("QMS_AUDITFILE", a.getId(), SLOT_IA, SLOT_IA_LABEL, kode, tanggal, st);
            this.agendaAudit("QMS_AUDITAGENDA", a.getId(), area);
            this.jejakAudit("QMS_AUDITLOG", a.getId(), st, tanggal);
        }
    }

    /* ========================================================== audit eksternal */

    private void auditEksternal(LocalDate kini) {
        if (this.svc.masters("QMS_EXTAUDIT").size() > 2) {
            return;
        }
        String[][] badan = {
            {"KAN", "Asesmen Surveilans Akreditasi ISO/IEC 17025", "ISO/IEC 17025:2017"},
            {"KAN", "Asesmen Ulang (Reassessment) Akreditasi Laboratorium", "ISO/IEC 17025:2017"},
            {"KAN", "Asesmen Perluasan Ruang Lingkup Akreditasi", "ISO/IEC 17025:2017"},
            {"KLHK", "Verifikasi Laboratorium Lingkungan Terdaftar", "Permen LHK No. 23/2020"},
            {"Corporate Internal Audit PT Badak NGL", "Audit Kepatuhan Sistem Manajemen", "ISO 9001:2015"},
            {"Lloyd's Register", "Surveillance Audit Sistem Manajemen Mutu", "ISO 9001:2015"},
        };
        List<String> status = this.kit.sebar(new String[][]{
            {"Closed", "5"}, {"Completed", "3"}, {"In Progress", "2"}, {"Planned", "2"},
        });
        Map<Integer, Integer> urut = new HashMap<Integer, Integer>();

        for (int i = 0; i < status.size(); i++) {
            String[] bd = badan[i % badan.length];
            String st = status.get(i);
            LocalDate tanggal = "Planned".equals(st)
                    ? kini.plusDays((long) this.kit.antara(10, 150))
                    : this.kit.tglAntara(kini.minusYears(TAHUN_MUNDUR), kini.minusDays(30));
            int tahun = tanggal.getYear();
            Integer n = urut.get(Integer.valueOf(tahun));
            int seq = n == null ? 1 : n.intValue() + 1;
            urut.put(Integer.valueOf(tahun), Integer.valueOf(seq));
            String kode = String.format("EA-%d-%02d", Integer.valueOf(tahun), Integer.valueOf(seq));

            BlimsMasterItem a = this.kit.simpan(this.kit.b("QMS_EXTAUDIT")
                    .code(kode)
                    .name(bd[1] + " Tahun " + tahun)
                    .c1(String.valueOf(tahun))
                    .c2(tanggal.format(BlimsQmsMasifKit.F_TGL))
                    .c3(bd[0])
                    .c4(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .c5(bd[2])
                    .c6("Planned".equals(st) ? ""
                            : this.kit.peluang(80) ? "Direkomendasikan dipertahankan"
                            : "Direkomendasikan dengan tindakan perbaikan")
                    .description("Asesmen oleh " + bd[0] + " terhadap penerapan " + bd[2]
                            + " di Laboratory & Environment Control.")
                    .status(st)
                    .orderNo(Integer.valueOf(tahun * 100 + seq)));

            if (!"Planned".equals(st)) {
                this.temuan("QMS_EXTFINDING", a.getId(), kode, st, tanggal, kini);
                this.laporanAudit("QMS_EXTAUDITVER", a.getId(), kode, tanggal);
            }
            this.slotBerkas("QMS_EXTAUDITFILE", a.getId(), SLOT_EA, SLOT_EA_LABEL, kode, tanggal, st);
            this.agendaAudit("QMS_EXTAUDITAGENDA", a.getId(), bd[0]);
            this.jejakAudit("QMS_EXTAUDITLOG", a.getId(), st, tanggal);

            /* tepat satu baris siklus per audit - dipakai menghitung jatuh tempo
               asesmen ulang (tanggal audit + interval tahun). */
            this.kit.simpan(this.kit.b("QMS_EXTAUDITCYCLE").parentId(a.getId())
                    .c1(String.valueOf(this.kit.peluang(70) ? 2 : 4))
                    .status("Active"));

            int memo = this.kit.antara(1, 3);
            String[] isiMemo = {
                "Persiapan berkas ruang lingkup dan rekaman ketertelusuran pengukuran.",
                "Koordinasi jadwal kehadiran personel kunci selama asesmen berlangsung.",
                "Penyiapan ruang asesmen, akses sistem B-LIMS, dan pendamping tiap area.",
            };
            for (int m = 0; m < memo; m++) {
                this.kit.simpan(this.kit.b("QMS_EXTAUDITMEMO").parentId(a.getId())
                        .name("Memo persiapan asesmen " + (m + 1))
                        .description(isiMemo[m % isiMemo.length])
                        .c1(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                        .c2(this.kit.waktuKerja(tanggal.minusDays((long) this.kit.antara(5, 40)))
                                .format(BlimsQmsMasifKit.F_WAKTU))
                        .status("Active"));
            }
        }
    }

    /* ==================================================================== temuan */

    /**
     * Temuan sebuah audit. Audit yang {@code Closed} SELURUH temuannya ditutup -
     * itu syarat yang dipaksakan controller sebelum status Closed diterima.
     * Sebagian target penyelesaian sengaja ditaruh di masa lalu dengan status
     * belum ditutup, supaya badge merah "Overdue" di dashboard dan "Terlambat"
     * di lonceng benar-benar muncul.
     */
    private void temuan(String module, Long indukId, String kodeAudit, String statusAudit,
                        LocalDate tanggal, LocalDate kini) {
        int jml = this.kit.antara(3, 5);
        for (int i = 0; i < jml; i++) {
            String[] tm = TEMUAN[this.kit.acakInt(TEMUAN.length)];
            String kelas;
            if (tm[0].startsWith("Peluang Perbaikan") || tm[0].startsWith("Observasi")) {
                kelas = tm[0].startsWith("Observasi") ? KLASIFIKASI[2] : KLASIFIKASI[3];
            } else {
                kelas = this.kit.peluang(12) ? KLASIFIKASI[0] : KLASIFIKASI[1];
            }

            /* Kosakata status bertambah "Memenuhi"/"Tidak Memenuhi" (alur F, 23 Sep 2026)
               mengikuti formulir asesmen client. Keempat nilai dipakai supaya penyaring
               status di layar benar-benar ada isinya.

               Cabang audit yang belum selesai DIPUTAR, bukan diundi: versi berpeluang
               bersarang sebelumnya menyisakan "Tidak Memenuhi" nol baris pada
               QMS_FINDING (peluangnya cuma 0,5 x 0,3 dan benihnya tetap), sehingga
               satu nilai penyaring tidak pernah punya isi. */
            String st;
            if ("Closed".equals(statusAudit)) {
                st = this.kit.peluang(70) ? "Closed" : "Memenuhi";
            } else if ("Completed".equals(statusAudit)) {
                st = this.kit.peluang(45) ? "Memenuhi"
                   : this.kit.peluang(50) ? "Closed" : "In Progress";
            } else {
                String[] belumSelesai = {"Open", "In Progress", "Tidak Memenuhi", "Open", "In Progress"};
                st = belumSelesai[this.terbuka++ % belumSelesai.length];
            }
            boolean selesai = "Closed".equals(st) || "Memenuhi".equals(st);

            /* target: yang belum ditutup punya ~40% peluang sudah lewat -> Overdue */
            LocalDate target;
            if (selesai) {
                target = tanggal.plusDays((long) this.kit.antara(20, 90));
            } else if (this.kit.peluang(40)) {
                target = this.kit.tglAntara(kini.minusMonths(8), kini.minusDays(2));
            } else {
                target = kini.plusDays((long) this.kit.antara(3, 100));
            }

            String kodeTemuan = String.format("F-%02d", Integer.valueOf(i + 1));
            BlimsMasterItem f = this.kit.simpan(this.kit.b(module).parentId(indukId)
                    .code(kodeTemuan)
                    .name(tm[0])
                    .c1(kelas)
                    .c2(this.kit.pilih(BlimsQmsMasifKit.KLAUSUL))
                    .c3(this.kit.pilih(AREA))
                    .c4(st)
                    .c5(target.format(BlimsQmsMasifKit.F_TGL))
                    /* c6 bekas Ref. CAPA -> kategori temuan; c7 asesor; c8 jenis temuan.
                       c9 TIDAK dipakai: itu penanda seeder UJI-MASIF. */
                    .c6(String.valueOf(this.kit.antara(1, 3)))
                    .c7(this.kit.pilih(ASESOR))
                    .c8(this.kit.pilih(JENIS_TEMUAN))
                    .description(tm[1])
                    .orderNo(Integer.valueOf(i + 1)));

            /* Tindakan perbaikan hanya ada pada temuan yang sudah ditangani.
               Temuan "Open" sengaja dibiarkan kosong - itulah yang membedakannya
               di layar, dan yang membuat tombol Tindakan punya kerjaan. */
            if (!"Open".equals(st)) {
                this.tindakan(f.getId(), tm, selesai, tanggal, kini);
            }
        }
    }

    /**
     * Satu atau dua revisi tindakan perbaikan. Yang terbaru {@code c6="Y"},
     * yang lama {@code Superseded} - sama persis dengan yang dilakukan
     * {@code BlimsQmsAuditController.saveAction()}.
     *
     * <p>Teksnya sengaja panjang (kolom Koreksi memuat nomor memo lengkap seperti
     * pada formulir client) supaya pelebaran kolom c3/c4/c5 ke 1000 karakter
     * benar-benar teruji, bukan cuma ada di skrip migrasi.
     */
    private void tindakan(Long temuanId, String[] tm, boolean selesai,
                          LocalDate tanggal, LocalDate kini) {
        int revisi = this.kit.peluang(25) ? 2 : 1;
        for (int v = 1; v <= revisi; v++) {
            boolean terakhir = v == revisi;
            String[] lk = LANGKAH[this.kit.acakInt(LANGKAH.length)];
            LocalDate tgl = this.kit.tglAntara(tanggal, kini.isAfter(tanggal) ? kini : tanggal.plusDays(60L));
            this.kit.simpan(this.kit.b("QMS_FINDACTION").parentId(temuanId)
                    .name("Tindakan perbaikan " + v)
                    .c1(tgl.format(BlimsQmsMasifKit.F_TGL))
                    .c2(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .c3("Berdasarkan penelusuran 5-Why, " + lowerFirst(tm[1])
                            + " Penyebab dasarnya adalah belum adanya pemeriksaan silang berkala "
                            + "dan tidak tersedianya pengingat otomatis pada sistem, sehingga "
                            + "penyimpangan baru diketahui saat audit berlangsung.")
                    .c4(lk[0] + ". Koreksi dituangkan dalam memo internal No. "
                            + String.format("%03d/BP32/%d-%d.00", Integer.valueOf(this.kit.antara(10, 999)),
                                            Integer.valueOf(tgl.getYear()), Integer.valueOf(this.kit.antara(100, 999)))
                            + " dan disosialisasikan kepada seluruh personel terkait.")
                    .c5(lk[1].equals("Preventif")
                            ? "Menetapkan pemeriksaan berkala oleh supervisor dan menambahkan pengingat "
                              + "otomatis di B-LIMS agar penyimpangan yang sama tidak terulang."
                            : "Melakukan pemeriksaan bertahap pada setiap pengajuan berikutnya dan "
                              + "memverifikasi efektivitasnya pada audit periode mendatang.")
                    .c6(terakhir ? "Y" : "N")
                    .orderNo(Integer.valueOf(v))
                    .status(terakhir ? "Active" : "Superseded"));
        }

        /* berkas bukti - hanya untuk temuan yang sudah selesai ditangani */
        if (selesai) {
            String berkas = this.kit.berkasBerikut();
            if (berkas != null) {
                this.kit.simpan(this.kit.b("QMS_FINDFILE").parentId(temuanId)
                        .name("Bukti tindakan perbaikan " + ringkasNama(tm[0]) + ".pdf")
                        .c1(berkas)
                        .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                        .c4(this.kit.waktuKerja(this.kit.tglAntara(tanggal, kini)).format(BlimsQmsMasifKit.F_WAKTU))
                        .status("Active"));
            }
        }
    }

    private static String lowerFirst(String s) {
        return s == null || s.isEmpty() ? "" : Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }

    private static String ringkasNama(String s) {
        String t = s == null ? "" : s.trim();
        return t.length() <= 40 ? t : t.substring(0, 40).trim();
    }

    private void laporanAudit(String module, Long indukId, String kode, LocalDate tanggal) {
        String berkas = this.kit.berkasBerikut();
        if (berkas == null) {
            return;
        }
        LocalDate terbit = tanggal.plusDays((long) this.kit.antara(3, 21));
        this.kit.simpan(this.kit.b(module).parentId(indukId)
                .name("Laporan " + kode + ".pdf")
                .c1(berkas)
                .c2(terbit.format(BlimsQmsMasifKit.F_TGL))
                .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                .c5(this.kit.waktuKerja(terbit).format(BlimsQmsMasifKit.F_WAKTU))
                .c6("Y")
                .description("Laporan lengkap pelaksanaan audit.")
                .status("Active"));
    }

    /**
     * Lima slot dokumen wajib. Audit yang sudah selesai dibuat lengkap 5/5
     * (persentase kelengkapan di layar jadi 100%); yang masih berjalan sengaja
     * bolong supaya angka kelengkapannya bervariasi dan layar kelengkapan
     * dokumen punya sesuatu untuk ditampilkan.
     */
    private void slotBerkas(String module, Long indukId, String[][] slot, String[] label,
                            String kode, LocalDate tanggal, String statusAudit) {
        boolean selesai = "Closed".equals(statusAudit) || "Completed".equals(statusAudit);
        int jml = selesai ? slot.length
                : "Planned".equals(statusAudit) ? this.kit.antara(0, 2) : this.kit.antara(2, 4);
        for (int s = 0; s < jml; s++) {
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            this.kit.simpan(this.kit.b(module).parentId(indukId)
                    .code(slot[s][0])
                    .name(label[s] + " " + kode + ".pdf")
                    .c1(berkas)
                    .c2(slot[s][1])
                    .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c4(this.kit.waktuKerja(tanggal).format(BlimsQmsMasifKit.F_WAKTU))
                    .c6("Y")
                    .status("Active"));
        }
    }

    private void agendaAudit(String module, Long indukId, String area) {
        String[][] agenda = {
            {"Pertemuan Pembukaan (Opening Meeting)", "Pertemuan Pembuka"},
            {"Konfirmasi ruang lingkup dan kriteria audit", "Ruang Lingkup"},
            {"Pemeriksaan dokumen dan rekaman mutu", "Pemeriksaan Dokumen"},
            {"Pengamatan pelaksanaan pengujian di " + area, "Pengamatan Lapangan"},
            {"Wawancara personel dan verifikasi kompetensi", "Wawancara"},
            {"Pertemuan Penutupan (Closing Meeting)", "Pertemuan Penutup"},
        };
        for (int i = 0; i < agenda.length; i++) {
            this.kit.simpan(this.kit.b(module).parentId(indukId)
                    .name(agenda[i][0])
                    .c1(agenda[i][1])
                    .description("Agenda pelaksanaan audit sesuai FL/ADK.04.")
                    .orderNo(Integer.valueOf(i + 1)));
        }
    }

    private void jejakAudit(String module, Long indukId, String status, LocalDate tanggal) {
        LocalDateTime t = this.kit.waktuKerja(tanggal.minusDays((long) this.kit.antara(10, 45)));
        this.kit.jejak(module, indukId, "Create", this.kit.pilih(BlimsQmsMasifKit.PELAKU), t,
                "Rencana audit dibuat.");
        if ("Planned".equals(status)) {
            return;
        }
        this.kit.jejak(module, indukId, "Checklist", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                this.kit.waktuKerja(tanggal), "Dokumen checklist audit diunggah.");
        this.kit.jejak(module, indukId, "Finding+", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                this.kit.waktuKerja(tanggal.plusDays(1L)), "Temuan audit dicatat.");
        this.kit.jejak(module, indukId, "Report", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                this.kit.waktuKerja(tanggal.plusDays((long) this.kit.antara(3, 20))),
                "Laporan audit diunggah.");
        this.kit.jejak(module, indukId, "Status", "manager",
                this.kit.waktuKerja(tanggal.plusDays((long) this.kit.antara(21, 60))),
                "Status audit diubah menjadi " + status + ".");
    }

    /* ========================================================== customer feedback */

    private void umpanBalik(LocalDate kini) {
        if (this.svc.masters("QMS_FEEDBACK").size() > 3) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Selesai", "52"}, {"Diproses", "22"}, {"Baru", "16"},
        });
        Map<Integer, Integer> urut = new HashMap<Integer, Integer>();

        for (int i = 0; i < status.size(); i++) {
            String[] fb = FEEDBACK[i % FEEDBACK.length];
            String st = status.get(i);
            LocalDate diterima = "Baru".equals(st)
                    ? this.kit.tglAntara(kini.minusDays(25), kini)
                    : this.kit.tglAntara(kini.minusYears(3), kini.minusDays(10));
            int tahun = diterima.getYear();
            Integer n = urut.get(Integer.valueOf(tahun));
            int seq = n == null ? 1 : n.intValue() + 1;
            urut.put(Integer.valueOf(tahun), Integer.valueOf(seq));

            String jenis = fb[0].startsWith("Keluhan") ? "Keluhan"
                    : fb[0].startsWith("Apresiasi") ? "Pujian"
                    : fb[0].startsWith("Usulan") ? "Saran"
                    : fb[0].startsWith("Survei") ? "Survei Kepuasan"
                    : this.kit.pilih(FB_JENIS);
            /* skor memuncak di 4: puas tapi bukan sempurna - lebih meyakinkan
               daripada sebaran rata, dan tetap memunculkan angka 1 dan 2. */
            int skor = "Keluhan".equals(jenis) ? this.kit.antara(1, 3)
                    : "Pujian".equals(jenis) ? 5
                    : this.kit.peluang(60) ? 4 : this.kit.antara(3, 5);

            BlimsMasterItem f = this.kit.simpan(this.kit.b("QMS_FEEDBACK")
                    .code(String.format("CF-%d-%03d", Integer.valueOf(tahun), Integer.valueOf(seq)))
                    .name(fb[0])
                    .c1(diterima.format(BlimsQmsMasifKit.F_TGL))
                    .c2(jenis)
                    .c3(fb[1])
                    .c4("Survei Kepuasan".equals(jenis) ? "Survei" : this.kit.pilih(FB_KANAL))
                    .c5(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .c6(String.valueOf(skor))
                    .description(fb[0] + " disampaikan oleh " + fb[1]
                            + ". Ditindaklanjuti sesuai PM-007 Prosedur Penanganan Keluhan Pelanggan.")
                    .status(st)
                    .orderNo(Integer.valueOf(tahun * 1000 + seq)));

            /* umpan balik yang masih "Baru" memang belum punya tanggapan - itulah
               yang membedakannya dari Diproses di layar. */
            if ("Baru".equals(st)) {
                continue;
            }
            int jml = "Selesai".equals(st) ? this.kit.antara(2, 3) : 1;
            String[] tanggapan = {
                "Umpan balik diterima dan diteruskan kepada penanggung jawab terkait.",
                "Koordinasi dengan bagian terkait telah dilakukan dan kesepakatan tindak lanjut dicatat.",
                "Tindak lanjut selesai dan hasilnya telah dikonfirmasi kepada pelanggan.",
            };
            for (int r = 0; r < jml; r++) {
                this.kit.simpan(this.kit.b("QMS_FBACTION").parentId(f.getId())
                        .code(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                        .name(tanggapan[r % tanggapan.length])
                        .c1(diterima.plusDays((long) (r + 1) * 3L).format(BlimsQmsMasifKit.F_TGL))
                        .orderNo(Integer.valueOf(r + 1))
                        .status("resp"));
            }
        }
    }

    /* =================================================================== survei */

    private void survei(LocalDate kini) {
        if (!this.svc.masters("QMS_SURVEY").isEmpty()) {
            return;
        }
        String[] periode = {"Semester I", "Semester II"};
        List<String> status = this.kit.sebar(new String[][]{
            {"Selesai", "6"}, {"Berjalan", "2"}, {"Draft", "2"},
        });
        Map<Integer, Integer> urut = new HashMap<Integer, Integer>();

        for (int i = 0; i < status.size(); i++) {
            String st = status.get(i);
            int tahun = kini.getYear() - (i / 2);
            Integer n = urut.get(Integer.valueOf(tahun));
            int seq = n == null ? 1 : n.intValue() + 1;
            urut.put(Integer.valueOf(tahun), Integer.valueOf(seq));

            BlimsMasterItem s = this.kit.simpan(this.kit.b("QMS_SURVEY")
                    .code(String.format("SVY-%d-%02d", Integer.valueOf(tahun), Integer.valueOf(seq)))
                    .name("Survei Kepuasan Pelanggan Laboratorium " + periode[(seq - 1) % 2] + " " + tahun)
                    .c1(String.valueOf(tahun))
                    .c2(periode[(seq - 1) % 2])
                    .c3("https://forms.gle/uji-masif-svy-" + tahun + "-" + seq)
                    .description("Survei kepuasan pelanggan internal atas layanan pengujian "
                            + "Laboratory & Environment Control.")
                    .status(st)
                    .orderNo(Integer.valueOf(tahun * 100 + seq)));

            /* jawaban hanya ada kalau surveinya sudah berjalan atau selesai */
            if (!"Draft".equals(st)) {
                BlimsMasterItem lembar = this.lembarJawaban(s, tahun, seq);
                /*
                 * Langsung diimpor. Tanpa ini tab Dashboard Analitik Customer
                 * Related KOSONG di setiap lingkungan demo sampai ada orang
                 * yang menekan tombol Import satu per satu - padahal CSV-nya
                 * sudah ada. Sekaligus menguji jalur fallback "tidak ada header
                 * ber-[ ]" milik importSheet.
                 */
                if (lembar != null) {
                    this.csat.importSheet(s.getId(), lembar.getId(), null);
                    this.tandaiHasilImpor(s.getId());
                }
            }
            if ("Selesai".equals(st)) {
                this.laporanSurvei(s.getId(), tahun, periode[(seq - 1) % 2], kini);
            }

            this.kit.jejak("QMS_SURVEYLOG", s.getId(), "Form", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                    this.kit.waktuKerja(LocalDate.of(tahun, this.kit.antara(1, 11), this.kit.antara(1, 28))),
                    "Tautan Google Form survei disimpan.");
            this.kit.jejak("QMS_SURVEYLOG", s.getId(), "Status", "manager",
                    this.kit.waktuKerja(LocalDate.of(tahun, this.kit.antara(1, 11), this.kit.antara(1, 28))),
                    "Status survei diubah menjadi " + st + ".");
            if (!"Draft".equals(st)) {
                this.kit.jejak("QMS_SURVEYLOG", s.getId(), "Sheet", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                        this.kit.waktuKerja(LocalDate.of(tahun, this.kit.antara(1, 11), this.kit.antara(1, 28))),
                        "Berkas jawaban survei diunggah.");
            }
        }
    }

    /**
     * Baris {@code QMS_CS*} dibuat oleh {@code BlimsQmsCsat.importSheet} yang
     * juga dipakai pengguna sungguhan, jadi baris itu tidak membawa penanda
     * seeder. Distempel di sini supaya {@code sql/dev_hapus_dummy_qms.sql}
     * tetap dapat menyapunya lewat satu syarat {@code c9}.
     *
     * <p>{@code QMS_CSDEPT} sengaja TIDAK distempel: aturan normalisasi
     * departemen adalah konfigurasi bersama milik aplikasi, bukan dummy.
     */
    private void tandaiHasilImpor(Long surveyId) {
        String[] modul = {"QMS_CSPARAM", "QMS_CSQ", "QMS_CSRESP", "QMS_CSVOICE", "QMS_CSRTL"};
        for (String m : modul) {
            for (BlimsMasterItem r : this.svc.children(m, surveyId)) {
                if (!BlimsQmsMasifKit.PENANDA.equals(r.getC9())) {
                    r.setC9(BlimsQmsMasifKit.PENANDA);
                    this.svc.save(r);
                }
            }
        }
    }

    /**
     * Jawaban survei sebagai CSV sungguhan - bukan PDF dari kolam.
     * {@code BlimsQmsSurveyController} MEMBACA ULANG berkas ini setiap kali
     * halaman dibuka dan hanya menerima xlsx/xls/csv, jadi lampiran PDF di sini
     * hanya akan menghasilkan halaman yang gagal memuat.
     *
     * <p>Kolom skala 1-5 sengaja berjumlah sedikit nilai unik supaya grafik
     * {@code /chart-data} mau menampilkannya - kolom dengan lebih dari 20 nilai
     * berbeda (Timestamp, Saran) dilewati controller dan itu memang diinginkan.
     */
    /**
     * Jawaban survei dalam bentuk <b>ekspor Google Form yang sebenarnya</b> -
     * 32 kolom, label Likert berupa TEKS pada dua keluarga, dan tujuh parameter
     * yang dikenali dari awalan {@code " ["} pada judul kolom.
     *
     * <p>Sebelum 23 Sep 2026 seeder ini menulis CSV 8 kolom berisi angka 1-5
     * polos. Bentuk itu tidak pernah melatih jalur impor yang sesungguhnya:
     * pengelompokan parameter, dua keluarga label, maupun normalisasi departemen.
     *
     * <p>Tiga hal sengaja dibuat "kotor" supaya benar-benar teruji:
     * <ul>
     *   <li>nama departemen bervariasi besar-kecil, salah ketik, dan pemisahnya
     *       ("Operation/Trains", "OPR / UTL", "Opeation") - menguji normalisasi;</li>
     *   <li>satu responden per tahun menjawab semuanya "Sangat Tidak Setuju" -
     *       inilah kandidat pencilan yang membuat tombol Kecualikan ada gunanya,
     *       persis seperti satu responden nyata pada data client 2025;</li>
     *   <li>sebagian kolom teks bebas dikosongkan - menguji baris yang dilewati.</li>
     * </ul>
     */
    /**
     * @return baris {@code QMS_SURVEYSHEET} yang dibuat, atau {@code null} bila
     *         berkasnya gagal ditulis. Pemanggil memakainya untuk langsung
     *         mengimpor jawabannya.
     */
    private BlimsMasterItem lembarJawaban(BlimsMasterItem survei, int tahun, int seq) {
        StringBuilder csv = new StringBuilder();
        csv.append("Timestamp,Nama Perusahaan,Name / Badge,Department / Section,");
        csv.append("\"Saya sudah membaca dan mengetahui Visi, Misi, dan Kebijakan Mutu Laboratorium PT Badak NGL.\",");
        csv.append("Seberapa sering Anda mengajukan permintaan pengujian?,Jenis layanan pengujian yang diajukan");
        for (String[] pr : CS_PARAM) {
            for (String sub : pr[2].split("\\|")) {
                csv.append(",\"").append(pr[0]).append(" [").append(sub).append("]\"");
            }
        }
        csv.append(",Apa yang menurut Anda perlu diperbaiki dari layanan Laboratorium & EC Badak LNG?");
        csv.append(",Apakah Anda memiliki saran untuk meningkatkan kepuasan pelanggan?\n");

        int baris = this.kit.antara(38, 59);
        int pencilan = this.kit.antara(0, baris - 1);   /* tepat satu per tahun */
        for (int r = 0; r < baris; r++) {
            LocalDate tgl = LocalDate.of(tahun, seq == 1 ? this.kit.antara(3, 6) : this.kit.antara(9, 11),
                    this.kit.antara(1, 28));
            csv.append(tgl.format(BlimsQmsMasifKit.F_TGL)).append(' ')
               .append(String.format("%02d:%02d:%02d", Integer.valueOf(this.kit.antara(8, 16)),
                       Integer.valueOf(this.kit.antara(0, 59)), Integer.valueOf(this.kit.antara(0, 59))));
            csv.append(",PT Badak NGL");
            csv.append(',').append(CS_NAMA[this.kit.acakInt(CS_NAMA.length)])
               .append(" / ").append(this.kit.antara(120000, 139999));
            csv.append(",\"").append(CS_DEPT[this.kit.acakInt(CS_DEPT.length)]).append("\"");
            csv.append(",Ya");
            csv.append(',').append(CS_FREKUENSI[this.kit.acakInt(CS_FREKUENSI.length)]);
            csv.append(",\"").append(CS_LAYANAN[this.kit.acakInt(CS_LAYANAN.length)]).append("\"");

            for (String[] pr : CS_PARAM) {
                boolean sesuai = "sesuai".equals(pr[1]);
                String[] skala = sesuai ? CS_SKALA_SESUAI : CS_SKALA_SETUJU;
                for (int k = 0; k < pr[2].split("\\|").length; k++) {
                    int idx;
                    if (r == pencilan) {
                        idx = 4;                                    /* Sangat Tidak ... */
                    } else if (this.kit.peluang(56)) {
                        idx = 0;                                    /* Sangat Setuju/Sesuai */
                    } else if (this.kit.peluang(86)) {
                        idx = 1;                                    /* Setuju/Sesuai */
                    } else {
                        idx = this.kit.antara(2, 3);
                    }
                    csv.append(',').append(skala[idx]);
                }
            }
            csv.append(",\"").append(this.kit.pilih(CS_PERBAIKAN)).append("\"");
            csv.append(",\"").append(this.kit.pilih(CS_SARAN)).append("\"\n");
        }

        String nama = "uji-masif-survey-" + tahun + "-" + seq + ".csv";
        String ditulis = this.kit.tulisBerkas(nama, csv.toString());
        if (ditulis == null) {
            return null;
        }
        LocalDate unggah = LocalDate.of(tahun, seq == 1 ? 7 : 12, this.kit.antara(1, 20));
        return this.kit.simpan(this.kit.b("QMS_SURVEYSHEET").parentId(survei.getId())
                .name("Jawaban Survei Kepuasan " + tahun + "-" + seq + ".csv")
                .c1(ditulis)
                .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                .c4(this.kit.waktuKerja(unggah).format(BlimsQmsMasifKit.F_WAKTU))
                .c5(String.valueOf(baris))
                .c6("Y")
                .status("Active"));
    }

    private void laporanSurvei(Long indukId, int tahun, String periode, LocalDate kini) {
        String berkas = this.kit.berkasBerikut();
        if (berkas == null) {
            return;
        }
        LocalDate terbit = LocalDate.of(tahun, "Semester I".equals(periode) ? 8 : 12, this.kit.antara(1, 20));
        if (terbit.isAfter(kini)) {
            terbit = kini;
        }
        this.kit.simpan(this.kit.b("QMS_SURVEYREPORT").parentId(indukId)
                .name("Laporan Survei Kepuasan Pelanggan " + periode + " " + tahun + ".pdf")
                .c1(berkas)
                .c2(terbit.format(BlimsQmsMasifKit.F_TGL))
                .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                .c4(this.kit.waktuKerja(terbit).format(BlimsQmsMasifKit.F_WAKTU))
                .c6("Y")
                .description("Rekapitulasi dan analisis hasil survei kepuasan pelanggan.")
                .status("Active"));
    }
}
