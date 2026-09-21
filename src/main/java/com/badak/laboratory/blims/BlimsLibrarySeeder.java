package com.badak.laboratory.blims;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeder berkas panduan &amp; dokumen unduhan untuk modul Library (/library/files).
 *
 * <p>Menerapkan proteksi ganda: hanya berjalan jika blims.seed-library=true
 * dan basis data berawalan jdbc:h2:.
 */
@Component
@Order(value = 77)
public class BlimsLibrarySeeder implements CommandLineRunner {

    private final BlimsService svc;

    @Value("${blims.seed-library:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsLibrarySeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-library] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.masters(BlimsLibraryController.M_FILE).isEmpty()) {
            return;
        }

        tambahBerkas("Panduan Pengguna B-LIMS v2.4 (Laboratory Information Management System)",
                "Buku panduan lengkap alur kerja 7 tahap pendaftaran sampel hingga penerbitan CoA.",
                "B-LIMS_User_Manual_v2.4.pdf", "B-LIMS_User_Manual_v2.4.pdf", "PDF", "Rudi Hartono",
                4_250_000L);

        tambahBerkas("SOP Pengambilan & Penanganan Contoh Uji Rutin Gas & Air (SOP-LAB-012)",
                "Prosedur baku operasional sampling gas alam, kondensat, LPG, dan air limbah.",
                "SOP-LAB-012_Sampling_Procedures.pdf", "SOP-LAB-012_Sampling_Procedures.pdf", "PDF", "Ahmad Fauzi",
                1_850_000L);

        tambahBerkas("Formulir Permintaan Pengujian Sampel Non-Rutin (FRM-LAB-005)",
                "Formulir cetak resmi pengajuan analisa khusus antar-departemen kilang PT Badak NGL.",
                "FRM-LAB-005_Permintaan_Uji_NonRutin.docx", "FRM-LAB-005_Permintaan_Uji_NonRutin.docx", "DOCX", "Dewi Anggraini",
                256_000L);

        tambahBerkas("Daftar Ruang Lingkup Akreditasi KAN ISO/IEC 17025 Laboratorium PT Badak NGL",
                "Sertifikat akreditasi KAN No. LP-123-IDN beserta lampiran parameter uji terakreditasi.",
                "Sertifikat_Akreditasi_KAN_ISO17025.pdf", "Sertifikat_Akreditasi_KAN_ISO17025.pdf", "PDF", "Rudi Hartono",
                3_120_000L);

        tambahBerkas("Kebijakan Mutu & K3 Lingkungan Laboratorium PT Badak NGL (POL-QMS-001)",
                "Komitmen manajemen terhadap ketidakberpihakan, mutu data pengujian, dan keselamatan kerja.",
                "POL-QMS-001_Kebijakan_Mutu_K3.pdf", "POL-QMS-001_Kebijakan_Mutu_K3.pdf", "PDF", "Rudi Hartono",
                890_000L);

        tambahBerkas("Petunjuk Keselamatan Kerja & Penanganan Bahan Kimia Berbahaya (MSDS Summary)",
                "Ringkasan penanganan tumpahan kimia, APD wajib, dan simbol bahaya GHS di lab.",
                "Panduan_K3_Bahan_Kimia_Lab.pdf", "Panduan_K3_Bahan_Kimia_Lab.pdf", "PDF", "Ahmad Fauzi",
                2_410_000L);

        System.out.println("[blims.seed-library] Berhasil membuat 6 dokumen panduan dan unduhan untuk modul Library.");
    }

    private void tambahBerkas(String judul, String deskripsi, String fileSimpan, String fileAsli,
                             String tipe, String oleh, Long bytes) {
        BlimsMasterItem m = BlimsMasterItem.builder()
                .module(BlimsLibraryController.M_FILE)
                .name(judul)
                .description(deskripsi)
                .c1(fileSimpan)
                .c2(fileAsli)
                .c3(tipe)
                .c4(oleh)
                .num1(bytes != null ? bytes.doubleValue() : 0.0)
                .status("Active")
                .build();
        this.svc.save(m);
    }
}
