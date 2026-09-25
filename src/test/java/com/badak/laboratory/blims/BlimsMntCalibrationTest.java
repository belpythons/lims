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
 * Halaman Calibration - revisi #52.
 *
 * <p>Tabel summary seluruh sertifikat kalibrasi dari semua alat, plus Summary
 * Schedule Calibration. Datanya HANYA dibaca dari rekaman Register Alat --
 * tidak ada salinan baru yang bisa berbeda isinya dengan aslinya.
 */
class BlimsMntCalibrationTest {

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem gc = BlimsMasterItem.builder()
                .id(Long.valueOf(1101L)).module("MNT_ASSET").code("GC-01")
                .name("Gas Chromatograph").c3("Gas Laboratory").c5("Aktif").build();
        BlimsMasterItem spec = BlimsMasterItem.builder()
                .id(Long.valueOf(1102L)).module("MNT_ASSET").code("SPEC-02")
                .name("Spektrofotometer UV-Vis").c3("Wet Laboratory").c5("Aktif").build();

        /* satu sudah lewat masa berlakunya, satu masih jauh */
        BlimsMasterItem calLewat = BlimsMasterItem.builder()
                .id(Long.valueOf(1201L)).module("MNT_CAL").parentId(Long.valueOf(1101L))
                .code("SERT-2024-08").name("PT Kalibrasi Nusantara")
                .c1("2024-02-01").c2("2025-02-01").c3("Tidak Laik Pakai")
                .c6("Selesai").build();
        BlimsMasterItem calAman = BlimsMasterItem.builder()
                .id(Long.valueOf(1202L)).module("MNT_CAL").parentId(Long.valueOf(1102L))
                .code("SERT-2026-33").name("PT Metrologi Indonesia")
                .c1("2026-06-10").c2("2099-06-10").c3("Laik Pakai")
                .c6("Selesai").build();

        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("MNT_ASSET")).thenReturn(Arrays.asList(gc, spec));
        when(svc.masters("MNT_CAL")).thenReturn(Arrays.asList(calLewat, calAman));
        when(svc.masters("MNT_FILE")).thenReturn(Collections.singletonList(
                BlimsMasterItem.builder().id(Long.valueOf(1301L)).module("MNT_FILE")
                        .parentId(Long.valueOf(1201L)).code("CAL")
                        .name("sertifikat-gc-2024.pdf").c4("2024-02-02 10:00").build()));
        when(svc.master(Long.valueOf(1101L))).thenReturn(gc);
        when(svc.master(Long.valueOf(1102L))).thenReturn(spec);
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        return svc;
    }

    private static String render(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMntController(svcContoh()).calList(null, null, null, m, auth);
        assertEquals("blims/mnt-calibration", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void summaryMemuatSertifikatDariSemuaAlat() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("GC-01"), "alat pertama");
        assertTrue(html.contains("SPEC-02"), "alat kedua");
        assertTrue(html.contains("SERT-2024-08"), "sertifikat alat pertama");
        assertTrue(html.contains("SERT-2026-33"), "sertifikat alat kedua");
    }

    @Test
    void kolomYangDimintaTersedia() {
        String html = render(QmsRenderUji.admin());
        for (String k : new String[]{"Equipment ID", "Nama Alat", "Lokasi", "Company",
                "Certificate No", "Start Date", "End Date", "Result", "Dokumen"}) {
            assertTrue(html.contains("<th>" + k + "</th>"), "kolom " + k);
        }
    }

    @Test
    void sertifikatBisaDipreviewDanDiunduhDariHalamanIni() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("/mnt/file/1301"), "tautan sertifikat");
        assertTrue(html.contains("download=true"), "tautan unduh");
        assertTrue(html.contains("title=\"Preview sertifikat\""), "ikon preview");
        assertTrue(html.contains("title=\"Unduh sertifikat\""), "ikon unduh");
    }

    @Test
    void resultTampilPassFailTanpaMengubahNilaiAsli() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains(">FAIL<"), "Tidak Laik Pakai -> FAIL");
        assertTrue(html.contains(">PASS<"), "Laik Pakai -> PASS");
        /* nilai aslinya tetap terbaca dan tidak diubah di basis data */
        assertTrue(html.contains("title=\"Tidak Laik Pakai\""), "nilai asli tetap ada");
    }

    @Test
    void ringkasanJadwalHanyaYangButuhTindakan() {
        ConcurrentModel m = new ConcurrentModel();
        new BlimsMntController(svcContoh()).calList(null, null, null, m, QmsRenderUji.admin());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> jadwal = (List<Map<String, Object>>) m.asMap().get("jadwal");
        assertEquals(1, jadwal.size(),
                "hanya yang kedaluwarsa/mendekati jatuh tempo yang masuk ringkasan");
        assertEquals("GC-01", jadwal.get(0).get("asetKode"));

        String html = QmsRenderUji.render("blims/mnt-calibration", m);
        assertTrue(html.contains("Summary Schedule Calibration"), "bagian ringkasan jadwal");
    }

    @Test
    void filterDropdownTersediaTermasukResultDanJatuhTempo() {
        String html = render(QmsRenderUji.admin());
        QmsRenderUji.filterSemuanyaDropdown(html, 12);
        String flt = QmsRenderUji.barisFilter(html);
        assertTrue(flt.contains("data-fixed=\"PASS|FAIL\""), "filter Result");
        assertTrue(flt.contains("data-col=\"7\""), "filter keberlakuan / jatuh tempo");
    }

    @Test
    void paginasiTersedia() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("id=\"calPager\""), "kendali paginasi");
        assertTrue(html.contains("PER_HALAMAN"), "jumlah baris per halaman dibatasi");
        /* paginasi dan filter tidak boleh saling menimpa */
        assertTrue(html.contains("data-tersaring"),
                "hasil saringan dicatat supaya paginasi tidak memunculkannya kembali");
    }

    @Test
    void aksiBerupaIkonDanHapusTetapKonfirmasi() {
        String html = render(QmsRenderUji.admin());
        for (String ikon : new String[]{"visibility", "download", "delete", "upload"}) {
            assertTrue(html.contains(">" + ikon + "</span>"), "ikon " + ikon);
        }
        assertFalse(html.contains(">Detail Alat</a>"), "aksi teks sudah jadi ikon");
        assertFalse(html.contains(">Hapus</button>"), "aksi teks sudah jadi ikon");
        assertTrue(html.contains("Sertifikat yang sudah diunggah ikut terhapus."),
                "konfirmasi hapus menyebutkan akibatnya");
    }

    @Test
    void pembacaTidakBisaInput() {
        String html = render(QmsRenderUji.pembaca());
        assertFalse(html.contains("/mnt/cal/1201/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("type=\"file\""), "pembaca tidak boleh mengunggah");
        assertTrue(html.contains("SERT-2024-08"), "tabel tetap tampil untuk pembaca");
        assertTrue(html.contains("download=true"), "pembaca tetap bisa mengunduh sertifikat");
    }
}
