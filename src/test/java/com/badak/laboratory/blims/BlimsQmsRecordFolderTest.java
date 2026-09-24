package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ConcurrentModel;

/**
 * Halaman Records - revisi #36.
 *
 * <p>Navbar Record membuka DAFTAR FOLDER (FL/MDC s.d. FL/PRF); tabel unggahnya
 * baru muncul setelah salah satu folder dibuka, lengkap dengan Nomor Dokumen
 * DAN Nomor Rekaman.
 */
class BlimsQmsRecordFolderTest {

    /** Dua rekaman di FL/MDC, satu di FL/SDM, satu warisan tanpa kode folder. */
    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        final List<BlimsMasterItem> isi = new ArrayList<>(Arrays.asList(
                BlimsMasterItem.builder().id(Long.valueOf(401L)).module("QMS_RECORD")
                        .code("FL/MDC-01").c8("REK-2026-001")
                        .name("Daftar Induk Dokumen Internal Laboratorium")
                        .c3("02").c4("01").c5("14/01/2026").c7("MDC")
                        .description("Ditinjau tahunan").status("Aktif")
                        .orderNo(Integer.valueOf(1)).build(),
                BlimsMasterItem.builder().id(Long.valueOf(402L)).module("QMS_RECORD")
                        .code("FL/MDC-02").c8("REK-2026-002")
                        .name("REKAMAN DISTRIBUSI DAN PENARIKAN DOKUMEN TERKENDALI")
                        .c3("01").c4("02").c5("03/03/2025").c7("MDC")
                        .description("-").status("Dimusnahkan")
                        .orderNo(Integer.valueOf(2)).build(),
                BlimsMasterItem.builder().id(Long.valueOf(403L)).module("QMS_RECORD")
                        .code("FL/SDM-01").c8("REK-2026-010")
                        .name("Rekaman Pelatihan Analis")
                        .c3("00").c4("01").c5("09/09/2025").c7("SDM")
                        .description("-").status("Aktif")
                        .orderNo(Integer.valueOf(3)).build(),
                /* warisan: belum punya c7 sama sekali. Tanpa migrasi, rekaman
                   seperti ini tidak muncul di folder mana pun. */
                BlimsMasterItem.builder().id(Long.valueOf(404L)).module("QMS_RECORD")
                        .code("REC-009").name("Rekaman lama tanpa folder")
                        .c3("00").c4("01").status("Aktif")
                        .orderNo(Integer.valueOf(4)).build()));
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_RECORD")).thenReturn(isi);
        when(svc.save(any(BlimsMasterItem.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.children("QMS_RECFILE", Long.valueOf(401L))).thenReturn(
                Collections.singletonList(BlimsMasterItem.builder()
                        .id(Long.valueOf(6001L)).module("QMS_RECFILE")
                        .parentId(Long.valueOf(401L)).name("bukti-mdc-01.pdf")
                        .c1("simpan/bukti.pdf").c2("2026-01-14").status("Active").build()));
        return svc;
    }

    private static String renderIndex(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsRecordController(svcContoh()).index(m, auth);
        assertEquals("blims/qms-records", view);
        return QmsRenderUji.render(view, m);
    }

    private static String renderFolder(String slug, Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsRecordController(svcContoh()).folder(slug, m, auth);
        assertEquals("blims/qms-records-tabel", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void halamanAwalMenampilkanSepuluhFolderBerurutan() {
        String html = renderIndex(QmsRenderUji.admin());
        String[] urut = {"FL/MDC", "FL/ADK", "FL/CTR", "FL/ACT", "FL/SDM",
                "FL/FIL", "FL/ANL", "FL/MNT", "FL/LGB", "FL/PRF"};
        int posisi = -1;
        for (String f : urut) {
            int p = html.indexOf(">" + f + "</b>");
            assertTrue(p > 0, "folder " + f + " harus tampil");
            assertTrue(p > posisi, "urutan folder harus persis seperti diminta: " + f);
            posisi = p;
        }
    }

    @Test
    void tabelUnggahBelumMunculSebelumFolderDibuka() {
        String html = renderIndex(QmsRenderUji.admin());
        assertFalse(html.contains("<th>Nomor Rekaman</th>"),
                "tabel baru muncul setelah salah satu folder dibuka");
        assertFalse(html.contains("type=\"file\""), "formulir unggah belum muncul di daftar folder");
    }

    @Test
    void rekamanLamaTanpaFolderTetapTerlihat() {
        /* Jebakan yang sudah pernah terjadi di Master Rak Inventory: baris tanpa
           kolom folder hilang dari semua folder dan foldernya tampak kosong. */
        String html = renderFolder("MDC", QmsRenderUji.admin());
        assertTrue(html.contains("Rekaman lama tanpa folder"),
                "rekaman warisan harus ikut terlihat, bukan hilang diam-diam");
    }

    @Test
    void tabelPunyaNomorDokumenDanNomorRekaman() {
        String html = renderFolder("MDC", QmsRenderUji.admin());
        assertTrue(html.contains("<th>Nomor Dokumen</th>"), "kolom Nomor Dokumen");
        assertTrue(html.contains("<th>Nomor Rekaman</th>"), "kolom Nomor Rekaman");
        assertTrue(html.contains("<th>No. Terbit</th>"), "kolom No. Terbit");
        assertTrue(html.contains("<th>Status</th>"), "kolom Status");
        /* keduanya harus benar-benar berisi nilai yang berbeda */
        assertTrue(html.contains("FL/MDC-01"), "nilai Nomor Dokumen tampil");
        assertTrue(html.contains("REK-2026-001"), "nilai Nomor Rekaman tampil");
    }

    @Test
    void folderMenyaringIsinya() {
        String mdc = renderFolder("MDC", QmsRenderUji.admin());
        assertFalse(mdc.contains("Rekaman Pelatihan Analis"),
                "rekaman folder lain tidak boleh bocor ke sini");
        String sdm = renderFolder("SDM", QmsRenderUji.admin());
        assertTrue(sdm.contains("Rekaman Pelatihan Analis"), "isi folder SDM");
        assertFalse(sdm.contains("FL/MDC-01"), "isi folder MDC tidak bocor ke SDM");
    }

    @Test
    void statusHanyaActiveAtauWithdrawn() {
        String html = renderFolder("MDC", QmsRenderUji.admin());
        assertTrue(html.contains(">Active</span>"), "status lama Aktif -> Active");
        assertTrue(html.contains(">Withdrawn</span>"), "status lama Dimusnahkan -> Withdrawn");
        assertFalse(html.contains(">Aktif</span>"), "istilah lama tidak boleh tersisa");
    }

    @Test
    void delapanKolomMemakaiFilterDropdown() {
        String html = renderFolder("MDC", QmsRenderUji.admin());
        QmsRenderUji.filterSemuanyaDropdown(html, 8);
        assertTrue(QmsRenderUji.barisFilter(html).contains("data-fixed=\"Active|Withdrawn\""),
                "kolom Status memakai daftar tetap");
    }

    @Test
    void seluruhAksiBerupaIkon() {
        QmsRenderUji.aksiBerupaIkon(renderFolder("MDC", QmsRenderUji.admin()),
                "visibility", "download", "edit", "delete", "upload_file");
    }

    @Test
    void nonAdminTidakBisaInput() {
        String html = renderFolder("MDC", QmsRenderUji.pembaca());
        assertFalse(html.contains("/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("openEditModal(this)"), "tombol edit tidak boleh muncul");
        assertFalse(html.contains("class=\"qd-add\""), "form tambah tidak boleh muncul");
        assertTrue(html.contains("class=\"mu-dd\""), "filter tetap tersedia untuk pembaca");
        assertTrue(html.contains("<th>Nomor Rekaman</th>"), "tabel tetap tampil untuk pembaca");
    }

    @Test
    void slugFolderTakDikenalKembaliKeDaftarFolder() {
        ConcurrentModel m = new ConcurrentModel();
        assertEquals("redirect:/qms/p/records",
                new BlimsQmsRecordController(svcContoh()).folder("XXX", m, QmsRenderUji.admin()));
    }
}
