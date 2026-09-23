package com.badak.laboratory.blims;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Iterator;
import java.util.Map;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Seed register Metode Uji - IDEMPOTENT, data asli client (bukan dikarang).
 *
 * Sumber: 6 PDF register resmi (REG/BP32/...) yang diserahkan client 29 Jul 2026:
 * daftar TKI &amp; TKPA untuk Gas Laboratory, Wet Laboratory, dan Environment
 * Control. Isinya (178 entri: No. Dokumen, Judul, Revisi, Tanggal Terbit)
 * diekstrak apa adanya ke blims-seed/register-metode.json, dan PDF bertanda
 * tangannya ikut disimpan sebagai berkas Register awal (QMS_METODEREG).
 *
 * Aturan idempoten:
 *   - entri register hanya di-seed bila QMS_METODE utk (jenis,lab) itu masih kosong
 *   - berkas register hanya di-seed bila QMS_METODEREG utk (jenis,lab) masih kosong
 */
@Component
/* Urutan dipasang eksplisit 23 Sep 2026. Sebelumnya kelas ini tanpa @Order,
   sehingga Spring menjalankannya pada LOWEST_PRECEDENCE - yakni SESUDAH
   BlimsQmsMasifMethodSeeder (@Order 82) yang justru membutuhkan 178 entri
   QMS_METODE di sini untuk dilampiri berkas. Akibatnya lampiran metode
   dilewati diam-diam dengan pesan "QMS_METODE kosong".
   66 dipilih karena slot itu kosong (65 = BlimsContohSeeder, 70 = BlimsMpsSeeder)
   dan kelas ini tidak bergantung pada seeder mana pun: sumbernya berkas JSON
   di classpath, dan tulisannya hanya ke QMS_METODE/QMS_METODEREG. */
@Order(value = 66)
public class BlimsQmsMetodeSeeder implements ApplicationRunner {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";

    /** kunci JSON "JENIS|Lab" -> berkas PDF register signed di classpath */
    private static final String[][] REG_PDF = {
            {"TKI|Gas Laboratory",       "signed_Register_TKI_Gas_Lab.pdf"},
            {"TKI|Wet Laboratory",       "signed_Register_TKI_Wet_Lab.pdf"},
            {"TKI|Environment Control",  "signed_Register_TKI_Enviro.pdf"},
            {"TKPA|Gas Laboratory",      "signed_Register_TKPA_Gas_Lab.pdf"},
            {"TKPA|Wet Laboratory",      "signed_Register_TKPA_Wet_Lab.pdf"},
            {"TKPA|Environment Control", "signed_Register_TKPA_Enviro.pdf"},
    };

    private final BlimsService svc;

    public BlimsQmsMetodeSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            seedEntries();
            seedRegisterFiles();
        } catch (Exception e) {
            System.out.println("[Metode seed] dilewati: " + e.getMessage());
        }
    }

    /* ---------------- entri register dari JSON ---------------- */
    private void seedEntries() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/blims-seed/register-metode.json")) {
            if (in == null) { System.out.println("[Metode seed] JSON tidak ditemukan, dilewati."); return; }
            JsonNode root = new ObjectMapper().readTree(in);
            Iterator<Map.Entry<String, JsonNode>> it = root.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> grp = it.next();
                String[] kunci = grp.getKey().split("\\|", 2);
                if (kunci.length != 2) continue;
                String jenis = kunci[0].trim(), lab = kunci[1].trim();

                /* idempoten per (jenis, lab) */
                boolean ada = false;
                for (BlimsMasterItem d : this.svc.masters("QMS_METODE")) {
                    if (jenis.equalsIgnoreCase(t(d.getC1())) && lab.equalsIgnoreCase(t(d.getC2()))) { ada = true; break; }
                }
                if (ada) continue;

                int n = 0;
                for (JsonNode e : grp.getValue()) {
                    this.svc.save(BlimsMasterItem.builder()
                            .module("QMS_METODE")
                            .c1(jenis).c2(lab)
                            .code(e.path("docno").asText(""))
                            .name(e.path("judul").asText(""))
                            .c3(e.path("rev").asText(""))
                            .c4(e.path("tanggal").asText(""))
                            .description(e.path("ket").asText(""))
                            .orderNo(e.path("no").asInt(0))
                            .status("Active")
                            .build());
                    n++;
                }
                System.out.println("[Metode seed] " + jenis + " " + lab + ": " + n + " entri register");
            }
        }
    }

    /* ---------------- PDF register signed ---------------- */
    private void seedRegisterFiles() throws Exception {
        Files.createDirectories(Paths.get(DIR));
        for (String[] r : REG_PDF) {
            String[] kunci = r[0].split("\\|", 2);
            String jenis = kunci[0], lab = kunci[1];

            boolean ada = false;
            for (BlimsMasterItem x : this.svc.masters("QMS_METODEREG")) {
                if (jenis.equalsIgnoreCase(t(x.getCode())) && lab.equalsIgnoreCase(t(x.getC2()))) { ada = true; break; }
            }
            if (ada) continue;

            String stored = "seed-reg-" + r[1].toLowerCase()
                    .replace("signed_register_", "").replace("_", "-");
            Path tujuan = Paths.get(DIR + stored);
            if (!Files.exists(tujuan)) {
                try (InputStream in = getClass().getResourceAsStream("/blims-seed/" + r[1])) {
                    if (in == null) { System.out.println("[Metode seed] PDF tidak ada di classpath: " + r[1]); continue; }
                    Files.copy(in, tujuan, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_METODEREG")
                    .code(jenis).c2(lab)
                    .name(r[1]).c1(stored)
                    .c3("system (seed)")
                    .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                    .c6("Y")
                    .description("Register bertanda tangan dari client (seed awal).")
                    .status("Active")
                    .build());
            System.out.println("[Metode seed] register signed: " + jenis + " " + lab);
        }
    }

    private static String t(String s) { return s == null ? "" : s.trim(); }
}
