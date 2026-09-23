package com.badak.laboratory.service;

import com.badak.laboratory.model.ChatMessage;
import com.badak.laboratory.model.Item;
import com.badak.laboratory.model.Rack;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.ChatMessageRepository;
import com.badak.laboratory.repository.ItemRepository;
import com.badak.laboratory.repository.RackRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ChatBotService {
    private final ItemRepository itemRepository;
    private final RackRepository rackRepository;
    private final ChatMessageRepository chatMessageRepository;

    public ChatBotService(ItemRepository itemRepository, RackRepository rackRepository, ChatMessageRepository chatMessageRepository) {
        this.itemRepository = itemRepository;
        this.rackRepository = rackRepository;
        this.chatMessageRepository = chatMessageRepository;
    }

    public ChatMessage processMessage(String message, User user) {
        String response;
        String lowerMsg = message.toLowerCase().trim();
        String intent = "general";
        String entityCode = null;
        // Urutan pemeriksaan SENGAJA berbeda dari aplikasi referensi. Di sana
        // find_location diperiksa lebih dulu, padahal kata kuncinya memuat "rak",
        // sehingga pertanyaan seperti "Daftar isi Rak A1" selalu tertangkap
        // sebagai pencarian lokasi dan cabang list_rack tidak pernah tercapai.
        if (this.containsAny(lowerMsg, "isi rak", "daftar rak", "barang di rak", "item di rak",
                "bahan di rak", "ada apa di rak", "daftar isi")) {
            intent = "list_rack";
            response = this.handleListRackQuery(lowerMsg);
        } else if (this.containsAny(lowerMsg, "dimana", "lokasi", "letak", "rack", "rak", "berada di", "posisi", "nomor")) {
            intent = "find_location";
            response = this.handleLocationQuery(message, lowerMsg);
        } else if (this.containsAny(lowerMsg, "stok", "stock", "tersedia", "jumlah", "berapa banyak", "sisa")) {
            intent = "check_stock";
            response = this.handleStockQuery(message, lowerMsg);
        } else if (this.containsAny(lowerMsg, "help", "bantuan", "cara", "bagaimana", "apa yang bisa")) {
            intent = "help";
            response = this.getHelpMessage();
        } else {
            intent = "search_item";
            response = this.handleGeneralSearch(message);
        }
        ChatMessage chatMessage = ChatMessage.builder().user(user).senderType("USER").message(message).response(response).intent(intent).entityCode(entityCode).build();
        return this.chatMessageRepository.save(chatMessage);
    }

    private String handleLocationQuery(String message, String lowerMsg) {
        String itemName = this.extractItemName(message);
        if (itemName == null || itemName.trim().isEmpty()) {
            return "Silakan sebutkan nama atau kode barang yang ingin Anda cari lokasinya.\n\nContoh: \"Dimana lokasi HCl 37%?\" atau \"Rak berapa Asam Sulfat?\"";
        }
        List<Item> items = this.itemRepository.searchItems(itemName);
        if (items.isEmpty()) {
            return "Maaf, barang dengan nama/kode \"" + itemName + "\" tidak ditemukan dalam sistem.\n\nSilakan periksa kembali nama barang atau hubungi admin laboratorium untuk mendaftarkan barang tersebut.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Hasil pencarian lokasi untuk \"").append(itemName).append("\":\n\n");
        for (Item item : items) {
            sb.append("**").append(item.getItemName()).append("**");
            if (item.getItemCode() != null) {
                sb.append(" (").append(item.getItemCode()).append(")");
            }
            sb.append("\n");
            if (item.getRack() != null) {
                sb.append("- Rak: ").append(item.getRack().getRackName()).append(" (").append(item.getRack().getRackCode()).append(")");
                if (item.getRack().getRoom() != null) {
                    sb.append(" - Ruangan: ").append(item.getRack().getRoom());
                }
                sb.append("\n");
            } else {
                sb.append("- Rak: Belum ditentukan\n");
            }
            if (item.getShelfNumber() != null) {
                sb.append("- Nomor Shelf: ").append(item.getShelfNumber()).append("\n");
            }
            if (item.getPositionNumber() != null) {
                sb.append("- Nomor Posisi: ").append(item.getPositionNumber()).append("\n");
            }
            sb.append("- Stok saat ini: ").append(item.getCurrentStock()).append(" ").append(item.getUnit()).append("\n");
            if (item.getStorageCondition() != null) {
                sb.append("- Kondisi penyimpanan: ").append(item.getStorageCondition()).append("\n");
            }
            sb.append("- Barcode: ").append(item.getBarcode()).append("\n\n");
        }
        if (items.size() > 1) {
            sb.append("Ditemukan ").append(items.size()).append(" barang. Silakan spesifikasikan lebih detail jika perlu.");
        }
        return sb.toString();
    }

    private String handleStockQuery(String message, String lowerMsg) {
        String itemName = this.extractItemName(message);
        if (itemName == null || itemName.trim().isEmpty()) {
            return "Silakan sebutkan nama atau kode barang yang ingin Anda cek stoknya.\n\nContoh: \"Stok HCl 37% tinggal berapa?\"";
        }
        List<Item> items = this.itemRepository.searchItems(itemName);
        if (items.isEmpty()) {
            return "Maaf, barang \"" + itemName + "\" tidak ditemukan.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Informasi stok untuk \"").append(itemName).append("\":\n\n");
        for (Item item : items) {
            sb.append("**").append(item.getItemName()).append("**");
            if (item.getItemCode() != null) {
                sb.append(" (").append(item.getItemCode()).append(")");
            }
            sb.append("\n");
            sb.append("- Stok saat ini: ").append(item.getCurrentStock()).append(" ").append(item.getUnit()).append("\n");
            sb.append("- Stok minimum: ").append(item.getMinimumStock()).append(" ").append(item.getUnit()).append("\n");
            sb.append("- Stok maksimum: ").append(item.getMaximumStock()).append(" ").append(item.getUnit()).append("\n");
            int current = item.getCurrentStock();
            int min = item.getMinimumStock();
            if (current <= min) {
                sb.append("**PERINGATAN: Stok berada di bawah batas minimum!** Segera lakukan pengadaan.\n");
            } else if (current <= min * 2) {
                sb.append("**Perhatian: Stok mendekati batas minimum.**\n");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String handleListRackQuery(String lowerMsg) {
        List<Rack> allRacks = this.rackRepository.findAllByOrderByRackNameAsc();
        Rack targetRack = null;
        for (Rack rack : allRacks) {
            if (!lowerMsg.contains(rack.getRackName().toLowerCase()) && !lowerMsg.contains(rack.getRackCode().toLowerCase())) continue;
            targetRack = rack;
            break;
        }
        if (targetRack != null) {
            List<Item> items = this.itemRepository.findByRackIdAndIsDeletedFalse(targetRack.getId());
            if (items.isEmpty()) {
                return "Rak " + targetRack.getRackName() + " (" + targetRack.getRackCode() + ") saat ini kosong.";
            }
            StringBuilder sb = new StringBuilder();
            sb.append("Daftar barang di ").append(targetRack.getRackName()).append(" (").append(targetRack.getRackCode()).append("):\n\n");
            for (int i = 0; i < items.size(); ++i) {
                Item item = items.get(i);
                sb.append(i + 1).append(". **").append(item.getItemName()).append("**");
                if (item.getShelfNumber() != null) {
                    sb.append(" [Shelf ").append(item.getShelfNumber()).append("]");
                }
                if (item.getPositionNumber() != null) {
                    sb.append(" [Pos ").append(item.getPositionNumber()).append("]");
                }
                sb.append(" - Stok: ").append(item.getCurrentStock()).append(" ").append(item.getUnit()).append("\n");
            }
            return sb.toString();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Daftar rak yang tersedia:\n\n");
        for (Rack rack : allRacks) {
            long itemCount = this.itemRepository.findByRackIdAndIsDeletedFalse(rack.getId()).size();
            sb.append("- **").append(rack.getRackName()).append("** (").append(rack.getRackCode()).append(")");
            if (rack.getRoom() != null) {
                sb.append(" - Ruang: ").append(rack.getRoom());
            }
            sb.append(" - ").append(itemCount).append(" item\n");
        }
        sb.append("\nKetik \"daftar barang di rak [nama rak]\" untuk melihat detail isi rak tertentu.");
        return sb.toString();
    }

    private String handleGeneralSearch(String query) {
        List<Item> items = this.itemRepository.searchItems(query);
        if (items.isEmpty()) {
            return "Saya tidak menemukan barang yang cocok dengan \"" + query + "\".\n\n" + this.getHelpMessage();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Ditemukan ").append(items.size()).append(" barang:\n\n");
        for (Item item : items) {
            sb.append("- **").append(item.getItemName()).append("**");
            if (item.getItemCode() != null) {
                sb.append(" (").append(item.getItemCode()).append(")");
            }
            sb.append(" | Stok: ").append(item.getCurrentStock()).append(" ").append(item.getUnit());
            if (item.getRack() != null) {
                sb.append(" | Rak: ").append(item.getRack().getRackName());
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private String getHelpMessage() {
        return "Saya adalah **Lab Assistant**, asisten virtual untuk Laboratory Information Management System PT Badak NGL.\n\nAnda dapat bertanya tentang:\n\n1. **Lokasi barang**: \"Dimana HCl 37%?\", \"Rak berapa Asam Sulfat?\", \"Letak barang A di nomor berapa?\"\n2. **Stok barang**: \"Stok HCl tinggal berapa?\", \"Cek stok buffer pH 7\"\n3. **Daftar isi rak**: \"Daftar barang di rak A1\", \"Isi rak bahan kimia\"\n4. **Pencarian umum**: Ketik nama atau kode barang yang ingin dicari\n\nFitur yang tersedia di sistem:\n- **Stock In/Out** dengan barcode scanner\n- **Dashboard** monitoring stok minimum\n- **LHU Form** digital untuk Laporan Hasil Uji (ISO 17025)\n- **Pelacakan pengguna** yang mengambil stok\n\nSilakan ketik pertanyaan Anda.";
    }

    private boolean containsAny(String text, String ... keywords) {
        for (String kw : keywords) {
            if (!text.contains(kw)) continue;
            return true;
        }
        return false;
    }

    private String extractItemName(String message) {
        String[] suffixes;
        String[] prefixes;
        String result = message;
        for (String prefix : prefixes = new String[]{"dimana lokasi", "dimana letak", "dimana", "lokasi barang", "lokasi", "letak", "di mana", "di rak berapa", "rak berapa", "rack berapa", "stok", "stock", "cari barang", "cari", "berapa stok", "berapa jumlah", "berapa banyak", "sisa stok", "jumlah stok", "tolong carikan", "tolong cari", "carikan", "tolong", "cek stok", "cek", "minta info", "info"}) {
            if (!result.toLowerCase().startsWith(prefix)) continue;
            result = result.substring(prefix.length()).trim();
            break;
        }
        for (String suffix : suffixes = new String[]{"tinggal berapa", "tersedia berapa", "sisa berapa", "stoknya berapa", "itu di rak berapa", "itu di rak mana", "di rak berapa", "di rak mana", "rak berapa ya", "rack berapa ya", "di nomor berapa", "nomor berapa", "posisi dimana", "letaknya dimana", "berada dimana", "dimana ya", "ada berapa", "masih ada berapa", "tinggal berapa ya", "ya", "kah", "sih", "dong", "nih", "tuh"}) {
            String lower = result.toLowerCase();
            if (lower.endsWith(" " + suffix)) {
                result = result.substring(0, lower.length() - suffix.length() - 1).trim();
                break;
            }
            if (!lower.endsWith(suffix)) continue;
            result = result.substring(0, lower.length() - suffix.length()).trim();
            break;
        }
        result = result.replaceAll("[?\uff1f]+$", "").trim();
        result = result.replaceAll("^[\"']|[\"']$", "").trim();
        return result;
    }
}

