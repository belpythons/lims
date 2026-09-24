package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ConcurrentModel;

/**
 * Halaman Form &amp; Record &gt; Forms.
 *
 * <p>Tombol aksinya disamakan dengan acuan {@code qms-metode-tabel}
 * ({@code /qms/metode/TKI/gas}). Uji render tetap diperlukan: satu fragment
 * yang salah atau satu karakter {@code <} mentah menjatuhkan seluruh halaman,
 * dan kegagalan seperti itu hanya terlihat kalau templatenya benar-benar
 * diproses.
 */
class BlimsQmsFormHalamanTest {

    private static String render(Authentication auth) {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem a = BlimsMasterItem.builder()
                .id(Long.valueOf(1101L)).module("QMS_FORM")
                .code("FRM-001").name("Formulir Permintaan Pengujian Gas Alam")
                .c1("Pengujian").c3("02").c6("01").c7("14/02/2026")
                .description("Dipakai seluruh lab").status("Berlaku")
                .orderNo(Integer.valueOf(1)).build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_FORM")).thenReturn(Arrays.asList(a));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        /* berkas aktif: tanpa ini ikon preview/unduh tidak dirender sama sekali */
        when(svc.children("QMS_FORMVER", Long.valueOf(1101L))).thenReturn(
                Collections.singletonList(BlimsMasterItem.builder()
                        .id(Long.valueOf(1201L)).module("QMS_FORMVER")
                        .parentId(Long.valueOf(1101L)).code("1")
                        .name("frm-001.pdf").c1("simpan/frm-001.pdf").c6("Y")
                        .status("Active").build()));

        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsFormController(svc).list(null, null, null, m, auth);
        assertEquals("blims/qms-forms", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void seluruhAksiBerupaIkon() {
        QmsRenderUji.aksiBerupaIkon(render(QmsRenderUji.admin()),
                "visibility", "download", "edit", "delete", "upload_file");
    }

    @Test
    void tiapIkonAksiPunyaTooltip() {
        String html = render(QmsRenderUji.admin());
        for (String judul : new String[]{"Preview berkas", "Unduh berkas",
                "Ubah entri ini", "Hapus entri ini", "Unggah berkas dokumen ini"}) {
            assertTrue(html.contains("title=\"" + judul + "\""), "tooltip \"" + judul + "\"");
        }
    }

    @Test
    void ikonUbahMenujuHalamanDetail() {
        /* Penyuntingan formulir memang sudah ada di halaman detail; ikon pensil
           menuju ke sana dan TIDAK membuka jalur tulis baru. */
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("/qms/form/1101\""), "ikon ubah menuju halaman detail");
    }

    @Test
    void nonAdminTidakBisaInput() {
        String html = render(QmsRenderUji.pembaca());
        assertFalse(html.contains("/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("type=\"file\""), "pembaca tidak boleh mengunggah");
        /* tetap bisa melihat dan mengunduh */
        assertTrue(html.contains("<th>No. Terbit</th>"), "tabel tetap tampil untuk pembaca");
        assertTrue(html.contains("download=true"), "pembaca tetap bisa mengunduh");
    }
}
