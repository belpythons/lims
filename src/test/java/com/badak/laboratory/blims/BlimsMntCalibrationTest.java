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
        /* alat ketiga sengaja TANPA rekaman kalibrasi sama sekali */
        BlimsMasterItem oven = BlimsMasterItem.builder()
                .id(Long.valueOf(1103L)).module("MNT_ASSET").code("OVEN-03")
                .name("Drying Oven").c3("Wet Laboratory").c5("Aktif").build();
        when(svc.masters("MNT_ASSET")).thenReturn(Arrays.asList(gc, spec, oven));
        when(svc.master(Long.valueOf(1103L))).thenReturn(oven);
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
    void ringkasanJadwalSatuBarisPerAlat() {
        /* Permintaannya "alat mana yang jatuh tempo, kapan, dan statusnya" --
           per ALAT, bukan per sertifikat. Satu alat dengan beberapa sertifikat
           tidak boleh muncul berkali-kali. */
        ConcurrentModel m = new ConcurrentModel();
        new BlimsMntController(svcContoh()).calList(null, null, null, m, QmsRenderUji.admin());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> jadwal = (List<Map<String, Object>>) m.asMap().get("jadwal");
        assertEquals(3, jadwal.size(), "satu baris untuk tiap alat yang terdaftar");
        /* yang paling mendesak di atas: belum pernah dikalibrasi lebih dulu */
        assertEquals("OVEN-03", jadwal.get(0).get("asetKode"));
        assertEquals(Boolean.FALSE, jadwal.get(0).get("adaKalibrasi"));

        String html = QmsRenderUji.render("blims/mnt-calibration", m);
        assertTrue(html.contains("Summary Schedule Calibration"), "bagian ringkasan jadwal");
    }

    @Test
    void alatYangBelumPernahDikalibrasiIkutTampil() {
        /* Kalau jadwalnya diturunkan dari sertifikat saja, alat seperti ini
           tidak muncul sama sekali -- padahal justru paling perlu ditindak. */
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("OVEN-03"), "alat tanpa rekaman kalibrasi tetap tampil");
        assertTrue(html.contains("Belum pernah dikalibrasi"), "keadaannya dinyatakan terang-terangan");
        assertTrue(html.contains("Belum dijadwalkan"), "tanggalnya tidak dibiarkan kosong tanpa keterangan");
    }

    @Test
    void filterDropdownTersediaTermasukResultDanJatuhTempo() {
        String html = render(QmsRenderUji.admin());
        /* Pemeriksaan CSS memakai halaman penuh (aturannya ada di <style> paling
           atas); penghitungan kolom memakai potongan tabelnya masing-masing,
           karena halaman ini punya DUA tabel berfilter. */
        QmsRenderUji.filterSemuanyaDropdown(html, 6);   // tabel jadwal

        String summary = html.substring(html.indexOf("id=\"calTable\""));
        assertEquals(8, summary.split("class=\"mu-dd\"", -1).length - 1,
                "delapan kolom tabel summary punya filter dropdown");
        assertTrue(summary.contains("data-fixed=\"PASS|FAIL\""), "filter Result");
        assertTrue(summary.contains("data-fixed=\"Sudah ada|Belum ada\""),
                "kolom Dokumen disaring menurut keadaannya, bukan nama berkasnya");
    }

    @Test
    void companyDanCertificateNoTidakTertukar() {
        /* revisi52b-30sep: isi kolom Company dan Certificate No sempat TERTUKAR
           terhadap judulnya. Company (pelaksana kalibrasi) harus muncul sebelum
           Certificate No, sesuai urutan judul kolom. */
        String html = render(QmsRenderUji.admin());
        String tabel = html.substring(html.indexOf("id=\"calTable\""));
        int company = tabel.indexOf("PT Kalibrasi Nusantara");
        int sertifikat = tabel.indexOf("SERT-2024-08");
        assertTrue(company > 0 && sertifikat > company,
                "Company harus di kolom sebelum Certificate No");
        assertTrue(tabel.indexOf("<th>Company</th>") < tabel.indexOf("<th>Certificate No</th>"),
                "urutan judul kolom");
    }

    @Test
    void aksiSatuDeretIkonDenganUnggahTersembunyi() {
        String html = render(QmsRenderUji.admin());
        String tabel = html.substring(html.indexOf("id=\"calTable\""));
        assertTrue(tabel.contains("class=\"cal-aksi\""), "aksi memakai wadah satu deret");
        assertTrue(tabel.contains("this.previousElementSibling.click()"),
                "unggah lewat ikon, bukan input file yang tampak");
        assertFalse(tabel.contains("mnt-fileform"), "baris unggah terpisah sudah hilang");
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
