package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Data dummy Laboratorium Subkontrak per tahun (/qms/p/subkontrak):
 * 7 baris per tahun 2024-2026, dokumen kelengkapan (SOW / Invoice / Berita Acara)
 * dari kolam PDF {@link BlimsQmsMasifKit}, dan Vendor Evaluation FL/CTR.03.
 * Gerbang & penanda sama dengan seeder masif lain (H2 saja, c9=UJI-MASIF).
 */
@Component
@Order(value = 85)
public class BlimsQmsMasifSubkSeeder implements CommandLineRunner {

    private static final String LABEL = "seed-qms-masif/subkontrak";

    /** {nama lab, alamat, no. telp, keterangan} - GAMBAR A */
    private static final String[][] LAB = {
        {"PT Mutuagung Lestari", "Jl. Raya Bogor No. 19 KM-33, Cimanggis – Depok 16953 Jakarta", "(021) 8740202", "Laboratorium Penguji dan Kalibrasi"},
        {"Departement Perindustrian RI Balai Riset dan Standarisasi Industri Samarinda (Baristand Industri Samarinda)", "Jl. Harmonika No. 03 Samarinda, Kaltim 73123", "(0541) 732274, 746218", "Laboratorium Penguji"},
        {"PT Unilab Perdana", "Jl. Ciledug Raya No. 10 Cipulir", "+62 217253322 Fax +62 62 7253323", "Laboratorium Penguji dan Kalibrasi"},
        {"UPTD Balai Pengujian dan Sertifikasi Mutu Barang Disperindagkop dan UKM Prov. Kaltim", "Jl. MT Haryono No.45 Samarinda", "(0541) 733731", "Laboratorium Penguji dan Kalibrasi"},
        {"PT Bisa Mandiri Strategi Investasi", "Jl. Raya Serpong Batan Indah Blok F/90, Setu, Tangerang Selatan", "(021) 29432095", "Laboratorium Kalibrasi"},
        {"PT Trusur Unggul Teknusa", "Ruko Jalan Lapangan Tembak Raya No. 64G, Cibubur, Jakarta Timur", "(021) 29627001", "Laboratorium Penguji dan Kalibrasi"},
        {"PT. TÜV NORD Indonesia", "Jl. Science Tim. 1, Sertajaya, Kec. Cikarang Tim., Kabupaten Bekasi, Jawa Barat 17530", "(021) 29574720", "Laboratorium Kalibrasi"}
    };

    private static final String[] SLOT = {"sow", "invoice", "ba"};
    private static final String[] SLOT_NAMA = {"SOW", "Invoice", "Berita_Acara"};

    private final BlimsService svc;
    private final BlimsQmsMasifKit kit;

    public BlimsQmsMasifSubkSeeder(BlimsService svc, BlimsQmsMasifKit kit) {
        this.svc = svc;
        this.kit = kit;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.kit.bolehJalan(LABEL)) return;
        // Reseed jika data belum ada atau re-seed data masif
        if (!this.svc.masters("QMS_SUBK").isEmpty()) return;
        int kini = LocalDate.now().getYear();
        for (int y = kini - 2; y <= kini; y++) this.tahun(y, y == kini);
        System.out.println("[" + LABEL + "] " + this.kit.barisDibuat() + " baris total seeder masif.");
    }

    private void tahun(int y, boolean berjalan) {
        BlimsMasterItem t = this.kit.simpan(this.kit.b("QMS_SUBK")
                .name("Laboratorium Subkontrak " + y).c1(String.valueOf(y)).orderNo(y).status("Active"));
        for (int i = 0; i < LAB.length; i++) {
            String[] l = LAB[i];
            BlimsMasterItem r = this.kit.simpan(this.kit.b("QMS_SUBKROW").parentId(t.getId()).orderNo(i + 1)
                    .name(l[0]).c1(l[0]).c2(l[1]).c3(l[2])
                    .description(l[3]));

            /* tahun berjalan: kelengkapan bertahap supaya persentase terlihat bervariasi */
            int dok = berjalan ? Math.max(0, 3 - i / 2) : 3;
            String singkat = l[0].replaceAll("[^A-Za-z]+", "_").replaceAll("^_|_$", "");
            if (singkat.length() > 30) singkat = singkat.substring(0, 30);
            for (int s = 0; s < dok; s++) {
                String berkas = this.kit.berkasBerikut();
                if (berkas == null) break;
                LocalDateTime kapan = this.kit.waktuKerja(LocalDate.of(y, Math.min(12, 2 + i + s), 10 + s));
                this.kit.simpan(this.kit.b("QMS_SUBKFILE").parentId(r.getId()).code(SLOT[s])
                        .name(SLOT_NAMA[s] + "_" + singkat + "_" + y + ".pdf").c1(berkas)
                        .c3(this.kit.pilih(BlimsQmsMasifKit.PELAKU)).c4(kapan.format(BlimsQmsMasifKit.F_WAKTU))
                        .c6("Y").status("Active"));
            }

            /* evaluasi: semua baris tahun lalu, 3 baris pertama tahun berjalan */
            if (berjalan && i >= 3) continue;
            StringBuilder sk = new StringBuilder();
            int jml = 0;
            for (int k = 0; k < BlimsQmsSubkController.CRITERIA.length; k++) {
                int n = i == 5 ? this.kit.antara(2, 3) : this.kit.antara(3, 5);
                jml += n;
                sk.append(k == 0 ? "" : ",").append(n);
            }
            this.kit.simpan(this.kit.b("QMS_SUBKEVAL").parentId(r.getId())
                    .code(String.format("FL/CTR.03/%02d/%d", i + 1, y)).c1(y + "-12-31").c2(sk.toString())
                    .c3(l[1] + " / " + l[2]).c4("Penyedia Jasa Pengujian Subkontrak")
                    .c5("Liesli Indah|Day Supervisor").c6("Ronggo Ahmad Wikanswasto|Laboratory & EC Manager")
                    .description(i == 5 ? "Beberapa laporan hasil uji terlambat; perlu perbaikan jadwal pengiriman." : "")
                    .num1(Math.round(jml * 10.0 / BlimsQmsSubkController.CRITERIA.length) / 10.0)
                    .status("Active"));
        }
    }
}
