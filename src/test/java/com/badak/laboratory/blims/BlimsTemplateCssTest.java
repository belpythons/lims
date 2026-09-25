package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Pemeriksaan CSS di dalam template - revisi #41.
 *
 * <p>Revisi #41 meminta tidak ada nama dokumen yang terpotong. Perbaikannya
 * sudah tersebar di banyak berkas, dan justru itulah bahayanya: satu kurung
 * penutup yang tercecer membuat seluruh aturan BERIKUTNYA ikut tertelan parser,
 * sehingga perbaikan yang kelihatannya sudah ada diam-diam tidak berlaku.
 * Itu sudah benar-benar terjadi pada {@code .dc-table} di {@code layout.html}.
 */
class BlimsTemplateCssTest {

    private static final Path DIR = Paths.get("src/main/resources/templates/blims");

    private static List<Path> templates() throws IOException {
        try (Stream<Path> s = Files.walk(DIR)) {
            List<Path> out = new ArrayList<>();
            s.filter(p -> p.toString().endsWith(".html")).forEach(out::add);
            return out;
        }
    }

    /** Isi seluruh blok style sebuah template, komentar CSS dibuang. */
    private static List<String> blokGaya(String html) {
        List<String> out = new ArrayList<>();
        Matcher m = Pattern.compile("(?s)<style\\b[^>]*>(.*?)</style>").matcher(html);
        while (m.find()) {
            out.add(m.group(1).replaceAll("(?s)/\\*.*?\\*/", ""));
        }
        return out;
    }

    @Test
    void kurungSetiapBlokGayaSeimbang() throws IOException {
        List<String> salah = new ArrayList<>();
        for (Path p : templates()) {
            String html = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
            int no = 0;
            for (String css : blokGaya(html)) {
                no++;
                int buka = 0;
                int tutupBerlebih = 0;
                for (int i = 0; i < css.length(); i++) {
                    char c = css.charAt(i);
                    if (c == '{') {
                        buka++;
                    } else if (c == '}') {
                        if (buka == 0) tutupBerlebih++; else buka--;
                    }
                }
                if (buka != 0 || tutupBerlebih != 0) {
                    salah.add(DIR.relativize(p) + " blok gaya #" + no
                            + " (kurung buka tersisa " + buka
                            + ", kurung tutup berlebih " + tutupBerlebih + ")");
                }
            }
        }
        assertTrue(salah.isEmpty(),
                "kurung CSS tidak seimbang - aturan sesudahnya akan ikut tertelan parser:\n"
                        + String.join("\n", salah));
    }

    @Test
    void tabelKartuDetailTidakMemotongIsinya() throws IOException {
        /* .dc-table digenerate JS dan dipakai lintas halaman (dashboard, samples,
           register, result-entry), jadi pemotongannya muncul di banyak tempat
           sekaligus. */
        String html = new String(Files.readAllBytes(DIR.resolve("layout.html")),
                StandardCharsets.UTF_8);
        int th = html.indexOf(".xl-detailcard .dc-table th{");
        assertTrue(th > 0, "aturan .dc-table th harus ada");
        String aturan = html.substring(th, html.indexOf('}', th));
        assertFalse(aturan.contains("text-overflow:ellipsis"),
                "judul kolom tidak boleh dipotong");
        assertFalse(aturan.contains("white-space:nowrap"),
                "judul kolom harus boleh membungkus");
        assertTrue(aturan.contains("overflow-wrap:anywhere"),
                "judul kolom panjang harus turun ke baris berikutnya");

        int td = html.indexOf(".xl-detailcard .dc-table td{");
        assertTrue(td > 0, "aturan .dc-table td harus ada");
        assertTrue(html.substring(td, html.indexOf('}', td)).contains("white-space:normal"),
                "isi sel tidak boleh dipotong");
    }

    @Test
    void namaDokumenDanFolderTidakDipotong() throws IOException {
        /* Selektor-selektor ini memuat NAMA DOKUMEN atau NAMA FOLDER. Kalau salah
           satunya kembali memakai ellipsis, nama panjang terpotong lagi. */
        String[][] periksa = {
                {"env-layout.html", ".env-fcard b {", "nama folder Environment Control"},
                {"lib-layout.html", ".lib-sitem .tx b {", "nama dokumen di daftar Library"},
                {"lib-layout.html", ".lib-sitem .tx small {", "keterangan dokumen Library"},
                {"result-entry.html", ".gc-chip-berkas{", "nama berkas lampiran hasil uji"},
        };
        List<String> salah = new ArrayList<>();
        for (String[] c : periksa) {
            String html = new String(Files.readAllBytes(DIR.resolve(c[0])),
                    StandardCharsets.UTF_8);
            int a = html.indexOf(c[1]);
            assertTrue(a > 0, "selektor " + c[1] + " harus ada di " + c[0]);
            String aturan = html.substring(a, html.indexOf('}', a));
            if (aturan.contains("text-overflow")) {
                salah.add(c[0] + " -> " + c[2] + " kembali dipotong");
            }
        }
        assertTrue(salah.isEmpty(), String.join("\n", salah));
    }

    @Test
    void tabelDokumenQmsTidakMemakaiTataLetakTetap() throws IOException {
        /* table-layout:fixed membagi lebar tanpa melihat isinya, dan kolom
           sempitnya memotong teks apa pun yang tidak muat. */
        List<String> salah = new ArrayList<>();
        for (Path p : templates()) {
            String nama = p.getFileName().toString();
            if (!nama.startsWith("qms-")) continue;
            String html = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
            for (String css : blokGaya(html)) {
                if (css.replaceAll("\\s+", "").contains("table-layout:fixed")) {
                    salah.add(nama);
                }
            }
        }
        assertTrue(salah.isEmpty(),
                "tabel QMS memakai table-layout:fixed: " + String.join(", ", salah));
    }

    /**
     * Wadah tabel yang memuat dropdown filter tidak boleh jadi konteks gulir.
     *
     * <p>Menu dropdown itu {@code position:absolute} dan dijangkarkan ke kotak
     * filternya. Begitu wadahnya diberi {@code overflow} bukan {@code visible}
     * pada SATU sumbu saja, CSS memaksa sumbu satunya menjadi {@code auto} -
     * wadahnya berubah jadi konteks gulir yang MEMOTONG menu itu. {@code z-index}
     * tidak menolong: pemotongan oleh overflow terjadi lebih dulu.
     *
     * <p>Paling parah ketika filternya menyisakan nol baris: tinggi wadah
     * menyusut setinggi baris filter saja, sehingga menu 240px nyaris habis
     * terpotong dan filter kolom lain tidak bisa dibuka sama sekali. Persis yang
     * dilaporkan pada Daftar TKI - Gas Laboratory saat memilih status Withdrawn,
     * 25 Sep 2026.
     *
     * <p>Aturan ini hanya berlaku bagi halaman yang MEMANG punya dropdown filter.
     * Halaman tanpa dropdown (mis. qms-metode-tko) boleh tetap memakainya untuk
     * menahan scroll mendatar, karena di sana tidak ada yang bisa terpotong.
     */
    @Test
    void wadahTabelBerfilterTidakBolehJadiKonteksGulir() throws IOException {
        List<String> salah = new ArrayList<>();
        Pattern wadah = Pattern.compile(
                "xl-tablewrap[^>]*overflow(-x|-y)?\\s*:\\s*(hidden|auto|scroll)");
        for (Path p : templates()) {
            String html = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
            boolean adaFilter = html.contains("mu-dd") || html.contains("data-filter")
                    || html.contains("qms-tablefilter");
            if (!adaFilter) {
                continue;
            }
            if (wadah.matcher(html).find()) {
                salah.add(p.getFileName().toString());
            }
        }
        assertTrue(salah.isEmpty(),
                "wadah tabel berfilter memotong menu dropdown: " + String.join(", ", salah));
    }

    /**
     * Ikon aksi berderet SATU baris, tidak pernah dua.
     *
     * <p>Aturan {@code td.aksi > * { display:block }} membuat kelompok ikon
     * "preview/unduh" turun ke barisnya sendiri, terpisah dari "ubah/hapus" -
     * dua deret untuk tiga sampai empat ikon. Diminta seragam satu deret
     * 25 Sep 2026.
     *
     * <p>Diperiksa lewat berkas karena inilah satu-satunya cara memergokinya:
     * aturannya pernah ada di tiga tempat berbeda (komponen bersama, salinan di
     * qms-acuan-tabel, dan kelas sendiri di qms-vv), jadi memperbaiki satu
     * tempat saja tidak pernah cukup.
     */
    @Test
    void ikonAksiTidakPernahDipaksaTurunKeBarisSendiri() throws IOException {
        List<String> salah = new ArrayList<>();
        for (Path p : templates()) {
            String nama = p.getFileName().toString();
            if (!nama.startsWith("qms-")) {
                continue;
            }
            String html = new String(Files.readAllBytes(p), StandardCharsets.UTF_8);
            for (String css : blokGaya(html)) {
                String rapat = css.replaceAll("\\s+", "");
                if (rapat.contains("td.aksi>*{display:block")) {
                    salah.add(nama);
                }
            }
        }
        assertTrue(salah.isEmpty(),
                "sel aksi memaksa ikonnya turun ke baris sendiri: " + String.join(", ", salah));
    }
}
