package com.lims.laboratory.lims;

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
class LimsPreviewKonversiTest {

    @Test
    void gambarDanPdfDisajikanDenganTipeYangBenar() {
        assertEquals(MediaType.IMAGE_JPEG, LimsPreviewKonversi.tipeLangsung("04(1).jpg"));
        assertEquals(MediaType.IMAGE_JPEG, LimsPreviewKonversi.tipeLangsung("FOTO.JPEG"), "huruf besar");
        assertEquals(MediaType.IMAGE_PNG, LimsPreviewKonversi.tipeLangsung("a.png"));
        assertEquals(MediaType.APPLICATION_PDF, LimsPreviewKonversi.tipeLangsung("prosedur.pdf"));
        assertEquals("image/webp", LimsPreviewKonversi.tipeLangsung("a.webp").toString());
        assertTrue(LimsPreviewKonversi.tipeLangsung("catatan.txt").toString().startsWith("text/plain"));
    }

    @Test
    void htmlDanJenisLainTidakPernahDitampilkanInline() {
        /* HTML unggahan bisa memuat skrip: tidak boleh ada tipe langsung, tidak boleh dikonversi */
        assertNull(LimsPreviewKonversi.tipeLangsung("a.html"));
        assertNull(LimsPreviewKonversi.tipeLangsung("a.svg"));
        assertNull(LimsPreviewKonversi.tipeLangsung("tanpa-ekstensi"));
        assertFalse(LimsPreviewKonversi.bisaDikonversi("a.html"));
        assertFalse(LimsPreviewKonversi.bisaDikonversi("a.exe"));
    }

    @Test
    void berkasKantorDikonversiKePdfUntukPreview() {
        for (String f : new String[]{"a.docx", "a.DOC", "b.xlsx", "b.xls", "c.pptx", "d.odt"}) {
            assertTrue(LimsPreviewKonversi.bisaDikonversi(f), f);
            assertNull(LimsPreviewKonversi.tipeLangsung(f), f + " tidak bisa ditampilkan browser apa adanya");
        }
        assertFalse(LimsPreviewKonversi.bisaDikonversi("a.jpg"), "gambar tidak perlu dikonversi");
    }

    @Test
    void konversiGagalMengembalikanNullTanpaMelempar() throws Exception {
        LimsPreviewKonversi k = new LimsPreviewKonversi();
        Path kerja = Files.createTempDirectory("preview-uji");
        ReflectionTestUtils.setField(k, "cache", kerja);
        ReflectionTestUtils.setField(k, "soffice", "/tidak/ada/soffice");
        ReflectionTestUtils.setField(k, "timeoutDetik", 5);
        Path sumber = Files.createTempFile(kerja, "doc-", ".docx");
        Files.write(sumber, "bukan docx sungguhan".getBytes("UTF-8"));
        assertNull(k.kePdf(sumber), "gagal -> null, pemanggil kembali ke unduhan");
    }
}
