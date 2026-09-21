package com.badak.laboratory.blims;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Penghapus sample contoh, SEKALI JALAN dan HANYA yang disebut namanya.
 *
 * <p>Basis data 8103 berisi data client sungguhan. Karena itu di sini sengaja
 * tidak ada penghapusan borongan semacam "hapus semua sample" atau "hapus yang
 * dibuat sebelum tanggal X": daftar sample yang boleh dihapus harus ditulis satu
 * per satu lewat properti, di luar jar, sehingga selalu bisa ditinjau sebelum
 * dijalankan dan tercatat apa saja yang terhapus.
 *
 * <p>Cara pakai - tambahkan di {@code B-LIMS/application.properties}:
 * <pre>
 * blims.hapus-sample=2107-0003,2107-0004,2108-0033
 * </pre>
 * lalu restart aplikasi. Setelah log menunjukkan penghapusan selesai, BARIS
 * PROPERTI ITU DIHAPUS LAGI supaya tidak ada yang terhapus tanpa sengaja di
 * restart berikutnya. Kalau properti tidak ada, kelas ini tidak melakukan apa pun.
 *
 * <p>Sample yang kodenya tidak ditemukan dilewati dengan pesan, bukan error --
 * supaya salah ketik tidak menggagalkan boot aplikasi.
 */
@Component
@Order(value=60)
public class BlimsSampleCleanup implements CommandLineRunner {

    private final BlimsService svc;

    @Value("${blims.hapus-sample:}")
    private String daftarKode;

    public BlimsSampleCleanup(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (this.daftarKode == null || this.daftarKode.trim().isEmpty()) {
            return;
        }
        int hapus = 0;
        int lewat = 0;
        for (String kode : this.daftarKode.split(",")) {
            String k = kode.trim();
            if (k.isEmpty()) {
                continue;
            }
            BlimsSample s = this.svc.sampleByCode(k);
            if (s == null) {
                System.out.println("[blims.hapus-sample] DILEWATI, kode tidak ada: " + k);
                lewat++;
                continue;
            }
            System.out.println("[blims.hapus-sample] HAPUS " + k
                    + " (id=" + s.getId()
                    + ", submitter=" + s.getSubmitterCode()
                    + ", status=" + s.getStatus() + ")");
            this.svc.deleteSample(s.getId());
            hapus++;
        }
        System.out.println("[blims.hapus-sample] selesai - " + hapus + " sample dihapus, "
                + lewat + " dilewati. Hapus baris blims.hapus-sample dari "
                + "application.properties supaya tidak jalan lagi.");
    }
}
