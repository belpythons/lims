package com.badak.laboratory.service.ai;

import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.Rack;
import com.badak.laboratory.repository.ItemRepository;
import com.badak.laboratory.repository.RackRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Kumpulan fungsi BACA-SAJA yang boleh dipanggil model bahasa.
 *
 * <p>Model tidak pernah diberi angka stok lewat prompt. Model memanggil fungsi
 * di sini, fungsi ini membaca basis data, lalu model menyusun kalimat dari
 * hasil yang dikembalikan. Dengan begitu angka yang muncul di layar selalu
 * berasal dari basis data, bukan dari ingatan model.
 *
 * <p>TIDAK ADA operasi tulis di kelas ini, dan tidak boleh ditambahkan:
 * transaksi stok masuk/keluar serta perubahan master barang harus lewat layar
 * yang tercatat pengguna dan waktunya, bukan lewat percakapan.
 */
@Component
public class InventoryTools {

    private final ItemRepository itemRepository;
    private final RackRepository rackRepository;

    public InventoryTools(ItemRepository itemRepository, RackRepository rackRepository) {
        this.itemRepository = itemRepository;
        this.rackRepository = rackRepository;
    }

    /** Deklarasi fungsi dalam bentuk yang dimengerti Gemini (functionDeclarations). */
    public List<Map<String, Object>> deklarasi() {
        List<Map<String, Object>> daftar = new ArrayList<Map<String, Object>>();
        daftar.add(fungsi("cariBarang",
                "Mencari barang inventory laboratorium berdasarkan sebagian nama, kode barang, atau barcode.",
                param("kataKunci", "Sebagian nama, kode, atau barcode barang. Contoh: HCl, CHM-000001, safety")));
        daftar.add(fungsi("cekStok",
                "Memeriksa sisa stok, batas minimum dan maksimum, serta status stok sebuah barang.",
                param("kataKunci", "Nama atau kode barang yang ingin diperiksa stoknya")));
        daftar.add(fungsi("lokasiBarang",
                "Menunjukkan rak, ruangan, nomor shelf, dan nomor posisi penyimpanan sebuah barang.",
                param("kataKunci", "Nama atau kode barang yang ingin dicari lokasinya")));
        daftar.add(fungsi("isiRak",
                "Menampilkan seluruh barang yang tersimpan pada sebuah rak.",
                param("rak", "Kode rak (misal R-A1) atau sebagian nama rak (misal bahan kimia asam)")));
        daftar.add(fungsi("stokMinimum",
                "Menampilkan seluruh barang yang stoknya sudah berada pada atau di bawah batas minimum.",
                null));
        daftar.add(fungsi("daftarRak",
                "Menampilkan seluruh rak penyimpanan beserta kode, nama, dan ruangannya.",
                null));
        return daftar;
    }

    /** Menjalankan satu fungsi dan mengembalikan hasilnya sebagai peta sederhana. */
    public Map<String, Object> panggil(String nama, Map<String, Object> argumen) {
        String kataKunci = teks(argumen, "kataKunci");
        if ("cariBarang".equals(nama)) {
            return bungkus("barang", ringkasSemua(cari(kataKunci)));
        }
        if ("cekStok".equals(nama) || "lokasiBarang".equals(nama)) {
            return bungkus("barang", ringkasSemua(cari(kataKunci)));
        }
        if ("isiRak".equals(nama)) {
            return bungkus("barang", ringkasSemua(isiRak(teks(argumen, "rak"))));
        }
        if ("stokMinimum".equals(nama)) {
            return bungkus("barang", ringkasSemua(this.itemRepository.findLowStockItems()));
        }
        if ("daftarRak".equals(nama)) {
            List<Map<String, Object>> rak = new ArrayList<Map<String, Object>>();
            for (Rack r : this.rackRepository.findAllByOrderByRackNameAsc()) {
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("kodeRak", r.getRackCode());
                m.put("namaRak", r.getRackName());
                m.put("ruangan", r.getRoom());
                m.put("jumlahShelf", r.getShelfCount());
                rak.add(m);
            }
            return bungkus("rak", rak);
        }
        Map<String, Object> galat = new LinkedHashMap<String, Object>();
        galat.put("galat", "Fungsi '" + nama + "' tidak dikenal.");
        return galat;
    }

    private List<Item> cari(String kataKunci) {
        if (kataKunci == null || kataKunci.trim().isEmpty()) {
            return this.itemRepository.findByIsDeletedFalseOrderByItemNameAsc();
        }
        List<Item> cocok = this.itemRepository.searchItems(kataKunci.trim());
        if (!cocok.isEmpty()) {
            return cocok;
        }
        // Pencarian repository memakai LIKE atas seluruh kata kunci, sehingga
        // "HCl 37%" tidak menemukan "Asam Klorida (HCl) 37%". Percobaan kedua
        // mencocokkan per kata: sebuah barang dianggap cocok bila SEMUA kata
        // kunci muncul pada nama, kode, atau barcode-nya.
        String[] kata = kataKunci.trim().toLowerCase(Locale.ROOT).split("\\s+");
        List<Item> hasil = new ArrayList<Item>();
        for (Item it : this.itemRepository.findByIsDeletedFalseOrderByItemNameAsc()) {
            String gabungan = ((it.getItemName() == null ? "" : it.getItemName()) + " "
                    + (it.getItemCode() == null ? "" : it.getItemCode()) + " "
                    + (it.getBarcode() == null ? "" : it.getBarcode())).toLowerCase(Locale.ROOT);
            boolean semuaAda = true;
            for (String k : kata) {
                if (!gabungan.contains(k)) {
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

    private List<Item> isiRak(String rak) {
        List<Item> hasil = new ArrayList<Item>();
        if (rak == null || rak.trim().isEmpty()) {
            return hasil;
        }
        String kunci = rak.trim().toLowerCase(Locale.ROOT);
        for (Item it : this.itemRepository.findByIsDeletedFalseOrderByItemNameAsc()) {
            Rack r = it.getRack();
            if (r == null) {
                continue;
            }
            String kode = r.getRackCode() == null ? "" : r.getRackCode().toLowerCase(Locale.ROOT);
            String nama = r.getRackName() == null ? "" : r.getRackName().toLowerCase(Locale.ROOT);
            if (kode.contains(kunci) || nama.contains(kunci) || kunci.contains(kode)) {
                hasil.add(it);
            }
        }
        return hasil;
    }

    private List<Map<String, Object>> ringkasSemua(List<Item> daftar) {
        List<Map<String, Object>> hasil = new ArrayList<Map<String, Object>>();
        // Dibatasi supaya balasan fungsi tidak membengkak melewati jendela konteks.
        int batas = Math.min(daftar.size(), 25);
        for (int i = 0; i < batas; i++) {
            hasil.add(ringkas(daftar.get(i)));
        }
        return hasil;
    }

    private Map<String, Object> ringkas(Item it) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("kode", it.getItemCode());
        m.put("barcode", it.getBarcode());
        m.put("nama", it.getItemName());
        m.put("kategori", it.getCategory() == null ? null : it.getCategory().getName());
        m.put("stok", it.getCurrentStock());
        m.put("satuan", it.getUnit());
        m.put("stokMinimum", it.getMinimumStock());
        m.put("stokMaksimum", it.getMaximumStock());
        m.put("statusStok", statusStok(it));
        Rack r = it.getRack();
        m.put("rak", r == null ? null : r.getRackName());
        m.put("kodeRak", r == null ? null : r.getRackCode());
        m.put("ruangan", r == null ? null : r.getRoom());
        m.put("shelf", it.getShelfNumber());
        m.put("posisi", it.getPositionNumber());
        m.put("kondisiPenyimpanan", it.getStorageCondition());
        m.put("pemasok", it.getSupplier() == null ? null : it.getSupplier().getSupplierName());
        return m;
    }

    private static String statusStok(Item it) {
        Integer stok = it.getCurrentStock();
        Integer min = it.getMinimumStock();
        if (stok == null || stok <= 0) {
            return "Habis";
        }
        if (min != null && stok <= min) {
            return "Di bawah minimum";
        }
        return "Cukup";
    }

    private static Map<String, Object> bungkus(String kunci, List<Map<String, Object>> isi) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("jumlah", isi.size());
        m.put(kunci, isi);
        return m;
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

    /** Daftar nama fungsi yang tersedia; dipakai pesan bantuan dan pengujian. */
    public static List<String> namaFungsi() {
        return Arrays.asList("cariBarang", "cekStok", "lokasiBarang", "isiRak", "stokMinimum", "daftarRak");
    }
}
