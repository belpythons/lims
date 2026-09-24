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
 * Vendor Document Tracking - revisi #40.
 *
 * <p>Dokumen yang tampil ditarik otomatis dari yang sudah disubmit di Vendor
 * Sub Kontrak, termasuk sepuluh jenis dokumen kelengkapannya.
 */
class BlimsQmsVendorTrackingTest {

    private static final Long TAHUN = Long.valueOf(3100L);
    private static final Long BARIS = Long.valueOf(3200L);

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem tahun = BlimsMasterItem.builder()
                .id(TAHUN).module("QMS_SUBK").c1("2026")
                .orderNo(Integer.valueOf(2026)).status("Active").build();
        BlimsMasterItem baris = BlimsMasterItem.builder()
                .id(BARIS).module("QMS_SUBKROW").parentId(TAHUN)
                .name("PT Mutuagung Lestari").c1("PT Mutuagung Lestari")
                .orderNo(Integer.valueOf(1)).build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_SUBK")).thenReturn(Collections.singletonList(tahun));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.children("QMS_SUBKROW", TAHUN)).thenReturn(Collections.singletonList(baris));
        /* jenis-jenis baru revisi #39: sebelumnya semuanya jatuh ke "Lainnya" */
        when(svc.children("QMS_SUBKFILE", BARIS)).thenReturn(Arrays.asList(
                berkas(9101L, "tra", "tra-2026.pdf"),
                berkas(9102L, "garansi", "garansi-alat.pdf"),
                berkas(9103L, "service", "service-report-jan.pdf"),
                berkas(9104L, "invoice", "invoice-jan.pdf"),
                berkas(9105L, "invoice", "invoice-feb.pdf")));
        return svc;
    }

    private static BlimsMasterItem berkas(long id, String slot, String nama) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module("QMS_SUBKFILE")
                .parentId(BARIS).code(slot).name(nama).c1("simpan/" + nama)
                .c3("admin").c4("2026-02-01 09:00").c6("Y").status("Active").build();
    }

    private static String render(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsVendorController(svcContoh())
                .list(null, null, null, null, m, auth);
        assertEquals("blims/qms-vendor", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void judulnyaVendorDocumentTracking() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("Vendor Document Tracking"), "nama halaman sudah berganti");
        assertFalse(html.contains("VENDOR EVALUATION"), "label lama tidak boleh tersisa");
    }

    @Test
    void empatKolomYangDimintaAda() {
        String html = render(QmsRenderUji.admin());
        for (String kolom : new String[]{"Tahun", "Nama Perusahaan", "Nama Dokumen", "Dokumennya"}) {
            assertTrue(html.contains("<th>" + kolom + "</th>"), "kolom " + kolom);
        }
    }

    @Test
    void dokumenDitarikOtomatisDariSubKontrak() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("PT Mutuagung Lestari"), "nama perusahaan ikut tertarik");
        for (String f : new String[]{"tra-2026.pdf", "garansi-alat.pdf",
                "service-report-jan.pdf", "invoice-jan.pdf", "invoice-feb.pdf"}) {
            assertTrue(html.contains(f), "berkas " + f + " harus ikut terlacak");
        }
    }

    @Test
    void jenisDokumenBaruTidakJatuhKeLainnya() {
        /* Sebelum revisi #39 hanya sow/invoice/ba/eval yang dikenal; enam jenis
           lainnya akan tampil sebagai "Lainnya" tanpa pemetaan ini. */
        assertEquals("TRA", BlimsQmsVendorController.jenisUntukSlot("tra"));
        assertEquals("Garansi", BlimsQmsVendorController.jenisUntukSlot("garansi"));
        assertEquals("Service Report", BlimsQmsVendorController.jenisUntukSlot("service"));
        assertEquals("Vendor Evaluation", BlimsQmsVendorController.jenisUntukSlot("eval"));
        assertEquals("Lainnya", BlimsQmsVendorController.jenisUntukSlot("entah"));

        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains(">TRA</span>"), "jenis TRA tampil apa adanya");
        assertTrue(html.contains(">Service Report</span>"), "jenis Service Report tampil apa adanya");
    }

    @Test
    void ringkasanTampilMenyamping() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains(".vd-kpi { display:flex; flex-wrap:nowrap;"),
                "kartu ringkasan sejajar ke kanan, bukan menurun ke bawah");
    }

    @Test
    void limaKolomMemakaiFilterDropdown() {
        String html = render(QmsRenderUji.admin());
        QmsRenderUji.filterSemuanyaDropdown(html, 5);
        assertTrue(QmsRenderUji.barisFilter(html).contains("data-fixed=\"Sudah ada|Belum ada\""),
                "kolom Dokumennya disaring menurut keadaan berkasnya");
    }

    @Test
    void selBerisiMetaTambahanDisaringLewatDataVal() {
        /* Sel Nama Perusahaan dan Tanggal memuat baris meta tambahan; kalau
           filternya membaca teks sel, pilihannya jadi campur aduk. */
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("data-val=\"PT Mutuagung Lestari\""), "nilai filter perusahaan");
        assertTrue(html.contains("data-val=\"2026\""), "nilai filter tahun");
        assertTrue(html.contains("data-val=\"Sudah ada\""), "nilai filter keberadaan berkas");
    }

    @Test
    void aksiBerupaIkon() {
        String html = render(QmsRenderUji.admin());
        for (String ikon : new String[]{"visibility", "download", "folder_open"}) {
            assertTrue(html.contains(">" + ikon + "</span>"), "ikon " + ikon);
        }
        assertFalse(html.contains(">Preview</a>"), "aksi teks sudah jadi ikon");
        assertFalse(html.contains(">Download</a>"), "aksi teks sudah jadi ikon");
    }

    @Test
    void gayaHalamanTidakBersarang() {
        /* qms-vendor.html sempat membuka <style> dua kali beruntun. */
        String html = render(QmsRenderUji.admin());
        assertFalse(html.contains("<style>\n<style>"), "tag <style> tidak boleh bersarang");
    }
}
