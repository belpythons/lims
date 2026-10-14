package com.badak.laboratory.blims;

import java.util.Arrays;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Menambahkan pilihan Container Type yang diminta Lab bila belum ada
 * (14 Okt 2026: "Bomb Cylinder" untuk sample gas). Idempoten: nama yang sudah
 * ada (abaikan besar-kecil) tidak dibuat ulang, dan nama yang dihapus/diubah
 * orang lewat Maintenance tidak dipaksa kembali selain baris di daftar ini.
 */
@Component
@Profile("!test")
public class BlimsContainerSeeder implements ApplicationRunner {

    static final List<String> WAJIB = Arrays.asList("Bomb Cylinder");

    private final BlimsService svc;

    public BlimsContainerSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            List<BlimsMasterItem> ada = this.svc.masters("CONTAINER");
            for (String nama : WAJIB) {
                boolean sudah = ada.stream().anyMatch(c -> nama.equalsIgnoreCase(
                        c.getName() == null ? "" : c.getName().trim()));
                if (sudah) continue;
                BlimsMasterItem c = new BlimsMasterItem();
                c.setModule("CONTAINER");
                c.setName(nama);
                c.setStatus("Active");
                this.svc.save(c);
                System.out.println("[container] + " + nama);
            }
        } catch (RuntimeException e) {
            System.out.println("[container] GAGAL menambah container: " + e);
        }
        this.isiKodeSampel();
    }

    /** Kode sampel awal (tabel Lab 14 Okt 2026 + pemetaan Sample Type master).
        Hanya diisi bila tabel KODESAMPEL masih kosong, supaya ubahan admin tetap. */
    static final String[][] KODE_SAMPEL_AWAL = {
        {"Air Bersih", "300"}, {"Gas", "301"}, {"Kimia", "302"}, {"Air Limbah", "303"},
        {"Minyak", "304"}, {"LNG Shipment", "305"}, {"LPG Shipment", "306"},
        {"Kalibrasi Peralatan", "307"}, {"Tanah", "308"}, {"Curah Hujan", "309"},
        {"Udara dan Emisi", "310"}, {"Air Laut", "311"}, {"Steam Condensate", ""},
        // Sample Type yang dipakai Master Parameter (keputusan Lab 14-10)
        {"Water", "300"}, {"Amine", "302"}, {"Condensate", "304"}};

    void isiKodeSampel() {
        try {
            if (!this.svc.masters(BlimsService.MOD_KODE_SAMPEL).isEmpty()) return;
            int urut = 0;
            for (String[] k : KODE_SAMPEL_AWAL) {
                BlimsMasterItem m = new BlimsMasterItem();
                m.setModule(BlimsService.MOD_KODE_SAMPEL);
                m.setName(k[0]);
                m.setC1(k[1].isEmpty() ? null : k[1]);
                m.setOrderNo(urut++);
                m.setStatus("Active");
                this.svc.save(m);
            }
            System.out.println("[kode-sampel] " + KODE_SAMPEL_AWAL.length + " kode sampel awal dibuat");
        } catch (RuntimeException e) {
            System.out.println("[kode-sampel] GAGAL: " + e);
        }
    }
}
