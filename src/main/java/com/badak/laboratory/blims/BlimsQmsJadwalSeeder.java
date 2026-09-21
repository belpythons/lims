package com.badak.laboratory.blims;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Seed Jadwal Kegiatan Mutu 2024 - IDEMPOTENT.
 *
 * Metadata diambil dari berkas asli client
 * "FL ACT.03 Jadwal Kegiatan Mutu (015) 2024.pdf":
 *   No. Formulir : FL/ACT.03
 *   No. Terbit   : 3
 *   Tgl. Terbit  : 17 Agustus 2020
 *   No. Revisi   : 0
 *   No. Rekaman  : FL/ACT.03/12/2020
 *   Periode      : 2024
 *
 * Nama kegiatan juga dibaca dari dokumen tersebut.
 *
 * CATATAN PENTING: penanda BULAN pada dokumen berupa arsiran di dalam gambar
 * hasil scan, sehingga TIDAK dapat dibaca secara andal. Bulan sengaja
 * DIKOSONGKAN - tidak ditebak - dan diisi sendiri oleh user lewat UI.
 */
@Component
@Order(20)
public class BlimsQmsJadwalSeeder implements ApplicationRunner {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final String FILE = "seed-jadwal-2024.pdf";
    private static final String ORIG = "FL ACT.03 Jadwal Kegiatan Mutu (015) 2024.pdf";
    private static final String YEAR = "2024";

    /** nama kegiatan sesuai dokumen 2024 (bulan sengaja kosong) */
    private static final String[] ACTS = {
            "Audit Internal",
            "Kaji Ulang Dokumen",
            "Kaji Ulang Manajemen",
            "Pelatihan Teknis Lingkungan",
            "Evaluasi Pemasok",
            "Uji Banding Antar Analyst Wet Lab",
            "Uji Banding Antar Analyst Gas Lab",
            "Komparasi Test Antar GC",
            "Komparasi Test Wet Lab",
            "Korelasi Eksternal Feed Gas (ILM)",
            "Korelasi Eksternal LNG (DS LNG)",
            "Uji Profisiensi Air Limbah (WP ERA)",
            "Evaluasi Pelatihan",
            "Standarisasi RSG Gas Lab",
            "Evaluasi Umpan Balik Customer",
    };

    private final BlimsService svc;

    public BlimsQmsJadwalSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            for (BlimsMasterItem d : this.svc.masters("QMS_JADWAL")) {
                if (YEAR.equals(d.getC1() == null ? "" : d.getC1().trim())) return;   /* sudah ada */
            }
            if (!Files.exists(Paths.get(DIR + FILE))) {
                System.out.println("[JK seed] berkas tidak ditemukan, dilewati: " + FILE);
                return;
            }

            BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_JADWAL")
                    .code("FL/ACT.03/12/2020")            /* No. Rekaman */
                    .name("Jadwal Kegiatan Mutu Periode 2024")
                    .c1(YEAR)
                    .c2("3")                              /* No. Terbit */
                    .c3("0")                              /* No. Revisi */
                    .c4("2020-08-17")                     /* Tgl. Terbit */
                    .c5("FL/ACT.03")                      /* No. Formulir */
                    .c6("")
                    .description("Dokumen referensi dari berkas client. Penanda bulan pada berkas "
                            + "berupa arsiran gambar dan belum diisikan ke sistem.")
                    .status("Approved")
                    .orderNo(2024)
                    .build());

            int i = 1;
            for (String a : ACTS) {
                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_JADWALITEM").parentId(d.getId())
                        .name(a).code("").c1("")
                        .c4("")                            /* bulan: kosong, tidak ditebak */
                        .c5("Planned").orderNo(i++)
                        .build());
            }

            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_JADWALVER").parentId(d.getId())
                    .name(ORIG).c1(FILE)
                    .c2("3").c3("0")
                    .c4("system (seed)")
                    .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                    .c6("Y")
                    .description("Berkas asli client.")
                    .status("Active")
                    .build());

            System.out.println("[JK seed] Jadwal Kegiatan 2024 dibuat + " + ACTS.length + " kegiatan");
        } catch (Exception e) {
            System.out.println("[JK seed] dilewati: " + e.getMessage());
        }
    }
}
