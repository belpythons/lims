package com.badak.laboratory.blims;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

/**
 * Pratinjau (preview) berkas dokumen QMS di browser.
 *
 * <p>Sebelumnya hanya PDF yang disajikan dengan tipe konten yang benar; gambar dan lainnya
 * dikirim sebagai {@code application/octet-stream} bersama {@code nosniff}, sehingga tombol
 * Preview malah mengunduh berkasnya (preview-01okt, keluhan CAA pada Kaji Ulang Dokumen).
 *
 * <ul>
 *   <li>PDF, gambar (jpg/png/gif/webp/bmp), dan teks polos: disajikan langsung dengan tipe
 *       yang benar sehingga browser menampilkannya.</li>
 *   <li>Word / Excel / PowerPoint: dikonversi ke PDF dengan LibreOffice (headless) lalu
 *       disajikan sebagai PDF. Hasilnya disimpan di cache dan dipakai ulang selama berkas
 *       aslinya tidak berubah. Bila konversi gagal atau terlalu lama, pemanggil kembali ke
 *       perilaku lama (unduh).</li>
 *   <li>HTML dan jenis lain TIDAK pernah ditampilkan inline: HTML unggahan bisa memuat skrip.</li>
 * </ul>
 */
@Component
public class BlimsPreviewKonversi {

    private static final Logger log = LoggerFactory.getLogger(BlimsPreviewKonversi.class);

    private static final Set<String> KANTOR = new HashSet<>(Arrays.asList(
            "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "rtf"));

    @Value("${blims.preview.soffice:soffice}")
    private String soffice;

    @Value("${blims.preview.timeout-detik:90}")
    private int timeoutDetik;

    private final Path cache = Paths.get(System.getProperty("user.home"), "labcore", "cache", "preview");

    private static String ekstensi(String nama) {
        String n = nama == null ? "" : nama.toLowerCase(Locale.ROOT);
        int i = n.lastIndexOf('.');
        return i < 0 ? "" : n.substring(i + 1);
    }

    /** tipe konten yang aman ditampilkan browser apa adanya; null bila tidak ada */
    public static MediaType tipeLangsung(String namaBerkas) {
        switch (ekstensi(namaBerkas)) {
            case "pdf": return MediaType.APPLICATION_PDF;
            case "jpg":
            case "jpeg": return MediaType.IMAGE_JPEG;
            case "png": return MediaType.IMAGE_PNG;
            case "gif": return MediaType.IMAGE_GIF;
            case "webp": return MediaType.parseMediaType("image/webp");
            case "bmp": return MediaType.parseMediaType("image/bmp");
            case "txt":
            case "csv": return MediaType.parseMediaType("text/plain; charset=UTF-8");
            default: return null;
        }
    }

    /** berkas kantor yang bisa dijadikan PDF untuk pratinjau */
    public static boolean bisaDikonversi(String namaBerkas) {
        return KANTOR.contains(ekstensi(namaBerkas));
    }

    /**
     * Mengonversi berkas kantor ke PDF (dengan cache). Satu konversi pada satu waktu:
     * profil LibreOffice tidak boleh dipakai dua proses sekaligus.
     *
     * @return jalur PDF, atau null bila konversi gagal / melewati batas waktu
     */
    public synchronized Path kePdf(Path sumber) {
        try {
            Files.createDirectories(this.cache);
            String dasar = sumber.getFileName().toString();
            Path hasil = this.cache.resolve(dasar + "-" + sumber.toFile().lastModified() + ".pdf");
            if (Files.exists(hasil) && Files.size(hasil) > 0) return hasil;

            Path kerja = Files.createTempDirectory(this.cache, "konversi-");
            try {
                ProcessBuilder pb = new ProcessBuilder(this.soffice, "--headless", "--norestore", "--nolockcheck",
                        "-env:UserInstallation=file:///tmp/blims-lo-profile",
                        "--convert-to", "pdf", "--outdir", kerja.toString(), sumber.toString());
                pb.redirectErrorStream(true);
                pb.redirectOutput(ProcessBuilder.Redirect.to(new java.io.File("/dev/null")));   /* Java 8: tanpa Redirect.DISCARD */
                Process pr = pb.start();
                if (!pr.waitFor(this.timeoutDetik, TimeUnit.SECONDS)) {
                    pr.destroyForcibly();
                    log.warn("[preview] konversi {} melewati {} detik, dibatalkan", dasar, this.timeoutDetik);
                    return null;
                }
                Path keluar = null;
                try (Stream<Path> s = Files.list(kerja)) {
                    for (Path p : (Iterable<Path>) s::iterator) {
                        if (p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".pdf")) { keluar = p; break; }
                    }
                }
                if (keluar == null || Files.size(keluar) == 0) {
                    log.warn("[preview] konversi {} tidak menghasilkan PDF", dasar);
                    return null;
                }
                Files.move(keluar, hasil, StandardCopyOption.REPLACE_EXISTING);
                return hasil;
            } finally {
                try (Stream<Path> s = Files.list(kerja)) {
                    for (Path p : (Iterable<Path>) s::iterator) Files.deleteIfExists(p);
                }
                Files.deleteIfExists(kerja);
            }
        } catch (IOException e) {
            log.warn("[preview] konversi {} gagal: {}", sumber.getFileName(), e.toString());
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }
}
