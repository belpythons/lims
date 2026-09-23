package com.badak.laboratory.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.badak.laboratory.blims.BlimsChatBotService;
import com.badak.laboratory.service.ai.LabAssistantService;
import com.badak.laboratory.service.ai.LlmClient;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Lab Assistant harus tetap menjawab walau model bahasa tidak bisa dihubungi.
 *
 * <p>B-LIMS dipakai di jaringan pabrik dan dirancang bisa berjalan tanpa akses
 * internet, sedangkan Gemini adalah layanan awan. Tanpa jatuh ke mesin aturan,
 * satu gangguan jaringan keluar akan mematikan seluruh fitur chat - dan yang
 * dilihat pengguna hanyalah galat, bukan penjelasan.
 */
class LabAssistantFallbackTest {

    private final BlimsChatBotService aturan = mock(BlimsChatBotService.class);

    private Map<String, Object> siapkanJawabanAturan() {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("message", "Dimana HCl?");
        m.put("response", "Rak Bahan Kimia Asam, Shelf 1");
        m.put("intent", "find_location");
        m.put("sender", "analis");
        m.put("timestamp", "09:00:00");
        when(this.aturan.processMessage(anyString(), anyString())).thenReturn(m);
        return m;
    }

    private LabAssistantService layanan(LlmClient llm) {
        return new LabAssistantService(llm, this.aturan);
    }

    @Test
    void saatFiturAiDimatikanJawabanDatangDariMesinAturan() {
        Map<String, Object> diharapkan = siapkanJawabanAturan();
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(false);

        Map<String, Object> hasil = layanan(llm).processMessage("Dimana HCl?", "analis");

        assertEquals(diharapkan, hasil);
        verify(this.aturan, times(1)).processMessage(anyString(), anyString());
    }

    @Test
    void saatModelGagalDihubungiJawabanTetapDiberikan() throws Exception {
        Map<String, Object> diharapkan = siapkanJawabanAturan();
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(true);
        when(llm.jawab(anyString())).thenThrow(new RuntimeException("connect timed out"));

        Map<String, Object> hasil = layanan(llm).processMessage("Dimana HCl?", "analis");

        assertNotNull(hasil, "Kegagalan jaringan tidak boleh sampai ke pengguna sebagai galat");
        assertEquals(diharapkan, hasil);
    }

    @Test
    void saatModelTidakMenghasilkanJawabanTetapJatuhKeMesinAturan() throws Exception {
        siapkanJawabanAturan();
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(true);
        when(llm.jawab(anyString())).thenReturn("   ");

        Map<String, Object> hasil = layanan(llm).processMessage("Dimana HCl?", "analis");

        assertEquals("find_location", hasil.get("intent"),
                "Jawaban kosong dari model harus diperlakukan sama dengan kegagalan");
    }

    @Test
    void saatModelMenjawabBentuknyaSamaDenganMesinAturan() throws Exception {
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(true);
        when(llm.jawab(anyString())).thenReturn("Ambil lot L-2026-03 lebih dulu (kedaluwarsa 2026-10-08).");

        Map<String, Object> hasil = layanan(llm).processMessage("Lot mana yang diambil?", "analis");

        assertEquals("ai_gemini", hasil.get("intent"));
        assertEquals("Ambil lot L-2026-03 lebih dulu (kedaluwarsa 2026-10-08).", hasil.get("response"));
        // Bentuk balasan harus sama persis dengan mesin aturan supaya inv-chat.html
        // tidak perlu membedakan asal jawabannya.
        assertNotNull(hasil.get("sender"));
        assertNotNull(hasil.get("timestamp"));
        assertNotNull(hasil.get("message"));
        verify(this.aturan, never()).processMessage(anyString(), anyString());
    }

    @Test
    void pesanKosongTidakPernahDikirimKeModel() throws Exception {
        siapkanJawabanAturan();
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(true);

        layanan(llm).processMessage("   ", "analis");

        verify(llm, never()).jawab(anyString());
    }
}
