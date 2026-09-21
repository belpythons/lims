package com.badak.laboratory.blims;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.stereotype.Component;

/**
 * Seed data awal Akta & SK - IDEMPOTENT.
 *
 * Mendaftarkan 4 dokumen legal asli milik client yang berkasnya sudah ada di
 * folder dokumen QMS. Dijalankan setiap aplikasi start, tetapi:
 *   - dokumen hanya dibuat bila nomor dokumennya BELUM ada
 *   - berkas yang tidak ditemukan akan DILEWATI (tidak membuat record kosong)
 *
 * Metadata berasal dari dokumen/keterangan client. Nomor revisi TIDAK dikarang:
 * dokumen-dokumen ini tidak mencantumkan nomor revisi, sehingga dibiarkan kosong
 * dan ditampilkan sebagai "-" sampai Document Controller mengisinya.
 */
@Component
public class BlimsQmsDocSeeder implements ApplicationRunner {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";

    /** {kategori, nomor dokumen, judul, jenis, tahun, tglTerbit, tglBerlaku, status, berkas, namaAsli} */
    private static final String[][] SEED = {
            {"tdp", "TDP-BADAK-001",
             "Tanda Daftar Perusahaan PT Badak NGL",
             "Tanda Daftar Perusahaan", "2019", "", "", "Active",
             "seed-tdp-2019.pdf", "001. Tanda Daftar Perusahaan (PT).pdf"},

            {"sk", "457/BG00/2019-077",
             "Surat Keputusan Penerapan Sistem Manajemen Mutu Laboratory & Environment Control PT Badak NGL",
             "Surat Keputusan", "2019", "2019-09-10", "2019-09-10", "Expired",
             "seed-sk-2019.pdf", "002. Surat Keputusan (SK) Tahun 2019.pdf"},

            {"akta", "24",
             "Akta Pendirian PT Badak NGL Nomor 24 Tahun 1974",
             "Akta Perusahaan", "1974", "1974-03-18", "1974-03-18", "Active",
             "seed-akta-1974.pdf", "003. Akta PT. Badak NGL Tahun 1974.pdf"},

            {"sk", "556/BP30/2024-810.00",
             "Surat Perintah Penerapan Sistem Manajemen Mutu ISO/IEC 17025:2017 Laboratory & Environment Control Tahun 2024-2025",
             "Surat Keputusan", "2024", "2024-10-02", "2024-10-02", "Active",
             "seed-sk-iso-2024.pdf", "SK ISO 2024.pdf"},
    };

    private final BlimsService svc;

    public BlimsQmsDocSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            for (String[] s : SEED) {
                /* idempotent: lewati bila nomor dokumen sudah ada */
                boolean exists = false;
                for (BlimsMasterItem d : this.svc.masters("QMS_DOC")) {
                    if (s[1].equalsIgnoreCase(d.getCode() == null ? "" : d.getCode().trim())) { exists = true; break; }
                }
                if (exists) continue;

                /* jangan buat record bila berkasnya tidak ada */
                if (!Files.exists(Paths.get(DIR + s[8]))) {
                    System.out.println("[QMS seed] berkas tidak ditemukan, dilewati: " + s[8]);
                    continue;
                }

                BlimsMasterItem doc = this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_DOC")
                        .code(s[1]).name(s[2]).c1(s[3]).c2(s[4])
                        .c3(s[0])
                        .c4("Laboratory & Environment Control")
                        .c5("").c6("")
                        .description("Dokumen legal PT Badak NGL.")
                        .status(s[7])
                        .build());

                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_DOCVER").parentId(doc.getId())
                        .code("")                      /* nomor revisi tidak tercantum -> dibiarkan kosong */
                        .name(s[9]).c1(s[8])
                        .c2(s[5]).c3(s[6])
                        .c4("system (seed)")
                        .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                        .c6("Y")
                        .description("Dokumen awal dari berkas client.")
                        .status("Active")
                        .build());

                System.out.println("[QMS seed] dokumen dibuat: " + s[1]);
            }
        } catch (Exception e) {
            System.out.println("[QMS seed] dilewati: " + e.getMessage());
        }
    }
}
