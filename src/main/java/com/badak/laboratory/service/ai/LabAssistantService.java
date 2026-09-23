package com.badak.laboratory.service.ai;

import com.badak.laboratory.blims.BlimsChatBotService;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Pintu masuk tunggal Lab Assistant modul Laboratory Inventory.
 *
 * <p>Mencoba model bahasa lebih dulu; bila fiturnya dimatikan, kredensialnya
 * kosong, jaringannya putus, kuotanya habis, atau model tidak menghasilkan
 * jawaban, percakapan diteruskan ke {@link BlimsChatBotService} yang berbasis
 * aturan.
 *
 * <p>Fallback ini bukan sekadar penanganan galat. B-LIMS dirancang bisa
 * dijalankan tanpa akses internet (aset dibundel lokal, build dijalankan
 * offline), sedangkan Gemini adalah layanan awan. Tanpa fallback, fitur chat
 * akan mati total setiap kali jaringan keluar bermasalah.
 *
 * <p>Bentuk balasan sengaja sama persis dengan BlimsChatBotService
 * (message, response, intent, sender, timestamp) supaya inv-chat.html dan
 * BlimsInvController tidak perlu diubah, dan supaya peralihan antara model
 * bahasa dan mesin aturan tidak terlihat sebagai perbedaan bentuk data.
 *
 * <p>Riwayat percakapan TIDAK disimpan, mengikuti keputusan rancangan modul
 * ini yang menolak persistensi chat.
 */
@Service
public class LabAssistantService {

    private static final Logger log = LoggerFactory.getLogger(LabAssistantService.class);
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final LlmClient llm;
    private final BlimsChatBotService aturan;

    public LabAssistantService(LlmClient llm, BlimsChatBotService aturan) {
        this.llm = llm;
        this.aturan = aturan;
    }

    public Map<String, Object> processMessage(String message, String username) {
        if (message == null || message.trim().isEmpty() || !this.llm.aktif()) {
            return this.aturan.processMessage(message, username);
        }

        String jawaban;
        try {
            jawaban = this.llm.jawab(message);
        } catch (Exception e) {
            // Sengaja menangkap Exception apa pun: kegagalan jaringan, kredensial,
            // kuota, dan bentuk balasan yang tidak terduga semuanya harus berakhir
            // pada jawaban berbasis aturan, bukan pada galat di layar pengguna.
            log.warn("[app.ai] Gemini gagal menjawab, beralih ke mesin aturan: {}", e.toString());
            return this.aturan.processMessage(message, username);
        }

        if (jawaban == null || jawaban.trim().isEmpty()) {
            log.warn("[app.ai] Gemini tidak menghasilkan jawaban, beralih ke mesin aturan.");
            return this.aturan.processMessage(message, username);
        }

        Map<String, Object> res = new LinkedHashMap<String, Object>();
        res.put("message", message.trim());
        res.put("response", jawaban);
        res.put("intent", "ai_gemini");
        res.put("sender", username == null ? "User" : username);
        res.put("timestamp", LocalTime.now().format(JAM));
        return res;
    }
}
