package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ConcurrentModel;

/**
 * Standar Acuan - revisi #31.
 *
 * <p>BlimsQmsAcuanControllerTest sudah memeriksa lima folder, pemetaan kolom,
 * dan migrasi data lama. Yang belum pernah diperiksa adalah Konvensi Bersama
 * A (aksi hanya ikon) dan B (filter semuanya dropdown) pada halaman yang
 * benar-benar dirender -- itulah yang diuji di sini.
 */
class BlimsQmsAcuanHalamanTest {

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem a = BlimsMasterItem.builder()
                .id(Long.valueOf(201L)).module("QMS_ACUAN").code("ASTM")
                .c1("ASTM D1945-14").name("Standard Test Method for Analysis of Natural Gas")
                .c2("2014").c3("1").c4("12/05/2014").description("Revisi berkala")
                .status("Active").orderNo(Integer.valueOf(1)).build();
        /* judul panjang sengaja dipakai: justru judul panjang inilah yang dulu
           menekan lebar kolom lain sampai dropdown filter terperas */
        BlimsMasterItem b = BlimsMasterItem.builder()
                .id(Long.valueOf(202L)).module("QMS_ACUAN").code("ASTM")
                .c1("ASTM D2163-07")
                .name("STANDARD TEST METHOD FOR DETERMINATION OF HYDROCARBONS IN LIQUEFIED PETROLEUM GAS")
                .c2("2007").c3("2").c4("03/08/2007").description("-")
                .status("Withdrawn").orderNo(Integer.valueOf(2)).build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_ACUAN")).thenReturn(Arrays.asList(a, b));
        when(svc.masters("QMS_ACUANFILE")).thenReturn(Collections.singletonList(
                BlimsMasterItem.builder().id(Long.valueOf(901L)).module("QMS_ACUANFILE")
                        .parentId(Long.valueOf(201L)).code("ASTM")
                        .name("astm-d1945.pdf").c1("simpan/astm-d1945.pdf")
                        .c4("2026-01-10 08:00").status("Active").build()));
        when(svc.save(any(BlimsMasterItem.class))).thenAnswer(i -> i.getArgument(0));
        return svc;
    }

    private static String renderFolder(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsAcuanController(svcContoh()).folder("ASTM", m, auth);
        assertEquals("blims/qms-acuan-tabel", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void halamanAwalTampilSebagaiLimaFolder() {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsAcuanController(svcContoh())
                .index(m, QmsRenderUji.admin());
        assertEquals("blims/qms-acuan", view);
        String html = QmsRenderUji.render(view, m);
        int posisi = -1;
        for (String kode : new String[]{"SNI", "ASTM", "GPA", "SM", "ISO"}) {
            int p = html.indexOf(">" + kode + "</b>");
            assertTrue(p > 0, "folder " + kode + " harus tampil");
            assertTrue(p > posisi, "urutan folder harus tetap: " + kode);
            posisi = p;
        }
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> cards = (List<Map<String, Object>>) m.asMap().get("cards");
        assertEquals(5, cards.size(), "tepat lima folder, tidak lebih");
    }

    @Test
    void tujuhKolomMemakaiFilterDropdown() {
        String html = renderFolder(QmsRenderUji.admin());
        QmsRenderUji.filterSemuanyaDropdown(html, 7);
        assertTrue(QmsRenderUji.barisFilter(html).contains("data-fixed=\"Active|Withdrawn\""),
                "kolom Status memakai daftar tetap Active/Withdrawn");
    }

    @Test
    void barisFilterBeradaDiBawahHeaderKolom() {
        /* Konvensi B: filternya di BAWAH baris judul kolom, bukan di atas tabel
           sebagai panel terpisah. */
        String html = renderFolder(QmsRenderUji.admin());
        int header = html.indexOf("<th>No. Dokumen</th>");
        int filter = html.indexOf("<tr class=\"flt\">");
        assertTrue(header > 0 && filter > header,
                "baris filter harus berada sesudah baris judul kolom");
    }

    @Test
    void kolomNoTerbitDanStatusAda() {
        String html = renderFolder(QmsRenderUji.admin());
        assertTrue(html.contains("<th>No. Terbit</th>"), "kolom No. Terbit");
        assertTrue(html.contains("<th>Status</th>"), "kolom Status");
        assertTrue(html.contains(">Active</span>"), "nilai Active tampil");
        assertTrue(html.contains(">Withdrawn</span>"), "nilai Withdrawn tampil");
    }

    @Test
    void seluruhAksiBerupaIkon() {
        QmsRenderUji.aksiBerupaIkon(renderFolder(QmsRenderUji.admin()),
                "visibility", "download", "edit", "delete", "upload_file");
        assertTrue(renderFolder(QmsRenderUji.admin())
                        .contains("confirm('Hapus entri standar acuan ini?')"),
                "hapus wajib memakai dialog konfirmasi");
    }

    @Test
    void tiapIkonAksiPunyaTooltip() {
        /* Konvensi A: ikon tanpa teks harus tetap terjelaskan lewat tooltip. */
        String html = renderFolder(QmsRenderUji.admin());
        for (String judul : new String[]{"Preview berkas", "Unduh berkas",
                "Ubah entri ini", "Hapus entri ini", "Unggah berkas dokumen ini"}) {
            assertTrue(html.contains("title=\"" + judul + "\""), "tooltip \"" + judul + "\"");
        }
    }

    @Test
    void nonAdminTidakBisaInput() {
        String html = renderFolder(QmsRenderUji.pembaca());
        assertFalse(html.contains("/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("openEditModal(this)"), "tombol edit tidak boleh muncul");
        assertFalse(html.contains("class=\"ac-add\""), "form tambah tidak boleh muncul");
        assertFalse(html.contains("type=\"file\""), "pembaca tidak boleh mengunggah");
        /* tetap bisa MELIHAT: tabel, filter, dan unduhan harus tetap ada */
        assertTrue(html.contains("class=\"mu-dd\""), "filter tetap tersedia untuk pembaca");
        assertTrue(html.contains("<th>No. Terbit</th>"), "tabel tetap tampil untuk pembaca");
        assertTrue(html.contains("download=true"), "pembaca tetap bisa mengunduh");
    }
}
