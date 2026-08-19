package com.badak.laboratory.blims;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Penghapus baris master data, SEKALI JALAN dan HANYA yang disebut namanya.
 *
 * <p>Saudara dari {@link BlimsSampleCleanup}, dengan alasan yang sama: basis data
 * 8103 berisi data client sungguhan, jadi di sini sengaja TIDAK ada penghapusan
 * borongan semacam "hapus semua baris bermodul X". Setiap baris yang boleh
 * dihapus ditulis satu per satu sebagai pasangan {@code MODUL:KODE} lewat
 * properti di luar jar, sehingga selalu bisa ditinjau sebelum dijalankan dan
 * tercatat apa saja yang terhapus.
 *
 * <p>Cara pakai â€” tambahkan di {@code B-LIMS/application.properties}:
 * <pre>
 * blims.hapus-master=SUBSTANCE:FP0005,SUBSTANCE:MILK01,INSTRUMENT:GC-01
 * </pre>
 * lalu restart aplikasi. Setelah log menunjukkan penghapusan selesai, BARIS
 * PROPERTI ITU DIHAPUS LAGI supaya tidak ada yang terhapus tanpa sengaja di
 * restart berikutnya. Kalau properti tidak ada, kelas ini tidak melakukan apa pun.
 *
 * <p>Pasangan yang tidak ditemukan dilewati dengan pesan, bukan error -- supaya
 * salah ketik tidak menggagalkan boot aplikasi.
 */
@Component
@Order(value=61)
public class BlimsMasterCleanup implements CommandLineRunner {

    private final BlimsService svc;

    @Value("${blims.hapus-master:}")
    private String daftar;

    public BlimsMasterCleanup(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (this.daftar == null || this.daftar.trim().isEmpty()) {
            return;
        }
        int hapus = 0;
        int lewat = 0;
        for (String pasangan : this.daftar.split(",")) {
            String p = pasangan.trim();
            if (p.isEmpty()) {
                continue;
            }
            int pisah = p.indexOf(58);
            if (pisah <= 0 || pisah == p.length() - 1) {
                System.out.println("[blims.hapus-master] DILEWATI, format harus MODUL:KODE -> " + p);
                lewat++;
                continue;
            }
            String modul = p.substring(0, pisah).trim();
            String kode = p.substring(pisah + 1).trim();
            BlimsMasterItem target = null;
            List<BlimsMasterItem> isi = this.svc.masters(modul);
            for (BlimsMasterItem m : isi) {
                if (kode.equals(m.getCode())) {
                    target = m;
                    break;
                }
            }
            if (target == null) {
                System.out.println("[blims.hapus-master] DILEWATI, tidak ada " + modul + ":" + kode);
                lewat++;
                continue;
            }
            System.out.println("[blims.hapus-master] HAPUS " + modul + ":" + kode
                    + " (id=" + target.getId() + ", nama=" + target.getName() + ")");
            this.svc.deleteMaster(target.getId());
            hapus++;
        }
        System.out.println("[blims.hapus-master] selesai â€” " + hapus + " baris dihapus, "
                + lewat + " dilewati. Hapus baris blims.hapus-master dari "
                + "application.properties supaya tidak jalan lagi.");
    }
}
