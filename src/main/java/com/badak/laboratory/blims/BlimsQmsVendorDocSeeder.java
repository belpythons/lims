package com.badak.laboratory.blims;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Seeder data dummy untuk fitur Vendor Document Tracking (QMS_VENDORDOC).
 * Menyalin berkas PDF dari folder "dummy file" ke direktori upload QMS
 * dan mendaftarkan dokumen-dokumen pelacakan vendor dari berbagai tahun.
 */
@Component
@Order(80)
public class BlimsQmsVendorDocSeeder implements ApplicationRunner {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";

    @Value("${blims.seed-qms-masif.pdf-dir:./dummy file}")
    private String folderPdf;

    private final BlimsService svc;

    public BlimsQmsVendorDocSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!this.svc.masters("QMS_VENDORDOC").isEmpty()) {
                return;
            }

            List<String> pool = siapkanKolamPdf();
            if (pool.isEmpty()) {
                System.out.println("[VendorDocSeeder] Kolam PDF kosong / folder tidak ditemukan.");
            }

            // {tahun, perusahaan, namaDokumen, jenis, nomorDokumen, tanggal, status, namaFileAsli, pic, catatan}
            String[][] SEED_DATA = {
                {"2026", "PT Merck Chemicals and Life Sciences",
                 "SOW Jasa Kalibrasi Gas Chromatograph & GC-MS 2026",
                 "SOW", "SOW/LAB/2026/001", "2026-01-15", "Active",
                 "SOW_Kalibrasi_GCMS_2026.pdf", "Rudi Hartono",
                 "Lingkup pekerjaan kalibrasi 5 unit GC-FID dan 2 unit GC-MS di Lab Gas & Wet Lab."},

                {"2026", "PT Merck Chemicals and Life Sciences",
                 "Invoice Pembelian Reagen Standar Kromatografi p.a.",
                 "Invoice", "INV-MCL-2026-0814", "2026-02-10", "Verified",
                 "Invoice_Reagen_Standar_2026.pdf", "Dewi Anggraini",
                 "Pembelian n-Hexane p.a, Methanol HPLC grade, dan standard hidrokarbon."},

                {"2026", "PT Air Products Indonesia",
                 "Berita Acara Uji Tekanan & Serah Terima Tabung Carrier Gas Helium 5.0",
                 "Berita Acara", "BA-API-2026-019", "2026-03-05", "Submitted",
                 "Berita_Acara_Gas_Helium_2026.pdf", "Ahmad Fauzi",
                 "Penerimaan 12 tabung gas Helium Ultra High Purity (UHP) kemurnian 99.999%."},

                {"2026", "PT Agilent Technologies Indonesia",
                 "Surat Penawaran Suku Cadang Kolom Kapiler & Detektor FID",
                 "Surat Penawaran", "QUO-AGI-2026-044", "2026-02-28", "Submitted",
                 "Penawaran_Sparepart_Agilent_2026.pdf", "Rudi Hartono",
                 "Penawaran harga kolom DB-1, DB-5MS, dan liner splitless."},

                {"2025", "PT Merck Chemicals and Life Sciences",
                 "Laporan Hasil Vendor Evaluation & Rekomendasi Kualifikasi 2025",
                 "Vendor Evaluation", "EVAL-VND-2025-003", "2025-12-18", "Active",
                 "Vendor_Evaluation_PT_Merck_2025.pdf", "Citra Ayu Lestari",
                 "Skor evaluasi mutu 94 (Approved). Kinerja pengiriman tepat waktu dan CoA lengkap 100%."},

                {"2025", "PT Sucofindo (Persero) Balikpapan",
                 "Berita Acara Serah Terima Laporan Hasil Uji Logam Berat (ICP-MS)",
                 "Berita Acara", "BA-SUC-2025-112", "2025-11-20", "Verified",
                 "BA_Serah_Terima_Uji_Sucofindo_2025.pdf", "Dewi Anggraini",
                 "Hasil uji subkontrak parameter Timbal (Pb), Kadmium (Cd), dan Merkuri (Hg) air limbah effluent."},

                {"2025", "PT Air Products Indonesia",
                 "Kontrak Payung Pengadaan Gas Methane Kalibrasi 99.99% 2025-2026",
                 "Kontrak / PO", "PO-BADAK-2025-098", "2025-06-15", "Active",
                 "Kontrak_PO_Gas_Methane_2025.pdf", "Bambang Suryono",
                 "Perjanjian suplai gas kalibrasi analitis berkala selama 12 bulan operasional."},

                {"2025", "PT Sumber Kalibrasi Mandiri",
                 "Sertifikat Kalibrasi Timbangan Analitis Mettler Toledo",
                 "Sertifikat", "CERT-SKM-2025-077", "2025-08-14", "Verified",
                 "Sertifikat_Kalibrasi_Timbangan_2025.pdf", "Hendra Gunawan",
                 "Kalibrasi tahunan terakreditasi KAN LK-018-IDN tertelusur ke standar nasional massa."},

                {"2024", "PT Agilent Technologies Indonesia",
                 "Laporan Evaluasi Kinerja Vendor Pemeliharaan Preventif GC 2024",
                 "Vendor Evaluation", "EVAL-VND-2024-007", "2024-12-10", "Active",
                 "Vendor_Evaluation_Agilent_2024.pdf", "Rudi Hartono",
                 "Skor evaluasi 91 (Approved). Seluruh paket PM instrumen GC terlaksana sesuai SLA."},

                {"2024", "PT Sucofindo (Persero) Balikpapan",
                 "SOW Pengujian Uji Banding & Profisiensi Antar Lab 2024",
                 "SOW", "SOW-LAB-2024-033", "2024-04-12", "Verified",
                 "SOW_Uji_Banding_Sucofindo_2024.pdf", "Citra Ayu Lestari",
                 "Ruang lingkup skema uji banding parameter gas alam dan condensate."},

                {"2024", "PT Fisher Scientific Indonesia",
                 "Invoice Pengadaan Glassware Lab & Pipet Volumetrik Kelas A",
                 "Invoice", "INV-FSI-2024-512", "2024-09-08", "Verified",
                 "Invoice_Glassware_Lab_2024.pdf", "Ahmad Fauzi",
                 "Labu ukur, buret otomatis, dan gelas piala pyrex bersertifikat kalibrasi pabrik."},

                {"2023", "PT Air Products Indonesia",
                 "Hasil Evaluasi Vendor Tahunan Kualifikasi Pemasok Gas Murni 2023",
                 "Vendor Evaluation", "EVAL-VND-2023-002", "2023-12-22", "Active",
                 "Vendor_Evaluation_AirProducts_2023.pdf", "Bambang Suryono",
                 "Evaluasi kepatuhan spesifikasi teknis dan ketepatan waktu pengiriman tabung gas."},

                {"2023", "PT Sumber Kalibrasi Mandiri",
                 "Berita Acara Kalibrasi On-Site Termometer Digital & Hygrometer",
                 "Berita Acara", "BA-SKM-2023-049", "2023-07-19", "Verified",
                 "Berita_Acara_Kalibrasi_2023.pdf", "Hendra Gunawan",
                 "Kalibrasi 8 unit sensor suhu ruangan ruang timbang dan ruang instrumen GC."}
            };

            int idx = 0;
            for (String[] row : SEED_DATA) {
                idx++;
                String storedFile = pool.isEmpty() ? "" : pool.get((idx - 1) % pool.size());
                String waktu = row[5] + " 09:30";

                BlimsMasterItem it = BlimsMasterItem.builder()
                        .module("QMS_VENDORDOC")
                        .code(row[4])
                        .name(row[2])
                        .c1(row[0]) // tahun
                        .c2(row[1]) // perusahaan
                        .c3(row[3]) // jenis dokumen
                        .c4(row[7]) // nama file asli
                        .c5(storedFile) // nama file tersimpan di DIR
                        .c6(row[5]) // tanggal dokumen
                        .c7(row[8]) // pengunggah
                        .c8(waktu)  // waktu upload
                        .description(row[9])
                        .status(row[6])
                        .orderNo(idx)
                        .build();
                this.svc.save(it);
            }
            System.out.println("[VendorDocSeeder] " + SEED_DATA.length + " data dummy Vendor Document Tracking berhasil dibuat.");
        } catch (Exception e) {
            System.out.println("[VendorDocSeeder] Gagal melakukan seeding: " + e.getMessage());
        }
    }

    private List<String> siapkanKolamPdf() {
        List<String> result = new ArrayList<>();
        try {
            Path sumber = Paths.get(this.folderPdf);
            if (!Files.isDirectory(sumber)) {
                sumber = Paths.get("dummy file");
            }
            if (!Files.isDirectory(sumber)) {
                return result;
            }
            Files.createDirectories(Paths.get(DIR));
            List<Path> files = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(sumber, "*.pdf")) {
                for (Path p : stream) {
                    if (Files.isRegularFile(p)) {
                        files.add(p);
                    }
                }
            }
            Collections.sort(files);
            int count = 0;
            for (Path p : files) {
                count++;
                String targetName = String.format("vdoc-seed-%02d.pdf", count);
                Path target = Paths.get(DIR).resolve(targetName);
                if (!Files.exists(target)) {
                    Files.copy(p, target);
                }
                result.add(targetName);
                if (count >= 15) break; // cukup 15 sampel PDF
            }
        } catch (IOException e) {
            System.out.println("[VendorDocSeeder] Error menyiapkan PDF: " + e.getMessage());
        }
        return result;
    }
}
