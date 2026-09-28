package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import java.util.Arrays;
import org.mockito.ArgumentCaptor;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

/**
 * Berita Acara Kerusakan Alat - revisi #54.
 *
 * <p>Isi PDF diperiksa dengan membaca ULANG berkasnya lewat {@link PdfTextExtractor},
 * bukan dengan mencocokkan bita mentah: aliran isi PDF terkompresi, jadi mencari
 * teks di dalam bitanya akan selalu gagal walau dokumennya benar.
 */
class BlimsMntDamageTest {

    private static final Long ALAT = Long.valueOf(3101L);
    private static final Long RUSAK = Long.valueOf(3201L);
    private static final Long TTD = Long.valueOf(3301L);

    /** Uraian sepanjang ini yang dulu terpotong di layar maupun di cetakan. */
    private static final String URAIAN_PANJANG =
            "Pompa tidak dapat dihidupkan sejak pukul 07.30. Terdengar dengung dari "
            + "rumah motor namun poros tidak berputar, disertai bau hangus dari arah "
            + "terminal box. Sekring pengaman putus dua kali setelah diganti.";

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem pompa = BlimsMasterItem.builder()
                .id(ALAT).module("MNT_ASSET").code("PMP-07").name("Pompa Listrik")
                .c1("Lutz Pump").c2("SN-884512").c3("Wet Laboratory")
                .c5("Active").c7("B70V-SS").c8("AST-00219").build();
        BlimsMasterItem rusak = BlimsMasterItem.builder()
                .id(RUSAK).module("MNT_DAMAGE").parentId(ALAT)
                .code("BA/KRS/2026/014").name(URAIAN_PANJANG)
                .c1("2026-08-11").c2("2026-08-18").c3("Selesai")
                .c4("Ihsan Fahlevi").c5("Penggantian gulungan stator dan bearing depan.")
                .c6("PT Teknik Sarana").description("Alat dikembalikan dalam kondisi baik.")
                .build();

        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("MNT_ASSET")).thenReturn(Collections.singletonList(pompa));
        when(svc.masters("MNT_DAMAGE")).thenReturn(Collections.singletonList(rusak));
        when(svc.masters("MNT_FILE")).thenReturn(Arrays.asList(
                BlimsMasterItem.builder().id(TTD).module("MNT_FILE").parentId(RUSAK)
                        .code("DAMAGE").c2("TTD").name("ba-pompa-ttd.pdf")
                        .c4("2026-08-19 09:00").build(),
                BlimsMasterItem.builder().id(Long.valueOf(3302L)).module("MNT_FILE")
                        .parentId(RUSAK).code("DAMAGE").c2("FOTO").name("foto-stator.jpg")
                        .c4("2026-08-11 08:10").build()));
        when(svc.master(ALAT)).thenReturn(pompa);
        when(svc.master(RUSAK)).thenReturn(rusak);
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        return svc;
    }

    private static String render(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMntController(svcContoh()).dmgList(null, null, m, auth);
        assertEquals("blims/mnt-damage", view);
        return QmsRenderUji.render(view, m);
    }

    private static String teksPdf() throws Exception {
        Object hasil = new BlimsMntController(svcContoh())
                .dmgPdf(RUSAK, new RedirectAttributesModelMap());
        assertTrue(hasil instanceof ResponseEntity, "rute PDF mengembalikan berkas, bukan redirect");
        @SuppressWarnings("unchecked")
        ResponseEntity<byte[]> re = (ResponseEntity<byte[]>) hasil;
        assertEquals(MediaType.APPLICATION_PDF, re.getHeaders().getContentType());
        byte[] isi = re.getBody();
        assertNotNull(isi);
        PdfReader r = new PdfReader(isi);
        StringBuilder sb = new StringBuilder();
        PdfTextExtractor x = new PdfTextExtractor(r);
        for (int h = 1; h <= r.getNumberOfPages(); h++) sb.append(x.getTextFromPage(h)).append('\n');
        r.close();
        return sb.toString();
    }

    /* ---------------- butir 1: formulir mengikuti contoh berita acara ------------- */

    @Test
    void formulirMemintaSeluruhKeteranganBeritaAcara() {
        String html = render(QmsRenderUji.admin());
        for (String f : new String[]{"name=\"assetId\"", "name=\"laporan\"", "name=\"uraian\"",
                "name=\"tglLapor\"", "name=\"tglSelesai\"", "name=\"status\"",
                "name=\"pelapor\"", "name=\"teknisi\"", "name=\"tindakan\"", "name=\"ket\""}) {
            assertTrue(html.contains(f), "isian " + f);
        }
    }

    @Test
    void uraianDanTindakanBerupaKotakTeksBukanSatuBaris() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("<textarea name=\"uraian\""), "uraian kerusakan bisa panjang");
        assertTrue(html.contains("<textarea name=\"tindakan\""), "tindakan perbaikan bisa panjang");
        assertFalse(html.contains("name=\"uraian\" required>"), "bukan lagi input satu baris");
    }

    /* ---------------- butir 2: ekspor PDF ---------------------------------------- */

    @Test
    void pdfMemuatJudulNomorDanDataAlat() throws Exception {
        String t = teksPdf();
        assertTrue(t.contains("BERITA ACARA KERUSAKAN ALAT"), "judul");
        assertTrue(t.contains("BA/KRS/2026/014"), "nomor laporan");
        assertTrue(t.contains("Pompa Listrik"), "nama alat");
        assertTrue(t.contains("PMP-07"), "equipment id");
        assertTrue(t.contains("Lutz Pump"), "merk diambil dari register alat");
        assertTrue(t.contains("SN-884512"), "nomor seri diambil dari register alat");
        assertTrue(t.contains("Wet Laboratory"), "lokasi");
    }

    @Test
    void pdfMemuatPeristiwaTindakanDanTandaTangan() throws Exception {
        String t = teksPdf();
        assertTrue(t.contains("11 Agustus 2026"), "tanggal ditulis dalam bahasa Indonesia");
        assertTrue(t.contains("Ihsan Fahlevi"), "pelapor");
        assertTrue(t.contains("PT Teknik Sarana"), "teknisi/vendor");
        assertTrue(t.contains("Penggantian gulungan stator"), "tindakan perbaikan");
        assertTrue(t.contains("Demikian berita acara ini dibuat"), "kalimat penutup");
        assertTrue(t.contains("Pelapor"), "kolom tanda tangan pelapor");
    }

    @Test
    void uraianPanjangTidakTerpotongDiPdf() throws Exception {
        /* dibandingkan kata demi kata: pembungkusan baris menyisipkan pemisah,
           jadi mencocokkan seluruh kalimat mentah-mentah akan keliru gagal */
        String t = teksPdf().replaceAll("\\s+", " ");
        assertTrue(t.contains(URAIAN_PANJANG.replaceAll("\\s+", " ")),
                "seluruh rincian peristiwa ikut tercetak");
    }

    @Test
    void mintaPdfCatatanYangTidakAdaTidakMembuatHalamanGalat() {
        Object hasil = new BlimsMntController(svcContoh())
                .dmgPdf(Long.valueOf(999999L), new RedirectAttributesModelMap());
        assertEquals("redirect:/mnt/damage", hasil);
    }

    /* ---------------- butir 3: unggah dokumen bertanda tangan --------------------- */

    @Test
    void dokumenBertandaTanganPunyaSlotSendiri() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("<th>Berita Acara</th>"), "kolomnya ada");
        assertTrue(html.contains("name=\"subjenis\" value=\"TTD\""), "unggahan ditandai TTD");
        assertTrue(html.contains("/mnt/DAMAGE/3201/file"), "memakai rute unggah yang sudah ada");
        assertTrue(html.contains("ba-pompa-ttd.pdf"), "nama berkasnya terbaca lewat tooltip");
        assertTrue(html.contains("/mnt/file/3301"), "bisa dibuka");
        assertTrue(html.contains("upload_file"), "unggahnya berupa ikon, bukan kotak Choose File");
    }

    @Test
    void lampiranSelainTandaTanganTidakDisalahartikan() {
        String html = render(QmsRenderUji.admin());
        assertFalse(html.contains("foto-stator.jpg"),
                "berkas non-TTD tidak boleh dianggap berita acara bertanda tangan");
    }

    /* ---------------- butir 4: isian otomatis dari register alat ------------------ */

    @Test
    void merkDanNomorSeriMenyusulPilihanAlat() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("data-merk=\"Lutz Pump\""), "merk menumpang di option");
        assertTrue(html.contains("data-seri=\"SN-884512\""), "nomor seri menumpang di option");
        assertTrue(html.contains("id=\"dmgMerk\""), "kotak merk");
        assertTrue(html.contains("id=\"dmgSeri\""), "kotak nomor seri");
        assertTrue(html.contains("function dmgIsiAlat"), "pengisinya ada");
    }

    @Test
    void isianOtomatisTidakIkutTerkirimSebagaiSalinan() {
        String html = render(QmsRenderUji.admin());
        assertFalse(html.contains("name=\"merk\""), "merk tidak disimpan ulang di rekaman kerusakan");
        assertFalse(html.contains("name=\"seri\""), "nomor seri tidak disimpan ulang");
        assertTrue(html.contains("id=\"dmgMerk\" class=\"dmg-auto\" readonly"), "hanya dibaca");
    }

    /* ---------------- butir 5: mengalir ke Damage History ------------------------- */

    @Test
    void catatanTerikatPadaAlatnya() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("/mnt/asset/3101"), "tertaut ke alat asalnya");
        assertTrue(html.contains("SN-884512"), "nomor seri dibaca ulang saat render");
        assertTrue(html.contains("Lutz Pump"), "merk dibaca ulang saat render");
    }

    /* ---------------- batas panjang kolom --------------------------------------- */

    @Test
    void uraianKepanjanganDisimpanTanpaHalamanGalat() {
        /* Ditemukan saat mencoba halaman ini di H2 lokal: kolom name hanya 250
           karakter, dan uraian yang lebih panjang membuat simpan berakhir di
           halaman galat 500 -- bukan sesuatu yang bisa terlihat dari uji render. */
        StringBuilder panjang = new StringBuilder();
        while (panjang.length() < 400) panjang.append("Poros tidak berputar dan sekring putus. ");

        BlimsService svc = svcContoh();
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        String hasil = new BlimsMntController(svc).dmgSave(null, ALAT, "BA/9", panjang.toString(),
                "2026-08-11", "", "Terbuka", "Pelapor", "", "", "catatan asal", null, null,
                QmsRenderUji.admin(), ra);
        assertEquals("redirect:/mnt/damage", hasil);

        ArgumentCaptor<BlimsMasterItem> c = ArgumentCaptor.forClass(BlimsMasterItem.class);
        verify(svc).save(c.capture());
        BlimsMasterItem d = c.getValue();
        assertTrue(d.getName().length() <= 250, "uraian dipotong sepanjang kolomnya");
        assertTrue(d.getDescription().contains("catatan asal"), "catatan lama tidak hilang");
        assertTrue(d.getDescription().length() > "catatan asal".length(),
                "kelebihan uraian ikut tersimpan, tidak dibuang diam-diam");
        assertNotNull(ra.getFlashAttributes().get("err"), "pengguna diberi tahu");
    }

    @Test
    void kotakUraianDibatasiSepanjangKolomnya() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("maxlength=\"250\""), "batas ditegakkan sejak di layar");
        assertTrue(html.contains("Maksimal 250 karakter"), "batasnya dinyatakan terang-terangan");
    }

    /* ---------------- ketentuan umum --------------------------------------------- */

    @Test
    void aksiBerupaIkonDanHapusSelaluDikonfirmasi() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("title=\"Unduh Berita Acara Kerusakan Alat (PDF)\""), "ikon PDF");
        assertTrue(html.contains("picture_as_pdf"), "ikonnya benar");
        assertTrue(html.contains("title=\"Hapus catatan kerusakan ini\""), "ikon hapus");
        assertTrue(html.contains("return confirm("), "hapus tetap minta konfirmasi");
        assertFalse(html.contains(">Hapus</button>"), "tidak ada lagi tombol berteks");
        assertFalse(html.contains(">Detail Alat</a>"), "tidak ada lagi tautan berteks");
    }

    @Test
    void ikonAksiSatuDeret() {
        /* .mnt-acts bawaan modul membungkus (flex-wrap:wrap); di kolom sesempit
           ini ikonnya berjatuhan satu per baris -- hanya terlihat di peramban. */
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("#dmgTable .mnt-acts { flex-wrap: nowrap; }"),
                "pembungkusan dimatikan");
        assertTrue(html.contains("#dmgTable td:last-child, #dmgTable th:last-child { min-width:"),
                "kolom aksi punya lebar minimum");
    }

    @Test
    void filterDropdownDiSetiapKolom() {
        String html = render(QmsRenderUji.admin());
        /* 13 sejak kolom Disposisi (#54, 28 Sep 2026) */
        QmsRenderUji.filterSemuanyaDropdown(html, 13);
        assertTrue(html.contains("data-fixed=\"Sudah ada|Belum ada\""),
                "kolom dokumen disaring menurut keadaannya");
        assertTrue(html.contains("data-val=\"Sudah ada\""), "keadaan barisnya ikut ditandai");
    }

    @Test
    void uraianPanjangTidakTerpotongDiLayar() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("#dmgTable td.wrapteks"), "aturan pembungkus ada");
        assertTrue(html.contains("white-space: normal"), "teksnya membungkus, bukan dipotong");
        assertTrue(html.contains(URAIAN_PANJANG), "seluruh uraian dirender di layar");
    }

    @Test
    void pembacaTidakKebagianTombolTulis() {
        String html = render(QmsRenderUji.pembaca());
        assertFalse(html.contains("name=\"subjenis\""), "tidak bisa mengunggah");
        assertFalse(html.contains("/delete"), "tidak bisa menghapus");
        assertTrue(html.contains("picture_as_pdf"), "tetapi berita acara tetap bisa diunduh");
        assertTrue(html.contains("class=\"mu-dd\""), "dan filter tetap tersedia");
    }
}
