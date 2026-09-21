package com.badak.laboratory.blims;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeder data dummy untuk modul QMS tambahan:
 * Evaluasi Vendor (/qms/vendor), Customer Feedback (/qms/feedback),
 * Kaji Ulang Manajemen (/qms/kum), dan Monthly Report (/qms/mreport).
 *
 * <p>Menerapkan proteksi ganda: hanya berjalan jika blims.seed-qms-extra=true
 * dan basis data berawalan jdbc:h2:.
 */
@Component
@Order(value = 79)
public class BlimsQmsExtraSeeder implements CommandLineRunner {

    private final BlimsService svc;

    @Value("${blims.seed-qms-extra:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsQmsExtraSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-qms-extra] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }

        LocalDate now = LocalDate.now();

        // 1. Evaluasi Vendor (/qms/vendor)
        if (this.svc.masters("QMS_VENDOR").isEmpty()) {
            tambahVendor("VND-001", "PT Merck Chemicals and Life Sciences", "Reagen / Bahan",
                    "Reagen Analitis p.a., Indikator, dan Standar Kromatografi",
                    "sales@merck.co.id / (021) 500-1234", "Approved", "2026-Semester 1", "94",
                    "Pemasok reagen utama bersertifikat ISO 9001 & ISO 17034.", 1,
                    "Rudi Hartono", "Evaluasi Kinerja Mutu Semester 1 2026",
                    "Sertifikat Analisis (CoA) lengkap 100%, kemasan tersegel rapi, masa kedaluwarsa panjang.");

            tambahVendor("VND-002", "PT Air Products Indonesia", "Gas",
                    "Gas Kalibrasi Methane 99.99%, Carrier Gas Helium Grade 5.0",
                    "contact@airproducts.co.id / (021) 890-5678", "Approved", "2026-Semester 1", "96",
                    "Pemasok gas khusus kromatografi dengan kemurnian analitis tinggi.", 2,
                    "Ahmad Fauzi", "Evaluasi Kinerja Tabung Gas Standar 2026",
                    "Tekanan tabung sesuai, nilai konsentrasi tertelusur ke NIST, pengiriman tepat waktu.");

            tambahVendor("VND-003", "PT Agilent Technologies Indonesia", "Peralatan",
                    "Suku Cadang Gas Chromatograph, Kolom Kapiler, Detektor FID/TCD",
                    "support@agilent.co.id / (021) 299-4321", "Approved", "2026-Semester 1", "91",
                    "Penyedia instrumen dan suku cadang asli kromatografi.", 3,
                    "Rudi Hartono", "Evaluasi Ketersediaan Suku Cadang GC",
                    "Komponen original, dukungan teknisi handal, waktu respons cepat.");

            tambahVendor("VND-004", "PT Sucofindo (Persero) Balikpapan", "Subkontrak Lab",
                    "Jasa Pengujian Logam Berat Air Limbah (ICP-MS) & Dioxin",
                    "balikpapan@sucofindo.co.id / (0542) 765-432", "Approved", "2026-Semester 1", "89",
                    "Laboratorium pengujian subkontrak terakreditasi KAN LP-024-IDN.", 4,
                    "Dewi Anggraini", "Evaluasi Layanan Pengujian Subkontrak",
                    "Laporan hasil uji diterbitkan tepat waktu sesuai SLA 5 hari kerja.");
            System.out.println("[blims.seed-qms-extra] 4 data Evaluasi Vendor berhasil dibuat.");
        }

        // 2. Customer Feedback (/qms/feedback)
        if (this.svc.masters("QMS_FEEDBACK").isEmpty()) {
            tambahFeedback("FB-2026-001", "Permintaan Percepatan CoA LNG Cargo Train C",
                    now.minusDays(12), "Survei Kepuasan", "Operations Dept - Process Train", "Email",
                    "Rudi Hartono", "5",
                    "Analisis GC komposisi gas dan gross heating value selesai 2 jam sebelum target loading kapal. Sangat memuaskan.",
                    "CoA telah diverifikasi manager dan diterbitkan via sistem B-LIMS.", now.minusDays(11));

            tambahFeedback("FB-2026-002", "Konfirmasi Ulang Analisa pH Air Effluent Unit 21",
                    now.minusDays(8), "Saran", "Utilities Dept - Water Treatment", "Telepon",
                    "Dewi Anggraini", "5",
                    "Mohon dapat ditambahkan grafik tren harian pH air buangan agar tim utilitas lebih cepat mendeteksi anomali.",
                    "Saran diterima, fitur grafik tren parameter di modul B-LIMS Reporting sudah dapat diakses.", now.minusDays(7));

            tambahFeedback("FB-2026-003", "Survei Kepuasan Layanan Pengujian Lingkungan Semester I",
                    now.minusDays(20), "Pujian", "Environment Control Section", "Survei",
                    "Rudi Hartono", "4",
                    "Kecepatan analisis BOD dan COD meningkat pesat dibanding semester sebelumnya.",
                    "Terima kasih atas apresiasinya, SLA pengujian laboratorium akan terus dipertahankan.", now.minusDays(19));
            System.out.println("[blims.seed-qms-extra] 3 data Customer Feedback berhasil dibuat.");
        }

        // 3. Kaji Ulang Manajemen (/qms/kum)
        java.util.List<BlimsMasterItem> kums = this.svc.masters("QMS_KUM");
        BlimsMasterItem kum = kums.isEmpty() ? null : kums.get(0);
        if (kum == null) {
            kum = BlimsMasterItem.builder()
                    .module("QMS_KUM")
                    .code("KUM-2026")
                    .name("Kaji Ulang Manajemen Laboratorium PT Badak NGL Tahun 2026")
                    .c1("2026")
                    .c2(now.minusMonths(2).toString())
                    .c3("FRM-QMS-011")
                    .c4("Ruang Rapat Utama Laboratorium PT Badak NGL")
                    .c5("Laboratory Manager")
                    .description("Tinjauan komprehensif implementasi ISO/IEC 17025: sasaran mutu, audit mutu, dan kepuasan pelanggan.")
                    .status("Approved")
                    .orderNo(2026)
                    .build();
            kum = this.svc.save(kum);
        }

        // Agenda Rapat KUM
        if (this.svc.children("QMS_KUMAGENDA", kum.getId()).isEmpty()) {
            tambahKumAgenda(kum.getId(), "Kinerja Pengujian & On-Time Completion (OTC)", "Sasaran Mutu",
                    "Capaian OTC pengujian lab semester berjalan mencapai 98.5% melebihi target minimum 95%.", 1);
            tambahKumAgenda(kum.getId(), "Status Temuan Audit Internal & Asesmen KAN", "Audit Mutu",
                    "Seluruh temuan audit internal telah diselesaikan dengan tindakan perbaikan terverifikasi.", 2);
            tambahKumAgenda(kum.getId(), "Kecukupan Sumber Daya Personel & Alat Uji", "Sumber Daya",
                    "Seluruh analis telah memiliki sertifikat kompetensi KAN dan peralatan terkalibrasi tertelusur.", 3);
        }

        // Tindak Lanjut (Action Items)
        if (this.svc.children("QMS_KUMACTION", kum.getId()).isEmpty()) {
            tambahKumAction(kum.getId(), "Penyusunan buffer stock reagen kromatografi untuk 3 bulan operasional",
                    "Ahmad Fauzi", now.plusMonths(2).toString(), "Dalam Proses",
                    "Koordinasi dengan bagian Procurement untuk percepatan PO bahan kimia impor.");
            tambahKumAction(kum.getId(), "Peremajaan sensor detektor CEMS cerobong boiler bersama vendor",
                    "Rudi Hartono", now.plusMonths(1).toString(), "Dalam Proses",
                    "Jadwal kunjungan teknisi spesialis Agilent telah dikonfirmasi.");
        }
        System.out.println("[blims.seed-qms-extra] Paket Kaji Ulang Manajemen (KUM) diperiksa dan diperkaya.");

        // 4. Monthly Report (/qms/mreport)
        boolean hasJul = this.svc.masters("QMS_MREPORT").stream().anyMatch(m -> "7".equals(m.getC2()));
        if (!hasJul) {
            tambahMonthlyReport("REP-LAB-2026-07", "Laporan Bulanan Laboratorium Juli 2026", "2026", "7",
                    "Laporan Bulanan", "Laboratory & Environment Control",
                    "Ringkasan kinerja operasional laboratorium bulan Juli 2026: 428 sampel diuji, On-Time Completion 98.8%, zero accident.",
                    202607, "Laporan_Bulanan_Lab_Juli_2026.pdf", now.minusMonths(1));
        }

        boolean hasAgu = this.svc.masters("QMS_MREPORT").stream().anyMatch(m -> "8".equals(m.getC2()));
        if (!hasAgu) {
            tambahMonthlyReport("REP-LAB-2026-08", "Laporan Bulanan Laboratorium Agustus 2026", "2026", "8",
                    "Laporan Bulanan", "Laboratory & Environment Control",
                    "Ringkasan kinerja operasional laboratorium bulan Agustus 2026: 452 sampel diuji, On-Time Completion 99.1%, zero accident.",
                    202608, "Laporan_Bulanan_Lab_Agustus_2026.pdf", now.minusDays(15));
        }
        System.out.println("[blims.seed-qms-extra] Laporan Bulanan (Monthly Report) diperiksa dan diperkaya.");
    }

    private void tambahVendor(String kode, String nama, String kategori, String produk,
                             String kontak, String hasil, String periode, String skor,
                             String deskripsi, int orderNo, String evaluator, String namaEval, String catatanEval) {
        BlimsMasterItem v = BlimsMasterItem.builder()
                .module("QMS_VENDOR")
                .code(kode)
                .name(nama)
                .c1(kategori)
                .c2(produk)
                .c3(kontak)
                .c4(hasil)
                .c5(periode)
                .c6(skor)
                .description(deskripsi)
                .status("Aktif")
                .orderNo(orderNo)
                .build();
        v = this.svc.save(v);

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_VENDOREVAL")
                .parentId(v.getId())
                .code(evaluator)
                .name(namaEval)
                .c1(periode)
                .c2(skor)
                .c3(hasil)
                .description(catatanEval)
                .orderNo(1)
                .build());
    }

    private void tambahFeedback(String kode, String subjek, LocalDate tgl, String jenis,
                               String customer, String kanal, String pic, String rating,
                               String uraian, String tanggapan, LocalDate tglTanggapan) {
        BlimsMasterItem fb = BlimsMasterItem.builder()
                .module("QMS_FEEDBACK")
                .code(kode)
                .name(subjek)
                .c1(tgl.toString())
                .c2(jenis)
                .c3(customer)
                .c4(kanal)
                .c5(pic)
                .c6(rating)
                .description(uraian)
                .status("Selesai")
                .orderNo(1)
                .build();
        fb = this.svc.save(fb);

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_FBACTION")
                .parentId(fb.getId())
                .code(pic)
                .c1(tglTanggapan.toString())
                .name(tanggapan)
                .orderNo(1)
                .build());
    }

    private void tambahKumAgenda(Long kumId, String topik, String kategori, String pembahasan, int urut) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KUMAGENDA")
                .parentId(kumId)
                .name(topik)
                .c1(kategori)
                .description(pembahasan)
                .orderNo(urut)
                .build());
    }

    private void tambahKumAction(Long kumId, String tindakan, String pic, String target, String status, String catatan) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KUMACTION")
                .parentId(kumId)
                .name(tindakan)
                .code(pic)
                .c1(target)
                .c2(status)
                .description(catatan)
                .orderNo(1)
                .build());
    }

    private void tambahMonthlyReport(String kode, String judul, String tahun, String bulan,
                                    String jenis, String bagian, String ringkasan, int orderNo,
                                    String namaFile, LocalDate tgl) {
        BlimsMasterItem rep = BlimsMasterItem.builder()
                .module("QMS_MREPORT")
                .code(kode)
                .name(judul)
                .c1(tahun)
                .c2(bulan)
                .c3(jenis)
                .c4(bagian)
                .description(ringkasan)
                .status("Approved")
                .orderNo(orderNo)
                .build();
        rep = this.svc.save(rep);

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_MREPORTVER")
                .parentId(rep.getId())
                .code("v1.0")
                .name(namaFile)
                .c1(namaFile)
                .c2(tgl.toString())
                .c3(tgl.toString())
                .c4("Rudi Hartono")
                .c5(tgl.toString() + " 10:00")
                .c6("Y")
                .description("Versi laporan bulanan resmi yang disetujui")
                .status("Approved")
                .build());
    }
}
