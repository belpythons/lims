package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Service pemrosesan bahasa alami (NLP Rule-Based) untuk Lab Assistant - Chatbot Inventory (/inv/chat).
 *
 * Mendukung intent:
 * 1. find_location: Menemukan lokasi rak, shelf, posisi, dan ruangan penyimpanan bahan.
 * 2. check_stock: Memeriksa sisa stok, status stok minimum, dan rincian lot.
 * 3. fefo_recommendation: Merekomendasikan batch/lot terdekat yang harus diambil duluan (FEFO).
 * 4. list_rack: Menampilkan daftar bahan kimia yang tersimpan pada rak tertentu.
 * 5. help: Panduan penggunaan dan contoh pertanyaan interaktif.
 * 6. search_item: Pencarian umum nama, kode, spesifikasi, atau CAS.
 */
@Service
public class BlimsChatBotService {

    private final BlimsService svc;

    public BlimsChatBotService(BlimsService svc) {
        this.svc = svc;
    }

    public Map<String, Object> processMessage(String message, String username) {
        String query = message == null ? "" : message.trim();
        String lower = query.toLowerCase(Locale.ROOT);
        String intent = "general";
        String response;

        if (query.isEmpty()) {
            response = "Halo! Saya Lab Assistant Laboratory Inventory. Silakan ajukan pertanyaan terkait lokasi bahan kimia, cek stok, rekomendasi FEFO, atau isi lemari penyimpanan.";
            intent = "greeting";
        } else if (containsAny(lower, "bantuan", "help", "bisa apa", "cara pakai", "panduan", "menu")) {
            intent = "help";
            response = getHelpMessage();
        } else if (containsAny(lower, "fefo", "kedaluwarsa terdekat", "expired terdekat", "ambil lot mana", "ambil batch mana", "pakai lot mana", "pakai batch mana")) {
            intent = "fefo_recommendation";
            response = handleFefoQuery(query, lower);
        } else if (containsAny(lower, "dimana", "lokasi", "letak", "posisi", "shelf", "disimpan di", "taruh di")) {
            intent = "find_location";
            response = handleLocationQuery(query, lower);
        } else if (containsAny(lower, "stok", "stock", "sisa", "jumlah", "tersedia", "habis", "berapa banyak")) {
            intent = "check_stock";
            response = handleStockQuery(query, lower);
        } else if (menyebutRak(lower) && memintaDaftar(lower)) {
            intent = "list_rack";
            response = handleListRackQuery(query, lower);
        } else {
            intent = "search_item";
            response = handleGeneralSearch(query, lower);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("message", query);
        res.put("response", response);
        res.put("intent", intent);
        res.put("sender", username == null ? "User" : username);
        res.put("timestamp", java.time.LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        return res;
    }

    private String handleLocationQuery(String message, String lower) {
        String keyword = extractKeyword(lower, "dimana", "lokasi", "letak", "posisi", "shelf", "disimpan di", "taruh di", "bahan", "reagen", "tolong", "cari", "cek", "adanya", "nya");
        if (keyword.isEmpty()) {
            return "Silakan sebutkan nama atau kode bahan yang ingin Anda cari lokasinya.\nContoh: *\"Dimana lokasi HCl 37%?\"* atau *\"Dimana posisi Gas Methane?\"*";
        }

        List<BlimsMasterItem> matches = searchItems(keyword);
        if (matches.isEmpty()) {
            return "Maaf, bahan kimia dengan kata kunci **\"" + keyword + "\"** tidak ditemukan dalam master bahan.\nPastikan ejaan benar atau periksa di menu [Master Bahan](/blims/inv/item).";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("📍 **Informasi Lokasi Penyimpanan Bahan:**\n\n");
        for (BlimsMasterItem it : matches) {
            String rakDesc = getRackDescription(it);
            sb.append("• **[").append(it.getCode()).append("] ").append(it.getName()).append("**\n");
            sb.append("  - **Lokasi Simpan**: ").append(rakDesc).append("\n");
            if (it.getC3() != null && !it.getC3().trim().isEmpty() && !rakDesc.contains(it.getC3())) {
                sb.append("  - **Keterangan Area**: ").append(it.getC3()).append("\n");
            }
            if (it.getC6() != null && !it.getC6().trim().isEmpty()) {
                sb.append("  - **Penanggung Jawab**: ").append(it.getC6()).append("\n");
            }
            sb.append("  - [Lihat Detail Bahan & Batches](/blims/inv/item/").append(it.getId()).append(")\n\n");
        }
        return sb.toString().trim();
    }

    private String handleStockQuery(String message, String lower) {
        String keyword = extractKeyword(lower, "stok", "stock", "sisa", "jumlah", "tersedia", "habis", "berapa banyak", "bahan", "reagen", "tolong", "cek", "adanya", "nya");
        if (keyword.isEmpty()) {
            return "Silakan sebutkan nama atau kode bahan yang ingin Anda periksa stoknya.\nContoh: *\"Berapa stok Asam Klorida?\"* atau *\"Cek sisa Buffer pH 7\"*";
        }

        List<BlimsMasterItem> matches = searchItems(keyword);
        if (matches.isEmpty()) {
            return "Maaf, bahan kimia dengan kata kunci **\"" + keyword + "\"** tidak ditemukan dalam data inventaris.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("📊 **Status Stok Bahan Laboratorium:**\n\n");
        for (BlimsMasterItem it : matches) {
            double s = calculateStock(it.getId());
            double min = it.getNum1() == null ? 0d : it.getNum1();
            String satuan = it.getC2() == null || it.getC2().isEmpty() ? "Unit" : it.getC2();
            String status = s <= 0d ? "❌ Habis" : (min > 0d && s < min ? "⚠️ Di Bawah Minimum" : "✅ Stok Cukup");

            sb.append("• **[").append(it.getCode()).append("] ").append(it.getName()).append("**\n");
            sb.append("  - **Sisa Stok**: **").append(formatNumber(s)).append(" ").append(satuan).append("** (").append(status).append(")\n");
            if (min > 0d) {
                sb.append("  - **Batas Minimum**: ").append(formatNumber(min)).append(" ").append(satuan).append("\n");
            }
            // Detail FEFO lot terdekat
            BlimsMasterItem fefo = getFefoBatch(it.getId());
            if (fefo != null) {
                double sisaLot = calculateBatchRemaining(fefo);
                sb.append("  - **Lot Terdekat (FEFO)**: `").append(fefo.getCode()).append("` (Exp: ").append(fefo.getC2()).append(", Sisa: ").append(formatNumber(sisaLot)).append(" ").append(satuan).append(")\n");
            } else {
                sb.append("  - **Batch**: Tidak ada batch aktif dengan sisa stok.\n");
            }
            sb.append("  - [Buka Kartu Stok](/blims/inv/item/").append(it.getId()).append(")\n\n");
        }
        return sb.toString().trim();
    }

    private String handleFefoQuery(String message, String lower) {
        String keyword = extractKeyword(lower, "fefo", "kedaluwarsa terdekat", "expired terdekat", "ambil lot mana", "ambil batch mana", "pakai lot mana", "pakai batch mana", "lot", "batch", "bahan", "untuk", "reagen");
        if (keyword.isEmpty()) {
            return "Sebutkan nama atau kode bahan yang ingin dicari rekomendasi pengambilan FEFO-nya.\nContoh: *\"Ambil batch mana untuk Methane?\"*";
        }

        List<BlimsMasterItem> matches = searchItems(keyword);
        if (matches.isEmpty()) {
            return "Maaf, bahan dengan kata kunci **\"" + keyword + "\"** tidak ditemukan.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("⭐ **Rekomendasi Pengambilan FEFO (First Expired, First Out):**\n\n");
        for (BlimsMasterItem it : matches) {
            String satuan = it.getC2() == null || it.getC2().isEmpty() ? "Unit" : it.getC2();
            List<BlimsMasterItem> lots = getActiveBatchesFefo(it.getId());
            sb.append("• **[").append(it.getCode()).append("] ").append(it.getName()).append("**\n");
            if (lots.isEmpty()) {
                sb.append("  - ⚠️ Seluruh batch bahan ini sudah habis atau belum memiliki tanggal kedaluwarsa.\n\n");
                continue;
            }
            BlimsMasterItem prioritaskan = lots.get(0);
            double sisaUtama = calculateBatchRemaining(prioritaskan);
            sb.append("  - 🏆 **Prioritas Ambil Pertama**: **Lot `").append(prioritaskan.getCode()).append("`**\n");
            sb.append("    * Tgl Kedaluwarsa: **").append(prioritaskan.getC2()).append("**\n");
            sb.append("    * Sisa Tersedia: **").append(formatNumber(sisaUtama)).append(" ").append(satuan).append("**\n");
            if (lots.size() > 1) {
                sb.append("  - *Urutan Batch Berikutnya:*\n");
                for (int i = 1; i < lots.size(); i++) {
                    BlimsMasterItem cadangan = lots.get(i);
                    sb.append("    ").append(i + 1).append(". Lot `").append(cadangan.getCode())
                            .append("` (Exp: ").append(cadangan.getC2()).append(", Sisa: ")
                            .append(formatNumber(calculateBatchRemaining(cadangan))).append(" ").append(satuan).append(")\n");
                }
            }
            sb.append("  - [Catat Transaksi Keluar](/blims/inv/item/").append(it.getId()).append(")\n\n");
        }
        return sb.toString().trim();
    }

    private String handleListRackQuery(String message, String lower) {
        String keyword = extractKeyword(lower, "isi rak", "daftar rak", "barang di rak", "bahan di rak",
                "ada apa di rak", "isi lemari", "lemari", "rak", "di", "dalam",
                // Tanpa kata pengantar ini ikut dibuang, "daftar semua rak" menyisakan
                // kata kunci "daftar semua" yang tidak cocok dengan rak mana pun,
                // sehingga permintaan daftar seluruh rak malah dijawab "tidak ditemukan".
                "daftar", "list", "semua", "seluruh", "apa", "saja", "ada", "isi",
                "tolong", "tampilkan", "lihat");
        List<BlimsMasterItem> allRaks = this.svc.masters(BlimsInvController.M_RAK);
        if (allRaks.isEmpty()) {
            return "Belum ada master rak yang terdaftar. Anda dapat mendaftarkan rak di menu [Master Rak](/blims/inv/rak).";
        }

        List<BlimsMasterItem> matchedRaks = new ArrayList<>();
        if (keyword.isEmpty()) {
            matchedRaks.addAll(allRaks);
        } else {
            for (BlimsMasterItem r : allRaks) {
                if (r.getCode().toLowerCase(Locale.ROOT).contains(keyword)
                        || r.getName().toLowerCase(Locale.ROOT).contains(keyword)
                        || (r.getC1() != null && r.getC1().toLowerCase(Locale.ROOT).contains(keyword))) {
                    matchedRaks.add(r);
                }
            }
        }

        if (matchedRaks.isEmpty()) {
            return "Rak atau lemari dengan kata kunci **\"" + keyword + "\"** tidak ditemukan.\nDaftar kode rak yang ada: " + getAvailableRackCodes(allRaks);
        }

        StringBuilder sb = new StringBuilder();
        List<BlimsMasterItem> allItems = this.svc.masters(BlimsInvController.M_ITEM);
        sb.append("🗄️ **Daftar Lemari & Rak Penyimpanan:**\n\n");
        for (BlimsMasterItem r : matchedRaks) {
            sb.append("📦 **[").append(r.getCode()).append("] ").append(r.getName()).append("**");
            if (r.getC1() != null && !r.getC1().isEmpty()) {
                sb.append(" — *").append(r.getC1()).append("*");
            }
            sb.append("\n");

            List<BlimsMasterItem> inRack = new ArrayList<>();
            for (BlimsMasterItem it : allItems) {
                String c7 = it.getC7() == null ? "" : it.getC7();
                if (String.valueOf(r.getId()).equals(c7) || r.getCode().equalsIgnoreCase(c7)) {
                    inRack.add(it);
                }
            }

            if (inRack.isEmpty()) {
                sb.append("  *(Belum ada bahan kimia yang dialokasikan pada rak ini)*\n\n");
            } else {
                for (BlimsMasterItem it : inRack) {
                    sb.append("  • **").append(it.getCode()).append("** - ").append(it.getName());
                    String pos = "";
                    if (it.getC8() != null && !it.getC8().isEmpty()) pos += " (Shelf " + it.getC8();
                    if (it.getC9() != null && !it.getC9().isEmpty()) pos += (pos.isEmpty() ? " (Pos " : ", Pos ") + it.getC9();
                    if (!pos.isEmpty()) pos += ")";
                    sb.append(pos).append(" [Detail](/blims/inv/item/").append(it.getId()).append(")\n");
                }
                sb.append("\n");
            }
        }
        return sb.toString().trim();
    }

    private String handleGeneralSearch(String message, String lower) {
        List<BlimsMasterItem> matches = searchItems(lower);
        if (matches.isEmpty()) {
            return "Saya tidak menemukan informasi terkait **\"" + message + "\"**.\n\n"
                    + "💡 **Tips:** Anda dapat menanyakan lokasi, stok, atau rekomendasi FEFO bahan kimia.\n"
                    + "Ketik **\"bantuan\"** untuk melihat panduan pertanyaan.";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("🔍 **Hasil Pencarian Bahan Inventaris:**\n\n");
        for (BlimsMasterItem it : matches) {
            double s = calculateStock(it.getId());
            String satuan = it.getC2() == null || it.getC2().isEmpty() ? "Unit" : it.getC2();
            sb.append("• **[").append(it.getCode()).append("] ").append(it.getName()).append("**\n");
            sb.append("  - **Kategori**: ").append(it.getC1() == null ? "-" : it.getC1()).append("\n");
            sb.append("  - **Stok**: ").append(formatNumber(s)).append(" ").append(satuan).append("\n");
            sb.append("  - **Lokasi**: ").append(getRackDescription(it)).append("\n");
            sb.append("  - [Lihat Selengkapnya](/blims/inv/item/").append(it.getId()).append(")\n\n");
        }
        return sb.toString().trim();
    }

    private String getHelpMessage() {
        return "🤖 **Panduan Penggunaan Lab Assistant (Inventory):**\n\n"
                + "Anda dapat berinteraksi dengan asisten untuk mencari informasi inventaris laboratorium secara cepat:\n\n"
                + "1. **Mencari Lokasi Bahan:**\n"
                + "   • *\"Dimana lokasi HCl 37%?\"*\n"
                + "   • *\"Di rak mana Gas Standar Methane disimpan?\"*\n\n"
                + "2. **Memeriksa Sisa Stok & Status:**\n"
                + "   • *\"Berapa sisa stok Methanol HPLC?\"*\n"
                + "   • *\"Cek stok Buffer pH 7\"*\n\n"
                + "3. **Rekomendasi Batch FEFO (First Expired First Out):**\n"
                + "   • *\"Ambil batch mana untuk Methane?\"*\n"
                + "   • *\"Lot FEFO terdekat HCl\"*\n\n"
                + "4. **Melihat Isi Lemari / Rak Penyimpanan:**\n"
                + "   • *\"Apa saja isi Rak A1?\"*\n"
                + "   • *\"Daftar rak laboratorium\"*\n\n"
                + "Silakan ketik pertanyaan Anda pada kotak di bawah!";
    }

    private String getRackDescription(BlimsMasterItem it) {
        String rakId = it.getC7() == null ? "" : it.getC7().trim();
        String shelf = it.getC8() == null ? "" : it.getC8().trim();
        String posisi = it.getC9() == null ? "" : it.getC9().trim();
        if (!rakId.isEmpty()) {
            try {
                BlimsMasterItem r = this.svc.master(Long.valueOf(rakId));
                if (r != null) {
                    return r.getCode() + " - " + r.getName()
                            + (shelf.isEmpty() ? "" : " (Shelf " + shelf)
                            + (posisi.isEmpty() ? "" : (shelf.isEmpty() ? " (Pos " : ", Pos ") + posisi)
                            + (!shelf.isEmpty() || !posisi.isEmpty() ? ")" : "");
                }
            } catch (Exception ignored) { }
            return rakId + (shelf.isEmpty() ? "" : " - Shelf " + shelf) + (posisi.isEmpty() ? "" : " / Pos " + posisi);
        }
        return it.getC3() == null || it.getC3().isEmpty() ? "Belum ditentukan" : it.getC3();
    }

    private List<BlimsMasterItem> searchItems(String keyword) {
        String k = keyword.toLowerCase(Locale.ROOT).trim();
        List<BlimsMasterItem> result = new ArrayList<>();
        for (BlimsMasterItem it : this.svc.masters(BlimsInvController.M_ITEM)) {
            if (it.getCode().toLowerCase(Locale.ROOT).contains(k)
                    || it.getName().toLowerCase(Locale.ROOT).contains(k)
                    || (it.getC5() != null && it.getC5().toLowerCase(Locale.ROOT).contains(k))
                    || (it.getC4() != null && it.getC4().toLowerCase(Locale.ROOT).contains(k))) {
                result.add(it);
            }
        }
        return result;
    }

    private double calculateStock(Long itemId) {
        double s = 0d;
        for (BlimsMasterItem t : this.svc.children(BlimsInvController.M_TRX, itemId)) {
            String j = t.getC1() == null ? "" : t.getC1().trim();
            double num = t.getNum1() == null ? 0d : t.getNum1();
            if ("Masuk".equalsIgnoreCase(j)) s += Math.abs(num);
            else if ("Keluar".equalsIgnoreCase(j) || "Pembuangan".equalsIgnoreCase(j)) s -= Math.abs(num);
            else if ("Penyesuaian".equalsIgnoreCase(j)) s += num;
        }
        return Math.round(s * 1000d) / 1000d;
    }

    private double calculateBatchRemaining(BlimsMasterItem b) {
        double s = b.getNum1() == null ? 0d : b.getNum1();
        String bid = String.valueOf(b.getId());
        for (BlimsMasterItem t : this.svc.children(BlimsInvController.M_TRX, b.getParentId())) {
            if (!bid.equals(t.getC3())) continue;
            String j = t.getC1() == null ? "" : t.getC1().trim();
            double num = t.getNum1() == null ? 0d : t.getNum1();
            if ("Keluar".equalsIgnoreCase(j) || "Pembuangan".equalsIgnoreCase(j)) s -= Math.abs(num);
            else if ("Penyesuaian".equalsIgnoreCase(j)) s += num;
        }
        return Math.round(s * 1000d) / 1000d;
    }

    private List<BlimsMasterItem> getActiveBatchesFefo(Long itemId) {
        List<BlimsMasterItem> bs = new ArrayList<>(this.svc.children(BlimsInvController.M_BATCH, itemId));
        bs.sort(Comparator.comparing((BlimsMasterItem b) -> b.getC2() == null ? "9999-99-99" : b.getC2()));
        List<BlimsMasterItem> active = new ArrayList<>();
        for (BlimsMasterItem b : bs) {
            if (calculateBatchRemaining(b) > 0d) {
                active.add(b);
            }
        }
        return active;
    }

    private BlimsMasterItem getFefoBatch(Long itemId) {
        List<BlimsMasterItem> active = getActiveBatchesFefo(itemId);
        return active.isEmpty() ? null : active.get(0);
    }

    private String getAvailableRackCodes(List<BlimsMasterItem> raks) {
        List<String> codes = new ArrayList<>();
        for (BlimsMasterItem r : raks) codes.add("`" + r.getCode() + "`");
        return String.join(", ", codes);
    }

    /**
     * Deteksi permintaan daftar isi rak memakai DUA sinyal: kalimatnya menyebut
     * rak/lemari, dan kalimatnya meminta daftar.
     *
     * <p>Sebelumnya cabang ini mencocokkan frasa utuh seperti "daftar rak",
     * sehingga "daftar semua rak" meleset hanya karena ada kata "semua" di
     * tengahnya - padahal kalimat itu persis yang dikirim salah satu tombol
     * saran cepat pada inv-chat.html, sehingga tombolnya selalu dijawab
     * "tidak ditemukan".
     */
    private boolean menyebutRak(String lower) {
        return containsAny(lower, "rak", "lemari");
    }

    private boolean memintaDaftar(String lower) {
        return containsAny(lower, "daftar", "isi", "list", "ada apa", "apa saja", "semua", "seluruh");
    }

    private boolean containsAny(String text, String... words) {
        for (String w : words) {
            if (text.contains(w)) return true;
        }
        return false;
    }

    private String extractKeyword(String query, String... stopWords) {
        String result = query;
        for (String w : stopWords) {
            result = result.replaceAll("(?i)\\b" + java.util.regex.Pattern.quote(w) + "\\b", " ");
        }
        return result.replaceAll("[^a-zA-Z0-9.\\- ]", "").trim().replaceAll("\\s+", " ");
    }

    private String formatNumber(double d) {
        if (d == Math.rint(d) && !Double.isInfinite(d)) return String.valueOf((long) d);
        return String.valueOf(Math.round(d * 1000d) / 1000d);
    }
}
