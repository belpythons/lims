package com.badak.laboratory.blims;

import java.time.LocalDate;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aset &amp; rekaman contoh untuk mencoba modul Maintenance &amp; Calibration di
 * laptop (profil {@code h2}). Pola sama seperti {@link BlimsContohSeeder}:
 * dua kunci, idempoten, berawalan {@code UJI-}.
 *
 * <p>{@code BlimsMntController} sengaja mulai kosong karena data alat/kalibrasi
 * client tidak boleh dikarang - baris di sini murni contoh demo untuk profil
 * H2, bukan aset sungguhan.
 */
@Component
@Order(value = 71)
public class BlimsMntSeeder implements CommandLineRunner {

    /** {kode, nama, merk/tipe, no seri, lokasi} */
    private static final String[][] ASSET = {
        {"UJI-EQ-01", "Timbangan Analitik",      "Mettler Toledo XPR205", "MT-11223344", "Ruang Timbang"},
        {"UJI-EQ-02", "pH Meter",                "Hanna HI-2020",         "HN-98765432", "Wet Laboratory"},
        {"UJI-EQ-03", "Gas Chromatograph",       "Agilent 7890B",         "US-12345678", "Gas Laboratory"},
    };

    private final BlimsService svc;

    @Value("${blims.seed-mnt:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsMntSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-mnt] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (!this.svc.masters("MNT_ASSET").isEmpty()) {
            return;
        }

        LocalDate hariIni = LocalDate.now();
        int n = 1;
        for (String[] a : ASSET) {
            BlimsMasterItem asset = BlimsMasterItem.builder()
                    .module("MNT_ASSET")
                    .code(a[0])
                    .name(a[1])
                    .c1(a[2]).c2(a[3]).c3(a[4])
                    .c4("UJI-EMP-01").c5("Aktif").c6(hariIni.minusYears(1).toString())
                    .description("Aset contoh untuk demo Maintenance & Calibration")
                    .status("Active")
                    .build();
            asset = this.svc.save(asset);

            this.svc.save(BlimsMasterItem.builder()
                    .module("MNT_CAL").parentId(asset.getId())
                    .code("UJI-CAL-" + String.format("%02d", n))
                    .name("Kalibrasi Internal")
                    .c1(hariIni.minusMonths(2).toString())
                    .c2(hariIni.plusMonths(10).toString())
                    .c3("Sesuai").c4("±0.1%")
                    .c5("SOP-KAL-001").c6("Berlaku")
                    .description("Kalibrasi rutin tahunan")
                    .status("Active")
                    .build());

            this.svc.save(BlimsMasterItem.builder()
                    .module("MNT_PM").parentId(asset.getId())
                    .code("UJI-PM-" + String.format("%02d", n))
                    .name("Preventive Maintenance Rutin")
                    .c1("Bulanan").c2(hariIni.plusMonths(1).toString())
                    .c3(hariIni.minusDays(15).toString()).c4("UJI-EMP-01")
                    .c5("Selesai").c6("Baik")
                    .description("PM rutin sesuai jadwal")
                    .status("Active")
                    .build());

            this.svc.save(BlimsMasterItem.builder()
                    .module("MNT_DAMAGE").parentId(asset.getId())
                    .code("UJI-DMG-" + String.format("%02d", n))
                    .name("Kerusakan minor, sudah diperbaiki")
                    .c1(hariIni.minusMonths(3).toString())
                    .c2(hariIni.minusMonths(3).plusDays(2).toString())
                    .c3("Selesai").c4("UJI-EMP-02")
                    .c5("Penggantian komponen").c6("Teknisi internal")
                    .description("Contoh catatan kerusakan untuk demo")
                    .status("Closed")
                    .build());

            System.out.println("[blims.seed-mnt]   + " + a[0] + " " + a[1] + " (1 kalibrasi, 1 PM, 1 kerusakan)");
            n++;
        }
        System.out.println("[blims.seed-mnt] " + ASSET.length + " aset dibuat. Semuanya berawalan UJI- dan boleh dihapus kapan saja.");
    }
}
