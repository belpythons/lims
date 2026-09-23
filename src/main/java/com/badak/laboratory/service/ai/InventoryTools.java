package com.badak.laboratory.service.ai;

import com.badak.laboratory.blims.BlimsInvController;
import com.badak.laboratory.blims.BlimsMasterItem;
import com.badak.laboratory.blims.BlimsService;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Kumpulan fungsi BACA-SAJA yang boleh dipanggil model bahasa.
 *
 * <p>Membaca data lewat {@link BlimsService} di atas tabel terpadu
 * blims_master_item, mengikuti rancangan modul Laboratory Inventory B-LIMS:
 * INV_ITEM untuk master bahan, INV_BATCH untuk lot, INV_TRX untuk mutasi,
 * INV_RAK untuk rak, dan INV_SUPPLIER untuk pemasok.
 *
 * <p>Satu sifat rancangan itu menentukan isi kelas ini: <b>stok tidak pernah
 * disimpan sebagai angka</b>, melainkan selalu dihitung ulang dari INV_TRX.
 * Karena itu tidak ada satu pun fungsi yang mengembalikan "kolom stok" - yang
 * dikembalikan adalah hasil hitungan, sama persis dengan yang dipakai layar.
 *
 * <p>Model tidak pernah diberi angka lewat prompt; ia memanggil fungsi di sini
 * dan menyusun kalimat dari hasilnya, sehingga angka di layar selalu berasal
 * dari basis data.
 *
 * <p>TIDAK ADA operasi tulis, dan tidak boleh ditambahkan: mutasi stok harus
 * lewat layar yang mencatat pelaku dan waktunya, bukan lewat percakapan.
 */
@Component
public class InventoryTools {

    private final BlimsService svc;

    public InventoryTools(BlimsService svc) {
        this.svc = svc;
    }

    /** Deklarasi fungsi dalam bentuk yang dimengerti Gemini (functionDeclarations). */
    public List<Map<String, Object>> deklarasi() {
        List<Map<String, Object>> daftar = new ArrayList<Map<String, Object>>();
        daftar.add(fungsi("cariBarang",
                "Mencari bahan/barang inventory laboratorium berdasarkan sebagian nama, kode, CAS, atau pemasok.",
                param("kataKunci", "Sebagian nama, kode, CAS, atau pemasok. Contoh: HCl, UJI-INV-001, Methane")));
        daftar.add(fungsi("cekStok",
                "Memeriksa sisa stok sebuah bahan. Stok dihitung dari seluruh mutasi INV_TRX, bukan dari kolom tersimpan.",
                param("kataKunci", "Nama atau kode bahan yang ingin diperiksa stoknya")));
        daftar.add(fungsi("lokasiBarang",
                "Menunjukkan rak, ruangan, nomor shelf, dan nomor posisi penyimpanan sebuah bahan.",
                param("kataKunci", "Nama atau kode bahan yang ingin dicari lokasinya")));
        daftar.add(fungsi("rekomendasiFefo",
                "Merekomendasikan lot/batch mana yang harus diambil lebih dulu menurut kaidah FEFO "
              + "(First Expired First Out), beserta sisa tiap lot dan tanggal kedaluwarsanya.",
                param("kataKunci", "Nama atau kode bahan yang akan diambil")));
        daftar.add(fungsi("batchKedaluwarsa",
                "Menampilkan lot/batch yang sudah kedaluwarsa atau akan kedaluwarsa dalam sekian hari ke depan.",
                param("hari", "Jumlah hari ke depan yang diperiksa. Contoh: 30. Kosongkan untuk 90 hari.")));
        daftar.add(fungsi("isiRak",
                "Menampilkan seluruh bahan yang tersimpan pada sebuah rak.",
                param("rak", "Kode rak (misal RAK-A1) atau sebagian nama rak (misal lemari asam)")));
        daftar.add(fungsi("stokMinimum",
                "Menampilkan bahan yang stoknya sudah habis atau berada pada/di bawah batas minimum.", null));
        daftar.add(fungsi("daftarRak",
                "Menampilkan seluruh rak penyimpanan beserta kode, nama, dan ruangannya.", null));
        return daftar;
    }

    /** Menjalankan satu fungsi dan mengembalikan hasilnya sebagai peta sederhana. */
    public Map<String, Object> panggil(String nama, Map<String, Object> argumen) {
        String kataKunci = teks(argumen, "kataKunci");

        if ("cariBarang".equals(nama) || "cekStok".equals(nama) || "lokasiBarang".equals(nama)) {
            return bungkus("bahan", ringkasSemua(cari(kataKunci)));
        }
        if ("rekomendasiFefo".equals(nama)) {
            return fefo(kataKunci);
        }
        if ("batchKedaluwarsa".equals(nama)) {
            return kedaluwarsa(teks(argumen, "hari"));
        }
        if ("isiRak".equals(nama)) {
            return bungkus("bahan", ringkasSemua(isiRak(teks(argumen, "rak"))));
        }
        if ("stokMinimum".equals(nama)) {
            List<Map<String, Object>> perlu = new ArrayList<Map<String, Object>>();
            for (BlimsMasterItem it : this.svc.masters(BlimsInvController.M_ITEM)) {
                Map<String, Object> m = ringkas(it);
                String status = String.valueOf(m.get("statusStok"));
                if ("Habis".equals(status) || "Di bawah minimum".equals(status)) {
                    perlu.add(m);
                }
            }
            return bungkus("bahan", perlu);
        }
        if ("daftarRak".equals(nama)) {
            List<Map<String, Object>> rak = new ArrayList<Map<String, Object>>();
            for (BlimsMasterItem r : this.svc.masters(BlimsInvController.M_RAK)) {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("kodeRak", r.getCode());
                m.put("namaRak", r.getName());
                m.put("ruangan", r.getC1());
                m.put("keterangan", r.getDescription());
                rak.add(m);
            }
            return bungkus("rak", rak);
        }

        Map<String, Object> galat = new LinkedHashMap<String, Object>();
        galat.put("galat", "Fungsi '" + nama + "' tidak dikenal.");
        return galat;
    }

    // ------------------------------------------------------------------
    // Pembacaan data - mengikuti perhitungan yang sama dengan BlimsInvController
    // ------------------------------------------------------------------

    /**
     * Stok SELALU dihitung dari mutasi, tidak pernah dibaca dari kolom.
     * Masuk menambah, Keluar dan Pembuangan mengurangi, Penyesuaian dipakai apa
     * adanya sehingga boleh bernilai negatif.
     */
    private double stok(Long itemId) {
        double s = 0d;
        for (BlimsMasterItem t : this.svc.children(BlimsInvController.M_TRX, itemId)) {
            String jenis = t.getC1() == null ? "" : t.getC1().trim();
            double n = t.getNum1() == null ? 0d : t.getNum1();
            if ("Masuk".equalsIgnoreCase(jenis)) {
                s += Math.abs(n);
            } else if ("Keluar".equalsIgnoreCase(jenis) || "Pembuangan".equalsIgnoreCase(jenis)) {
                s -= Math.abs(n);
            } else if ("Penyesuaian".equalsIgnoreCase(jenis)) {
                s += n;
            }
        }
        return Math.round(s * 1000d) / 1000d;
    }

    /** Sisa sebuah lot: jumlah diterima dikurangi mutasi yang menunjuk lot itu. */
    private double sisaBatch(BlimsMasterItem batch) {
        double s = batch.getNum1() == null ? 0d : batch.getNum1();
        String idBatch = String.valueOf(batch.getId());
        for (BlimsMasterItem t : this.svc.children(BlimsInvController.M_TRX, batch.getParentId())) {
            if (!idBatch.equals(t.getC3())) {
                continue;
            }
            String jenis = t.getC1() == null ? "" : t.getC1().trim();
            double n = t.getNum1() == null ? 0d : t.getNum1();
            if ("Keluar".equalsIgnoreCase(jenis) || "Pembuangan".equalsIgnoreCase(jenis)) {
                s -= Math.abs(n);
            } else if ("Penyesuaian".equalsIgnoreCase(jenis)) {
                s += n;
            }
        }
        return Math.round(s * 1000d) / 1000d;
    }

    /** Lot yang masih bersisa, diurutkan menurut tanggal kedaluwarsa terdekat. */
    private List<BlimsMasterItem> batchFefo(Long itemId) {
        List<BlimsMasterItem> semua = new ArrayList<BlimsMasterItem>(
                this.svc.children(BlimsInvController.M_BATCH, itemId));
        semua.sort(Comparator.comparing(b -> b.getC2() == null ? "9999-99-99" : b.getC2()));
        List<BlimsMasterItem> aktif = new ArrayList<BlimsMasterItem>();
        for (BlimsMasterItem b : semua) {
            if (sisaBatch(b) > 0d) {
                aktif.add(b);
            }
        }
        return aktif;
    }

    private List<BlimsMasterItem> cari(String kataKunci) {
        List<BlimsMasterItem> semua = this.svc.masters(BlimsInvController.M_ITEM);
        if (kataKunci == null || kataKunci.trim().isEmpty()) {
            return semua;
        }
        // Percobaan pertama: kata kunci utuh, sama seperti pencarian di layar.
        String k = kataKunci.trim().toLowerCase(Locale.ROOT);
        List<BlimsMasterItem> hasil = new ArrayList<BlimsMasterItem>();
        for (BlimsMasterItem it : semua) {
            if (gabungan(it).contains(k)) {
                hasil.add(it);
            }
        }
        if (!hasil.isEmpty()) {
            return hasil;
        }
        // Percobaan kedua per kata: "HCl 37%" tidak pernah cocok utuh dengan
        // "Asam Klorida (HCl) 37% p.a.", padahal itu bahan yang dimaksud.
        String[] kata = k.split("\\s+");
        for (BlimsMasterItem it : semua) {
            String g = gabungan(it);
            boolean semuaAda = true;
            for (String w : kata) {
                if (!g.contains(w)) {
                    semuaAda = false;
                    break;
                }
            }
            if (semuaAda) {
                hasil.add(it);
            }
        }
        return hasil;
    }

    private static String gabungan(BlimsMasterItem it) {
        return (nz(it.getCode()) + " " + nz(it.getName()) + " " + nz(it.getC5()) + " " + nz(it.getC4()))
                .toLowerCase(Locale.ROOT);
    }

    private List<BlimsMasterItem> isiRak(String rak) {
        List<BlimsMasterItem> hasil = new ArrayList<BlimsMasterItem>();
        if (rak == null || rak.trim().isEmpty()) {
            return hasil;
        }
        String kunci = rak.trim().toLowerCase(Locale.ROOT);
        for (BlimsMasterItem it : this.svc.masters(BlimsInvController.M_ITEM)) {
            BlimsMasterItem r = rakDari(it);
            String kode = r == null ? "" : nz(r.getCode()).toLowerCase(Locale.ROOT);
            String nama = r == null ? "" : nz(r.getName()).toLowerCase(Locale.ROOT);
            String bebas = nz(it.getC3()).toLowerCase(Locale.ROOT);
            if ((!kode.isEmpty() && (kode.contains(kunci) || kunci.contains(kode)))
                    || (!nama.isEmpty() && nama.contains(kunci))
                    || (r == null && !bebas.isEmpty() && bebas.contains(kunci))) {
                hasil.add(it);
            }
        }
        return hasil;
    }

    private BlimsMasterItem rakDari(BlimsMasterItem it) {
        String rakId = nz(it.getC7());
        if (rakId.isEmpty()) {
            return null;
        }
        try {
            return this.svc.master(Long.valueOf(rakId));
        } catch (RuntimeException e) {
            // c7 menyimpan id rak sebagai teks; data lama bisa saja berisi nilai
            // yang bukan angka atau menunjuk rak yang sudah dihapus.
            return null;
        }
    }

    private Map<String, Object> fefo(String kataKunci) {
        List<BlimsMasterItem> cocok = cari(kataKunci);
        List<Map<String, Object>> hasil = new ArrayList<Map<String, Object>>();
        for (BlimsMasterItem it : cocok.subList(0, Math.min(cocok.size(), 5))) {
            List<BlimsMasterItem> lot = batchFefo(it.getId());
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("kode", it.getCode());
            m.put("nama", it.getName());
            m.put("satuan", it.getC2());
            m.put("stok", stok(it.getId()));
            List<Map<String, Object>> daftarLot = new ArrayList<Map<String, Object>>();
            for (BlimsMasterItem b : lot) {
                Map<String, Object> lm = new LinkedHashMap<String, Object>();
                lm.put("noLot", b.getCode());
                lm.put("kedaluwarsa", b.getC2());
                lm.put("sisa", sisaBatch(b));
                lm.put("noCoA", b.getC3());
                daftarLot.add(lm);
            }
            m.put("lotUrutFefo", daftarLot);
            m.put("ambilLebihDulu", daftarLot.isEmpty() ? null : daftarLot.get(0).get("noLot"));
            hasil.add(m);
        }
        return bungkus("bahan", hasil);
    }

    private Map<String, Object> kedaluwarsa(String hariTeks) {
        int hari = 90;
        try {
            if (hariTeks != null && !hariTeks.trim().isEmpty()) {
                hari = Integer.parseInt(hariTeks.trim());
            }
        } catch (NumberFormatException ignored) {
            // Model kadang mengirim "tiga puluh"; kembali ke bawaan 90 hari.
        }
        LocalDate hariIni = LocalDate.now();
        LocalDate batas = hariIni.plusDays(hari);

        List<Map<String, Object>> hasil = new ArrayList<Map<String, Object>>();
        for (BlimsMasterItem it : this.svc.masters(BlimsInvController.M_ITEM)) {
            for (BlimsMasterItem b : this.svc.children(BlimsInvController.M_BATCH, it.getId())) {
                LocalDate exp = tanggal(b.getC2());
                if (exp == null || sisaBatch(b) <= 0d) {
                    continue;
                }
                if (exp.isAfter(batas)) {
                    continue;
                }
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("kode", it.getCode());
                m.put("nama", it.getName());
                m.put("noLot", b.getCode());
                m.put("kedaluwarsa", b.getC2());
                m.put("sisa", sisaBatch(b));
                m.put("satuan", it.getC2());
                m.put("status", exp.isBefore(hariIni) ? "Sudah kedaluwarsa" : "Akan kedaluwarsa");
                m.put("sisaHari", hariIni.until(exp).getDays() + hariIni.until(exp).getMonths() * 30);
                hasil.add(m);
            }
        }
        Map<String, Object> bungkus = bungkus("lot", hasil);
        bungkus.put("rentangHari", hari);
        return bungkus;
    }

    private static LocalDate tanggal(String s) {
        if (s == null || s.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Perapian hasil
    // ------------------------------------------------------------------

    private List<Map<String, Object>> ringkasSemua(List<BlimsMasterItem> daftar) {
        List<Map<String, Object>> hasil = new ArrayList<Map<String, Object>>();
        // Dibatasi supaya balasan fungsi tidak membengkak melewati jendela konteks.
        int batas = Math.min(daftar.size(), 25);
        for (int i = 0; i < batas; i++) {
            hasil.add(ringkas(daftar.get(i)));
        }
        return hasil;
    }

    private Map<String, Object> ringkas(BlimsMasterItem it) {
        double s = stok(it.getId());
        double min = it.getNum1() == null ? 0d : it.getNum1();
        double max = it.getNum2() == null ? 0d : it.getNum2();

        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("kode", it.getCode());
        m.put("nama", it.getName());
        m.put("kategori", it.getC1());
        m.put("satuan", it.getC2() == null || it.getC2().isEmpty() ? "Unit" : it.getC2());
        m.put("stok", s);
        m.put("stokMinimum", min > 0d ? Double.valueOf(min) : null);
        m.put("stokMaksimum", max > 0d ? Double.valueOf(max) : null);
        m.put("statusStok", s <= 0d ? "Habis" : (min > 0d && s <= min ? "Di bawah minimum" : "Cukup"));

        BlimsMasterItem r = rakDari(it);
        m.put("rak", r == null ? null : r.getName());
        m.put("kodeRak", r == null ? null : r.getCode());
        m.put("ruangan", r == null ? null : r.getC1());
        m.put("shelf", it.getC8());
        m.put("posisi", it.getC9());
        if (r == null) {
            // c3 adalah lokasi teks bebas, dipakai bila bahan belum ditautkan ke rak.
            m.put("lokasiTeks", it.getC3());
        }
        m.put("spesifikasi", it.getC5());
        m.put("pemasok", it.getC4());
        m.put("penanggungJawab", it.getC6());

        BlimsMasterItem lot = batchFefo(it.getId()).stream().findFirst().orElse(null);
        m.put("lotFefo", lot == null ? null : lot.getCode());
        m.put("kedaluwarsaLotFefo", lot == null ? null : lot.getC2());
        return m;
    }

    private static Map<String, Object> bungkus(String kunci, List<Map<String, Object>> isi) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("jumlah", isi.size());
        m.put(kunci, isi);
        return m;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String teks(Map<String, Object> argumen, String kunci) {
        if (argumen == null) {
            return null;
        }
        Object v = argumen.get(kunci);
        return v == null ? null : String.valueOf(v);
    }

    private static Map<String, Object> fungsi(String nama, String keterangan, Map<String, Object> properti) {
        Map<String, Object> f = new LinkedHashMap<String, Object>();
        f.put("name", nama);
        f.put("description", keterangan);
        Map<String, Object> parameter = new LinkedHashMap<String, Object>();
        parameter.put("type", "OBJECT");
        parameter.put("properties", properti == null ? new LinkedHashMap<String, Object>() : properti);
        if (properti != null && !properti.isEmpty()) {
            parameter.put("required", new ArrayList<String>(properti.keySet()));
        }
        f.put("parameters", parameter);
        return f;
    }

    private static Map<String, Object> param(String nama, String keterangan) {
        Map<String, Object> isi = new LinkedHashMap<String, Object>();
        Map<String, Object> def = new LinkedHashMap<String, Object>();
        def.put("type", "STRING");
        def.put("description", keterangan);
        isi.put(nama, def);
        return isi;
    }

    /** Daftar nama fungsi yang tersedia; dipakai pengujian. */
    public static List<String> namaFungsi() {
        return Arrays.asList("cariBarang", "cekStok", "lokasiBarang", "rekomendasiFefo",
                "batchKedaluwarsa", "isiRak", "stokMinimum", "daftarRak");
    }
}
