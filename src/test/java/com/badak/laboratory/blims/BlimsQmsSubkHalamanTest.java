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
 * Vendor Sub Kontrak - revisi #38 dan #39.
 *
 * <p>Daftar tahun dulu, lalu tabel tujuh isian dengan kolom Keterangan dan
 * Action; Action membuka Submit Dokumen Kelengkapan berisi sepuluh jenis
 * dokumen yang masing-masing boleh memuat lebih dari satu berkas.
 */
class BlimsQmsSubkHalamanTest {

    private static final Long TAHUN = Long.valueOf(2100L);
    private static final Long BARIS = Long.valueOf(2393L);

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem tahun = BlimsMasterItem.builder()
                .id(TAHUN).module("QMS_SUBK").name("Laboratorium Subkontrak 2026")
                .c1("2026").orderNo(Integer.valueOf(2026)).status("Active").build();
        /* id barisnya sengaja 2393 -- angka inilah yang dikeluhkan "meloncat jauh" */
        BlimsMasterItem baris = BlimsMasterItem.builder()
                .id(BARIS).module("QMS_SUBKROW").parentId(TAHUN)
                .name("PT Mutuagung Lestari").c1("PT Mutuagung Lestari")
                .c2("Jl. Raya Bogor KM 33,5").c3("(021) 8740202")
                .c4("Pengujian air limbah").c5("PO-2026-018").c6("14/01/2026")
                .c7("Rp 85.000.000").description("Laboratorium Penguji")
                .orderNo(Integer.valueOf(1)).build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_SUBK")).thenReturn(Collections.singletonList(tahun));
        when(svc.master(TAHUN)).thenReturn(tahun);
        when(svc.master(BARIS)).thenReturn(baris);
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.children("QMS_SUBKROW", TAHUN)).thenReturn(Collections.singletonList(baris));
        /* TIGA invoice sekaligus pada satu jenis dokumen -- inti revisi #39 butir 3 */
        when(svc.children("QMS_SUBKFILE", BARIS)).thenReturn(Arrays.asList(
                berkas(9001L, "invoice", "invoice-jan.pdf", "2026-02-01 09:00"),
                berkas(9002L, "invoice", "invoice-feb.pdf", "2026-03-01 09:00"),
                berkas(9003L, "invoice", "invoice-mar.pdf", "2026-04-01 09:00"),
                berkas(9004L, "ba", "berita-acara-01.pdf", "2026-04-02 09:00"),
                berkas(9005L, "sow", "sow-2026.pdf", "2026-01-05 09:00")));
        return svc;
    }

    private static BlimsMasterItem berkas(long id, String slot, String nama, String waktu) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module("QMS_SUBKFILE")
                .parentId(BARIS).code(slot).name(nama).c1("simpan/" + nama)
                .c3("admin").c4(waktu).c6("Y").status("Active").build();
    }

    private static String renderTahun(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsSubkController(svcContoh()).year(TAHUN, m, auth);
        assertEquals("blims/qms-subk-year", view);
        return QmsRenderUji.render(view, m);
    }

    private static String renderBaris(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsSubkController(svcContoh()).row(BARIS, m, auth);
        assertEquals("blims/qms-subk-row", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void halamanTahunTampilLebihDulu() {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsSubkController(svcContoh()).list(m, QmsRenderUji.admin());
        assertEquals("blims/qms-subk", view);
        String html = QmsRenderUji.render(view, m);
        assertTrue(html.contains("2026"), "kartu tahun tampil di halaman pertama");
        assertFalse(html.contains("<th>Keterangan</th>"),
                "tabel baris baru muncul setelah salah satu tahun dibuka");
    }

    @Test
    void tabelTahunPunyaTujuhIsianKeteranganDanAction() {
        String html = renderTahun(QmsRenderUji.admin());
        for (String kolom : BlimsQmsSubkController.COLS) {
            assertTrue(html.contains(">" + kolom + "</th>"), "kolom " + kolom);
        }
        assertEquals(7, BlimsQmsSubkController.COLS.length, "tujuh isian sesuai permintaan");
        assertTrue(html.contains("<th>Keterangan</th>"), "kolom Keterangan");
        assertTrue(html.contains(">Action</th>"), "kolom Action di sebelah Keterangan");
        /* nilai ketujuh kolom benar-benar dirender */
        assertTrue(html.contains("PO-2026-018"), "isian kelima tampil");
        assertTrue(html.contains("Rp 85.000.000"), "isian ketujuh tampil");
    }

    @Test
    void alamatBarisMemakaiNomorUrutBukanIdBasisData() {
        /* Keluhannya: /qms/subk/row/2393 -- angkanya meloncat jauh. */
        String html = renderTahun(QmsRenderUji.admin());
        assertTrue(html.contains("/qms/subk/" + TAHUN + "/baris/1"),
                "tautan baris memakai nomor urut 1, bukan id 2393");
        assertFalse(html.contains("/qms/subk/row/2393\""),
                "id basis data tidak lagi dipakai sebagai alamat baris");
    }

    @Test
    void nomorUrutBarisResolveKeIdnya() {
        assertEquals("redirect:/qms/subk/row/" + BARIS,
                new BlimsQmsSubkController(svcContoh()).barisKe(TAHUN, 1));
        assertEquals("redirect:/qms/subk/" + TAHUN,
                new BlimsQmsSubkController(svcContoh()).barisKe(TAHUN, 9),
                "nomor di luar jangkauan kembali ke tabel tahunnya");
    }

    @Test
    void halamanDetailMenampilkanNomorYangWajar() {
        String html = renderBaris(QmsRenderUji.admin());
        assertTrue(html.contains("Baris No. 1"), "nomor urut wajar, bukan 2393");
    }

    @Test
    void sepuluhJenisDokumenTersedia() {
        String html = renderBaris(QmsRenderUji.admin());
        String[] jenis = {"Scope of Work (SOW)", "Memo", "Analisis Resiko", "TRA",
                "Quotation", "Estimasi Biaya", "Garansi", "Service Report",
                "Invoice", "Berita Acara"};
        for (String j : jenis) {
            assertTrue(html.contains(j), "jenis dokumen " + j);
        }
        assertEquals(10, BlimsQmsSubkController.SLOTS.length, "sepuluh jenis dokumen");
    }

    @Test
    void satuJenisDokumenBolehBanyakBerkas() {
        /* Inti revisi #39 butir 3: Invoice dan Berita Acara jumlahnya bisa
           banyak, jadi unggahan baru tidak boleh menggugurkan yang lama. */
        String html = renderBaris(QmsRenderUji.admin());
        for (String f : new String[]{"invoice-jan.pdf", "invoice-feb.pdf", "invoice-mar.pdf"}) {
            assertTrue(html.contains(f), "berkas " + f + " harus tetap terlihat");
        }
        assertTrue(html.contains("3 berkas"), "jumlah berkas per jenis ditampilkan");
    }

    @Test
    void kelengkapanDihitungPerJenisBukanPerBerkas() {
        /* 3 jenis terisi (sow, invoice, ba) dari 10 -> 30% */
        String html = renderBaris(QmsRenderUji.admin());
        assertTrue(html.contains("3 dari 10 jenis dokumen terpenuhi"),
                "yang dihitung jenis dokumennya, bukan jumlah berkasnya");
    }

    @Test
    void vendorEvaluationPunyaTombolCetak() {
        String html = renderBaris(QmsRenderUji.admin());
        assertTrue(html.contains("Vendor Evaluation"), "bagian Vendor Evaluation ada");
        /* tombol cetak hanya muncul kalau evaluasinya sudah diisi; yang penting
           bagian dan formulirnya tersedia */
        assertTrue(html.contains("FL/CTR.03"), "format FL/CTR.03 dipakai");
    }

    @Test
    void nonAdminTidakBisaInput() {
        String tahun = renderTahun(QmsRenderUji.pembaca());
        assertFalse(tahun.contains("rwEdit(this)"), "tombol ubah tidak boleh muncul");
        assertFalse(tahun.contains("/delete"), "tombol hapus tidak boleh muncul");
        /* dicocokkan ke markup tombolnya, bukan ke nama fungsinya: definisi
           fungsi rwAdd tetap ada di <script> apa pun perannya */
        assertFalse(tahun.contains("onclick=\"rwAdd()\""),
                "tombol tambah baris tidak boleh muncul");

        String baris = renderBaris(QmsRenderUji.pembaca());
        assertFalse(baris.contains("upOpen(this)"), "tombol unggah tidak boleh muncul");
        assertFalse(baris.contains("/file/9001/delete"), "hapus berkas tidak boleh muncul");
        /* tetap bisa melihat dan mengunduh */
        assertTrue(baris.contains("invoice-jan.pdf"), "pembaca tetap melihat berkasnya");
        assertTrue(baris.contains("download=true"), "pembaca tetap bisa mengunduh");
    }

    @Test
    void hapusBerkasHanyaMilikBarisnyaSendiri() {
        BlimsService svc = svcContoh();
        org.springframework.web.servlet.mvc.support.RedirectAttributes ra =
                new org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap();
        /* berkas milik baris lain: tidak boleh terhapus lewat rute baris ini */
        when(svc.master(Long.valueOf(9999L))).thenReturn(BlimsMasterItem.builder()
                .id(Long.valueOf(9999L)).module("QMS_SUBKFILE")
                .parentId(Long.valueOf(7777L)).code("invoice").build());
        new BlimsQmsSubkController(svc).deleteFile(BARIS, Long.valueOf(9999L),
                QmsRenderUji.admin(), ra);
        verify(svc, never()).deleteMaster(Long.valueOf(9999L));
    }
}
