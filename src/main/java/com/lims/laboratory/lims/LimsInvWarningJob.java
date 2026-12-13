package com.lims.laboratory.lims;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Pemeriksa berkala WARNING stok Laboratory Inventory.
 *
 * <p>Tiap 15 menit memeriksa bahan yang habis / di bawah minimum / kedaluwarsa
 * dalam 4 bulan, lalu mengirim surel ke Chemist, Analyst Daily, dan Day
 * Supervisor untuk kondisi yang BARU muncul (kondisi yang sudah pernah dikirim
 * tidak diulang; begitu pulih lalu muncul lagi, dikirim lagi). Logikanya ada di
 * {@link LimsInvGudangController#cekWarningDanKirim(String)}.
 *
 * <p>MATIKAN di instance uji yang memakai schema yang sama dengan produksi
 * ({@code lims.inv.warning.job.enabled=false}), supaya dua instance tidak
 * berebut mengirim.
 */
@Configuration
@EnableScheduling
public class LimsInvWarningJob {

    private static final Logger log = LoggerFactory.getLogger(LimsInvWarningJob.class);

    private final LimsInvGudangController gudang;

    @Value("${lims.inv.warning.job.enabled:true}")
    private boolean aktif;

    public LimsInvWarningJob(LimsInvGudangController gudang) {
        this.gudang = gudang;
    }

    @Scheduled(initialDelay = 90000L, fixedDelay = 900000L)
    public void periksa() {
        if (!aktif) return;
        try {
            String hasil = this.gudang.cekWarningDanKirim("terjadwal");
            if (hasil != null && !hasil.isEmpty()) log.info("[inv-warning] {}", hasil);
        } catch (RuntimeException e) {
            log.warn("[inv-warning] pemeriksaan gagal: {}", e.toString());
        }
    }
}
