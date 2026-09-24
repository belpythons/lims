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
 * Halaman Template - revisi #37.
 *
 * <p>Judul "Template" (bukan "Template dokumen", bukan kapital semua), tabel
 * mengikuti versi revisi + No. Terbit + Status, filter dropdown, aksi ikon,
 * dan input hanya untuk admin.
 */
class BlimsQmsTemplateHalamanTest {

    private static String render(Authentication auth) {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem a = BlimsMasterItem.builder()
                .id(Long.valueOf(901L)).module("QMS_TEMPLATE")
                .code("TPL-001").name("Formulir Laporan Hasil Uji Gas Alam")
                .c1("Laporan Hasil Uji").c2("PDF").c3("02").c4("01").c5("12/02/2026")
                .description("Dipakai seluruh lab").status("Berlaku")
                .orderNo(Integer.valueOf(1)).build();
        /* Judul panjang sengaja dipakai: justru judul panjang inilah yang dulu
           menekan lebar kolom lain sampai dropdown filter terperas. */
        BlimsMasterItem b = BlimsMasterItem.builder()
                .id(Long.valueOf(902L)).module("QMS_TEMPLATE")
                .code("TPL-002")
                .name("FORMULIR PERMINTAAN PENGUJIAN SUBKONTRAK LABORATORIUM EKSTERNAL")
                .c1("Surat").c2("DOCX").c3("01").c4("02").c5("03/07/2025")
                .description("-").status("Ditarik")
                .orderNo(Integer.valueOf(2)).build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_TEMPLATE")).thenReturn(Arrays.asList(a, b));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        /* berkas aktif: tanpa ini ikon preview/download tidak dirender sama sekali */
        when(svc.children("QMS_TEMPLATEVER", Long.valueOf(901L))).thenReturn(
                Collections.singletonList(BlimsMasterItem.builder()
                        .id(Long.valueOf(7001L)).module("QMS_TEMPLATEVER")
                        .parentId(Long.valueOf(901L)).code("1")
                        .name("tpl-001.pdf").c1("simpan/tpl-001.pdf").c6("Y")
                        .status("Active").build()));

        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsTemplateController(svc).list(null, null, null, m, auth);
        assertEquals("blims/qms-templates", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void judulnyaTemplateSaja() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("<h3>Template</h3>"), "judul halaman tepat \"Template\"");
        assertFalse(html.contains("Template dokumen"), "bukan lagi \"Template dokumen\"");
        assertFalse(html.contains(">TEMPLATE<"), "bukan huruf kapital semua");
    }

    @Test
    void kolomNoTerbitDanStatusAda() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("<th>No. Terbit</th>"), "kolom No. Terbit");
        assertTrue(html.contains("<th>Status</th>"), "kolom Status");
    }

    @Test
    void statusHanyaActiveAtauWithdrawn() {
        String html = render(QmsRenderUji.admin());
        /* data lama memakai Berlaku/Ditarik; halaman harus memetakannya */
        assertTrue(html.contains(">Active</span>"), "status lama Berlaku -> Active");
        assertTrue(html.contains(">Withdrawn</span>"), "status lama Ditarik -> Withdrawn");
        assertFalse(html.contains(">Berlaku</span>"), "istilah lama tidak boleh tersisa");
        assertFalse(html.contains(">Ditarik</span>"), "istilah lama tidak boleh tersisa");
    }

    @Test
    void tujuhKolomMemakaiFilterDropdown() {
        QmsRenderUji.filterSemuanyaDropdown(render(QmsRenderUji.admin()), 7);
        assertTrue(QmsRenderUji.barisFilter(render(QmsRenderUji.admin()))
                        .contains("data-fixed=\"Active|Withdrawn\""),
                "kolom Status memakai daftar tetap");
    }

    @Test
    void seluruhAksiBerupaIkon() {
        QmsRenderUji.aksiBerupaIkon(render(QmsRenderUji.admin()),
                "visibility", "download", "edit", "delete", "upload_file");
    }

    @Test
    void ringkasanDihitungDariData() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("Total Template"), "kartu Total Template");
        assertTrue(html.contains(">Active</div>"), "kartu Active");
        assertTrue(html.contains(">Withdrawn</div>"), "kartu Withdrawn");
    }

    @Test
    void nonAdminTidakBisaInput() {
        String html = render(QmsRenderUji.pembaca());
        assertFalse(html.contains("/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("openEditModal(this)"), "tombol edit tidak boleh muncul");
        assertFalse(html.contains("class=\"qd-add\""), "form tambah tidak boleh muncul");
        assertTrue(html.contains("class=\"mu-dd\""), "filter tetap tersedia untuk pembaca");
        assertTrue(html.contains("<th>No. Terbit</th>"), "tabel tetap tampil untuk pembaca");
    }
}
