package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * Perbaikan tindak lanjut komentar CAA (REVISI B-LIMS.xlsx) 30 Sep 2026.
 *
 * <p>Diperiksa lewat berkas template dan sumber karena yang dikunci adalah
 * bentuk halamannya, bukan datanya.
 */
class BlimsQmsRevisiCaa30SepTest {

    private static final Path TPL = Paths.get("src/main/resources/templates/blims");

    private static String baca(String nama) throws IOException {
        return new String(Files.readAllBytes(TPL.resolve(nama)), StandardCharsets.UTF_8);
    }

    @Test
    void subkontrakBisaMemilihBanyakBerkasSekaligus() throws IOException {
        /* baris 48: Invoice, Berita Acara, dan jenis dokumen lain biasanya lebih
           dari satu berkas, jadi pemilih berkasnya harus mengizinkan banyak. */
        String html = baca("qms-subk-row.html");
        int input = html.indexOf("type=\"file\" name=\"file\"");
        assertTrue(input > 0, "input berkas unggah kelengkapan harus ada");
        String tag = html.substring(input, html.indexOf('>', input));
        assertTrue(tag.contains("multiple"), "input berkas harus bertanda multiple");
    }

    @Test
    void subkontrakMenerimaDaftarBerkas() throws IOException {
        String src = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/badak/laboratory/blims/BlimsQmsSubkController.java")),
                StandardCharsets.UTF_8);
        assertTrue(src.contains("@RequestParam(\"file\") MultipartFile[] files"),
                "pengendali harus menerima banyak berkas dalam satu unggahan");
    }

    @Test
    void kartuTahunUjiBandingTanpaHitunganDokumen() throws IOException {
        /* baris 9 butir 4: hitungan "0 / 36 dokumen" pada kartu tahun dihapus. */
        String html = baca("qms-pt-folder.html");
        int grid = html.indexOf("class=\"ky-grid\" th:if=\"${modeTahun}\"");
        assertTrue(grid > 0, "grid kartu tahun harus ada");
        String kartu = html.substring(grid, html.indexOf("ky-act", grid));
        assertFalse(kartu.contains("c.have"), "hitungan dokumen terpenuhi tidak boleh tampil");
        assertFalse(kartu.contains("c.total"), "hitungan total dokumen tidak boleh tampil");
        assertFalse(kartu.contains("ky-docs"), "baris hitungan dokumen sudah dihapus");
    }

    @Test
    void monthlyReportAksiBerupaIkonSatuDeret() throws IOException {
        /* 01 Okt: kartu bulan Monthly Report terlalu banyak tombol bertulisan -> ikon saja dengan tooltip */
        String html = baca("qms-mreport.html");
        for (String teks : new String[]{">Detail</a>", ">Preview</a>", ">Download</a>", ">Hapus</button>",
                ">Tulis</a>", "Salin ke Bulan Ini</button>", ">Unggah</button>", ">Tulis</button>"}) {
            assertFalse(html.contains(teks), "aksi bertulisan sudah jadi ikon: " + teks);
        }
        for (String ikon : new String[]{"info", "edit", "visibility", "content_copy", "delete", "download"}) {
            assertTrue(html.contains(">" + ikon + "</span>"), "ikon " + ikon);
        }
        for (String tip : new String[]{"title=\"Detail laporan\"", "title=\"Preview berkas\"",
                "title=\"Salin ke bulan ini\"", "title=\"Hapus laporan\"", "title=\"Unduh berkas\""}) {
            assertTrue(html.contains(tip), "tooltip " + tip);
        }
        assertTrue(html.contains(".mr-cellact { display:flex; gap:6px; margin-top:auto; flex-wrap:nowrap;"),
                "aksi kartu tidak boleh membungkus ke baris kedua");
        assertTrue(html.contains(".mr-cellact > .qms-act, .mr-cellact > form { flex:1 1 0; min-width:0; }"),
                "ikon kartu berbagi lebar kartu dan boleh mengecil, tidak meluber keluar kotak");
    }

    @Test
    void indukDokumenAksiBerupaIkonSatuDeret() throws IOException {
        /* 01 Okt: tombol bertulisan Preview/Download/Detail membungkus jadi dua baris -> ikon, tidak boleh membungkus */
        String html = baca("qms-induk.html");
        for (String teks : new String[]{">Preview</a>", ">Download</a>", ">Detail</a>"}) {
            assertFalse(html.contains(teks), "aksi bertulisan sudah jadi ikon: " + teks);
        }
        for (String ikon : new String[]{"visibility", "download", "info"}) {
            assertTrue(html.contains(">" + ikon + "</span>"), "ikon " + ikon);
        }
        assertTrue(html.contains(".id-acts { display:inline-flex; gap:6px; flex-wrap:nowrap;"), "satu deret, tanpa membungkus");
    }

    @Test
    void auditInternalDanEksternalTahunBerderetKeSamping() throws IOException {
        for (String f : new String[]{"qms-audit.html", "qms-extaudit.html"}) {
            String html = baca(f);
            /* 16-10: Internal Audit - tahun yang tidak muat turun ke baris bawah (grid), Eksternal tetap ke samping */
            assertTrue(html.contains(f.equals("qms-audit.html") ? ".ac-years { display:grid;" : ".ac-years { display:flex; flex-wrap:nowrap;"), f + ": tata letak deretan tahun");
            assertTrue(html.contains("class=\"ac-years\""), f + ": pembungkus deretan tahun dipakai");
            assertTrue(html.contains("class=\"ac-ygroup\""), f + ": satu kolom per tahun");
        }
    }

    @Test
    void selAksiTidakBolehMembungkusDiSemuaTabelDokumen() throws IOException {
        for (String f : new String[]{"qms-tablefilter.html", "qms-metode-tabel.html", "qms-acuan-tabel.html", "qms-forms.html"}) {
            String html = baca(f);
            assertTrue(html.contains("td.aksi { white-space: nowrap; min-width: 176px; }"), f + ": sel aksi nowrap");
            assertTrue(html.contains("flex-wrap: nowrap !important;"), f + ": grup ikon tidak membungkus");
        }
    }

    @Test
    void tampilanSkala80Persen() throws IOException {
        String css = new String(Files.readAllBytes(Paths.get("src/main/resources/static/css/blims.css")), StandardCharsets.UTF_8);
        assertTrue(css.replaceAll("\\s+", " ").contains("@media screen { html { zoom: 0.8; }"), "blims.css memperkecil seluruh halaman");
        for (String f : new String[]{"modules-select.html"}) {
            assertTrue(baca(f).contains("html { zoom: 0.8; }"), f + " (tanpa blims.css) ikut diperkecil");
        }
        String landing = new String(Files.readAllBytes(Paths.get("src/main/resources/templates/landing.html")), StandardCharsets.UTF_8);
        assertTrue(landing.contains("html { zoom: 0.8; }"), "halaman login ikut diperkecil");
    }

    @Test
    void metodeUjiMemakaiTanggalBerlakuBukanTglTerbit() throws IOException {
        String html = baca("qms-metode-tabel.html");
        assertTrue(html.contains("<th>Tanggal Berlaku</th>"), "judul kolom");
        assertFalse(html.contains("<th>Tgl Terbit</th>"), "label lama sudah diganti");
        assertFalse(html.contains("<label>Tgl. Terbit"), "label formulir lama sudah diganti");
    }

    @Test
    void hitungMundurKalibrasiKolomKodeLebar() throws IOException {
        String html = baca("qms-dash-tabs.html");
        assertTrue(html.contains("<th style=\"width:270px\">Kode</th>"), "kolom Kode cukup lebar untuk kode alat yang panjang");
        assertFalse(html.contains("<th style=\"width:120px\">Kode</th>"), "lebar lama yang menyempit sudah diganti");
    }
}
