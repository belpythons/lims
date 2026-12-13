package com.lims.laboratory.lims;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Seed data awal Annual Report -- IDEMPOTENT.
 *
 * Sebelum 31 Jul 2026, dua baris ini hardcode di LimsLandingData.reports(). Sekarang
 * Annual Report dikelola admin lewat Media Center (/lims/media), jadi dipindah ke
 * lims_master_item sekali di sini supaya datanya SAMA PERSIS dengan yang sudah ada
 * -- bukan data baru yang dikarang.
 */
@Component
public class LimsMediaSeeder implements ApplicationRunner {

    private final LimsService svc;

    public LimsMediaSeeder(LimsService svc) {
        this.svc = svc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            seed("2026", "Annual Report 2026",
                    "Laporan tahunan Laboratory & Environment Control periode 2026. Dokumen resmi belum tersedia.");
            seed("2025", "Annual Report 2025",
                    "Laporan tahunan Laboratory & Environment Control periode 2025. Dokumen resmi belum tersedia.");
        } catch (Exception e) {
            System.out.println("[Media seed] dilewati: " + e.getMessage());
        }
    }

    private void seed(String year, String title, String desc) {
        for (LimsMasterItem it : this.svc.masters(LimsLandingData.M_REPORT)) {
            if (year.equals(it.getCode())) return;   /* idempotent: sudah ada */
        }
        this.svc.save(LimsMasterItem.builder()
                .module(LimsLandingData.M_REPORT)
                .code(year).name(title)
                .description(desc)
                .status("Draft")
                .build());
        System.out.println("[Media seed] Annual Report dibuat: " + year);
    }
}
