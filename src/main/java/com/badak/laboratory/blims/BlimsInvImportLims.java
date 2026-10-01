package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Impor sekali jalan: master bahan Laboratory Inventory dari LIMS lama
 * (10.10.1.190:8090, halaman /items) ke modul Laboratory Inventory B-LIMS.
 *
 * <p>Berisi 12 bahan, 5 rak, dan 4 supplier persis seperti di LIMS lama, dengan
 * stok awal dicatat sebagai batch "SALDO-AWAL-LIMS" + transaksi Masuk (stok di
 * B-LIMS selalu dihitung dari transaksi, tidak pernah angka bebas).
 *
 * <p>MATI secara bawaan: hanya jalan bila {@code blims.import-lims-inv=true}.
 * Idempoten - rak, supplier, dan bahan yang kodenya sudah ada dilewati, jadi
 * aman bila flag tertinggal menyala. Kode bahan = barcode LIMS lama
 * (BNG-CHM-000001 dst.) karena B-LIMS memakai kode bahan langsung sebagai barcode.
 */
@Component
@Order(value = 76)
public class BlimsInvImportLims implements CommandLineRunner {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** {kode rak, nama rak} */
    private static final String[][] RAK = {
            {"R-A1", "Rak Bahan Kimia Asam"},
            {"R-A2", "Rak Bahan Kimia Basa"},
            {"R-B1", "Rak CRM & Standar"},
            {"R-C1", "Rak Glassware"},
            {"R-D1", "Rak APD & Safety"}
    };

    /** {kode supplier, nama} */
    private static final String[][] SUPPLIER = {
            {"SUP-01", "PT Merck Indonesia"},
            {"SUP-02", "PT Pyrex Indonesia"},
            {"SUP-03", "PT Safety First Indonesia"},
            {"SUP-04", "PT Sigma-Aldrich Indonesia"}
    };

    /**
     * {barcode, kode internal, nama, kategori, satuan, stok, min, max, spesifikasi,
     *  supplier, harga per unit, kondisi simpan, no sertifikat, kode rak, shelf, posisi}
     */
    private static final String[][] BAHAN = {
            {"BNG-CHM-000001", "CHM-000001", "Asam Sulfat (H2SO4) 98%", "Bahan Kimia", "Botol", "15", "3", "30", "PA Grade, 2.5L", "PT Merck Indonesia", "450000", "Suhu ruang, wadah tertutup rapat", "COA-MRK-2024-001", "R-A1", "1", "A"},
            {"BNG-CHM-000002", "CHM-000002", "Asam Klorida (HCl) 37%", "Bahan Kimia", "Botol", "8", "2", "20", "PA Grade, 2.5L", "PT Merck Indonesia", "380000", "Suhu ruang, lemari asam", "COA-MRK-2024-002", "R-A1", "1", "B"},
            {"BNG-CHM-000003", "CHM-000003", "Natrium Hidroksida (NaOH) Pellet", "Bahan Kimia", "Botol", "4", "2", "15", "PA Grade, 1Kg", "PT Sigma-Aldrich Indonesia", "320000", "Suhu ruang, wadah kering", "COA-SIG-2024-001", "R-A2", "1", "A"},
            {"BNG-CHM-000004", "CHM-000004", "Indikator Phenolphthalein", "Bahan Kimia", "Botol", "1", "2", "10", "100mL", "PT Merck Indonesia", "85000", "Suhu ruang, hindari cahaya langsung", "", "R-A2", "2", "C"},
            {"BNG-CRM-000001", "CRM-000001", "CRM pH Buffer 7.00", "Bahan Referensi", "Botol", "3", "1", "5", "500mL", "PT Sigma-Aldrich Indonesia", "650000", "Suhu 4-8°C", "CRM-ISO-2024-001", "R-B1", "1", "A"},
            {"BNG-CRM-000002", "CRM-000002", "CRM pH Buffer 4.01", "Bahan Referensi", "Botol", "2", "1", "5", "500mL", "PT Sigma-Aldrich Indonesia", "650000", "Suhu 4-8°C", "CRM-ISO-2024-002", "R-B1", "1", "B"},
            {"BNG-GLW-000001", "GLW-000001", "Beaker Glass 250mL", "Glassware", "Buah", "25", "5", "50", "Pyrex, Low Form", "PT Pyrex Indonesia", "120000", "", "", "R-C1", "3", "A"},
            {"BNG-GLW-000002", "GLW-000002", "Erlenmeyer 250mL", "Glassware", "Buah", "20", "5", "40", "Pyrex, Narrow Mouth", "PT Pyrex Indonesia", "135000", "", "", "R-C1", "3", "B"},
            {"BNG-SAF-000001", "SAF-000001", "Safety Glasses", "Alat Keselamatan", "Buah", "30", "5", "50", "Anti-fog, UV Protection", "PT Safety First Indonesia", "75000", "", "", "R-D1", "1", "A"},
            {"BNG-SAF-000002", "SAF-000002", "Sarung Tangan Nitril - Size L", "Alat Keselamatan", "Box", "2", "3", "20", "Box/100pcs, Size L", "PT Safety First Indonesia", "180000", "", "", "R-D1", "2", "A"},
            {"BNG-CHM-000005", "CHM-000005", "Aseton (CH3COCH3)", "Bahan Kimia", "Jerigen", "6", "2", "15", "Technical Grade, 5L", "PT Merck Indonesia", "250000", "Suhu ruang, jauhkan dari api", "", "R-A1", "2", "D"},
            {"BNG-FLT-000001", "FLT-000001", "Kertas Saring Whatman No.42", "Kertas Saring & Filter", "Box", "0", "2", "10", "Diameter 125mm, Box/100pcs", "PT Sigma-Aldrich Indonesia", "850000", "", "", "R-C1", "5", "A"}
    };

    private final BlimsService svc;

    @Value("${blims.import-lims-inv:false}")
    private boolean jalankan;

    public BlimsInvImportLims(BlimsService svc) {
        this.svc = svc;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!this.jalankan) {
            return;
        }
        String hariIni = LocalDate.now().format(ISO);

        Map<String, Long> idRak = new HashMap<String, Long>();
        for (BlimsMasterItem r : this.svc.masters(BlimsInvController.M_RAK)) {
            idRak.put(nz(r.getCode()), r.getId());
        }
        int rakBaru = 0;
        for (String[] r : RAK) {
            if (idRak.containsKey(r[0])) continue;
            BlimsMasterItem s = this.svc.save(BlimsMasterItem.builder()
                    .module(BlimsInvController.M_RAK).code(r[0]).name(r[1])
                    .c1("Laboratorium").description("Diimpor dari LIMS lama (8090)")
                    .status("Active").build());
            idRak.put(r[0], s.getId());
            rakBaru++;
        }

        Map<String, Boolean> adaSupplier = new HashMap<String, Boolean>();
        for (BlimsMasterItem s : this.svc.masters(BlimsInvController.M_SUPPLIER)) {
            adaSupplier.put(nz(s.getName()).toUpperCase(), Boolean.TRUE);
        }
        int supBaru = 0;
        for (String[] s : SUPPLIER) {
            if (adaSupplier.containsKey(s[1].toUpperCase())) continue;
            this.svc.save(BlimsMasterItem.builder()
                    .module(BlimsInvController.M_SUPPLIER).code(s[0]).name(s[1])
                    .status("Active").build());
            supBaru++;
        }

        /* merk-harga-01okt: bahan yang diimpor 29 Sep menyimpan nama pemasok di Merk dan belum punya
           harga. Merk milik bahannya sendiri, pemasok milik penerimaan (batch), dan harga per unit
           dibutuhkan untuk Inventory Value. Aman diulang: hanya mengisi yang masih kosong. */
        int diperbaiki = 0;
        Map<String, String[]> petaBahan = new HashMap<String, String[]>();
        for (String[] b : BAHAN) petaBahan.put(b[0].toUpperCase(), b);
        for (BlimsMasterItem it : this.svc.masters(BlimsInvController.M_ITEM)) {
            String[] b = petaBahan.get(nz(it.getCode()).toUpperCase());
            if (b == null) continue;
            boolean ubah = false;
            if (nz(it.getC4()).equals(b[9])) { it.setC4(merkDari(b[9])); this.svc.save(it); ubah = true; }
            for (BlimsMasterItem bt : this.svc.children(BlimsInvController.M_BATCH, it.getId())) {
                if (!"SALDO-AWAL-LIMS".equals(nz(bt.getCode()))) continue;
                boolean bubah = false;
                if (nz(bt.getC9()).isEmpty() && !"0".equals(b[10])) { bt.setC9(b[10]); bubah = true; }
                if (nz(bt.getC5()).isEmpty()) { bt.setC5(b[9]); bubah = true; }
                if (nz(bt.getC8()).isEmpty()) { bt.setC8(merkDari(b[9])); bubah = true; }
                if (bubah) { this.svc.save(bt); ubah = true; }
            }
            if (ubah) diperbaiki++;
        }

        Map<String, Boolean> adaBahan = new HashMap<String, Boolean>();
        for (BlimsMasterItem it : this.svc.masters(BlimsInvController.M_ITEM)) {
            adaBahan.put(nz(it.getCode()).toUpperCase(), Boolean.TRUE);
        }
        int bahanBaru = 0;
        for (String[] b : BAHAN) {
            if (adaBahan.containsKey(b[0].toUpperCase())) continue;
            double stok = angka(b[5]);
            StringBuilder ket = new StringBuilder("Kode internal LIMS lama: ").append(b[1]);
            if (!b[11].isEmpty()) ket.append(". Penyimpanan: ").append(b[11]);
            if (!"0".equals(b[10])) ket.append(". Harga/unit: Rp ").append(rupiah(b[10]));
            Long rakId = idRak.get(b[13]);
            BlimsMasterItem item = BlimsMasterItem.builder()
                    .module(BlimsInvController.M_ITEM)
                    .code(b[0]).name(b[2]).c1(b[3]).c2(b[4])
                    .c3(namaRak(b[13]))
                    .c4(merkDari(b[9])).c5(b[8])
                    .c7(rakId == null ? null : String.valueOf(rakId)).c8(b[14]).c9(b[15])
                    .num1(Double.valueOf(angka(b[6]))).num2(Double.valueOf(angka(b[7])))
                    .description(ket.toString())
                    .status("Active").build();
            item = this.svc.save(item);
            if (stok > 0d) {
                BlimsMasterItem batch = this.svc.save(BlimsMasterItem.builder()
                        .module(BlimsInvController.M_BATCH).parentId(item.getId())
                        .code("SALDO-AWAL-LIMS").c1(hariIni).c3(b[12]).c4("Impor LIMS lama")
                        .c5(b[9]).c8(merkDari(b[9])).c9("0".equals(b[10]) ? "" : b[10])
                        .num1(Double.valueOf(stok))
                        .description("Saldo awal hasil impor dari LIMS lama (8090)")
                        .status("Active").build());
                this.svc.save(BlimsMasterItem.builder()
                        .module(BlimsInvController.M_TRX).parentId(item.getId())
                        .c1("Masuk").c2(hariIni).c3(String.valueOf(batch.getId()))
                        .c4("Impor LIMS lama").c5("Saldo awal")
                        .num1(Double.valueOf(stok))
                        .description("Saldo awal hasil impor dari LIMS lama (8090)")
                        .status("Active").build());
            }
            bahanBaru++;
        }
        System.out.println("[blims.import-lims-inv] rak baru=" + rakBaru + ", supplier baru=" + supBaru
                + ", bahan baru=" + bahanBaru + ", diperbaiki=" + diperbaiki + " (yang sudah ada dilewati).");
    }

    /** "PT Merck Indonesia" -> "Merck": nama usaha pemasok tanpa awalan/akhiran badan usaha */
    static String merkDari(String pemasok) {
        String m = nz(pemasok).replaceFirst("^(?i)PT\\.?\\s+", "").replaceFirst("(?i)\\s+Indonesia$", "").trim();
        return m.isEmpty() ? nz(pemasok) : m;
    }

    private String namaRak(String kode) {
        for (String[] r : RAK) {
            if (r[0].equals(kode)) return r[1];
        }
        return "";
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static double angka(String s) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0d;
        }
    }

    private static String rupiah(String s) {
        String t = new StringBuilder(s).reverse().toString().replaceAll("(\\d{3})(?=\\d)", "$1.");
        return new StringBuilder(t).reverse().toString();
    }
}
