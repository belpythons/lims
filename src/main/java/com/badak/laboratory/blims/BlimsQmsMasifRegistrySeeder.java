package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Data dummy masif QMS - kategori <b>Form &amp; Record</b> (Forms, Records,
 * Templates) dan <b>External Laboratory &amp; Vendor</b> (Laboratorium
 * Subkontrak, Vendor Evaluation).
 *
 * <p>Dua hal yang khas di sini:
 * <ul>
 *   <li><b>{@code QMS_RECFILE} bersifat tambah-terus, bukan berversi.</b> Semua
 *       barisnya {@code c6="Y"} dan tidak ada yang di-Superseded - rekaman
 *       memang menumpuk per periode, tidak saling menggantikan. Beda dengan
 *       {@code QMS_FORMVER}/{@code QMS_TEMPLATEVER} yang hanya boleh punya satu
 *       versi aktif.</li>
 *   <li><b>{@code QMS_VENDOR.c4/c5/c6} adalah salinan hasil evaluasi terakhir.</b>
 *       Controller menghitung ulang ketiganya dari anak ber-{@code orderNo}
 *       tertinggi setiap kali evaluasi disimpan. Seeder ini melakukan hal yang
 *       sama di akhir, kalau tidak layar daftar vendor menampilkan skor yang
 *       tidak cocok dengan riwayat evaluasinya sendiri.</li>
 * </ul>
 *
 * <p>Sebagian vendor sengaja dibuat dengan periode evaluasi terakhir BUKAN tahun
 * berjalan, karena itulah yang dihitung dashboard sebagai "vendor perlu
 * dievaluasi" dan dimunculkan lonceng notifikasi.
 */
@Component
@Order(value = 84)
public class BlimsQmsMasifRegistrySeeder implements CommandLineRunner {

    private static final String LABEL = "blims.seed-qms-masif/registry";

    /** {judul formulir, kategori, prosedur terkait, departemen} */
    private static final String[][] FORM = {
        {"Formulir Penerimaan dan Registrasi Contoh Uji", "Rekaman Mutu", "PM-003", "Reception"},
        {"Formulir Pengambilan Contoh Uji Air Limbah", "Pengambilan Sampel", "IK-ENV-01", "Environment Control"},
        {"Formulir Pengambilan Contoh Uji Udara Ambien", "Pengambilan Sampel", "IK-ENV-02", "Environment Control"},
        {"Formulir Pengambilan Contoh Uji Emisi Cerobong", "Pengambilan Sampel", "IK-ENV-03", "Environment Control"},
        {"Formulir Rantai Pengamanan Contoh (Chain of Custody)", "Pengambilan Sampel", "PM-003", "Environment Control"},
        {"Worksheet Analisis Komposisi Gas", "Pengujian / Worksheet", "IK-GAS-01", "Gas Laboratory"},
        {"Worksheet Perhitungan Gross Heating Value", "Pengujian / Worksheet", "IK-GAS-02", "Gas Laboratory"},
        {"Worksheet Analisis Total Sulfur", "Pengujian / Worksheet", "IK-GAS-03", "Gas Laboratory"},
        {"Worksheet Analisis BOD", "Pengujian / Worksheet", "IK-WET-01", "Wet Laboratory"},
        {"Worksheet Analisis COD", "Pengujian / Worksheet", "IK-WET-02", "Wet Laboratory"},
        {"Worksheet Analisis TSS dan TDS", "Pengujian / Worksheet", "IK-WET-03", "Wet Laboratory"},
        {"Worksheet Pengukuran pH dan Konduktivitas", "Pengujian / Worksheet", "IK-WET-04", "Wet Laboratory"},
        {"Worksheet Analisis Minyak dan Lemak", "Pengujian / Worksheet", "IK-WET-05", "Wet Laboratory"},
        {"Worksheet Analisis Logam Berat", "Pengujian / Worksheet", "PM-014", "Wet Laboratory"},
        {"Formulir Logbook Kalibrasi Peralatan", "Kalibrasi", "PM-004", "Maintenance & Calibration"},
        {"Formulir Verifikasi Harian Neraca Analitik", "Kalibrasi", "IK-CAL-01", "Wet Laboratory"},
        {"Formulir Verifikasi Harian pH Meter", "Kalibrasi", "IK-CAL-02", "Wet Laboratory"},
        {"Formulir Verifikasi Termometer Laboratorium", "Kalibrasi", "IK-CAL-03", "Maintenance & Calibration"},
        {"Formulir Permintaan Kalibrasi Eksternal", "Kalibrasi", "PM-004", "Maintenance & Calibration"},
        {"Formulir Pemeliharaan Preventif Gas Chromatograph", "Pemeliharaan Alat", "PM-004", "Maintenance & Calibration"},
        {"Formulir Pemeliharaan Preventif Spektrofotometer", "Pemeliharaan Alat", "PM-004", "Maintenance & Calibration"},
        {"Formulir Laporan Kerusakan Peralatan", "Pemeliharaan Alat", "PM-004", "Maintenance & Calibration"},
        {"Formulir Pemantauan Suhu Ruang Penyimpanan Contoh", "Pemeliharaan Alat", "PM-003", "Reception"},
        {"Formulir Laporan Temuan Ketidaksesuaian", "Rekaman Mutu", "PM-008", "Laboratory"},
        {"Formulir Check List Internal Audit Mutu", "Rekaman Mutu", "PM-008", "Laboratory"},
        {"Formulir Daftar Status Tindakan Perbaikan dan Pencegahan", "Rekaman Mutu", "PM-010", "Laboratory"},
        {"Formulir Agenda Audit Mutu Internal", "Rekaman Mutu", "PM-008", "Laboratory"},
        {"Formulir Surat Undangan Rapat", "Rekaman Mutu", "PM-009", "Laboratory"},
        {"Formulir Notulen Rapat dan Daftar Hadir", "Rekaman Mutu", "PM-009", "Laboratory"},
        {"Formulir Laporan Kaji Ulang Manajemen", "Rekaman Mutu", "PM-009", "Laboratory"},
        {"Formulir Permintaan Tindakan Perbaikan", "Rekaman Mutu", "PM-010", "Laboratory"},
        {"Formulir Penanganan Keluhan Pelanggan", "Rekaman Mutu", "PM-007", "Laboratory"},
        {"Formulir Survei Kepuasan Pelanggan", "Rekaman Mutu", "PM-007", "Laboratory"},
        {"Formulir Evaluasi Pemasok dan Vendor", "Rekaman Mutu", "PM-012", "Laboratory"},
        {"Formulir Evaluasi Laboratorium Subkontrak", "Rekaman Mutu", "PM-013", "Laboratory"},
        {"Formulir Kaji Ulang Permintaan dan Kontrak", "Rekaman Mutu", "PM-019", "Reception"},
        {"Formulir Penilaian Kompetensi Personel", "Rekaman Mutu", "PM-016", "Laboratory"},
        {"Formulir Evaluasi Efektivitas Pelatihan", "Rekaman Mutu", "PM-016", "Laboratory"},
        {"Formulir Otorisasi Personel Laboratorium", "Rekaman Mutu", "PM-016", "Laboratory"},
        {"Formulir Pengendalian Pekerjaan Tidak Sesuai", "Rekaman Mutu", "PM-011", "Laboratory"},
        {"Formulir Distribusi Dokumen Terkendali", "Rekaman Mutu", "PM-001", "Laboratory"},
        {"Formulir Penarikan Dokumen Kadaluarsa", "Rekaman Mutu", "PM-001", "Laboratory"},
        {"Formulir Pemusnahan Rekaman Mutu", "Rekaman Mutu", "PM-002", "Laboratory"},
        {"Formulir Peminjaman Dokumen Mutu", "Rekaman Mutu", "PM-001", "Laboratory"},
        {"Formulir Permintaan Pengujian Subkontrak", "Lainnya", "PM-013", "Reception"},
        {"Formulir Serah Terima Hasil Uji", "Lainnya", "PM-006", "Reception"},
        {"Formulir Permintaan Bahan dan Reagen", "Lainnya", "PM-018", "Laboratory"},
        {"Formulir Pencatatan Limbah B3 Laboratorium", "Lainnya", "PM-018", "Laboratory"},
        {"Formulir Izin Kerja Khusus Laboratorium", "Lainnya", "PM-018", "Laboratory"},
        {"Formulir Pelaporan Insiden Laboratorium", "Lainnya", "PM-018", "Laboratory"},
        {"Formulir Uji Banding Antarlaboratorium", "Rekaman Mutu", "PM-017", "Laboratory"},
        {"Formulir Pendaftaran Uji Profisiensi", "Rekaman Mutu", "PM-017", "Laboratory"},
        {"Formulir Evaluasi Hasil Uji Profisiensi", "Rekaman Mutu", "PM-017", "Laboratory"},
        {"Formulir Validasi Metode Pengujian", "Rekaman Mutu", "PM-014", "Laboratory"},
        {"Formulir Verifikasi Metode Baku", "Rekaman Mutu", "PM-014", "Laboratory"},
        {"Formulir Estimasi Ketidakpastian Pengukuran", "Rekaman Mutu", "PM-015", "Laboratory"},
        {"Formulir Control Chart Parameter Uji", "Rekaman Mutu", "PM-005", "Laboratory"},
        {"Formulir Pemantauan Sasaran Mutu", "Rekaman Mutu", "PM-005", "Laboratory"},
        {"Formulir Registrasi Peralatan Laboratorium", "Pemeliharaan Alat", "PM-004", "Maintenance & Calibration"},
        {"Formulir Berita Acara Pemusnahan Contoh Uji", "Lainnya", "PM-003", "Reception"},
    };

    /** {nama rekaman, jenis, formulir terkait, lokasi simpan} */
    private static final String[][] RECORD = {
        {"Rekaman Hasil Uji Komposisi Gas", "Rekaman Pengujian", "FL/LAB.03", "Rak Arsip Gas Lab 1"},
        {"Rekaman Hasil Uji Gross Heating Value", "Rekaman Pengujian", "FL/LAB.04", "Rak Arsip Gas Lab 1"},
        {"Rekaman Hasil Uji Total Sulfur", "Rekaman Pengujian", "FL/LAB.05", "Rak Arsip Gas Lab 2"},
        {"Rekaman Hasil Uji BOD Air Limbah", "Rekaman Pengujian", "FL/LAB.06", "Rak Arsip Wet Lab 1"},
        {"Rekaman Hasil Uji COD Air Limbah", "Rekaman Pengujian", "FL/LAB.07", "Rak Arsip Wet Lab 1"},
        {"Rekaman Hasil Uji TSS dan TDS", "Rekaman Pengujian", "FL/LAB.08", "Rak Arsip Wet Lab 2"},
        {"Rekaman Hasil Uji pH dan Konduktivitas", "Rekaman Pengujian", "FL/LAB.09", "Rak Arsip Wet Lab 2"},
        {"Rekaman Hasil Uji Logam Berat", "Rekaman Pengujian", "FL/LAB.10", "Rak Arsip Wet Lab 3"},
        {"Rekaman Hasil Uji Minyak dan Lemak", "Rekaman Pengujian", "FL/LAB.11", "Rak Arsip Wet Lab 3"},
        {"Rekaman Hasil Uji Emisi Cerobong", "Rekaman Pengujian", "FL/LAB.12", "Rak Arsip Enviro 1"},
        {"Rekaman Hasil Uji Udara Ambien", "Rekaman Pengujian", "FL/LAB.13", "Rak Arsip Enviro 1"},
        {"Rekaman Penerimaan dan Registrasi Contoh Uji", "Rekaman Pengujian", "FL/LAB.01", "Rak Arsip Reception"},
        {"Rekaman Rantai Pengamanan Contoh Uji", "Rekaman Pengujian", "FL/ENV.03", "Rak Arsip Enviro 2"},
        {"Rekaman Berita Acara Pemusnahan Contoh Uji", "Rekaman Pengujian", "FL/LAB.20", "Rak Arsip Reception"},
        {"Logbook Kalibrasi Gas Chromatograph", "Rekaman Kalibrasi", "FL/LAB.02", "Rak Arsip Kalibrasi 1"},
        {"Logbook Kalibrasi Neraca Analitik", "Rekaman Kalibrasi", "FL/CAL.01", "Rak Arsip Kalibrasi 1"},
        {"Logbook Verifikasi Harian pH Meter", "Rekaman Kalibrasi", "FL/CAL.02", "Rak Arsip Kalibrasi 2"},
        {"Logbook Verifikasi Termometer", "Rekaman Kalibrasi", "FL/CAL.03", "Rak Arsip Kalibrasi 2"},
        {"Sertifikat Kalibrasi Eksternal Peralatan", "Rekaman Kalibrasi", "FL/CAL.04", "Lemari Dokumen Manajer Teknis"},
        {"Rekaman Ketertelusuran Bahan Acuan Bersertifikat", "Rekaman Kalibrasi", "FL/CAL.05", "Lemari Dokumen Manajer Teknis"},
        {"Rekaman Pemeliharaan Preventif Gas Chromatograph", "Rekaman Pemeliharaan", "FL/MNT.01", "Rak Arsip Maintenance 1"},
        {"Rekaman Pemeliharaan Preventif Spektrofotometer", "Rekaman Pemeliharaan", "FL/MNT.02", "Rak Arsip Maintenance 1"},
        {"Rekaman Kerusakan dan Perbaikan Peralatan", "Rekaman Pemeliharaan", "FL/MNT.03", "Rak Arsip Maintenance 2"},
        {"Rekaman Pemantauan Suhu Ruang Penyimpanan", "Rekaman Pemeliharaan", "FL/LAB.14", "Rak Arsip Reception"},
        {"Rekaman Pemantauan Kondisi Akomodasi Laboratorium", "Rekaman Pemeliharaan", "FL/LAB.15", "Rak Arsip Mutu 1"},
        {"Rekaman Pelatihan Personel Laboratorium", "Rekaman Pelatihan", "FL/HRD.01", "Rak Arsip Mutu 1"},
        {"Rekaman Evaluasi Efektivitas Pelatihan", "Rekaman Pelatihan", "FL/HRD.02", "Rak Arsip Mutu 1"},
        {"Rekaman Penilaian Kompetensi Personel", "Rekaman Pelatihan", "FL/HRD.03", "Rak Arsip Mutu 2"},
        {"Rekaman Otorisasi Personel", "Rekaman Pelatihan", "FL/HRD.04", "Rak Arsip Mutu 2"},
        {"Rekaman Induksi Personel Baru Laboratorium", "Rekaman Pelatihan", "FL/HRD.05", "Rak Arsip Mutu 2"},
        {"Rekaman Audit Mutu Internal", "Rekaman Sistem Mutu", "FL/ADK.02", "Rak Arsip Mutu 3"},
        {"Rekaman Temuan Ketidaksesuaian", "Rekaman Sistem Mutu", "FL/ADK.01", "Rak Arsip Mutu 3"},
        {"Rekaman Tindakan Perbaikan dan Pencegahan", "Rekaman Sistem Mutu", "FL/ADK.03", "Rak Arsip Mutu 3"},
        {"Rekaman Kaji Ulang Manajemen", "Rekaman Sistem Mutu", "FL/ADK.06", "Rak Arsip Mutu 4"},
        {"Rekaman Kaji Ulang Dokumen", "Rekaman Sistem Mutu", "FL/ADK.05", "Rak Arsip Mutu 4"},
        {"Rekaman Keluhan Pelanggan", "Rekaman Sistem Mutu", "FL/CUS.01", "Rak Arsip Mutu 5"},
        {"Rekaman Survei Kepuasan Pelanggan", "Rekaman Sistem Mutu", "FL/CUS.02", "Rak Arsip Mutu 5"},
        {"Rekaman Uji Banding Antarlaboratorium", "Rekaman Sistem Mutu", "FL/QAS.01", "Rak Arsip Mutu 6"},
        {"Rekaman Uji Profisiensi", "Rekaman Sistem Mutu", "FL/QAS.02", "Rak Arsip Mutu 6"},
        {"Rekaman Validasi dan Verifikasi Metode", "Rekaman Sistem Mutu", "FL/QAS.03", "Rak Arsip Mutu 6"},
        {"Rekaman Estimasi Ketidakpastian Pengukuran", "Rekaman Sistem Mutu", "FL/QAS.04", "Rak Arsip Mutu 7"},
        {"Rekaman Control Chart Parameter Uji", "Rekaman Sistem Mutu", "FL/QAS.05", "Rak Arsip Mutu 7"},
        {"Rekaman Pemantauan Sasaran Mutu", "Rekaman Sistem Mutu", "FL/QAS.06", "Rak Arsip Mutu 7"},
        {"Rekaman Distribusi Dokumen Terkendali", "Rekaman Sistem Mutu", "FL/DOC.01", "Rak Arsip Mutu 8"},
        {"Rekaman Penarikan Dokumen Kadaluarsa", "Rekaman Sistem Mutu", "FL/DOC.02", "Rak Arsip Mutu 8"},
        {"Rekaman Pemusnahan Rekaman Mutu", "Rekaman Sistem Mutu", "FL/DOC.03", "Rak Arsip Mutu 8"},
        {"Rekaman Evaluasi Vendor dan Pemasok", "Rekaman Sistem Mutu", "FL/VEN.01", "Rak Arsip Mutu 9"},
        {"Rekaman Evaluasi Laboratorium Subkontrak", "Rekaman Sistem Mutu", "FL/VEN.02", "Rak Arsip Mutu 9"},
        {"Rekaman Kaji Ulang Permintaan dan Kontrak", "Rekaman Sistem Mutu", "FL/CUS.03", "Rak Arsip Reception"},
        {"Rekaman Pengendalian Pekerjaan Tidak Sesuai", "Rekaman Sistem Mutu", "FL/ADK.07", "Rak Arsip Mutu 10"},
        {"Rekaman Pengelolaan Limbah B3 Laboratorium", "Lainnya", "FL/K3.01", "Rak Arsip HSE"},
        {"Rekaman Insiden dan Kecelakaan Laboratorium", "Lainnya", "FL/K3.02", "Rak Arsip HSE"},
        {"Rekaman Stok Reagen dan Bahan Kimia", "Lainnya", "FL/INV.01", "Rak Arsip Inventori"},
        {"Rekaman Peminjaman Dokumen Mutu", "Lainnya", "FL/DOC.04", "Rak Arsip Mutu 10"},
        {"Rekaman Backup Data Sistem B-LIMS", "Lainnya", "FL/IT.01", "Server Room"},
    };

    /** {nama template, jenis, format, pemilik} */
    private static final String[][] TEMPLATE = {
        {"Template Laporan Hasil Uji Gas Alam", "Laporan Hasil Uji", "DOCX", "Technical Manager"},
        {"Template Laporan Hasil Uji LNG Cargo", "Laporan Hasil Uji", "DOCX", "Technical Manager"},
        {"Template Laporan Hasil Uji Air Limbah", "Laporan Hasil Uji", "DOCX", "Technical Manager"},
        {"Template Laporan Hasil Uji Udara Ambien", "Laporan Hasil Uji", "DOCX", "Technical Manager"},
        {"Template Laporan Hasil Uji Emisi Cerobong", "Laporan Hasil Uji", "DOCX", "Technical Manager"},
        {"Template Laporan Bulanan Laboratorium", "Laporan Hasil Uji", "DOCX", "Quality Manager"},
        {"Template Laporan Kaji Ulang Manajemen", "Laporan Hasil Uji", "DOCX", "Quality Manager"},
        {"Template Laporan Audit Mutu Internal", "Laporan Hasil Uji", "DOCX", "Quality Manager"},
        {"Template Certificate of Analysis (CoA)", "Sertifikat", "DOCX", "Technical Manager"},
        {"Template Sertifikat Kalibrasi Internal", "Sertifikat", "DOCX", "Supervisor Maintenance"},
        {"Template Sertifikat Kompetensi Personel", "Sertifikat", "DOCX", "Quality Manager"},
        {"Template Sertifikat Pelatihan Internal", "Sertifikat", "DOCX", "Quality Manager"},
        {"Template Surat Pengantar Hasil Uji", "Surat", "DOCX", "Document Controller"},
        {"Template Surat Undangan Rapat Mutu", "Surat", "DOCX", "Document Controller"},
        {"Template Surat Penunjukan Personel", "Surat", "DOCX", "Quality Manager"},
        {"Template Surat Permintaan Pengujian Subkontrak", "Surat", "DOCX", "Reception"},
        {"Template Surat Pemberitahuan Asesmen", "Surat", "DOCX", "Quality Manager"},
        {"Template Worksheet Analisis Gas", "Worksheet", "XLSX", "Supervisor Gas Laboratory"},
        {"Template Worksheet Analisis Air Limbah", "Worksheet", "XLSX", "Supervisor Wet Laboratory"},
        {"Template Worksheet Perhitungan GHV", "Worksheet", "XLSX", "Supervisor Gas Laboratory"},
        {"Template Worksheet Control Chart", "Worksheet", "XLSX", "Quality Manager"},
        {"Template Worksheet Estimasi Ketidakpastian", "Worksheet", "XLSX", "Quality Manager"},
        {"Template Worksheet Validasi Metode", "Worksheet", "XLSX", "Quality Manager"},
        {"Template Worksheet Evaluasi Uji Profisiensi", "Worksheet", "XLSX", "Quality Manager"},
        {"Template Worksheet Rekapitulasi Survei Pelanggan", "Worksheet", "XLSX", "Quality Manager"},
        {"Template Prosedur Mutu", "Prosedur", "DOCX", "Quality Manager"},
        {"Template Instruksi Kerja Pengujian", "Prosedur", "DOCX", "Technical Manager"},
        {"Template Instruksi Kerja Pengoperasian Alat", "Prosedur", "DOCX", "Supervisor Maintenance"},
        {"Template Task Risk Assessment (TRA)", "Prosedur", "DOCX", "Petugas K3 Laboratorium"},
        {"Template Tata Kerja Organisasi", "Prosedur", "DOCX", "Quality Manager"},
        {"Template Presentasi Kaji Ulang Manajemen", "Lainnya", "PPTX", "Quality Manager"},
        {"Template Presentasi Pembukaan Asesmen", "Lainnya", "PPTX", "Quality Manager"},
        {"Template Label Identifikasi Contoh Uji", "Lainnya", "DOCX", "Reception"},
        {"Template Label Larutan Standar", "Lainnya", "DOCX", "Supervisor Wet Laboratory"},
        {"Template Daftar Hadir Rapat", "Lainnya", "DOCX", "Document Controller"},
    };

    /** {nama lab subkontrak, no akreditasi, ruang lingkup, kontak} */
    private static final String[][] SUBLAB = {
        {"PT Sucofindo (Persero) Cabang Balikpapan", "LP-024-IDN",
         "Pengujian logam berat air limbah (ICP-MS), dioxin, dan furan",
         "balikpapan@sucofindo.co.id / (0542) 765-432"},
        {"PT Surveyor Indonesia Cabang Samarinda", "LP-118-IDN",
         "Pengujian kualitas udara ambien dan emisi sumber tidak bergerak",
         "samarinda@ptsi.co.id / (0541) 221-334"},
        {"PT Mutuagung Lestari", "LP-207-IDN",
         "Pengujian mikrobiologi air bersih dan air limbah domestik",
         "lab@mutucertification.com / (021) 8740-202"},
        {"PT Corelab Indonesia", "LP-311-IDN",
         "Analisis komposisi gas lanjutan dan penentuan merkuri dalam gas",
         "info@corelab.co.id / (021) 4587-6611"},
        {"PT Intertek Utama Services", "LP-089-IDN",
         "Pengujian produk petroleum, LPG, dan kondensat",
         "jakarta@intertek.com / (021) 5794-7999"},
        {"Balai Besar Laboratorium Kesehatan Surabaya", "LP-155-IDN",
         "Pengujian parameter toksikologi dan residu pestisida",
         "bblk.surabaya@kemkes.go.id / (031) 596-1234"},
        {"Laboratorium Lingkungan Dinas LH Kota Bontang", "LP-402-IDN",
         "Pengujian kualitas air permukaan dan air laut",
         "lablh@bontangkota.go.id / (0548) 21-334"},
        {"PT Geoservices", "LP-066-IDN",
         "Analisis batubara, mineral, dan air tambang",
         "lab@geoservices.co.id / (022) 720-1234"},
        {"PT Saraswanti Indo Genetech", "LP-184-IDN",
         "Pengujian pangan, air minum, dan cemaran logam",
         "info@siglaboratory.com / (0251) 862-5222"},
        {"PT Unilab Perdana", "LP-233-IDN",
         "Pengujian farmasi dan bahan kimia industri",
         "cs@unilab.co.id / (021) 424-3333"},
        {"Laboratorium Teknik Kimia Institut Teknologi Kalimantan", "",
         "Pengujian karakteristik termal dan kalorimetri",
         "lab.tk@itk.ac.id / (0542) 890-1122"},
        {"PT Anugrah Analisis Sempurna", "LP-298-IDN",
         "Pengujian kualitas air dan udara untuk pelaporan RKL-RPL",
         "lab@aas-lab.co.id / (021) 8430-5566"},
    };

    /** {nama vendor, kategori, produk/jasa, kontak} */
    private static final String[][] VENDOR = {
        {"PT Merck Chemicals and Life Sciences", "Reagen / Bahan",
         "Reagen analitis p.a., indikator, dan standar kromatografi", "sales@merck.co.id / (021) 500-1234"},
        {"PT Sigma-Aldrich Indonesia", "Reagen / Bahan",
         "Bahan acuan bersertifikat (CRM) dan standar kalibrasi", "order@sigmaaldrich.co.id / (021) 2555-8800"},
        {"PT Smart-Lab Indonesia", "Reagen / Bahan",
         "Reagen teknis dan p.a. produksi dalam negeri", "sales@smartlab.co.id / (021) 8983-1234"},
        {"PT Brataco Chemika", "Reagen / Bahan",
         "Bahan kimia industri dan pelarut teknis", "cs@brataco.co.id / (021) 6191-234"},
        {"PT Air Products Indonesia", "Reagen / Bahan",
         "Gas kalibrasi metana 99,99% dan carrier gas helium grade 5.0", "contact@airproducts.co.id / (021) 890-5678"},
        {"PT Samator Gas Industri", "Reagen / Bahan",
         "Gas standar campuran dan gas ultra high purity", "bontang@samator.com / (0548) 27-889"},
        {"PT Agilent Technologies Indonesia", "Peralatan",
         "Suku cadang gas chromatograph, kolom kapiler, detektor FID/TCD", "support@agilent.co.id / (021) 299-4321"},
        {"PT Shimadzu Indonesia", "Peralatan",
         "Spektrofotometer UV-Vis, AAS, dan suku cadangnya", "sales@shimadzu.co.id / (021) 2955-6789"},
        {"PT Mettler-Toledo Indonesia", "Peralatan",
         "Neraca analitik, pH meter, dan anak timbangan bersertifikat", "info.id@mt.com / (021) 2988-0888"},
        {"PT Thermo Fisher Scientific Indonesia", "Peralatan",
         "Oven, inkubator, dan peralatan preparasi contoh", "id.sales@thermofisher.com / (021) 2924-5000"},
        {"PT Iwaki Glass Indonesia", "Peralatan",
         "Alat gelas laboratorium borosilikat terkalibrasi", "sales@iwaki.co.id / (021) 8971-234"},
        {"PT Lab Sistematika Indonesia", "Peralatan",
         "Lemari asam, meja kerja laboratorium, dan sistem ventilasi", "info@labsistematika.co.id / (021) 7371-800"},
        {"Balai Besar Standardisasi dan Pelayanan Jasa Industri", "Kalibrasi",
         "Jasa kalibrasi neraca, termometer, dan alat ukur volumetrik", "kalibrasi@bbspji.go.id / (022) 720-8891"},
        {"PT Global Kalibrasi Utama", "Kalibrasi",
         "Kalibrasi tertelusur untuk peralatan laboratorium dan instrumentasi", "cs@globalkalibrasi.co.id / (021) 8855-2211"},
        {"Puslit Metrologi BRIN", "Kalibrasi",
         "Kalibrasi standar acuan tertelusur ke SI", "metrologi@brin.go.id / (021) 7560-533"},
        {"PT Kalibrasi Nusantara Presisi", "Kalibrasi",
         "Kalibrasi on-site peralatan laboratorium", "sales@knp-kalibrasi.co.id / (0542) 880-112"},
        {"PT Sinergi Solusi Indonesia", "Jasa",
         "Jasa pelatihan ISO/IEC 17025 dan pendampingan akreditasi", "training@sinergisolusi.com / (021) 8730-6088"},
        {"PT Mutu Institute", "Jasa",
         "Pelatihan auditor internal dan estimasi ketidakpastian", "info@mutuinstitute.com / (021) 8740-777"},
        {"PT Wahana Duta Jaya Rucika", "Jasa",
         "Jasa pengangkutan dan pemusnahan limbah B3", "b3@wdjr.co.id / (0542) 771-889"},
        {"PT Prasadha Pamunah Limbah Industri", "Jasa",
         "Pengolahan limbah B3 laboratorium berizin KLHK", "cs@ppli.co.id / (021) 8261-1345"},
        {"PT Sucofindo (Persero) Cabang Balikpapan", "Subkontrak Lab",
         "Jasa pengujian logam berat air limbah (ICP-MS) dan dioxin", "balikpapan@sucofindo.co.id / (0542) 765-432"},
        {"PT Surveyor Indonesia Cabang Samarinda", "Subkontrak Lab",
         "Jasa pengujian udara ambien dan emisi cerobong", "samarinda@ptsi.co.id / (0541) 221-334"},
        {"PT Corelab Indonesia", "Subkontrak Lab",
         "Analisis merkuri dalam gas dan komposisi gas lanjutan", "info@corelab.co.id / (021) 4587-6611"},
        {"PT Mutuagung Lestari", "Subkontrak Lab",
         "Jasa pengujian mikrobiologi air", "lab@mutucertification.com / (021) 8740-202"},
        {"PT Sinar Mas Alat Tulis", "Lainnya",
         "Alat tulis kantor dan kebutuhan administrasi laboratorium", "order@sinarmasatk.co.id / (021) 392-1234"},
        {"PT Bontang Sarana Cetak", "Lainnya",
         "Pencetakan formulir mutu dan label terkendali", "cetak@bontangcetak.co.id / (0548) 22-456"},
        {"CV Mitra Sarana Laboratorium", "Lainnya",
         "Perlengkapan APD dan bahan habis pakai laboratorium", "mitra.lab@gmail.com / (0548) 23-778"},
        {"PT Ekasari Lorena Transport", "Jasa",
         "Jasa pengiriman contoh uji ke laboratorium subkontrak", "cs@ekasari.co.id / (021) 8430-9911"},
        {"PT Data Integra Doremi", "Lainnya",
         "Dukungan perangkat keras dan jaringan sistem B-LIMS", "support@did.co.id / (021) 2555-1212"},
        {"PT Nitto Indonesia", "Peralatan",
         "Detector tube dan perlengkapan sampling gas portabel", "sales@nitto.co.id / (021) 4610-778"},
    };

    private final BlimsService svc;
    private final BlimsQmsMasifKit kit;

    public BlimsQmsMasifRegistrySeeder(BlimsService svc, BlimsQmsMasifKit kit) {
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

        this.formulir(kini);
        this.rekaman(kini);
        this.template(kini);
        this.subkontrak(kini);
        this.vendor(kini);

        System.out.println("[" + LABEL + "] " + (this.kit.barisDibuat() - awal)
                + " baris dibuat (forms, records, templates, lab subkontrak, vendor).");
    }

    /* =================================================================== forms */

    private void formulir(LocalDate kini) {
        if (!this.svc.masters("QMS_FORM").isEmpty()) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Berlaku", "39"}, {"Draft", "12"}, {"Ditarik", "9"},
        });
        String[] retensi = {"3 tahun", "5 tahun", "7 tahun", "10 tahun"};

        for (int i = 0; i < FORM.length && i < status.size(); i++) {
            String[] f = FORM[i];
            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_FORM")
                    .code(String.format("FRM-%03d", Integer.valueOf(i + 1)))
                    .name(f[0])
                    .c1(f[1])
                    .c2(f[2])
                    .c3(String.format("%02d", Integer.valueOf(this.kit.antara(0, 4))))
                    .c4(f[3])
                    .c5(this.kit.pilih(retensi))
                    .c6("Laboratory, QA, Arsip Mutu")
                    .description("Formulir terkendali yang menjadi lampiran " + f[2] + ".")
                    .status(status.get(i))
                    .orderNo(Integer.valueOf(i + 1)));

            this.berkasVersi("QMS_FORMVER", d.getId(), f[0], kini, this.kit.peluang(45) ? 2 : 1);
            this.jejakTiga("QMS_FORMLOG", d.getId(), kini, "Document");
        }
    }

    /* ================================================================= records */

    private void rekaman(LocalDate kini) {
        if (!this.svc.masters("QMS_RECORD").isEmpty()) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Aktif", "38"}, {"Diarsipkan", "12"}, {"Dimusnahkan", "5"},
        });
        String[] media = {"Fisik", "Digital", "Fisik & Digital"};
        String[] retensi = {"3 tahun", "5 tahun", "7 tahun", "10 tahun", "Permanen"};

        for (int i = 0; i < RECORD.length && i < status.size(); i++) {
            String[] r = RECORD[i];
            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_RECORD")
                    .code(String.format("REC-%03d", Integer.valueOf(i + 1)))
                    .name(r[0])
                    .c1(r[1])
                    .c2(r[2])
                    .c3(this.kit.pilih(retensi))
                    .c4(r[3])
                    .c5(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                    .c6(this.kit.pilih(media))
                    .description("Rekaman mutu yang dipelihara sesuai PM-002 Prosedur Pengendalian Rekaman.")
                    .status(status.get(i))
                    .orderNo(Integer.valueOf(i + 1)));

            /* QMS_RECFILE menumpuk per periode - semua c6="Y", tidak ada yang
               di-Superseded; itulah bedanya dengan modul berversi. */
            int berkasJml = this.kit.antara(2, 4);
            for (int f = 0; f < berkasJml; f++) {
                String berkas = this.kit.berkasBerikut();
                if (berkas == null) {
                    break;
                }
                LocalDate tgl = kini.minusMonths((long) (f * 3 + this.kit.antara(1, 3)));
                this.kit.simpan(this.kit.b("QMS_RECFILE").parentId(d.getId())
                        .name(ringkas(r[0]) + " " + tgl.getYear() + "-Q"
                                + ((tgl.getMonthValue() - 1) / 3 + 1) + ".pdf")
                        .c1(berkas)
                        .c2(tgl.format(BlimsQmsMasifKit.F_TGL))
                        .c3("Triwulan " + ((tgl.getMonthValue() - 1) / 3 + 1) + " " + tgl.getYear())
                        .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                        .c5(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                        .c6("Y")
                        .status("Active"));
            }
            this.jejakTiga("QMS_RECLOG", d.getId(), kini, "Document");
        }
    }

    /* =============================================================== templates */

    private void template(LocalDate kini) {
        if (!this.svc.masters("QMS_TEMPLATE").isEmpty()) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Berlaku", "23"}, {"Draft", "7"}, {"Ditarik", "5"},
        });

        for (int i = 0; i < TEMPLATE.length && i < status.size(); i++) {
            String[] t = TEMPLATE[i];
            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_TEMPLATE")
                    .code(String.format("TPL-%03d", Integer.valueOf(i + 1)))
                    .name(t[0])
                    .c1(t[1])
                    .c2(t[2])
                    .c3(String.format("%02d", Integer.valueOf(this.kit.antara(1, 5))))
                    .c4(t[3])
                    .c5("Dipakai seluruh personel yang berwenang menerbitkan dokumen terkait.")
                    .description("Template terkendali; perubahan hanya boleh melalui pemilik dokumen.")
                    .status(status.get(i))
                    .orderNo(Integer.valueOf(i + 1)));

            this.berkasVersi("QMS_TEMPLATEVER", d.getId(), t[0], kini, this.kit.peluang(55) ? 2 : 1);
            this.jejakTiga("QMS_TEMPLATELOG", d.getId(), kini, "Document");
        }
    }

    /* ============================================================== subkontrak */

    private void subkontrak(LocalDate kini) {
        if (!this.svc.masters("QMS_SUBLAB").isEmpty()) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{
            {"Aktif", "8"}, {"Suspended", "2"}, {"Nonaktif", "2"},
        });
        List<String> akreditasi = this.kit.sebar(new String[][]{
            {"Terakreditasi", "8"}, {"Kadaluarsa", "2"}, {"Belum Terakreditasi", "2"},
        });
        String[] hasil = {"Layak", "Layak", "Layak", "Bersyarat", "Bersyarat", "Tidak Layak"};

        for (int i = 0; i < SUBLAB.length && i < status.size(); i++) {
            String[] s = SUBLAB[i];
            String akr = nz(s[1]).isEmpty() ? "Belum Terakreditasi" : akreditasi.get(i);
            LocalDate masaBerlaku = "Kadaluarsa".equals(akr)
                    ? this.kit.tglAntara(kini.minusYears(2), kini.minusDays(10))
                    : kini.plusDays((long) this.kit.antara(60, 1400));

            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_SUBLAB")
                    .code(String.format("SL-%02d", Integer.valueOf(i + 1)))
                    .name(s[0])
                    .c1(s[1])
                    .c2(s[2])
                    .c3(akr)
                    .c4("Belum Terakreditasi".equals(akr) ? "" : masaBerlaku.format(BlimsQmsMasifKit.F_TGL))
                    .c5(s[3])
                    .c6("")
                    .description("Laboratorium subkontrak yang dipakai untuk parameter di luar ruang lingkup "
                            + "akreditasi Laboratory & Environment Control, sesuai PM-013.")
                    .status(status.get(i))
                    .orderNo(Integer.valueOf(i + 1)));

            int evalJml = this.kit.antara(2, 4);
            for (int e = 0; e < evalJml; e++) {
                int tahun = kini.getYear() - (evalJml - 1 - e);
                this.kit.simpan(this.kit.b("QMS_SUBLABEVAL").parentId(d.getId())
                        .c1(tahun + "-Semester " + (this.kit.peluang(50) ? "I" : "II"))
                        .c2(String.valueOf(this.kit.antara(62, 98)))
                        .c3(this.kit.pilih(hasil))
                        .code(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                        .name("Evaluasi kinerja laboratorium subkontrak " + tahun)
                        .description("Penilaian atas ketepatan waktu, kelengkapan laporan, "
                                + "dan keberlakuan akreditasi.")
                        .orderNo(Integer.valueOf(e + 1)));
            }

            String berkas = this.kit.berkasBerikut();
            if (berkas != null && !"Belum Terakreditasi".equals(akr)) {
                LocalDate terbit = masaBerlaku.minusYears(4L);
                this.kit.simpan(this.kit.b("QMS_SUBLABCERT").parentId(d.getId())
                        .name("Sertifikat Akreditasi " + s[1] + ".pdf")
                        .c1(berkas)
                        .c2(terbit.format(BlimsQmsMasifKit.F_TGL))
                        .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                        .c5(this.kit.waktuKerja(terbit).format(BlimsQmsMasifKit.F_WAKTU))
                        .c6("Y")
                        .status("Active"));
            }
            this.jejakTiga("QMS_SUBLABLOG", d.getId(), kini, "Eval");
            this.kit.jejak("QMS_SUBLABLOG", d.getId(), "Certificate",
                    this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                    this.kit.waktuKerja(this.kit.tglAntara(kini.minusYears(2), kini)),
                    "Sertifikat akreditasi diperbarui.");
        }
    }

    /* ================================================================== vendor */

    private void vendor(LocalDate kini) {
        if (this.svc.masters("QMS_VENDOR").size() > 4) {
            return;
        }
        List<String> status = this.kit.sebar(new String[][]{{"Aktif", "24"}, {"Nonaktif", "6"}});
        String[] hasil = {"Approved", "Approved", "Approved", "Approved", "Conditional", "Conditional", "Rejected"};

        for (int i = 0; i < VENDOR.length && i < status.size(); i++) {
            String[] v = VENDOR[i];
            BlimsMasterItem d = this.kit.simpan(this.kit.b("QMS_VENDOR")
                    .code(String.format("V-%03d", Integer.valueOf(i + 1)))
                    .name(v[0])
                    .c1(v[1])
                    .c2(v[2])
                    .c3(v[3])
                    .description("Pemasok terkualifikasi untuk kebutuhan " + v[1].toLowerCase(java.util.Locale.ROOT)
                            + " Laboratory & Environment Control.")
                    .status(status.get(i))
                    .orderNo(Integer.valueOf(i + 1)));

            /* ~30% vendor aktif evaluasi terakhirnya bukan tahun berjalan - itulah
               yang dihitung dashboard sebagai "vendor perlu dievaluasi". */
            boolean tertinggal = "Aktif".equals(status.get(i)) && this.kit.peluang(38);
            int tahunTerakhir = tertinggal ? kini.getYear() - this.kit.antara(1, 2) : kini.getYear();

            int evalJml = this.kit.antara(2, 4);
            String hasilTerakhir = "";
            String periodeTerakhir = "";
            String skorTerakhir = "";
            for (int e = 0; e < evalJml; e++) {
                int tahun = tahunTerakhir - (evalJml - 1 - e);
                String periode = tahun + "-Semester " + (e % 2 == 0 ? "I" : "II");
                String skor = String.valueOf(this.kit.antara(60, 99));
                String hsl = this.kit.pilih(hasil);
                this.kit.simpan(this.kit.b("QMS_VENDOREVAL").parentId(d.getId())
                        .c1(periode)
                        .c2(skor)
                        .c3(hsl)
                        .code(this.kit.pilih(BlimsQmsMasifKit.PEJABAT))
                        .name("Evaluasi kinerja pemasok " + periode)
                        .description("Penilaian mutu barang/jasa, ketepatan waktu pengiriman, "
                                + "kelengkapan dokumen (CoA/sertifikat), dan respons purna jual.")
                        .orderNo(Integer.valueOf(e + 1)));
                periodeTerakhir = periode;
                skorTerakhir = skor;
                hasilTerakhir = hsl;
            }

            /* salin hasil evaluasi ber-orderNo tertinggi ke induk - persis yang
               dilakukan BlimsQmsVendorController setiap kali evaluasi disimpan. */
            d.setC4(hasilTerakhir);
            d.setC5(periodeTerakhir);
            d.setC6(skorTerakhir);
            this.svc.save(d);

            this.jejakTiga("QMS_VENDORLOG", d.getId(), kini, "Eval");
        }
    }

    /* ==================================================================== util */

    /** Versi berkas dengan tepat satu {@code c6="Y"}; sisanya Superseded. */
    private void berkasVersi(String module, Long indukId, String judul, LocalDate kini, int versi) {
        for (int v = 1; v <= versi; v++) {
            String berkas = this.kit.berkasBerikut();
            if (berkas == null) {
                return;
            }
            boolean terakhir = v == versi;
            LocalDate tgl = kini.minusYears((long) (versi - v) * 2L)
                    .minusDays((long) this.kit.antara(20, 700));
            this.kit.simpan(this.kit.b(module).parentId(indukId)
                    .code(String.valueOf(v))
                    .name(ringkas(judul) + " rev " + String.format("%02d", Integer.valueOf(v)) + ".pdf")
                    .c1(berkas)
                    .c2(tgl.format(BlimsQmsMasifKit.F_TGL))
                    .c4(this.kit.pilih(BlimsQmsMasifKit.PELAKU))
                    .c5(this.kit.waktuKerja(tgl).format(BlimsQmsMasifKit.F_WAKTU))
                    .c6(terakhir ? "Y" : "N")
                    .status(terakhir ? "Active" : "Superseded"));
        }
    }

    /** Create + Update + satu aksi khas modul - cukup untuk mengisi tab Riwayat. */
    private void jejakTiga(String module, Long indukId, LocalDate kini, String aksiKhas) {
        LocalDate dasar = this.kit.tglAntara(kini.minusYears(4), kini.minusMonths(2));
        this.kit.jejak(module, indukId, "Create", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                this.kit.waktuKerja(dasar), "Data didaftarkan.");
        this.kit.jejak(module, indukId, "Update", this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                this.kit.waktuKerja(this.kit.tglAntara(dasar, kini)), "Data dimutakhirkan.");
        this.kit.jejak(module, indukId, aksiKhas, this.kit.pilih(BlimsQmsMasifKit.PELAKU),
                this.kit.waktuKerja(this.kit.tglAntara(dasar, kini)),
                "Eval".equals(aksiKhas) ? "Evaluasi periodik dicatat." : "Berkas dokumen diunggah.");
    }

    private static String ringkas(String judul) {
        String s = nz(judul);
        return s.length() <= 45 ? s : s.substring(0, 45).trim();
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
