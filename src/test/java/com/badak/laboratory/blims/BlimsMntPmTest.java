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
 * Halaman Preventive Maintenance - revisi #53.
 *
 * <p>Tabel summary seluruh PM dari semua alat plus Summary Schedule PM.
 * Bentuknya sengaja sama dengan halaman Calibration (#52) sesuai ketentuan
 * "konsisten supaya keduanya seragam".
 */
class BlimsMntPmTest {

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem gc = BlimsMasterItem.builder()
                .id(Long.valueOf(2101L)).module("MNT_ASSET").code("GC-01")
                .name("Gas Chromatograph").c3("Gas Laboratory").c5("Aktif").build();
        BlimsMasterItem spec = BlimsMasterItem.builder()
                .id(Long.valueOf(2102L)).module("MNT_ASSET").code("SPEC-02")
                .name("Spektrofotometer UV-Vis").c3("Wet Laboratory").c5("Aktif").build();
        /* alat ketiga sengaja TANPA jadwal PM sama sekali */
        BlimsMasterItem oven = BlimsMasterItem.builder()
                .id(Long.valueOf(2103L)).module("MNT_ASSET").code("OVEN-03")
                .name("Drying Oven").c3("Wet Laboratory").c5("Aktif").build();

        /* sudah dilaksanakan -> masuk riwayat, tidak masuk jadwal */
        BlimsMasterItem pmSelesai = BlimsMasterItem.builder()
                .id(Long.valueOf(2201L)).module("MNT_PM").parentId(Long.valueOf(2101L))
                .code("WO-77").name("Ganti septum dan liner")
                .c1("Bulanan").c2("2026-11-01").c3("2026-10-02").c4("Budi")
                .c5("Selesai").c6("Baik")
                .c7("2026-10-03").c8("Preventive").c9("PT Servis Alat|Ronggo").build();
        /* belum dilaksanakan -> masuk ringkasan jadwal */
        BlimsMasterItem pmJadwal = BlimsMasterItem.builder()
                .id(Long.valueOf(2202L)).module("MNT_PM").parentId(Long.valueOf(2102L))
                .code("WO-91").name("Kalibrasi lampu deuterium")
                .c1("Tahunan").c2("2099-05-20").c5("Terjadwal").build();

        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("MNT_ASSET")).thenReturn(Arrays.asList(gc, spec, oven));
        when(svc.masters("MNT_PM")).thenReturn(Arrays.asList(pmSelesai, pmJadwal));
        when(svc.masters("MNT_FILE")).thenReturn(Collections.singletonList(
                BlimsMasterItem.builder().id(Long.valueOf(2301L)).module("MNT_FILE")
                        .parentId(Long.valueOf(2201L)).code("PM")
                        .name("report-pm-gc.pdf").c4("2026-10-03 11:00").build()));
        when(svc.master(Long.valueOf(2101L))).thenReturn(gc);
        when(svc.master(Long.valueOf(2102L))).thenReturn(spec);
        when(svc.master(Long.valueOf(2103L))).thenReturn(oven);
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        return svc;
    }

    private static String render(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMntController(svcContoh()).pmList(null, null, null, m, auth);
        assertEquals("blims/mnt-pm", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void summaryMemuatPmDariSemuaAlat() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("GC-01"), "alat pertama");
        assertTrue(html.contains("SPEC-02"), "alat kedua");
        assertTrue(html.contains("Ganti septum dan liner"), "PM alat pertama");
        assertTrue(html.contains("Kalibrasi lampu deuterium"), "PM alat kedua");
    }

    @Test
    void kolomYangDimintaTersedia() {
        String html = render(QmsRenderUji.admin());
        for (String k : new String[]{"Equipment ID", "Nama Alat", "Lokasi", "Start Date",
                "End Date", "Type", "Company", "Technician", "PIC", "Result", "Document"}) {
            assertTrue(html.contains("<th>" + k + "</th>"), "kolom " + k);
        }
        assertTrue(html.contains("Preventive"), "nilai Type tampil");
        assertTrue(html.contains("PT Servis Alat"), "nilai Company tampil");
    }

    @Test
    void reportBisaDipreviewDanDiunduhDariHalamanIni() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("/mnt/file/2301"), "tautan report");
        assertTrue(html.contains("title=\"Preview report\""), "ikon preview");
        assertTrue(html.contains("title=\"Unduh report\""), "ikon unduh");
        assertTrue(html.contains("download=true"), "tautan unduh");
    }

    @Test
    void ringkasanJadwalSatuBarisPerAlat() {
        ConcurrentModel m = new ConcurrentModel();
        new BlimsMntController(svcContoh()).pmList(null, null, null, m, QmsRenderUji.admin());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> jadwal = (List<Map<String, Object>>) m.asMap().get("jadwalPm");
        assertEquals(3, jadwal.size(), "satu baris untuk tiap alat yang terdaftar");
        /* PM yang sudah dilaksanakan tidak dihitung sebagai jadwal berikutnya,
           jadi GC-01 ikut tampil sebagai belum punya jadwal */
        assertEquals(Boolean.FALSE, jadwal.get(0).get("adaJadwal"),
                "yang belum punya jadwal berada di atas");
    }

    @Test
    void alatTanpaJadwalPmIkutTampil() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("Summary Schedule PM"), "bagian ringkasan jadwal");
        assertTrue(html.contains("OVEN-03"), "alat tanpa jadwal tetap tampil");
        assertTrue(html.contains("Belum ada jadwal PM"), "keadaannya dinyatakan terang-terangan");
        assertTrue(html.contains("Belum dijadwalkan"), "tanggalnya tidak dibiarkan kosong");
    }

    @Test
    void filterDropdownTersediaDiKeduaTabel() {
        String html = render(QmsRenderUji.admin());
        /* halaman ini punya DUA tabel berfilter; pemeriksaan CSS memakai halaman
           penuh, penghitungan kolom memakai potongan tabelnya masing-masing */
        QmsRenderUji.filterSemuanyaDropdown(html, 6);   // tabel jadwal
        String summary = html.substring(html.indexOf("id=\"pmTable\""));
        assertEquals(11, summary.split("class=\"mu-dd\"", -1).length - 1,
                "sebelas kolom tabel summary punya filter dropdown");
        assertTrue(summary.contains("data-fixed=\"Sudah ada|Belum ada\""),
                "kolom Document disaring menurut keadaannya");
    }

    @Test
    void aksiSatuDeretIkonDenganUnggahTersembunyi() {
        String html = render(QmsRenderUji.admin());
        String tabel = html.substring(html.indexOf("id=\"pmTable\""));
        assertTrue(tabel.contains("class=\"pm-aksi\""), "aksi memakai wadah satu deret");
        assertTrue(tabel.contains("this.previousElementSibling.click()"),
                "unggah lewat ikon, bukan input file yang tampak");
        assertFalse(tabel.contains("mnt-fileform"), "baris unggah terpisah sudah hilang");
    }

    @Test
    void paginasiTersediaDanTidakBerebutDenganFilter() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("id=\"pmPager\""), "kendali paginasi");
        assertTrue(html.contains("PER_HALAMAN"), "jumlah baris per halaman dibatasi");
        assertTrue(html.contains("data-tersaring"),
                "hasil saringan dicatat supaya paginasi tidak memunculkannya kembali");
    }

    @Test
    void aksiBerupaIkonDanHapusTetapKonfirmasi() {
        String html = render(QmsRenderUji.admin());
        for (String ikon : new String[]{"visibility", "download", "upload", "delete", "task_alt"}) {
            assertTrue(html.contains(">" + ikon + "</span>"), "ikon " + ikon);
        }
        assertFalse(html.contains(">Detail Alat</a>"), "aksi teks sudah jadi ikon");
        assertFalse(html.contains(">Tandai Selesai</button>"), "aksi teks sudah jadi ikon");
        assertTrue(html.contains("Report yang sudah diunggah ikut terhapus."),
                "konfirmasi hapus menyebutkan akibatnya");
    }

    @Test
    void pembacaTidakBisaInput() {
        String html = render(QmsRenderUji.pembaca());
        assertFalse(html.contains("/mnt/pm/2201/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("type=\"file\""), "pembaca tidak boleh mengunggah");
        assertTrue(html.contains("Ganti septum dan liner"), "tabel tetap tampil untuk pembaca");
        assertTrue(html.contains("download=true"), "pembaca tetap bisa mengunduh report");
    }
}
