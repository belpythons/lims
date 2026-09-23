package com.badak.laboratory.inventory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.badak.laboratory.model.ChatMessage;
import com.badak.laboratory.model.User;
import com.badak.laboratory.repository.ChatMessageRepository;
import com.badak.laboratory.service.ChatBotService;
import com.badak.laboratory.service.ai.LabAssistantService;
import com.badak.laboratory.service.ai.LlmClient;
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

    private final ChatBotService aturan = mock(ChatBotService.class);
    private final ChatMessageRepository repo = mock(ChatMessageRepository.class);
    private final User pengguna = User.builder().username("analis").fullName("Analis").build();

    private LabAssistantService layanan(LlmClient llm) {
        return new LabAssistantService(llm, this.aturan, this.repo);
    }

    private ChatMessage jawabanAturan() {
        ChatMessage m = ChatMessage.builder().user(this.pengguna).senderType("USER")
                .message("Dimana HCl?").response("Rak Bahan Kimia Asam").intent("find_location").build();
        when(this.aturan.processMessage(anyString(), any(User.class))).thenReturn(m);
        return m;
    }

    @Test
    void saatFiturAiDimatikanJawabanDatangDariMesinAturan() {
        ChatMessage diharapkan = jawabanAturan();
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(false);

        ChatMessage hasil = layanan(llm).processMessage("Dimana HCl?", this.pengguna);

        assertEquals(diharapkan, hasil);
        verify(this.aturan, times(1)).processMessage(anyString(), any(User.class));
    }

    @Test
    void saatModelGagalDihubungiJawabanTetapDiberikan() throws Exception {
        ChatMessage diharapkan = jawabanAturan();
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(true);
        when(llm.jawab(anyString())).thenThrow(new RuntimeException("connect timed out"));

        ChatMessage hasil = layanan(llm).processMessage("Dimana HCl?", this.pengguna);

        assertNotNull(hasil, "Kegagalan jaringan tidak boleh sampai ke pengguna sebagai galat");
        assertEquals(diharapkan, hasil);
    }

    @Test
    void saatModelTidakMenghasilkanJawabanTetapJatuhKeMesinAturan() throws Exception {
        jawabanAturan();
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(true);
        when(llm.jawab(anyString())).thenReturn("   ");

        ChatMessage hasil = layanan(llm).processMessage("Dimana HCl?", this.pengguna);

        assertEquals("find_location", hasil.getIntent(),
                "Jawaban kosong dari model harus diperlakukan sama dengan kegagalan");
    }

    @Test
    void saatModelMenjawabHasilnyaDisimpanDenganIntentAi() throws Exception {
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(true);
        when(llm.jawab(anyString())).thenReturn("Asam Klorida (HCl) 37% ada di Rak Bahan Kimia Asam, shelf 1, posisi B.");
        when(this.repo.save(any(ChatMessage.class))).thenAnswer(inv -> inv.getArgument(0));

        ChatMessage hasil = layanan(llm).processMessage("Dimana HCl?", this.pengguna);

        assertEquals("ai_gemini", hasil.getIntent());
        assertEquals("Asam Klorida (HCl) 37% ada di Rak Bahan Kimia Asam, shelf 1, posisi B.", hasil.getResponse());
        verify(this.aturan, never()).processMessage(anyString(), any(User.class));
    }

    @Test
    void pesanKosongTidakPernahDikirimKeModel() throws Exception {
        jawabanAturan();
        LlmClient llm = mock(LlmClient.class);
        when(llm.aktif()).thenReturn(true);

        layanan(llm).processMessage("   ", this.pengguna);

        verify(llm, never()).jawab(anyString());
    }
}
