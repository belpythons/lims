package com.lims.laboratory.lims;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeder data dummy untuk modul Environment Control (/env).
 *
 * <p>Menerapkan proteksi ganda: hanya berjalan jika lims.seed-env=true
 * dan basis data berawalan jdbc:h2:.
 */
@Component
@Order(value = 76)
public class LimsEnvSeeder implements CommandLineRunner {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final LimsService svc;

    @Value("${lims.seed-env:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public LimsEnvSeeder(LimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[lims.seed-env] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.masters(LimsEnvController.M_FOLDER).isEmpty()) {
            return;
        }

        LocalDate now = LocalDate.now();
        LocalDateTime nowDt = LocalDateTime.now();

        // 1. Folder Air Limbah
        LimsMasterItem f1 = tambahFolder(
                "pemantauan-air-limbah",
                "Pemantauan Kualitas Air Limbah & Effluent",
                "Hasil pengujian berkala parameter BOD, COD, TSS, Oil & Grease, dan pH effluent IPAL.",
                "Dewi Anggraini", now.minusMonths(6));
        tambahDokumen(f1, "B-ENV-AL-2026-01", "Laporan Hasil Uji Air Limbah Effluent IPAL Unit 21 - Q2 2026",
                "Laporan Pengujian", "Laporan analisis rutin kepatuhan baku mutu lingkungan air limbah.",
                "Approved", "Laporan_Uji_Effluent_Unit21_Q2.pdf", "Dewi Anggraini", nowDt.minusDays(5));
        tambahDokumen(f1, "B-ENV-AL-2026-02", "Log Pemantauan Harian Outlet Effluent Discharge ke Kanal",
                "Rekaman Harian", "Data logger dan pengujian insitu pH dan suhu air buangan.",
                "Active", "Log_Harian_Effluent_Discharge_2026.xlsx", "Ahmad Fauzi", nowDt.minusDays(1));

        // 2. Folder Emisi Cerobong
        LimsMasterItem f2 = tambahFolder(
                "pemantauan-emisi-cerobong",
                "Pemantauan Emisi Cerobong Boiler & Gas Turbine",
                "Data emisi gas buang NOx, SO2, CO, dan partikulat pada cerobong pembangkit daya dan boiler.",
                "Ahmad Fauzi", now.minusMonths(5));
        tambahDokumen(f2, "B-ENV-EC-2026-01", "Hasil Pengujian Emisi Cerobong Gas Turbine Generator GTG-01 & GTG-02",
                "Laporan Emisi", "Pengukuran isokinetik dan continuous emission monitoring system (CEMS).",
                "Approved", "Hasil_Uji_Emisi_GTG_2026.pdf", "Ahmad Fauzi", nowDt.minusDays(12));
        tambahDokumen(f2, "B-ENV-EC-2026-02", "Sertifikat Kalibrasi Sensor Analizer Emisi Cerobong Boiler B-101",
                "Sertifikat", "Sertifikat kalibrasi sensor gas analizer cerobong.",
                "Active", "Sertifikat_Kalibrasi_Sensor_CEMS.pdf", "Rudi Hartono", nowDt.minusDays(20));

        // 3. Folder Air Laut & Biota
        LimsMasterItem f3 = tambahFolder(
                "pemantauan-air-laut-biota",
                "Pemantauan Kualitas Air Laut & Biota Pantai Laboratory",
                "Pemantauan parameter fisik-kimia air laut dan keanekaragaman plankton di sekitar dermaga LNG.",
                "Dewi Anggraini", now.minusMonths(4));
        tambahDokumen(f3, "B-ENV-ALB-2026-01", "Laporan Survei Ekologi Perairan & Kualitas Air Laut Pelabuhan Utama",
                "Laporan Survei", "Hasil survei biota perairan dan parameter logam berat perairan laut Laboratory.",
                "Under Review", "Laporan_Survei_Biota_Perairan_2026.pdf", "Dewi Anggraini", nowDt.minusDays(2));

        // 4. Folder RKL-RPL Semesteran
        LimsMasterItem f4 = tambahFolder(
                "laporan-rkl-rpl-semester",
                "Laporan Pelaksanaan RKL-RPL Semesteran",
                "Laporan resmi pelaksanaan rencana pengelolaan dan pemantauan lingkungan hidup kepada KLHK.",
                "Rudi Hartono", now.minusMonths(8));
        tambahDokumen(f4, "B-ENV-RKL-2026-S1", "Laporan Pelaksanaan RKL-RPL Semester I Tahun 2026 LIMS",
                "Laporan Resmi", "Laporan komprehensif semester I untuk Kementerian LHK dan Dinas Lingkungan Hidup.",
                "Approved", "Laporan_RKL_RPL_Semester_I_2026.pdf", "Rudi Hartono", nowDt.minusMonths(1));

        // 5. Folder K3 & Higiene Industri
        LimsMasterItem f5 = tambahFolder(
                "k3-higiene-industri",
                "Laporan Pengukuran Higiene Industri & K3 Laboratorium",
                "Hasil pengukuran kebisingan, getaran, pencahayaan, dan kualitas udara ruangan laboratorium.",
                "Ahmad Fauzi", now.minusMonths(3));
        tambahDokumen(f5, "B-ENV-K3-2026-01", "Pengukuran Kualitas Udara & Paparan Uap Bahan Kimia di Wet Lab",
                "Laporan Higiene", "Pengukuran kadar VOC dan uap asam di sekitar lemari asam ruang pengujian.",
                "Active", "Laporan_Higiene_Udara_Wet_Lab.pdf", "Ahmad Fauzi", nowDt.minusDays(8));

        System.out.println("[lims.seed-env] Berhasil membuat 5 folder Environment Control beserta dokumen dan riwayat versinya.");
    }

    private LimsMasterItem tambahFolder(String slug, String nama, String deskripsi, String oleh, LocalDate tgl) {
        LimsMasterItem f = LimsMasterItem.builder()
                .module(LimsEnvController.M_FOLDER)
                .code(slug)
                .name(nama)
                .description(deskripsi)
                .c1(oleh)
                .c2(tgl.format(ISO))
                .status("Active")
                .build();
        return this.svc.save(f);
    }

    private void tambahDokumen(LimsMasterItem folder, String noDok, String judul, String kategori,
                               String deskripsi, String status, String namaFile, String oleh, LocalDateTime waktu) {
        LimsMasterItem doc = LimsMasterItem.builder()
                .module(LimsEnvController.M_DOC)
                .parentId(folder.getId())
                .code(noDok)
                .name(judul)
                .c1(kategori)
                .description(deskripsi)
                .status(status)
                .build();
        doc = this.svc.save(doc);

        // Versi Dokumen
        this.svc.save(LimsMasterItem.builder()
                .module(LimsEnvController.M_DOCVER)
                .parentId(doc.getId())
                .code("v1.0")
                .name(namaFile)
                .c1(namaFile)
                .c2(waktu.format(ISO))
                .c4(oleh)
                .c5(waktu.format(STAMP))
                .c6("Y")
                .description("Versi awal dokumen disetujui")
                .status(status.equalsIgnoreCase("Approved") ? "Signed" : "Active")
                .build());

        // Log Aktivitas
        this.svc.save(LimsMasterItem.builder()
                .module(LimsEnvController.M_DOCLOG)
                .parentId(doc.getId())
                .name("Pembuatan Dokumen")
                .c1(oleh)
                .c2(waktu.format(STAMP))
                .description("Dokumen didaftarkan dan versi v1.0 diunggah")
                .status("Active")
                .build());
    }
}
