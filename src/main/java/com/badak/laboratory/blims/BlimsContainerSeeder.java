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
    }
}
