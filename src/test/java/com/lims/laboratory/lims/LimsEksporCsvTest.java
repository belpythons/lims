package com.lims.laboratory.lims;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pengutipan sel CSV pada ekspor hasil uji (R-45).
 *
 * <p>Ekspor yang lama merangkai nilainya dengan {@code String.join(",")} apa
 * adanya. Satu koma di dalam deskripsi parameter atau Lot Number menggeser
 * SELURUH kolom di sebelah kanannya satu langkah -- dan berkasnya tetap terbuka
 * di Excel, cuma isinya salah. Kesalahan seperti itu tidak terlihat sampai ada
 * yang memakai angkanya, jadi dijaga di sini.
 */
class LimsEksporCsvTest {

    @Test
    @DisplayName("nilai biasa tidak diapa-apakan")
    void nilaiBiasa() {
        assertEquals("WL-P31-BFW", LimsController.selCsv("WL-P31-BFW"));
        assertEquals("7.12", LimsController.selCsv("7.12"));
    }

    @Test
    @DisplayName("null jadi sel kosong, bukan tulisan \"null\"")
    void nilaiNull() {
        assertEquals("", LimsController.selCsv(null));
    }

    @Test
    @DisplayName("koma di dalam sel dikutip supaya kolomnya tidak bergeser")
    void adaKoma() {
        assertEquals("\"Boiler Water, Plant 31\"",
                LimsController.selCsv("Boiler Water, Plant 31"));
    }

    @Test
    @DisplayName("tanda kutip digandakan, sesuai aturan CSV")
    void adaKutip() {
        assertEquals("\"pipa \"\"A\"\" bagian atas\"",
                LimsController.selCsv("pipa \"A\" bagian atas"));
    }

    @Test
    @DisplayName("sel yang cuma berisi kutip tetap dikutip")
    void kutipSaja() {
        assertEquals("\"\"\"\"", LimsController.selCsv("\""));
    }

    @Test
    @DisplayName("ganti baris di dalam catatan diratakan jadi spasi")
    void gantiBaris() {
        /* Catatan analis boleh berisi Enter. Kalau dibiarkan, satu catatan
           memecah dirinya jadi beberapa baris CSV dan jumlah kolom tiap baris
           jadi tidak karuan. Diratakan, bukan dibuang: isinya tetap terbaca. */
        assertEquals("baris satu baris dua", LimsController.selCsv("baris satu\nbaris dua"));
        assertEquals("baris satu baris dua", LimsController.selCsv("baris satu\r\nbaris dua"));
        assertEquals("baris satu baris dua", LimsController.selCsv("baris satu\rbaris dua"));
    }

    @Test
    @DisplayName("koma dan ganti baris sekaligus")
    void komaDanGantiBaris() {
        assertEquals("\"a, b c\"", LimsController.selCsv("a, b\nc"));
    }

    @Test
    @DisplayName("ukuran berkas ditulis dalam satuan yang terbaca")
    void ukuranTerbaca() {
        assertEquals("0 bita", LimsService.ukuranTerbaca(0L));
        assertEquals("996 bita", LimsService.ukuranTerbaca(996L));
        assertEquals("1023 bita", LimsService.ukuranTerbaca(1023L));
        /* 1024 bita = tepat 1,0 KB -- batas yang paling gampang salah satu arah. */
        assertEquals("1,0 KB", LimsService.ukuranTerbaca(1024L));
        assertEquals("1,5 KB", LimsService.ukuranTerbaca(1536L));
        assertEquals("1,0 MB", LimsService.ukuranTerbaca(1024L * 1024L));
    }
}
