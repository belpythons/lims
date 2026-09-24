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
 * Seeder data dummy untuk fitur Forms, Records, dan Templates pada QMS.
 * Mengambil berkas PDF dari folder "dummy file" untuk dihubungkan ke data master.
 */
@Component
@Order(85)
public class BlimsQmsFormRecordTemplateSeeder implements ApplicationRunner {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";

    @Value("${blims.seed-qms-masif.pdf-dir:./dummy file}")
    private String folderPdf;

    private final BlimsService svc;

    public BlimsQmsFormRecordTemplateSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<String> pool = siapkanKolamPdf();

            seedForms(pool);
            seedRecords(pool);
            seedTemplates(pool);
        } catch (Exception e) {
            System.out.println("[QmsFormRecordTemplateSeeder] Gagal melakukan seeding: " + e.getMessage());
        }
    }

    private void seedForms(List<String> pool) {
        if (!this.svc.masters("QMS_FORM").isEmpty()) {
            return;
        }

        // {code, name, rev, noTerbit, tglTerbit, ket, status, kategori, proc, dept}
        String[][] FORMS = {
            {"FRM-SAM-001", "Form Pengambilan Sampel Gas Alam & LNG", "02", "01", "15/01/2024", "Digunakan di titik sampling inlet dan outlet kilang LNG", "Berlaku", "Pengambilan Sampel", "SOP-SAM-01", "Lab Gas"},
            {"FRM-GC-002", "Worksheet Analisis Komposisi Gas Kromatografi", "01", "01", "10/02/2024", "Lembar kerja analisis komponen C1-C6+ dan impurities gas", "Berlaku", "Pengujian / Worksheet", "TKI-GAS-01", "Lab Gas"},
            {"FRM-CAL-003", "Lembar Verifikasi & Kalibrasi Harian Timbangan Analitis", "00", "01", "05/01/2024", "Pemeriksaan zero point dan repeatability dengan anak timbang standar", "Berlaku", "Kalibrasi", "SOP-CAL-04", "Wet Lab"},
            {"FRM-MNT-004", "Form Pemeliharaan & Checklist Alat GC-MS Bulanan", "01", "02", "20/03/2024", "Pengecekan vakum, filament, liner splitless, dan gas carrier", "Berlaku", "Pemeliharaan Alat", "SOP-MNT-02", "Lab Gas"},
            {"FRM-MUT-005", "Form Tindakan Perbaikan dan Pencegahan (CAPA)", "03", "01", "12/04/2024", "Form pelaporan ketidaksesuaian dan rencana mitigasi mutu", "Berlaku", "Rekaman Mutu", "SOP-QMS-05", "QMS Section"},
            {"FRM-REQ-006", "Form Permintaan Pengujian Laboratorium Khusus", "00", "01", "01/05/2024", "Form permohonan analisis sampel non-rutin dari departemen operasi", "Berlaku", "Pengujian / Worksheet", "SOP-LAB-01", "Lab Office"},
            {"FRM-HR-007", "Form Evaluasi Kinerja & Pelatihan Personel Analis", "01", "01", "18/06/2024", "Penilaian uji kompetensi berkala dan blind sample analis", "Berlaku", "Rekaman Mutu", "SOP-HR-02", "QMS Section"}
        };

        int idx = 0;
        for (String[] f : FORMS) {
            idx++;
            String stored = pool.isEmpty() ? "" : pool.get((idx - 1) % pool.size());
            String origName = f[0] + "_" + f[1].replaceAll("[^A-Za-z0-9]", "_") + ".pdf";

            BlimsMasterItem form = this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_FORM")
                    .code(f[0])
                    .name(f[1])
                    .c1(f[7]) // kategori
                    .c2(f[8]) // proc
                    .c3(f[2]) // rev
                    .c4(f[9]) // dept
                    .c6(f[3]) // noTerbit
                    .c7(f[4]) // tglTerbit
                    .description(f[5]) // ket
                    .status(f[6])
                    .orderNo(idx)
                    .build());

            if (!stored.isEmpty()) {
                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_FORMVER")
                        .parentId(form.getId())
                        .code(f[2])
                        .name(origName)
                        .c1(stored)
                        .c2("2024-01-15")
                        .c4("system (seed)")
                        .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                        .c6("Y")
                        .status("Active")
                        .build());
            }
        }
        System.out.println("[QmsFormRecordTemplateSeeder] " + FORMS.length + " data dummy Forms berhasil dibuat.");
    }

    private void seedRecords(List<String> pool) {
        if (!this.svc.masters("QMS_RECORD").isEmpty()) {
            return;
        }

        // {code, name, rev, noTerbit, tglTerbit, ket, status, jenis, retensi}
        String[][] RECORDS = {
            {"REC-CAL-2025-01", "Rekaman Kalibrasi Sensor Temperatur & Tekanan GC 2025-2026", "01", "01", "10/01/2025", "Ruang GC Lab Gas / Retensi 5 Tahun", "Aktif", "Kalibrasi", "5 Tahun"},
            {"REC-MNT-2025-02", "Logbook Pemeliharaan Kompresor Carrier Gas Helium", "00", "01", "02/02/2025", "Utility Room / Retensi 3 Tahun", "Aktif", "Pemeliharaan", "3 Tahun"},
            {"REC-ENV-2025-03", "Rekaman Monitoring Suhu & Kelembaban Ruang Timbang", "00", "01", "15/02/2025", "Balance Room / Retensi 2 Tahun", "Aktif", "Lingkungan Lab", "2 Tahun"},
            {"REC-PT-2024-04", "Bukti Partisipasi Uji Profisiensi Gas Alam KAN-PT-04", "01", "01", "25/11/2024", "Arsip Mutu QMS / Retensi 10 Tahun", "Aktif", "Uji Profisiensi", "10 Tahun"},
            {"REC-AUD-2024-05", "Laporan Audit Internal Siklus I Laboratorium Penguji", "00", "01", "20/08/2024", "Lemari Dokumen Mutu / Retensi 7 Tahun", "Diarsipkan", "Audit", "7 Tahun"},
            {"REC-UB-2024-06", "Rekaman Hasil Uji Banding Antar Laboratorium Minyak Mentah", "00", "01", "14/09/2024", "Wet Lab / Retensi 5 Tahun", "Aktif", "Uji Banding", "5 Tahun"}
        };

        int idx = 0;
        for (String[] r : RECORDS) {
            idx++;
            String stored = pool.isEmpty() ? "" : pool.get((idx + 6) % pool.size());
            String origName = r[0] + "_" + r[1].replaceAll("[^A-Za-z0-9]", "_") + ".pdf";

            BlimsMasterItem rec = this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_RECORD")
                    .code(r[0])
                    .name(r[1])
                    .c1(r[7]) // jenis
                    .c2(r[8]) // retensi
                    .c3(r[2]) // rev
                    .c4(r[3]) // noTerbit
                    .c5(r[4]) // tglTerbit
                    .description(r[5]) // ket
                    .status(r[6])
                    .orderNo(idx)
                    .build());

            if (!stored.isEmpty()) {
                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_RECFILE")
                        .parentId(rec.getId())
                        .name(origName)
                        .c1(stored)
                        .c2("2025-01-10")
                        .c3(r[7])
                        .c4("system (seed)")
                        .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                        .c6("Y")
                        .status("Active")
                        .build());
            }
        }
        System.out.println("[QmsFormRecordTemplateSeeder] " + RECORDS.length + " data dummy Records berhasil dibuat.");
    }

    private void seedTemplates(List<String> pool) {
        if (!this.svc.masters("QMS_TEMPLATE").isEmpty()) {
            return;
        }

        // {code, name, rev, noTerbit, tglTerbit, ket, status, jenis, format}
        String[][] TEMPLATES = {
            {"TPL-LHU-01", "Template Laporan Hasil Uji (LHU) Standar ISO/IEC 17025", "03", "02", "10/01/2025", "Format Resmi LHU Pengujian Gas & Air", "Berlaku", "Laporan Hasil Uji", "DOCX / PDF"},
            {"TPL-CAL-02", "Template Sertifikat Kalibrasi Internal Peralatan Ukur", "01", "01", "22/02/2025", "Sertifikat Kalibrasi Termometer & Balance", "Berlaku", "Sertifikat", "PDF"},
            {"TPL-WKS-03", "Template Worksheet Perhitungan Nilai Kalor Gas Alam", "02", "01", "05/03/2025", "Lembar Kerja Excel Terverifikasi", "Berlaku", "Worksheet", "XLSX / PDF"},
            {"TPL-NOT-04", "Template Surat Pemberitahuan Hasil Analisis Cepat", "00", "01", "12/04/2025", "Surat Resmi Notifikasi Operasi Kilang", "Berlaku", "Surat", "DOCX"},
            {"TPL-SOP-05", "Template Prosedur Operasional Standar (SOP) Mutu", "04", "02", "18/05/2025", "Master Template Prosedur Mutu Terkendali", "Berlaku", "Prosedur", "DOCX / PDF"}
        };

        int idx = 0;
        for (String[] t : TEMPLATES) {
            idx++;
            String stored = pool.isEmpty() ? "" : pool.get((idx + 12) % pool.size());
            String origName = t[0] + "_" + t[1].replaceAll("[^A-Za-z0-9]", "_") + ".pdf";

            BlimsMasterItem tpl = this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_TEMPLATE")
                    .code(t[0])
                    .name(t[1])
                    .c1(t[7]) // jenis
                    .c2(t[8]) // format
                    .c3(t[2]) // rev
                    .c4(t[3]) // noTerbit
                    .c5(t[4]) // tglTerbit
                    .description(t[5]) // ket
                    .status(t[6])
                    .orderNo(idx)
                    .build());

            if (!stored.isEmpty()) {
                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_TEMPLATEVER")
                        .parentId(tpl.getId())
                        .code(t[2])
                        .name(origName)
                        .c1(stored)
                        .c2("2025-01-10")
                        .c4("system (seed)")
                        .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                        .c6("Y")
                        .status("Active")
                        .build());
            }
        }
        System.out.println("[QmsFormRecordTemplateSeeder] " + TEMPLATES.length + " data dummy Templates berhasil dibuat.");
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
                String targetName = String.format("frt-seed-%02d.pdf", count);
                Path target = Paths.get(DIR).resolve(targetName);
                if (!Files.exists(target)) {
                    Files.copy(p, target);
                }
                result.add(targetName);
                if (count >= 25) break;
            }
        } catch (IOException e) {
            System.out.println("[QmsFormRecordTemplateSeeder] Error menyiapkan PDF: " + e.getMessage());
        }
        return result;
    }
}
