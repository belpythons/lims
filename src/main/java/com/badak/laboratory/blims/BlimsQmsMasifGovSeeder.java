package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Data dummy masif QMS - kategori <b>Governance &amp; Management System</b>:
 * Akta &amp; SK, Induk Dokumen, Jadwal Kegiatan, Monthly Report, Kaji Ulang
 * Manajemen, Kaji Ulang Dokumen, Uji Banding / Uji Profisiensi / Sertifikat PT.
 *
 * <p>Tiga hal yang mudah salah dan sengaja dijaga di sini:
 * <ul>
 *   <li><b>{@code orderNo} itu semantik.</b> {@code QMS_MREPORT} memakai
 *       {@code tahun*100+bulan} (kisi tahun/bulan di layar dibangun darinya),
 *       {@code QMS_PT} memakai {@code tahun*100+urut}, sedangkan
 *       {@code QMS_JADWAL}/{@code QMS_KUM}/{@code QMS_KRD} memakai tahun mentah.
 *       Salah isi berarti kartu tahunnya berantakan, bukan sekadar urutan.</li>
 *   <li><b>Satu baris per kunci alami.</b> Jadwal/KUM/KRD satu per tahun,
 *       Monthly Report satu per (tahun, bulan) - controller-nya menolak duplikat,
 *       jadi data yang duplikat adalah data yang tidak mungkin dibuat lewat UI.</li>
 *   <li><b>Uji Banding vs Uji Profisiensi dibedakan HANYA oleh {@code c2}.</b>
 *       Keduanya {@code QMS_PT}; {@code c2} harus persis "Uji Banding" atau
 *       "Uji Profisiensi" karena perbandingannya {@code equalsIgnoreCase} dan
 *       apa pun selain "Uji Banding" jatuh ke halaman profisiensi.</li>
 * </ul>
 *
 * <p>Kunci ganda + idempoten; lihat {@link BlimsQmsMasifKit}.
 */
@Component
@Order(value = 80)
public class BlimsQmsMasifGovSeeder implements CommandLineRunner {

    private static final String LABEL = "blims.seed-qms-masif/governance";

    private static final int TAHUN_MUNDUR = 7;

    private static final String[] MONTHS = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"};

    /** {slot, referensi FL} - Kaji Ulang Manajemen, sesuai BlimsQmsKumController.SLOTS */
    private static final String[][] SLOT_KUM = {
        {"mom", "FL/FIL.01"}, {"undangan", "FL/ADK.05"}, {"laporan", "FL/ADK.06"},
        {"absensi", ""}, {"bukti", ""},
    };

    /** {slot, referensi FL} - Kaji Ulang Dokumen, sesuai BlimsQmsKrdController.SLOTS */
    private static final String[][] SLOT_KRD = {
        {"mom", "FL/FIL.01"}, {"undangan", "FL/ADK.05"}, {"laporan", ""},
        {"absensi", ""}, {"bukti", ""},
    };

    private static final String[] SLOT_LABEL_KUM = {
        "MoM Rapat Kaji Ulang Manajemen", "Undangan Rapat KUM", "Laporan Kaji Ulang Manajemen",
        "Daftar Hadir Rapat KUM", "Dokumentasi Kegiatan KUM",
    };

    private static final String[] SLOT_LABEL_KRD = {
        "Notulen Rapat Kaji Ulang Dokumen", "Undangan Rapat Kaji Ulang Dokumen",
        "Laporan Kaji Ulang Dokumen", "Daftar Hadir Kaji Ulang Dokumen", "Bukti Kegiatan Kaji Ulang Dokumen",
    };

    /* ---------------------------------------------------------------- kosakata */

    /** {kategori(akta|sk|tdp), jenis dokumen, judul} */
    private static final String[][] DOK_LEGAL = {
        {"akta", "Akta Perusahaan", "Akta Perubahan Anggaran Dasar PT Badak NGL"},
        {"akta", "Akta Perusahaan", "Akta Pernyataan Keputusan Rapat Pemegang Saham"},
        {"akta", "Akta Perusahaan", "Akta Perubahan Susunan Direksi dan Dewan Komisaris"},
        {"akta", "Akta Perusahaan", "Akta Penyesuaian Anggaran Dasar terhadap UU Perseroan Terbatas"},
        {"akta", "Akta Perusahaan", "Akta Perubahan Modal Ditempatkan dan Disetor"},
        {"akta", "Akta Notaris", "Akta Pernyataan Keputusan Sirkuler Pemegang Saham"},
        {"tdp", "Tanda Daftar Perusahaan", "Tanda Daftar Perusahaan PT Badak NGL"},
        {"tdp", "Nomor Induk Berusaha", "Nomor Induk Berusaha (NIB) PT Badak NGL"},
        {"tdp", "Izin Usaha", "Izin Usaha Pengolahan Gas Bumi"},
        {"tdp", "Izin Lingkungan", "Izin Lingkungan Kegiatan Kilang LNG Bontang"},
        {"tdp", "Izin Lingkungan", "Izin Pembuangan Air Limbah ke Badan Air"},
        {"tdp", "Izin Lingkungan", "Izin Penyimpanan Sementara Limbah B3"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penerapan Sistem Manajemen Mutu ISO/IEC 17025:2017"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penunjukan Manajer Teknis Laboratorium"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penunjukan Manajer Mutu Laboratorium"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penunjukan Deputi Manajer Teknis"},
        {"sk", "Surat Keputusan", "Surat Keputusan Pembentukan Tim Audit Mutu Internal"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Sasaran Mutu Laboratorium"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penunjukan Petugas Pengendali Dokumen"},
        {"sk", "Surat Keputusan", "Surat Keputusan Otorisasi Penandatangan Laporan Hasil Uji"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Ruang Lingkup Akreditasi Laboratorium"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penunjukan Petugas Pengambil Contoh Uji"},
        {"sk", "Surat Perintah", "Surat Perintah Pelaksanaan Kaji Ulang Manajemen"},
        {"sk", "Surat Perintah", "Surat Perintah Pelaksanaan Audit Mutu Internal"},
        {"sk", "Surat Perintah", "Surat Perintah Pengadaan Bahan Standar Bersertifikat"},
        {"sk", "Surat Perintah", "Surat Perintah Kalibrasi Ulang Peralatan Utama Laboratorium"},
        {"sk", "Surat Edaran", "Surat Edaran Pelaksanaan Uji Profisiensi Tahunan"},
        {"sk", "Surat Edaran", "Surat Edaran Penerapan Formulir Mutu Revisi Terbaru"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Vendor Terkualifikasi Laboratorium"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Laboratorium Subkontrak"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Masa Simpan Rekaman Mutu"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penunjukan Petugas K3 Laboratorium"},
        {"sk", "Surat Keputusan", "Surat Keputusan Struktur Organisasi Laboratory & Environment Control"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Biaya Jasa Pengujian Laboratorium"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Program Pelatihan Personel Laboratorium"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penanganan Pekerjaan yang Tidak Sesuai"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Kebijakan Ketidakberpihakan Laboratorium"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Kebijakan Kerahasiaan Data Pelanggan"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penetapan Program Jaminan Mutu Hasil Pengujian"},
        {"sk", "Surat Keputusan", "Surat Keputusan Penunjukan Koordinator Uji Banding Antarlaboratorium"},
    };

    /** {jenis, nomor dokumen, judul} - hierarki dokumen mutu ISO/IEC 17025 */
    private static final String[][] INDUK = {
        {"Manual Mutu", "MM-LEC-01", "Manual Mutu Laboratory & Environment Control"},
        {"Manual Mutu", "MM-LEC-02", "Panduan Mutu Ruang Lingkup Akreditasi KAN"},
        {"Prosedur", "PM-001", "Prosedur Pengendalian Dokumen"},
        {"Prosedur", "PM-002", "Prosedur Pengendalian Rekaman"},
        {"Prosedur", "PM-003", "Prosedur Penanganan Contoh Uji"},
        {"Prosedur", "PM-004", "Prosedur Pengendalian Peralatan dan Kalibrasi"},
        {"Prosedur", "PM-005", "Prosedur Jaminan Mutu Hasil Pengujian"},
        {"Prosedur", "PM-006", "Prosedur Pelaporan Hasil Pengujian"},
        {"Prosedur", "PM-007", "Prosedur Penanganan Keluhan Pelanggan"},
        {"Prosedur", "PM-008", "Prosedur Audit Mutu Internal"},
        {"Prosedur", "PM-009", "Prosedur Kaji Ulang Manajemen"},
        {"Prosedur", "PM-010", "Prosedur Tindakan Perbaikan dan Pencegahan"},
        {"Prosedur", "PM-011", "Prosedur Pengendalian Pekerjaan yang Tidak Sesuai"},
        {"Prosedur", "PM-012", "Prosedur Pemilihan dan Evaluasi Pemasok"},
        {"Prosedur", "PM-013", "Prosedur Subkontrak Pengujian"},
        {"Prosedur", "PM-014", "Prosedur Validasi dan Verifikasi Metode"},
        {"Prosedur", "PM-015", "Prosedur Estimasi Ketidakpastian Pengukuran"},
        {"Prosedur", "PM-016", "Prosedur Pelatihan dan Kompetensi Personel"},
        {"Prosedur", "PM-017", "Prosedur Uji Banding dan Uji Profisiensi"},
        {"Prosedur", "PM-018", "Prosedur Pengelolaan Bahan Kimia dan Limbah B3"},
        {"Prosedur", "PM-019", "Prosedur Kaji Ulang Permintaan, Tender, dan Kontrak"},
        {"Prosedur", "PM-020", "Prosedur Pengendalian Data dan Sistem Informasi Laboratorium"},
        {"Instruksi Kerja", "IK-GAS-01", "Instruksi Kerja Analisis Komposisi Gas dengan GC"},
        {"Instruksi Kerja", "IK-GAS-02", "Instruksi Kerja Perhitungan Gross Heating Value"},
        {"Instruksi Kerja", "IK-GAS-03", "Instruksi Kerja Analisis Total Sulfur Gas Proses"},
        {"Instruksi Kerja", "IK-GAS-04", "Instruksi Kerja Pengukuran Dew Point Gas"},
        {"Instruksi Kerja", "IK-WET-01", "Instruksi Kerja Analisis BOD Air Limbah"},
        {"Instruksi Kerja", "IK-WET-02", "Instruksi Kerja Analisis COD Air Limbah"},
        {"Instruksi Kerja", "IK-WET-03", "Instruksi Kerja Analisis TSS dan TDS"},
        {"Instruksi Kerja", "IK-WET-04", "Instruksi Kerja Pengukuran pH dan Konduktivitas"},
        {"Instruksi Kerja", "IK-WET-05", "Instruksi Kerja Analisis Minyak dan Lemak"},
        {"Instruksi Kerja", "IK-ENV-01", "Instruksi Kerja Pengambilan Contoh Uji Air Limbah"},
        {"Instruksi Kerja", "IK-ENV-02", "Instruksi Kerja Pengambilan Contoh Uji Udara Ambien"},
        {"Instruksi Kerja", "IK-ENV-03", "Instruksi Kerja Pengukuran Emisi Cerobong"},
        {"Instruksi Kerja", "IK-ENV-04", "Instruksi Kerja Pengoperasian CEMS"},
        {"Instruksi Kerja", "IK-CAL-01", "Instruksi Kerja Kalibrasi Internal Neraca Analitik"},
        {"Instruksi Kerja", "IK-CAL-02", "Instruksi Kerja Verifikasi Harian pH Meter"},
        {"Instruksi Kerja", "IK-CAL-03", "Instruksi Kerja Verifikasi Termometer Laboratorium"},
        {"Instruksi Kerja", "IK-LAB-01", "Instruksi Kerja Pembuatan Larutan Standar"},
        {"Instruksi Kerja", "IK-LAB-02", "Instruksi Kerja Penanganan Alat Gelas Laboratorium"},
        {"Instruksi Kerja", "IK-LAB-03", "Instruksi Kerja Penyimpanan Reagen dan Bahan Kimia"},
        {"Instruksi Kerja", "IK-K3-01", "Instruksi Kerja Penanganan Tumpahan Bahan Kimia"},
        {"Formulir", "FL/ADK.01", "Formulir Laporan Temuan Ketidaksesuaian"},
        {"Formulir", "FL/ADK.02", "Formulir Check List Internal Audit Mutu Laboratorium"},
        {"Formulir", "FL/ADK.03", "Formulir Daftar Status Tindakan Perbaikan dan Pencegahan"},
        {"Formulir", "FL/ADK.04", "Formulir Agenda Audit Mutu Internal"},
        {"Formulir", "FL/ADK.05", "Formulir Surat Undangan Rapat"},
        {"Formulir", "FL/ADK.06", "Formulir Laporan Kaji Ulang Manajemen"},
        {"Formulir", "FL/ACT.03", "Formulir Permintaan Tindakan Perbaikan"},
        {"Formulir", "FL/FIL.01", "Formulir Notulen Rapat dan Daftar Hadir"},
        {"Formulir", "FL/LAB.01", "Formulir Penerimaan dan Registrasi Contoh Uji"},
        {"Formulir", "FL/LAB.02", "Formulir Logbook Kalibrasi Peralatan"},
        {"Standar / Acuan", "SNI-6989-SET", "Himpunan SNI 6989 Pengujian Kualitas Air"},
        {"Standar / Acuan", "ASTM-GAS-SET", "Himpunan ASTM Metode Uji Gas Alam dan LNG"},
        {"Standar / Acuan", "GPA-SET", "Himpunan Standar GPA Midstream untuk Gas dan LNG"},
        {"Dokumen Eksternal", "KAN-DP-01-34", "Pedoman KAN Kebijakan Ketertelusuran Hasil Pengukuran"},
        {"Dokumen Eksternal", "KAN-DP-01-35", "Pedoman KAN Uji Profisiensi dan Uji Banding"},
        {"Dokumen Eksternal", "PERMENLHK-P68", "Peraturan Menteri LHK tentang Baku Mutu Air Limbah Domestik"},
        {"Dokumen Eksternal", "PERMENLHK-P13", "Peraturan Menteri LHK tentang Baku Mutu Emisi Sumber Tidak Bergerak"},
        {"Dokumen Eksternal", "ISO-17025-2017", "ISO/IEC 17025:2017 General Requirements for Testing Laboratories"},
    };

    /** {nama kegiatan mutu, referensi prosedur, bulan CSV} */
    private static final String[][] KEGIATAN = {
        {"Kaji Ulang Manajemen", "PM-009", "6,12"},
        {"Audit Mutu Internal", "PM-008", "4,10"},
        {"Kaji Ulang Dokumen Mutu", "PM-001", "3,9"},
        {"Uji Banding Antarlaboratorium", "PM-017", "5"},
        {"Uji Profisiensi Parameter Gas", "PM-017", "8"},
        {"Uji Profisiensi Parameter Air", "PM-017", "8"},
        {"Kalibrasi Eksternal Peralatan Utama", "PM-004", "2,8"},
        {"Verifikasi Internal Neraca Analitik", "PM-004", "1,4,7,10"},
        {"Verifikasi Internal pH Meter", "PM-004", "1,4,7,10"},
        {"Pelatihan Refreshment ISO/IEC 17025", "PM-016", "3,11"},
        {"Penilaian Kompetensi Personel", "PM-016", "6"},
        {"Evaluasi Vendor dan Pemasok", "PM-012", "6,12"},
        {"Evaluasi Laboratorium Subkontrak", "PM-013", "6,12"},
        {"Survei Kepuasan Pelanggan", "PM-007", "7"},
        {"Pemantauan Sasaran Mutu", "PM-005", "1,2,3,4,5,6,7,8,9,10,11,12"},
        {"Pemeliharaan Preventif Peralatan Laboratorium", "PM-004", "2,5,8,11"},
        {"Kontrol Mutu Internal (Control Chart)", "PM-005", "1,2,3,4,5,6,7,8,9,10,11,12"},
        {"Asesmen Surveilans KAN", "PM-008", "9"},
    };

    /** {penyelenggara, skema, matriks} */
    private static final String[][] PT_SKEMA = {
        {"KAN", "Uji Profisiensi Kualitas Air Permukaan", "Air Permukaan"},
        {"KAN", "Uji Profisiensi Air Limbah Industri", "Air Limbah"},
        {"KLHK", "Uji Profisiensi Emisi Sumber Tidak Bergerak", "Emisi Cerobong"},
        {"BSN", "Uji Profisiensi Parameter Fisika Air", "Air Bersih"},
        {"LIPI / BRIN", "Uji Profisiensi Logam Berat dalam Air", "Air Limbah"},
        {"Sucofindo", "Uji Banding Komposisi Gas Alam", "Gas Alam"},
        {"Pertamina Research & Technology Center", "Uji Banding Gross Heating Value LNG", "LNG"},
        {"Lab Lingkungan Bontang", "Uji Banding Parameter BOD dan COD", "Air Limbah"},
        {"Asosiasi Laboratorium Lingkungan", "Uji Banding TSS dan TDS", "Air Limbah"},
        {"PT Surveyor Indonesia", "Uji Banding Total Sulfur Gas Proses", "Gas Proses"},
    };

    /** Laboratorium peserta uji banding antarlaboratorium. */
    private static final String[] PESERTA = {
        "PT Pupuk Kaltim (PKT)", "PT Pertamina Hulu Sanga-Sanga (PHSS)",
        "PT Pertamina Gas (PERTAGAS)", "PT Pertamina Hulu Kalimantan Timur",
        "PT Kaltim Nitrate Indonesia", "PT Sucofindo Balikpapan",
        "PT Surveyor Indonesia Samarinda", "Lab Lingkungan DLH Bontang",
    };

    /** {parameter, satuan, metode} */
    private static final String[][] PT_PARAM = {
        {"BOD5", "mg/L", "SNI 6989.72:2009"},
        {"COD", "mg/L", "SNI 6989.2:2019"},
        {"TSS", "mg/L", "SNI 6989.3:2019"},
        {"pH", "-", "SNI 6989.11:2019"},
        {"Minyak dan Lemak", "mg/L", "SNI 6989.10:2011"},
        {"Timbal (Pb)", "mg/L", "SNI 6989.8:2009"},
        {"Kadmium (Cd)", "mg/L", "SNI 6989.16:2009"},
        {"Amonia (NH3-N)", "mg/L", "SNI 06-6989.30-2005"},
        {"Metana (C1)", "%mol", "ASTM D1945-14"},
        {"Etana (C2)", "%mol", "ASTM D1945-14"},
        {"Propana (C3)", "%mol", "ASTM D1945-14"},
        {"Nitrogen (N2)", "%mol", "ASTM D1945-14"},
        {"Gross Heating Value", "BTU/scf", "GPA 2172-19"},
        {"Total Sulfur", "ppm", "ASTM D5504-20"},
        {"Partikulat", "mg/Nm3", "SNI 7117.12:2009"},
    };

    private final BlimsService svc;
    private final BlimsQmsMasifKit kit;
    private final BlimsQmsPtFolderController ptFolder;

    /* Struktur folder PT dibangun ulang lewat controller-nya sendiri
       (buatTahun) supaya susunan kategori dan subfolder hanya didefinisikan
       SATU KALI - di BlimsQmsPtFolderController.STRUKTUR. */
    public BlimsQmsMasifGovSeeder(BlimsService svc, BlimsQmsMasifKit kit,
                                  BlimsQmsPtFolderController ptFolder) {
        this.svc = svc;
        this.kit = kit;
        this.ptFolder = ptFolder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.kit.bolehJalan(LABEL)) {
            return;
        }
        int awal = this.kit.barisDibuat();
        LocalDate kini = LocalDate.now();

        this.aktaSk(kini);
        this.indukDokumen(kini);
        this.jadwalKegiatan(kini);
        this.monthlyReport(kini);
        this.kajiUlangManajemen(kini);
        this.kajiUlangDokumen(kini);
        this.ujiProfisiensi(kini);

        System.out.println("[" + LABEL + "] " + (this.kit.barisDibuat() - awal)
                + " baris dibuat (akta & sk, induk dokumen, jadwal, monthly report, KUM, KRD, uji profisiensi).");
    }

    /* ================================================================ akta & sk */

    private void aktaSk(LocalDate kini) {
        /* BlimsQmsDocSeeder sudah menaruh 4 dokumen legal client di sini pada
           setiap profil. Yang diperiksa adalah jumlahnya, bukan kosong/tidaknya,
           supaya seeder ini tetap idempoten tanpa menghapus data client. */
        if (this.svc.masters("QMS_DOC").size() > DOK_LEGAL.length / 2) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Active", "18"}, {"Expired", "6"}, {"Superseded", "5"}, {"Obsolete", "4"},
            {"Under Review", "3"}, {"Draft", "2"}, {"Archived", "2"},
        });

        for (int i = 0; i < DOK_LEGAL.length; i++) {
            String[] dk = DOK_LEGAL[i];
            int tahun = this.kit.antara(kini.getYear() - TAHUN_MUNDUR, kini.getYear());
            String nomor = "akta".equals(dk[0])
                    ? String.valueOf(this.kit.antara(1, 180))
                    : "tdp".equals(dk[0])
                        ? String.format("TDP-BADAK-%03d", Integer.valueOf(i + 10))
                        : String.format("%d/BP30/%d-%03d.00",
                                Integer.valueOf(this.kit.antara(100, 899)),
                                Integer.valueOf(tahun), Integer.valueOf(this.kit.antara(1, 999)));

            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_DOC")
                    .code("UJI-" + nomor)
                    .name(dk[2])
                    .c1(dk[1])
                    .c2(String.valueOf(tahun))
                    .c3(dk[0])
                    .c4("Laboratory & Environment Control")
                    .c5("")
                    .c6(this.kit.peluang(25) ? String.valueOf(this.kit.antara(2, 4)) : "")
                    .c7(this.tglKajiUlang(kini, status.get(i)))
                    .description("Dokumen legal " + dk[1].toLowerCase(java.util.Locale.ROOT)
                            + " yang menjadi dasar operasional Laboratory & Environment Control.")
                    .status(status.get(i)));

            this.docVersi("QMS_DOCVER", d.getId(), dk[2], tahun, "doc");
            this.docJejak("QMS_DOCLOG", d.getId(), tahun, kini);
        }
    }

    /**
     * Tanggal kaji ulang berikutnya ({@code c7}) dengan sebaran yang menyalakan
     * KEEMPAT keranjang di Tab Dokumen dashboard: sudah lewat, 1-7 hari,
     * 8-30 hari, dan lebih dari 30 hari - plus sebagian sengaja DIKOSONGKAN.
     *
     * <p>Yang dikosongkan itu penting: kaki kartu KPI menyebut "N dokumen belum
     * punya tanggal kaji ulang", dan kalimat itu tidak akan pernah teruji kalau
     * semua baris terisi.
     */
    private String tglKajiUlang(LocalDate kini, String status) {
        /* dokumen yang sudah mati tidak perlu dijadwalkan tinjau ulang */
        if ("Obsolete".equals(status) || "Archived".equals(status)
                || "Ditarik".equals(status) || "Superseded".equals(status)) {
            return "";
        }
        int undi = this.kit.antara(1, 100);
        if (undi <= 12) {
            return "";                                                   /* belum ditentukan */
        }
        if (undi <= 24) {
            return this.kit.tglAntara(kini.minusMonths(8), kini.minusDays(1))
                    .format(BlimsQmsMasifKit.F_TGL);                     /* overdue */
        }
        if (undi <= 34) {
            return kini.plusDays((long) this.kit.antara(1, 7)).format(BlimsQmsMasifKit.F_TGL);
        }
        if (undi <= 52) {
            return kini.plusDays((long) this.kit.antara(8, 30)).format(BlimsQmsMasifKit.F_TGL);
        }
        return kini.plusDays((long) this.kit.antara(31, 400)).format(BlimsQmsMasifKit.F_TGL);
    }

    /* =========================================================== induk dokumen */

    private void indukDokumen(LocalDate kini) {
        if (!this.svc.masters("QMS_INDUK").isEmpty()) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Berlaku", "34"}, {"Kadaluarsa", "8"}, {"Ditarik", "7"},
            {"Dalam Peninjauan", "6"}, {"Draft", "5"},
        });
        String[] retensi = {"3 tahun", "5 tahun", "7 tahun", "10 tahun", "Permanen"};

        for (int i = 0; i < INDUK.length; i++) {
            String[] dk = INDUK[i];
            int tahun = this.kit.antara(kini.getYear() - TAHUN_MUNDUR, kini.getYear());
            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_INDUK")
                    .code(dk[1])
                    .name(dk[2])
                    .c1(dk[0])
                    .c2(this.kit.pilih(BlimsQmsMasifKit.BAGIAN))
                    .c3("Laboratory, QA, Arsip Mutu")
                    .c4(this.kit.pilih(retensi))
                    .c5("")
                    .c7(this.tglKajiUlang(kini, status.get(i)))
                    .description("Terdaftar pada daftar induk dokumen mutu Laboratory & Environment Control.")
                    .status(status.get(i)));

            this.docVersi("QMS_INDUKVER", d.getId(), dk[2], tahun, "induk");
            this.docJejak("QMS_INDUKLOG", d.getId(), tahun, kini);
        }
    }

    /**
     * 1-4 versi dokumen. Tepat satu {@code c6="Y"}; sisanya {@code "N"} +
     * {@code Superseded}. Nomor revisinya dua digit ("01", "02") mengikuti
     * {@code nextRev()} di controller Akta &amp; SK maupun Induk Dokumen.
     */
    private void docVersi(String module, Long indukId, String judul, int tahunAwal, String jenis) {
        int versi = this.kit.antara(1, 4);
        for (int v = 1; v <= versi; v++) {
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            boolean terakhir = v == versi;
            LocalDate terbit = LocalDate.of(tahunAwal, 1, 1).plusMonths((long) (v - 1) * 14L)
                    .plusDays((long) this.kit.antara(0, 300));
            this.kit.simpan(this.kit.b(module).parentId(indukId)
                    .code(String.format("%02d", Integer.valueOf(v)))
                    .name(ringkas(judul) + " rev " + String.format("%02d", Integer.valueOf(v)) + ".pdf")
                    .c1(berkas)
                    .c2(terbit.format(BlimsQmsMasifKit.F_TGL))
                    .c3(terbit.plusDays((long) this.kit.antara(3, 30)).format(BlimsQmsMasifKit.F_TGL))
                    .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c5(this.kit.waktuKerja(terbit).format(BlimsQmsMasifKit.F_WAKTU))
                    .c6(terakhir ? "Y" : "N")
                    .description(v == 1 ? "Terbitan awal." : "Revisi menyesuaikan perubahan " + jenis + " terkait.")
                    .status(terakhir ? "Active" : "Superseded"));
        }
    }

    private void docJejak(String module, Long indukId, int tahunAwal, LocalDate kini) {
        LocalDate dasar = LocalDate.of(tahunAwal, this.kit.antara(1, 12), this.kit.antara(1, 28));
        this.kit.jejak(module, indukId, "Create", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                this.kit.waktuKerja(dasar), "Dokumen didaftarkan.");
        int n = this.kit.antara(1, 3);
        for (int i = 0; i < n; i++) {
            this.kit.jejak(module, indukId, this.kit.peluang(50) ? "Revision" : "Status",
                    this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                    this.kit.waktuKerja(this.kit.tglAntara(dasar, kini)),
                    "Pemutakhiran dokumen oleh Document Controller.");
        }
    }

    /* =========================================================== jadwal kegiatan */

    private void jadwalKegiatan(LocalDate kini) {
        /* BlimsQmsJadwalSeeder sudah memasukkan jadwal 2024 dari berkas client.
           Tahun itu dilewati supaya tidak bentrok dengan aturan satu jadwal per tahun. */
        List<String> tahunTerpakai = new ArrayList<String>();
        for (BlimsMasterItem j : this.svc.masters("QMS_JADWAL")) {
            tahunTerpakai.add(nz(j.getC1()));
        }
        String[] alur = {"Approved", "Approved", "Approved", "Approved",
                         "Under Review", "Submitted", "Revision Required", "Rejected"};

        int ke = 0;
        for (int t = kini.getYear() - TAHUN_MUNDUR; t <= kini.getYear(); t++) {
            String tahun = String.valueOf(t);
            if (tahunTerpakai.contains(tahun)) {
                continue;
            }
            String status = alur[Math.min(ke, alur.length - 1)];
            ke++;
            LocalDate terbit = LocalDate.of(t, 1, this.kit.antara(3, 20));

            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_JADWAL")
                    .code("UJI-FL/ADK.12-" + tahun)
                    .name("Jadwal Kegiatan Mutu Laboratorium Tahun " + tahun)
                    .c1(tahun)
                    .c2(String.format("%02d", Integer.valueOf(this.kit.antara(1, 3))))
                    .c3(String.format("%02d", Integer.valueOf(this.kit.antara(0, 2))))
                    .c4(terbit.format(BlimsQmsMasifKit.F_TGL))
                    .c5("FL/ADK.12")
                    .c6("")
                    .description("Rencana kegiatan mutu Laboratory & Environment Control tahun " + tahun
                            + " sesuai program jaminan mutu ISO/IEC 17025:2017.")
                    .status(status)
                    .orderNo(Integer.valueOf(t)));

            this.jadwalButir(d.getId(), t, kini);
            this.jadwalVersi(d.getId(), tahun, terbit);
            this.jadwalJejak(d.getId(), status, terbit);
        }
    }

    private void jadwalButir(Long indukId, int tahun, LocalDate kini) {
        for (int i = 0; i < KEGIATAN.length; i++) {
            String[] k = KEGIATAN[i];
            String bulanPertama = k[2].split(",")[0];
            LocalDate mulai = LocalDate.of(tahun, Integer.parseInt(bulanPertama), this.kit.antara(1, 25));
            LocalDate selesai = mulai.plusDays((long) this.kit.antara(0, 12));

            String status;
            if (selesai.isBefore(kini)) {
                status = this.kit.peluang(82) ? "Completed" : this.kit.peluang(60) ? "Delayed" : "Cancelled";
            } else if (mulai.isBefore(kini)) {
                status = "In Progress";
            } else {
                status = "Planned";
            }

            this.kit.simpan(this.kit.b("QMS_JADWALITEM").parentId(indukId)
                    .name(k[0])
                    .code(k[1])
                    .c1(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .c2(mulai.format(BlimsQmsMasifKit.F_TGL))
                    .c3(selesai.format(BlimsQmsMasifKit.F_TGL))
                    .c4(k[2])
                    .c5(status)
                    .description("Mengacu " + k[1] + ".")
                    .orderNo(Integer.valueOf(i + 1)));
        }
    }

    private void jadwalVersi(Long indukId, String tahun, LocalDate terbit) {
        int versi = this.kit.peluang(40) ? 2 : 1;
        for (int v = 1; v <= versi; v++) {
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            boolean terakhir = v == versi;
            LocalDate tgl = terbit.plusMonths((long) (v - 1) * 6L);
            this.kit.simpan(this.kit.b("QMS_JADWALVER").parentId(indukId)
                    .name("Jadwal Kegiatan Mutu " + tahun + " rev " + (v - 1) + ".pdf")
                    .c1(berkas)
                    .c2(String.format("%02d", Integer.valueOf(1)))
                    .c3(String.format("%02d", Integer.valueOf(v - 1)))
                    .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c5(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                    .c6(terakhir ? "Y" : "N")
                    .description(v == 1 ? "Terbitan awal jadwal tahunan." : "Revisi penjadwalan ulang kegiatan.")
                    .status(terakhir ? "Active" : "Superseded"));
        }
    }

    /**
     * Jejak alur persetujuan yang KONSISTEN dengan
     * {@code BlimsQmsJadwalController.transitionTarget()} - setiap baris jejak
     * adalah transisi yang benar-benar sah, sehingga riwayatnya bisa ditelusuri
     * mundur sampai Draft tanpa langkah yang mustahil.
     */
    private void jadwalJejak(Long indukId, String status, LocalDate terbit) {
        LocalDateTime t = this.kit.waktuKerja(terbit);
        this.kit.jejakWorkflow("QMS_JADWALLOG", indukId, "Buat", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                t, "", "Draft", "Jadwal disusun.");
        if ("Draft".equals(status)) {
            return;
        }
        t = t.plusDays(3L);
        this.kit.jejakWorkflow("QMS_JADWALLOG", indukId, "Ajukan untuk Review", "manager",
                t, "Draft", "Submitted", "Diajukan ke Manajer Mutu.");
        if ("Submitted".equals(status)) {
            return;
        }
        t = t.plusDays(2L);
        this.kit.jejakWorkflow("QMS_JADWALLOG", indukId, "Mulai Review", "reviewer",
                t, "Submitted", "Under Review", "Review dimulai.");
        if ("Under Review".equals(status)) {
            return;
        }
        t = t.plusDays(4L);
        if ("Revision Required".equals(status)) {
            this.kit.jejakWorkflow("QMS_JADWALLOG", indukId, "Minta Revisi", "reviewer",
                    t, "Under Review", "Revision Required",
                    "Bulan pelaksanaan audit internal perlu disesuaikan dengan jadwal asesmen KAN.");
        } else if ("Rejected".equals(status)) {
            this.kit.jejakWorkflow("QMS_JADWALLOG", indukId, "Tolak", "reviewer",
                    t, "Under Review", "Rejected",
                    "Jadwal belum memuat kegiatan uji profisiensi wajib tahunan.");
        } else {
            this.kit.jejakWorkflow("QMS_JADWALLOG", indukId, "Setujui", "manager",
                    t, "Under Review", "Approved", "Jadwal disetujui dan berlaku.");
        }
    }

    /* =========================================================== monthly report */

    private void monthlyReport(LocalDate kini) {
        /* Ambang: BlimsQmsExtraSeeder (@Order 79) sudah membuat 2 laporan. */
        if (this.svc.masters("QMS_MREPORT").size() > 5) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Approved", "48"}, {"Final", "16"}, {"Draft", "12"}, {"Ditarik", "4"},
        });

        /* Pasangan (tahun, bulan) yang SUDAH ada - BlimsQmsExtraSeeder (@Order 79)
           menaruh dua laporan 2026. Controller menolak duplikat (tahun, bulan),
           jadi menimpanya berarti membuat keadaan yang tidak bisa dicapai lewat
           UI: dua laporan untuk bulan yang sama. */
        List<String> bulanTerpakai = new ArrayList<String>();
        for (BlimsMasterItem m : this.svc.masters("QMS_MREPORT")) {
            bulanTerpakai.add(nz(m.getC1()) + "|" + nz(m.getC2()));
        }

        /* mundur bulan demi bulan dari bulan lalu; bulan yang sudah terisi
           DILEWATI tanpa memakai jatah status, supaya jumlah barisnya tetap. */
        List<Integer> tahunDipakai = new ArrayList<Integer>();
        LocalDate kursor = kini.withDayOfMonth(1).minusMonths(1L);
        for (int i = 0; i < status.size(); ) {
            int tahun = kursor.getYear();
            int bulan = kursor.getMonthValue();
            if (bulanTerpakai.contains(tahun + "|" + bulan)) {
                kursor = kursor.minusMonths(1L);
                continue;
            }
            i++;
            if (!tahunDipakai.contains(Integer.valueOf(tahun))) {
                tahunDipakai.add(Integer.valueOf(tahun));
            }
            String st = status.get(i - 1);
            int sampel = this.kit.antara(310, 520);
            String namaBulan = MONTHS[bulan - 1];

            BlimsMasterItem r = this.kit.simpan(this.kit.b("QMS_MREPORT")
                    .code(String.format("UJI-LAP/LAB/%d/%02d", Integer.valueOf(tahun), Integer.valueOf(bulan)))
                    .name("Laporan Bulanan Laboratorium " + namaBulan + " " + tahun)
                    .c1(String.valueOf(tahun))
                    .c2(String.valueOf(bulan))
                    .c3("Laporan Bulanan")
                    .c4("Laboratory & Environment Control")
                    .c5("")
                    .description("Ringkasan kinerja operasional laboratorium bulan " + namaBulan + " " + tahun
                            + ": " + sampel + " contoh uji diselesaikan, On-Time Completion "
                            + this.kit.antara(94, 99) + "." + this.kit.antara(0, 9) + "%, zero accident.")
                    .status(st)
                    .orderNo(Integer.valueOf(tahun * 100 + bulan)));

            this.mreportVersi(r.getId(), namaBulan, tahun, bulan, st);
            if (this.kit.peluang(25)) {
                this.mreportIsi(r, namaBulan, tahun, sampel);
            }
            LocalDate terbit = LocalDate.of(tahun, bulan, 1).plusMonths(1L).withDayOfMonth(this.kit.antara(3, 12));
            this.kit.jejak("QMS_MREPORTLOG", r.getId(), "Create", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                    this.kit.waktuKerja(terbit), "Laporan bulanan dibuat.");
            if (!"Draft".equals(st)) {
                this.kit.jejak("QMS_MREPORTLOG", r.getId(), "Status", "manager",
                        this.kit.waktuKerja(terbit.plusDays((long) this.kit.antara(1, 8))),
                        "Status laporan diubah menjadi " + st + ".");
            }
            kursor = kursor.minusMonths(1L);
        }

        /* QMS_MRYEAR membuat tab tahun muncul walau belum ada laporannya.
           SENGAJA tidak menambah tahun depan: BlimsQmsMreportController.list()
           memilih tahun TERBESAR sebagai tab bawaan, jadi satu tab kosong di
           masa depan membuat halaman ini terlihat kosong waktu pertama dibuka -
           kebalikan dari tujuan seluruh data ini. */
        for (Integer t : tahunDipakai) {
            this.kit.simpan(this.kit.b("QMS_MRYEAR")
                    .name(String.valueOf(t))
                    .c1(String.valueOf(t))
                    .status("Active")
                    .orderNo(t));
        }
    }

    private void mreportVersi(Long indukId, String namaBulan, int tahun, int bulan, String statusInduk) {
        int versi = this.kit.peluang(35) ? 2 : 1;
        for (int v = 1; v <= versi; v++) {
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            boolean terakhir = v == versi;
            LocalDate tgl = LocalDate.of(tahun, bulan, 1).plusMonths(1L)
                    .withDayOfMonth(this.kit.antara(3, 20)).plusMonths((long) (v - 1));
            /* "Signed" hanya dipakai jalur sign-upload dan selalu berujung Approved. */
            String st = !terakhir ? "Superseded"
                    : "Approved".equals(statusInduk) && this.kit.peluang(40) ? "Signed" : "Active";
            this.kit.simpan(this.kit.b("QMS_MREPORTVER").parentId(indukId)
                    .code("Rev." + String.format("%02d", Integer.valueOf(v - 1)))
                    .name("Laporan Bulanan Lab " + namaBulan + " " + tahun + ".pdf")
                    .c1(berkas)
                    .c2(tgl.format(BlimsQmsMasifKit.F_TGL))
                    .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c5(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                    .c6(terakhir ? "Y" : "N")
                    .description("Signed".equals(st)
                            ? "Ditandatangani oleh Laboratory Manager via B-Sign."
                            : v == 1 ? "Unggahan awal laporan bulanan." : "Revisi angka kinerja bulan berjalan.")
                    .status(st));
        }
    }

    /**
     * Isi laporan "tulis langsung". Berkas HTML-nya ada di disk dengan nama yang
     * sudah ditentukan controller ({@code mreport-body-&lt;id&gt;.html}) karena
     * isinya jauh melewati batas lebar kolom.
     */
    private void mreportIsi(BlimsMasterItem r, String namaBulan, int tahun, int sampel) {
        String namaBerkas = "mreport-body-" + r.getId() + ".html";
        StringBuilder isi = new StringBuilder();
        isi.append("<h2>Laporan Bulanan Laboratorium ").append(namaBulan).append(' ').append(tahun).append("</h2>");
        isi.append("<h3>1. Ringkasan Kinerja</h3><p>Sepanjang ").append(namaBulan).append(' ').append(tahun)
           .append(", Laboratory &amp; Environment Control menyelesaikan <b>").append(sampel)
           .append("</b> contoh uji dengan On-Time Completion ").append(this.kit.antara(94, 99))
           .append("%. Tidak terdapat kecelakaan kerja maupun tumpahan bahan kimia.</p>");
        isi.append("<h3>2. Pengujian per Laboratorium</h3><ul>")
           .append("<li>Gas Laboratory: ").append(this.kit.antara(120, 220)).append(" contoh uji</li>")
           .append("<li>Wet Laboratory: ").append(this.kit.antara(90, 180)).append(" contoh uji</li>")
           .append("<li>Environment Control: ").append(this.kit.antara(40, 120)).append(" contoh uji</li></ul>");
        isi.append("<h3>3. Jaminan Mutu</h3><p>Kontrol mutu internal dijalankan melalui control chart untuk "
                + "parameter utama. Seluruh peralatan kritis berada dalam masa kalibrasi yang berlaku.</p>");
        isi.append("<h3>4. Kendala dan Tindak Lanjut</h3><p>")
           .append(this.kit.peluang(50)
                   ? "Keterlambatan pengiriman gas standar kalibrasi menyebabkan penjadwalan ulang dua batch analisis GC."
                   : "Tidak terdapat kendala berarti pada bulan pelaporan.")
           .append("</p>");

        String ditulis = this.kit.tulisBerkas(namaBerkas, isi.toString());
        if (ditulis == null) {
            return;
        }
        LocalDate tgl = LocalDate.of(tahun, 1, 1).plusDays((long) this.kit.antara(0, 300));
        this.kit.simpan(this.kit.b("QMS_MREPORTBODY").parentId(r.getId())
                .name("Isi Laporan")
                .c1(ditulis)
                .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                .c5(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                .status("Active"));
    }

    /* ====================================================== kaji ulang manajemen */

    private void kajiUlangManajemen(LocalDate kini) {
        List<String> tahunTerpakai = new ArrayList<String>();
        for (BlimsMasterItem k : this.svc.masters("QMS_KUM")) {
            tahunTerpakai.add(nz(k.getC1()));
        }
        String[] alur = {"Approved", "Approved", "Approved", "Approved",
                         "Approved", "Under Review", "Submitted", "Revision Required"};

        String[][] agenda = {
            {"Tindak lanjut hasil kaji ulang manajemen sebelumnya", "Tindak Lanjut"},
            {"Perubahan isu internal dan eksternal yang relevan", "Konteks Organisasi"},
            {"Pencapaian sasaran mutu laboratorium", "Sasaran Mutu"},
            {"Hasil audit mutu internal dan asesmen eksternal", "Audit Mutu"},
            {"Umpan balik dan keluhan pelanggan", "Pelanggan"},
            {"Hasil uji banding dan uji profisiensi", "Jaminan Mutu"},
            {"Kecukupan sumber daya personel dan peralatan", "Sumber Daya"},
            {"Status tindak lanjut temuan audit", "Tindak Lanjut Temuan"},
        };
        String[][] tindakan = {
            {"Penyusunan buffer stock reagen kromatografi untuk 3 bulan operasional", "Ahmad Fauzi"},
            {"Peremajaan sensor detektor CEMS cerobong boiler bersama vendor", "Rudi Hartono"},
            {"Penambahan satu personel analis untuk Gas Laboratory", "Citra Ayu Lestari"},
            {"Percepatan penyelesaian temuan audit internal yang masih terbuka", "Bambang Suryono"},
            {"Pengajuan perluasan ruang lingkup akreditasi parameter logam berat", "Citra Ayu Lestari"},
        };

        for (int t = kini.getYear() - TAHUN_MUNDUR, ke = 0; t <= kini.getYear(); t++) {
            String tahun = String.valueOf(t);
            if (tahunTerpakai.contains(tahun)) {
                continue;
            }
            String status = alur[Math.min(ke, alur.length - 1)];
            ke++;
            LocalDate rapat = LocalDate.of(t, this.kit.antara(5, 12), this.kit.antara(5, 25));

            BlimsMasterItem k = this.kit.simpan(this.kit.b("QMS_KUM")
                    .code("UJI-KUM-" + tahun)
                    .name("Kaji Ulang Manajemen Laboratorium Tahun " + tahun)
                    .c1(tahun)
                    .c2(rapat.format(BlimsQmsMasifKit.F_TGL))
                    .c3("FL/ADK.06")
                    .c4("Ruang Rapat Utama Laboratory & Environment Control")
                    .c5(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .description("Tinjauan menyeluruh penerapan ISO/IEC 17025:2017 tahun " + tahun + ".")
                    .status(status)
                    .orderNo(Integer.valueOf(t)));

            this.slotBerkas("QMS_KUMFILE", k.getId(), SLOT_KUM, SLOT_LABEL_KUM, tahun, rapat, status);

            for (int a = 0; a < agenda.length; a++) {
                this.kit.simpan(this.kit.b("QMS_KUMAGENDA").parentId(k.getId())
                        .name(agenda[a][0])
                        .c1(agenda[a][1])
                        .description("Dibahas dalam rapat kaji ulang manajemen " + tahun
                                + " dan dituangkan dalam notulen rapat.")
                        .orderNo(Integer.valueOf(a + 1)));
            }

            int jml = this.kit.antara(4, 6);
            for (int a = 0; a < jml; a++) {
                String[] tn = tindakan[a % tindakan.length];
                LocalDate target = rapat.plusMonths((long) this.kit.antara(1, 8));
                String stAksi;
                if (target.isBefore(kini)) {
                    stAksi = this.kit.peluang(75) ? "Done" : this.kit.peluang(50) ? "In Progress" : "Cancelled";
                } else {
                    stAksi = this.kit.peluang(55) ? "In Progress" : "Open";
                }
                this.kit.simpan(this.kit.b("QMS_KUMACTION").parentId(k.getId())
                        .name(tn[0])
                        .code(tn[1])
                        .c1(target.format(BlimsQmsMasifKit.F_TGL))
                        .c2(stAksi)
                        .c3("Done".equals(stAksi)
                                ? this.kit.tglAntara(rapat, target).format(BlimsQmsMasifKit.F_TGL) : "")
                        .description("Tindak lanjut hasil kaji ulang manajemen " + tahun + ".")
                        .orderNo(Integer.valueOf(a + 1)));
            }

            this.kumJejak(k.getId(), status, rapat);
        }
    }

    private void kumJejak(Long indukId, String status, LocalDate rapat) {
        LocalDateTime t = this.kit.waktuKerja(rapat.minusDays(20L));
        this.kit.jejakWorkflow("QMS_KUMLOG", indukId, "Buat", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                t, "", "Draft", "Paket kaji ulang manajemen dibuat.");
        if ("Draft".equals(status)) {
            return;
        }
        t = t.plusDays(25L);
        this.kit.jejakWorkflow("QMS_KUMLOG", indukId, "Ajukan untuk Review", "manager",
                t, "Draft", "Submitted", "Kelengkapan lima dokumen wajib terpenuhi.");
        if ("Submitted".equals(status)) {
            return;
        }
        t = t.plusDays(3L);
        this.kit.jejakWorkflow("QMS_KUMLOG", indukId, "Mulai Review", "reviewer",
                t, "Submitted", "Under Review", "Review notulen dan tindak lanjut dimulai.");
        if ("Under Review".equals(status)) {
            return;
        }
        t = t.plusDays(5L);
        if ("Revision Required".equals(status)) {
            this.kit.jejakWorkflow("QMS_KUMLOG", indukId, "Minta Revisi", "reviewer",
                    t, "Under Review", "Revision Required",
                    "Daftar tindak lanjut belum mencantumkan target penyelesaian.");
        } else {
            this.kit.jejakWorkflow("QMS_KUMLOG", indukId, "Setujui", "manager",
                    t, "Under Review", "Approved", "Kaji ulang manajemen disahkan.");
        }
    }

    /* ======================================================== kaji ulang dokumen */

    private void kajiUlangDokumen(LocalDate kini) {
        List<String> tahunTerpakai = new ArrayList<String>();
        for (BlimsMasterItem k : this.svc.masters("QMS_KRD")) {
            tahunTerpakai.add(nz(k.getC1()));
        }
        String[] alur = {"Approved", "Approved", "Approved", "Approved", "Approved", "Final", "Final", "Draft"};

        for (int t = kini.getYear() - TAHUN_MUNDUR, ke = 0; t <= kini.getYear(); t++) {
            String tahun = String.valueOf(t);
            if (tahunTerpakai.contains(tahun)) {
                continue;
            }
            String status = alur[Math.min(ke, alur.length - 1)];
            ke++;
            LocalDate rapat = LocalDate.of(t, this.kit.antara(3, 10), this.kit.antara(5, 25));

            BlimsMasterItem k = this.kit.simpan(this.kit.b("QMS_KRD")
                    .code("UJI-KRD-" + tahun)
                    .name("Kaji Ulang Dokumen Mutu Tahun " + tahun)
                    .c1(tahun)
                    .c2(rapat.format(BlimsQmsMasifKit.F_TGL))
                    .c3("FL/ADK.05")
                    .c4("Ruang Rapat Laboratory & Environment Control")
                    .c5(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .description("Peninjauan kesesuaian dan kemutakhiran seluruh dokumen mutu tahun " + tahun + ".")
                    .status(status)
                    .orderNo(Integer.valueOf(t)));

            this.slotBerkas("QMS_KRDFILE", k.getId(), SLOT_KRD, SLOT_LABEL_KRD, tahun, rapat, status);
        }
    }

    /**
     * Lima slot dokumen wajib (KUM dan KRD memakai pola yang sama). Paket yang
     * sudah disetujui dibuat lengkap 5/5 karena {@code BlimsQmsKumController}
     * menolak pengajuan bila kelengkapannya belum 100% - paket Approved dengan
     * slot bolong adalah keadaan yang tidak bisa dicapai lewat UI.
     */
    private void slotBerkas(String module, Long indukId, String[][] slot, String[] label,
                            String tahun, LocalDate rapat, String status) {
        boolean lengkap = "Approved".equals(status) || "Final".equals(status)
                || "Under Review".equals(status) || "Submitted".equals(status);
        int jml = lengkap ? slot.length : this.kit.antara(1, slot.length - 1);
        for (int s = 0; s < jml; s++) {
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            this.kit.simpan(this.kit.b(module).parentId(indukId)
                    .code(slot[s][0])
                    .name(label[s] + " " + tahun + ".pdf")
                    .c1(berkas)
                    .c2(slot[s][1])
                    .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c4(this.kit.waktuKerja(rapat).format(BlimsQmsMasifKit.F_WAKTU))
                    .c6("Y")
                    .status("Active"));
        }
    }

    /* ========================================================= uji profisiensi */

    /**
     * Struktur folder Uji Profisiensi &amp; Uji Banding (alur D, 23 Sep 2026).
     *
     * <p>Menggantikan seeder tabel datar {@code QMS_PT} yang lama. Kelengkapan
     * checklist sengaja BERVARIASI - ada folder 8/8, ada yang baru 2/8 - supaya
     * indikator kelengkapan di layar benar-benar ada yang ditunjukkan. Folder
     * tahun berjalan dibiarkan paling kosong, seperti keadaan sebenarnya.
     */
    private void ujiProfisiensi(LocalDate kini) {
        if (!this.svc.masters("QMS_PTFOLDER").isEmpty()) {
            return;
        }
        int tahunAwal = kini.getYear() - 4;
        for (int t = tahunAwal; t <= kini.getYear(); t++) {
            this.ptFolder.buatTahun(BlimsQmsPtFolderController.UP, t);
            this.ptFolder.buatTahun(BlimsQmsPtFolderController.UB, t);
        }
        /*
         * buatTahun() adalah metode controller yang juga dipakai pengguna
         * sungguhan, jadi barisnya tidak membawa penanda seeder. Distempel di
         * sini supaya sql/dev_hapus_dummy_qms.sql ikut menyapunya - tanpa ini
         * 80 baris QMS_PTFOLDER tertinggal sesudah pembersihan, dan penjaga
         * "sudah ada isinya" di atas membuat seeder tidak pernah mengisinya
         * lagi: folder kosong permanen yang tidak bisa dihapus dari layar.
         */
        for (BlimsMasterItem f : this.svc.masters("QMS_PTFOLDER")) {
            if (!BlimsQmsMasifKit.PENANDA.equals(f.getC9())) {
                f.setC9(BlimsQmsMasifKit.PENANDA);
                this.svc.save(f);
            }
        }

        /* isi checklist + peserta pada folder terdalam */
        for (BlimsMasterItem f : this.svc.masters("QMS_PTFOLDER")) {
            if (!this.svc.children("QMS_PTFOLDER", f.getId()).isEmpty()) {
                continue;   /* folder kategori yang punya subfolder tidak menyimpan dokumen */
            }
            int tahun;
            try {
                tahun = Integer.parseInt(nz(f.getC2()));
            } catch (Exception e) {
                continue;
            }
            /* tahun lampau cenderung lengkap, tahun berjalan baru sebagian */
            int jml = tahun < kini.getYear()
                    ? this.kit.antara(5, BlimsQmsPtFolderController.SLOTS.length)
                    : this.kit.antara(0, 4);
            LocalDate dasar = LocalDate.of(tahun, this.kit.antara(2, 11), this.kit.antara(1, 28));
            for (int s2 = 0; s2 < jml; s2++) {
                String berkas = this.kit.berkasBerikut();
                if (berkas == null) {
                    break;
                }
                String[] slot = BlimsQmsPtFolderController.SLOTS[s2];
                this.kit.simpan(this.kit.b("QMS_PTDOC").parentId(f.getId())
                        .code(slot[0]).c2(slot[1])
                        .name(slot[1] + " " + nz(f.getName()) + " " + tahun + ".pdf")
                        .c1(berkas)
                        .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                        .c4(this.kit.waktuKerja(dasar).format(BlimsQmsMasifKit.F_WAKTU))
                        .c6("Y").status("Active"));
            }

            /* Hasil peserta hanya pada Uji Banding - di situlah laboratorium lain
               ikut serta dan berkasnya masuk per peserta. */
            if (BlimsQmsPtFolderController.UB.equals(nz(f.getC1())) && jml > 2) {
                int np = this.kit.antara(2, 5);
                for (int k = 0; k < np; k++) {
                    String berkas = this.kit.berkasBerikut();
                    if (berkas == null) {
                        break;
                    }
                    String peserta = PESERTA[this.kit.acakInt(PESERTA.length)];
                    this.kit.simpan(this.kit.b("QMS_PTPESERTA").parentId(f.getId())
                            .name("Hasil " + peserta + " " + tahun + ".pdf")
                            .c1(berkas)
                            .c5(peserta)
                            .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                            .c4(this.kit.waktuKerja(dasar).format(BlimsQmsMasifKit.F_WAKTU))
                            .orderNo(Integer.valueOf(k + 1)).status("Active"));
                }
            }
        }
    }

    /* ==================================================================== util */

    /** memendekkan judul panjang supaya nama berkas tetap masuk akal di layar. */
    private static String ringkas(String judul) {
        String s = nz(judul);
        return s.length() <= 45 ? s : s.substring(0, 45).trim();
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
