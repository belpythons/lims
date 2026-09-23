package com.badak.laboratory.service.ai;

import com.badak.laboratory.model.ChatMessage;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.ChatMessageRepository;
import com.badak.laboratory.service.ChatBotService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Pintu masuk tunggal Lab Assistant.
 *
 * <p>Mencoba model bahasa lebih dulu; bila fiturnya dimatikan, kredensialnya
 * kosong, jaringannya putus, kuotanya habis, atau model tidak menghasilkan
 * jawaban, percakapan diteruskan ke {@link ChatBotService} yang berbasis aturan.
 *
 * <p>Fallback ini bukan sekadar penanganan galat. B-LIMS dirancang bisa
 * dijalankan tanpa akses internet (aset dibundel lokal, build dijalankan
 * offline), sedangkan Gemini adalah layanan awan. Tanpa fallback, fitur chat
 * akan mati total setiap kali jaringan keluar bermasalah.
 */
@Service
public class LabAssistantService {

    private static final Logger log = LoggerFactory.getLogger(LabAssistantService.class);

    private final LlmClient llm;
    private final ChatBotService aturan;
    private final ChatMessageRepository chatMessageRepository;

    public LabAssistantService(LlmClient llm,
                               ChatBotService aturan,
                               ChatMessageRepository chatMessageRepository) {
        this.llm = llm;
        this.aturan = aturan;
        this.chatMessageRepository = chatMessageRepository;
    }

    public ChatMessage processMessage(String message, User user) {
        if (message == null || message.trim().isEmpty() || !this.llm.aktif()) {
            return this.aturan.processMessage(message, user);
        }

        String jawaban;
        try {
            jawaban = this.llm.jawab(message);
        } catch (Exception e) {
            // Sengaja menangkap Exception apa pun: kegagalan jaringan, kredensial,
            // kuota, dan bentuk balasan yang tidak terduga semuanya harus berakhir
            // pada jawaban berbasis aturan, bukan pada galat di layar pengguna.
            log.warn("[app.ai] Gemini gagal menjawab, beralih ke mesin aturan: {}", e.toString());
            return this.aturan.processMessage(message, user);
        }

        if (jawaban == null || jawaban.trim().isEmpty()) {
            log.warn("[app.ai] Gemini tidak menghasilkan jawaban, beralih ke mesin aturan.");
            return this.aturan.processMessage(message, user);
        }

        ChatMessage tersimpan = ChatMessage.builder()
                .user(user)
                .senderType("USER")
                .message(message)
                .response(jawaban)
                .intent("ai_gemini")
                .build();
        return this.chatMessageRepository.save(tersimpan);
    }
}
