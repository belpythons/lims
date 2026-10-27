package com.badak.laboratory.blims;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Seed Bomb Cylinder Monitoring - IDEMPOTENT, data asli Lab (bukan dikarang).
 *
 * <p>Sumber: "Bomb Cylinder.xlsx" (Sheet1, 193 silinder) yang diserahkan Lab
 * 27 Okt 2026, diekstrak apa adanya ke blims-seed/bomb-cylinder.json. Baris yang
 * punya data ketebalan/boroscope ikut menjadi satu catatan inspeksi; Excel tidak
 * mencatat tanggal inspeksi, jadi tanggalnya dibiarkan kosong. Thickness Result
 * dan Final Result disalin dari Excel (c5/c6) untuk silinder tanpa ketebalan
 * brosur (mis. Hoke) yang tidak bisa dihitung ulang.
 *
 * <p>Aturan idempoten:
 * <ul>
 *   <li>seluruh seed hanya jalan sekali - penanda MNT_CYL_SEED code {@link #PENANDA};
 *       silinder yang sengaja dihapus user tidak muncul lagi saat restart</li>
 *   <li>silinder dengan Cylinder Number yang sudah terdaftar dilewati</li>
 * </ul>
 */
@Component
@Order(value = 90)
public class BlimsMntCylinderSeeder implements ApplicationRunner {

    static final String PENANDA = "bomb-cylinder-xlsx-20261027";

    private final BlimsService svc;

    public BlimsMntCylinderSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            seed();
        } catch (Exception e) {
            System.out.println("[Bomb Cylinder seed] dilewati: " + e.getMessage());
        }
    }

    void seed() throws Exception {
        for (BlimsMasterItem x : this.svc.masters("MNT_CYL_SEED"))
            if (PENANDA.equals(x.getCode())) return;
        try (InputStream in = getClass().getResourceAsStream("/blims-seed/bomb-cylinder.json")) {
            if (in == null) { System.out.println("[Bomb Cylinder seed] JSON tidak ditemukan, dilewati."); return; }
            JsonNode root = new ObjectMapper().readTree(in);
            Set<String> ada = new HashSet<>();
            for (BlimsMasterItem c : this.svc.masters(BlimsMntCylinderController.M_CYL))
                ada.add(t(c.getName()));
            int nCyl = 0, nIns = 0;
            for (JsonNode e : root) {
                String nomor = e.path("nomor").asText("").trim();
                if (nomor.isEmpty() || ada.contains(nomor)) continue;
                BlimsMasterItem c = this.svc.save(BlimsMasterItem.builder()
                        .module(BlimsMntCylinderController.M_CYL)
                        .name(nomor)
                        .code(e.path("unik").asText(""))
                        .c1(e.path("volume").asText(""))
                        .c2(e.path("rating").asText(""))
                        .c3(e.path("brand").asText(""))
                        .c4(e.path("jenis").asText(""))
                        .c5(e.path("fluida").asText(""))
                        .c6(e.path("unik2").asText(""))
                        .c7(e.path("kodeFinal").asText(""))
                        .c8(e.path("insTebal").asText(""))
                        .c9(e.path("insBoro").asText(""))
                        .description(e.path("ket").asText(""))
                        .status("Active")
                        .build());
                ada.add(nomor);
                nCyl++;
                JsonNode i = e.path("inspeksi");
                if (c == null || c.getId() == null || i.isMissingNode()) continue;
                this.svc.save(BlimsMasterItem.builder()
                        .module(BlimsMntCylinderController.M_INSP)
                        .parentId(c.getId())
                        .c1("")
                        .c2(i.path("t").asText(""))
                        .num1(BlimsMntCylinderController.angka(i.path("brosur").asText("")))
                        .c3(i.path("shell").asText(""))
                        .c4(i.path("boroscope").asText(""))
                        .c5(i.path("tebal").asText(""))
                        .c6(i.path("akhir").asText(""))
                        .c7("EXCEL")
                        .status("Active")
                        .build());
                nIns++;
            }
            this.svc.save(BlimsMasterItem.builder().module("MNT_CYL_SEED").code(PENANDA)
                    .name("Bomb Cylinder.xlsx").status("Active").build());
            System.out.println("[Bomb Cylinder seed] " + nCyl + " silinder, " + nIns + " inspeksi dari Excel Lab");
        }
    }

    private static String t(String s) { return s == null ? "" : s.trim(); }
}
