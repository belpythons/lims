package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * Keseragaman tombol aksi paket revisi #30-#33.
 *
 * <p>Acuannya adalah {@code qms-metode-tabel} ({@code /qms/metode/TKI/gas}).
 * Uji per halaman sudah membuktikan masing-masing dirender dengan benar; yang
 * diperiksa di sini adalah bahwa ketiganya benar-benar SAMA satu sama lain --
 * membandingkan langsung, bukan memeriksa satu per satu lalu berharap cocok.
 *
 * <p>Tanpa pembandingan langsung, sebuah halaman bisa menyimpang sendirian
 * (urutan ikon tertukar, satu tooltip hilang) dan setiap uji per halaman tetap
 * lulus karena masing-masing hanya memeriksa dirinya sendiri.
 */
class BlimsQmsAksiSeragamTest {

    private static final Path DIR = Paths.get("src/main/resources/templates/blims");

    /** Halaman acuan lebih dulu; sisanya wajib menyamainya. */
    private static final String ACUAN = "qms-metode-tabel.html";
    private static final List<String> HALAMAN = Arrays.asList(
            ACUAN,              /* #30 Metode Uji - acuan */
            "qms-acuan-tabel.html",  /* #31 Standar Acuan */
            "qms-vv.html",      /* #32 Verifikasi & Validasi + #33 Ketidakpastian */
            "qms-forms.html");  /* Form & Record > Forms */

    /** Isi sel {@code <td class="aksi">} sebuah template. */
    private static String selAksi(String berkas) throws IOException {
        String html = new String(Files.readAllBytes(DIR.resolve(berkas)),
                StandardCharsets.UTF_8);
        int a = html.indexOf("<td class=\"aksi\">");
        assertTrue(a > 0, berkas + " harus punya kolom Aksi");
        int b = html.indexOf("</td>", a);
        return html.substring(a, b);
    }

    private static List<String> cocokkan(String teks, String pola) {
        List<String> out = new ArrayList<>();
        Matcher m = Pattern.compile(pola).matcher(teks);
        while (m.find()) {
            out.add(m.group(1));
        }
        return out;
    }

    @Test
    void urutanIkonSamaDiKeempatRevisi() throws IOException {
        Map<String, List<String>> hasil = new LinkedHashMap<>();
        for (String h : HALAMAN) {
            hasil.put(h, cocokkan(selAksi(h), "material-icons\">(\\w+)<"));
        }
        List<String> acuan = hasil.get(ACUAN);
        assertEquals(Arrays.asList("visibility", "download", "edit", "delete", "upload_file"),
                acuan, "acuan sendiri harus memuat kelima ikon berurutan");
        for (Map.Entry<String, List<String>> e : hasil.entrySet()) {
            assertEquals(acuan, e.getValue(),
                    e.getKey() + " harus memakai ikon yang sama persis dengan " + ACUAN);
        }
    }

    @Test
    void tooltipSamaDiKeempatRevisi() throws IOException {
        /* Ikon tanpa teks hanya bisa dipahami lewat tooltipnya, jadi tooltip yang
           berbeda-beda membuat tombol yang sama terbaca sebagai hal yang lain. */
        List<String> acuan = cocokkan(selAksi(ACUAN), "title=\"([^\"]+)\"");
        assertEquals(Arrays.asList("Preview berkas", "Unduh berkas", "Ubah entri ini",
                "Hapus entri ini", "Unggah berkas dokumen ini"), acuan,
                "tooltip acuan");
        for (String h : HALAMAN) {
            assertEquals(acuan, cocokkan(selAksi(h), "title=\"([^\"]+)\""),
                    h + " harus memakai tooltip yang sama persis dengan " + ACUAN);
        }
    }

    @Test
    void semuaAksiBerupaIkonTanpaTeks() throws IOException {
        /* Sel Aksi tidak boleh memuat teks apa pun selain di dalam atribut:
           yang tampak hanyalah ikonnya. */
        for (String h : HALAMAN) {
            String sel = selAksi(h)
                    .replaceAll("(?s)<!--.*?-->", "")
                    .replaceAll("(?s)<span class=\"material-icons\">.*?</span>", "")
                    .replaceAll("(?s)<[^>]+>", "")
                    .replaceAll("\\s+", "");
            assertEquals("", sel, h + " masih memuat teks di kolom Aksi: \"" + sel + "\"");
        }
    }

    @Test
    void hapusSelaluMemakaiKonfirmasi() throws IOException {
        for (String h : HALAMAN) {
            assertTrue(selAksi(h).contains("onsubmit=\"return confirm("),
                    h + " harus meminta konfirmasi sebelum menghapus");
        }
    }

    @Test
    void barisUnggahMemakaiTataLetakYangSama() throws IOException {
        /* Nama kelasnya boleh berbeda per halaman, tetapi aturannya harus sama:
           pemilih berkas dan tombolnya sebaris, pemilihnya boleh menyusut. */
        String[][] periksa = {
                {ACUAN, ".mu-fileform"},
                {"qms-acuan-tabel.html", ".ac-fileform"},
                {"qms-vv.html", ".qd-fileform"},
                {"qms-forms.html", ".mu-fileform"},
        };
        for (String[] c : periksa) {
            String berkas = "qms-vv.html".equals(c[0]) ? "qms-tablefilter.html" : c[0];
            String html = new String(Files.readAllBytes(DIR.resolve(berkas)),
                    StandardCharsets.UTF_8);
            int a = html.indexOf(c[1] + " {");
            assertTrue(a > 0, "aturan " + c[1] + " harus ada di " + berkas);
            String aturan = html.substring(a, html.indexOf('}', a)).replaceAll("\\s+", "");
            assertTrue(aturan.contains("display:flex"),
                    c[1] + ": pemilih berkas dan tombolnya harus sebaris");
        }
    }

    @Test
    void ikonAksiBerderetSatuBarisDiSemuaHalamanQms() throws IOException {
        /* Pemicu dua deret: style="display:flex" INLINE pada wadah ikon
           ubah/hapus. Gaya inline mengalahkan aturan terpusat
           .qd-table td.aksi > * { display: inline-flex }, sehingga wadahnya
           tetap block-level dan turun ke barisnya sendiri -- dua deret untuk
           tiga sampai empat ikon.

           Diperiksa di SELURUH template qms-*, bukan hanya yang terdaftar di
           HALAMAN: cacat ini muncul kembali tiap kali satu halaman disunting
           sendirian, dan tidak pernah tampak sebagai galat. */
        List<String> salah = new ArrayList<>();
        try (java.util.stream.Stream<Path> berkas = Files.walk(DIR)) {
            for (Path p : (Iterable<Path>) berkas.filter(
                    x -> x.getFileName().toString().startsWith("qms-")
                            && x.toString().endsWith(".html"))::iterator) {
                String html = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
                int a = html.indexOf("<td class=\"aksi\">");
                if (a < 0) {
                    continue;
                }
                String sel = html.substring(a, html.indexOf("</td>", a));
                if (!sel.contains("material-icons")) {
                    continue;
                }
                Matcher m = Pattern.compile("style=\"([^\"]*display:\\s*flex[^\"]*)\"")
                        .matcher(sel);
                while (m.find()) {
                    salah.add(DIR.relativize(p) + " -> " + m.group(1));
                }
            }
        }
        assertTrue(salah.isEmpty(),
                "wadah ikon aksi memakai display:flex inline sehingga turun ke deret kedua:\n"
                        + String.join("\n", salah));
    }
}
