package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Preview berkas dokumen QMS: Preview harus menampilkan, bukan mengunduh. Sebelumnya hanya PDF
 * yang bertipe benar; gambar dikirim sebagai octet-stream sehingga browser mengunduhnya.
 */
class BlimsPreviewKonversiTest {

    @Test
    void gambarDanPdfDisajikanDenganTipeYangBenar() {
        assertEquals(MediaType.IMAGE_JPEG, BlimsPreviewKonversi.tipeLangsung("04(1).jpg"));
        assertEquals(MediaType.IMAGE_JPEG, BlimsPreviewKonversi.tipeLangsung("FOTO.JPEG"), "huruf besar");
        assertEquals(MediaType.IMAGE_PNG, BlimsPreviewKonversi.tipeLangsung("a.png"));
        assertEquals(MediaType.APPLICATION_PDF, BlimsPreviewKonversi.tipeLangsung("prosedur.pdf"));
        assertEquals("image/webp", BlimsPreviewKonversi.tipeLangsung("a.webp").toString());
        assertTrue(BlimsPreviewKonversi.tipeLangsung("catatan.txt").toString().startsWith("text/plain"));
    }

    @Test
    void htmlDanJenisLainTidakPernahDitampilkanInline() {
        /* HTML unggahan bisa memuat skrip: tidak boleh ada tipe langsung, tidak boleh dikonversi */
        assertNull(BlimsPreviewKonversi.tipeLangsung("a.html"));
        assertNull(BlimsPreviewKonversi.tipeLangsung("a.svg"));
        assertNull(BlimsPreviewKonversi.tipeLangsung("tanpa-ekstensi"));
        assertFalse(BlimsPreviewKonversi.bisaDikonversi("a.html"));
        assertFalse(BlimsPreviewKonversi.bisaDikonversi("a.exe"));
    }

    @Test
    void berkasKantorDikonversiKePdfUntukPreview() {
        for (String f : new String[]{"a.docx", "a.DOC", "b.xlsx", "b.xls", "c.pptx", "d.odt"}) {
            assertTrue(BlimsPreviewKonversi.bisaDikonversi(f), f);
            assertNull(BlimsPreviewKonversi.tipeLangsung(f), f + " tidak bisa ditampilkan browser apa adanya");
        }
        assertFalse(BlimsPreviewKonversi.bisaDikonversi("a.jpg"), "gambar tidak perlu dikonversi");
    }

    @Test
    void konversiGagalMengembalikanNullTanpaMelempar() throws Exception {
        BlimsPreviewKonversi k = new BlimsPreviewKonversi();
        Path kerja = Files.createTempDirectory("preview-uji");
        ReflectionTestUtils.setField(k, "cache", kerja);
        ReflectionTestUtils.setField(k, "soffice", "/tidak/ada/soffice");
        ReflectionTestUtils.setField(k, "timeoutDetik", 5);
        Path sumber = Files.createTempFile(kerja, "doc-", ".docx");
        Files.write(sumber, "bukan docx sungguhan".getBytes("UTF-8"));
        assertNull(k.kePdf(sumber), "gagal -> null, pemanggil kembali ke unduhan");
    }
}
