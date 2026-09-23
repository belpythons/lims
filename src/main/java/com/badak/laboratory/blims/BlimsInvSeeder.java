package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.time.format.DateTimeFormatter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeder data dummy untuk modul Laboratory Inventory (/inv).
 *
 * <p>Menerapkan proteksi ganda: hanya berjalan jika blims.seed-inv=true
 * dan basis data berawalan jdbc:h2:.
 */
@Component
@Order(value = 75)
public class BlimsInvSeeder implements CommandLineRunner {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final BlimsService svc;

    @Value("${blims.seed-inv:false}")
    private boolean jalankan;

    @Value("${spring.datasource.url:}")
    private String urlBasisData;

    public BlimsInvSeeder(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        if (this.urlBasisData == null || !this.urlBasisData.startsWith("jdbc:h2:")) {
            System.out.println("[blims.seed-inv] DILEWATI: basis datanya bukan H2 (" + this.urlBasisData + ").");
            return;
        }
        if (this.svc.masters(BlimsInvController.M_RAK).isEmpty()) {
            tambahRak("RAK-A1", "Lemari Asam Anorganik", "Ruang Wet Lab (Room 101)", "Khusus larutan asam pekat (HCl, HNO3, H2SO4) dengan exhaust");
            tambahRak("RAK-B1", "Lemari Pelarut Organik", "Ruang Analisis Spektroskopi (Room 103)", "Solvent Grade HPLC, Methanol, Asetonitril, n-Heksana");
            tambahRak("RAK-C1", "Gudang Gas & Silinder Standar", "Ruang GC Lab (Room 105)", "Gas kalibrasi GC CH4, N2 UHP, H2, He dengan rantai pengaman");
            tambahRak("RAK-D1", "Rak Reagen & Buffer pH", "Ruang Wet Lab (Room 101)", "Buffer kalibrasi pH 4, 7, 10 dan larutan standar titrasi");
            tambahRak("RAK-E1", "Lemari Consumable & Filter", "Ruang Preparasi (Room 102)", "Syringe filter PTFE, vial GC, pipet ukur, membran filtrasi");
        }

        if (!this.svc.masters(BlimsInvController.M_ITEM).isEmpty()) {
            // Bahan contoh sudah ada, jadi tidak dibuat ulang. Penautan ke rak
            // tetap dijalankan supaya basis data pengembangan yang terlanjur
            // dibuat sebelum penautan ini ada ikut diperbaiki, tanpa perlu
            // dihapus lebih dulu. Operasinya idempoten.
            int diperbaiki = tautkanBahanKeRak();
            if (diperbaiki > 0) {
                System.out.println("[blims.seed-inv] " + diperbaiki
                        + " bahan contoh ditautkan ulang ke rak (c7/c8/c9).");
            }
            return;
        }

        LocalDate now = LocalDate.now();

        // 1. Gas Calibration Standard Methane 99.99% (Kategori: Gas, Stok Aman)
        tambahItemLengkap(
                "UJI-INV-001", "Gas Calibration Standard Methane 99.99%", "Gas", "Cylinder",
                "Gudang Gas Standar Rack G-1", "PT Air Products Indonesia", "CAS 74-82-8 / Purity 99.99%",
                "Ahmad Fauzi", 2.0, "Gas standar primer kalibrasi instrumen GC kilang LNG.",
                "LOT-CH4-2026A", now.minusMonths(2), now.plusMonths(10), "COA-AP-9901", "Ahmad Fauzi",
                10.0, 3.0, "Kalibrasi harian GC Train A & B");

        // 2. Asam Klorida HCl 37% p.a. (Kategori: Bahan Kimia, Stok Aman)
        tambahItemLengkap(
                "UJI-INV-002", "Hydrochloric Acid HCl 37% p.a.", "Bahan Kimia", "Liter",
                "Lemari Asam Wet Lab B-2", "PT Merck Chemicals Indonesia", "CAS 7647-01-0 / Grade p.a.",
                "Dewi Anggraini", 5.0, "Reagen digesti dan titrasi asam-basa.",
                "LOT-HCL-2026B", now.minusMonths(3), now.plusMonths(18), "COA-MRK-4421", "Dewi Anggraini",
                15.0, 4.0, "Preparasi sampel air pendingin cooling tower");

        // 3. Buffer Solution pH 7.00 (Kategori: Reagen, Mendekati Expired / < 30 hari)
        tambahItemLengkap(
                "UJI-INV-003", "Buffer Solution pH 7.00 (25°C)", "Reagen", "Botol",
                "Rak Reagen R-1 Wet Lab", "PT Thermo Fisher Scientific", "Certified pH 7.00 ± 0.01",
                "Dewi Anggraini", 3.0, "Kalibrasi harian pH meter lab lingkungan.",
                "LOT-BUF7-2025C", now.minusMonths(11), now.plusDays(15), "COA-TF-7712", "Dewi Anggraini",
                6.0, 2.0, "Kalibrasi harian pH meter");

        // 4. Buffer Solution pH 4.01 (Kategori: Reagen, Sudah Expired)
        tambahItemLengkap(
                "UJI-INV-004", "Buffer Solution pH 4.01 (25°C)", "Reagen", "Botol",
                "Rak Reagen R-1 Wet Lab", "PT Thermo Fisher Scientific", "Certified pH 4.01 ± 0.01",
                "Dewi Anggraini", 3.0, "Kalibrasi pH meter rentang asam.",
                "LOT-BUF4-2025B", now.minusMonths(13), now.minusDays(8), "COA-TF-6650", "Dewi Anggraini",
                4.0, 1.0, "Kalibrasi elektroda pH meter");

        // 5. Methanol HPLC Grade (Kategori: Bahan Kimia, Stok Aman)
        tambahItemLengkap(
                "UJI-INV-005", "Methanol HPLC Grade 99.9%", "Bahan Kimia", "Liter",
                "Gudang Solven Flammable S-3", "PT Merck Chemicals Indonesia", "CAS 67-56-1 / HPLC Purity >= 99.9%",
                "Ahmad Fauzi", 8.0, "Pelarut organik untuk kromatografi.",
                "LOT-MEOH-2026D", now.minusMonths(1), now.plusMonths(24), "COA-MRK-8819", "Ahmad Fauzi",
                20.0, 5.0, "Elusi pengujian hidrokarbon");

        // 6. Silver Nitrate AgNO3 0.1 N (Kategori: Standar/CRM, Stok Kritis / Di bawah minimum)
        tambahItemLengkap(
                "UJI-INV-006", "Silver Nitrate AgNO3 0.1 N Standard Solution", "Standar/CRM", "Botol",
                "Lemari Standar Analitik R-3", "PT Merck Chemicals Indonesia", "Volumetric Solution 0.1 N",
                "Dewi Anggraini", 4.0, "Titrasi penentuan kadar klorida air demineralisasi.",
                "LOT-AGNO-2026E", now.minusMonths(4), now.plusMonths(8), "COA-MRK-3301", "Dewi Anggraini",
                4.0, 3.0, "Analisa klorida Boiler Feed Water");

        // 7. Indicator Phenolphthalein 1% (Kategori: Reagen, Stok Aman)
        tambahItemLengkap(
                "UJI-INV-007", "Indicator Phenolphthalein 1% in Ethanol", "Reagen", "Botol",
                "Rak Reagen R-2 Wet Lab", "In-House Preparation", "Indikator Trayek pH 8.2 - 10.0",
                "Dewi Anggraini", 2.0, "Indikator titrasi asidimetri/alkalimetri.",
                "LOT-PP-2026F", now.minusMonths(2), now.plusMonths(14), "COA-INH-102", "Dewi Anggraini",
                5.0, 1.0, "Pengujian alkalinitas air boiler");

        // 8. Syringe Filter PTFE 0.45 um (Kategori: Consumable, Stok Aman)
        tambahItemLengkap(
                "UJI-INV-008", "Syringe Filter PTFE 0.45 um Dia 25mm", "Consumable", "Pack",
                "Laci Consumable C-1", "PT Merck Chemicals Indonesia", "Porositas 0.45 um non-sterile",
                "Ahmad Fauzi", 5.0, "Penyaringan sampel sebelum injeksi kromatografi.",
                "LOT-SF-2026G", now.minusMonths(3), now.plusMonths(36), "COA-MRK-5520", "Ahmad Fauzi",
                12.0, 2.0, "Filtrasi sampel minyak pelumas");

        int tertaut = tautkanBahanKeRak();
        System.out.println("[blims.seed-inv] Berhasil membuat 8 master bahan inventory beserta lot batch dan transaksi mutasi ("
                + tertaut + " bahan ditautkan ke rak).");
    }

    /**
     * Menautkan bahan contoh ke baris INV_RAK lewat kolom c7 (id rak), c8
     * (shelf), dan c9 (posisi).
     *
     * <p>Sebelumnya seeder hanya mengisi c3, yaitu lokasi berupa teks bebas.
     * Akibatnya rak yang dibuatnya sendiri selalu tampak kosong: layar Master
     * Rak dan jawaban Lab Assistant untuk "isi rak" mencari bahan lewat c7,
     * bukan lewat teks bebas. c3 tetap diisi sebagai keterangan yang terbaca
     * manusia, dan dipakai sebagai cadangan bila bahan belum punya rak.
     */
    private int tautkanBahanKeRak() {
        Map<String, String[]> penempatan = new LinkedHashMap<>();
        penempatan.put("UJI-INV-001", new String[]{"RAK-C1", "1", "A"});
        penempatan.put("UJI-INV-002", new String[]{"RAK-A1", "1", "A"});
        penempatan.put("UJI-INV-003", new String[]{"RAK-D1", "1", "A"});
        penempatan.put("UJI-INV-004", new String[]{"RAK-D1", "1", "B"});
        penempatan.put("UJI-INV-005", new String[]{"RAK-B1", "2", "A"});
        penempatan.put("UJI-INV-006", new String[]{"RAK-D1", "2", "C"});
        penempatan.put("UJI-INV-007", new String[]{"RAK-D1", "2", "D"});
        penempatan.put("UJI-INV-008", new String[]{"RAK-E1", "3", "A"});

        Map<String, Long> idRak = new LinkedHashMap<>();
        for (BlimsMasterItem r : this.svc.masters(BlimsInvController.M_RAK)) {
            idRak.put(r.getCode(), r.getId());
        }

        int jumlah = 0;
        for (BlimsMasterItem it : this.svc.masters(BlimsInvController.M_ITEM)) {
            String[] tempat = penempatan.get(it.getCode());
            if (tempat == null) {
                continue;
            }
            Long rakId = idRak.get(tempat[0]);
            if (rakId == null) {
                continue;
            }
            it.setC7(String.valueOf(rakId));
            it.setC8(tempat[1]);
            it.setC9(tempat[2]);
            this.svc.save(it);
            jumlah++;
        }
        return jumlah;
    }

    private void tambahItemLengkap(
            String kode, String nama, String kategori, String satuan, String lokasi,
            String pemasok, String spek, String pic, Double minStok, String deskripsi,
            String noLot, LocalDate tglTerima, LocalDate tglExp, String noCoa, String penerima,
            Double jmlTerima, Double jmlKeluar, String keperluanKeluar) {

        BlimsMasterItem item = BlimsMasterItem.builder()
                .module(BlimsInvController.M_ITEM)
                .code(kode)
                .name(nama)
                .c1(kategori)
                .c2(satuan)
                .c3(lokasi)
                .c4(pemasok)
                .c5(spek)
                .c6(pic)
                .num1(minStok)
                .description(deskripsi)
                .status("Active")
                .build();
        item = this.svc.save(item);

        // Tambah Batch
        BlimsMasterItem batch = BlimsMasterItem.builder()
                .module(BlimsInvController.M_BATCH)
                .parentId(item.getId())
                .code(noLot)
                .c1(tglTerima.format(ISO))
                .c2(tglExp.format(ISO))
                .c3(noCoa)
                .c4(penerima)
                .num1(jmlTerima)
                .description("Batch contoh untuk pengujian B-LIMS")
                .status("Active")
                .build();
        batch = this.svc.save(batch);

        // Transaksi Masuk
        this.svc.save(BlimsMasterItem.builder()
                .module(BlimsInvController.M_TRX)
                .parentId(item.getId())
                .c1("Masuk")
                .c2(tglTerima.format(ISO))
                .c3(String.valueOf(batch.getId()))
                .c4(penerima)
                .c5("Penerimaan pengadaan rutin")
                .num1(jmlTerima)
                .description("Penerimaan stok lot " + noLot)
                .status("Active")
                .build());

        // Transaksi Keluar (jika ada pemakaian)
        if (jmlKeluar != null && jmlKeluar > 0) {
            this.svc.save(BlimsMasterItem.builder()
                    .module(BlimsInvController.M_TRX)
                    .parentId(item.getId())
                    .c1("Keluar")
                    .c2(LocalDate.now().minusDays(3).format(ISO))
                    .c3(String.valueOf(batch.getId()))
                    .c4(pic)
                    .c5(keperluanKeluar)
                    .num1(jmlKeluar)
                    .description("Pemakaian pengujian operasional lab")
                    .status("Active")
                    .build());
        }
    }

    private void tambahRak(String kode, String nama, String ruangan, String ket) {
        this.svc.save(BlimsMasterItem.builder()
                .module(BlimsInvController.M_RAK)
                .code(kode)
                .name(nama)
                .c1(ruangan)
                .description(ket)
                .status("Active")
                .build());
    }
}
