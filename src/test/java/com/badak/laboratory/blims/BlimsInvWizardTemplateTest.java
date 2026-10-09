package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

/**
 * Wizard Return dan Stock Out: bila nomor pekerja tidak ada di data pegawai, nama diketik
 * manual dan tombol Lanjut HARUS ikut membacanya. Sebelumnya tombol itu hanya memeriksa
 * ulang nomornya, sehingga hanya tombol Enter yang bisa melanjutkan.
 */
class BlimsInvWizardTemplateTest {

    private static final Path TPL = Paths.get("src/main/resources/templates/blims");

    private static String baca(String nama) throws IOException {
        return new String(Files.readAllBytes(TPL.resolve(nama)), StandardCharsets.UTF_8);
    }

    private static void periksa(String nama) throws IOException {
        String html = baca(nama);
        assertTrue(html.contains("var manualNo = null;"), nama + ": nomor yang diisi manual harus dilacak");
        assertTrue(html.contains("manualNo === no"), nama + ": Lanjut harus membaca nama manual untuk nomor yang sama");
        assertTrue(html.contains("who.querySelector('input')"), nama + ": nama yang diketik dibaca dari kolomnya");
        assertTrue(html.contains("noEl.addEventListener('input'"),
                nama + ": mengganti nomor harus memeriksa ulang, bukan memakai nama lama");
        /* urutan: pembacaan nama manual terjadi SEBELUM pemeriksaan ulang ke server */
        assertTrue(html.indexOf("manualNo === no") < html.indexOf("fetch(URL_NAMA"),
                nama + ": nama manual dibaca sebelum fetch");
    }

    @Test
    void returnLanjutMembacaNamaManual() throws IOException {
        periksa("inv-return.html");
    }

    @Test
    void stockOutLanjutMembacaNamaManual() throws IOException {
        periksa("inv-stock-out.html");
    }

    @Test
    void stockInPunyaJendelaMiniPilihBahan() throws IOException {
        String html = baca("inv-stock-in.html");
        assertTrue(html.contains("onclick=\"siPilih(true)\""), "tombol Cari membuka jendela pilih bahan");
        assertTrue(html.contains("id=\"pbBg\""), "jendela mini ada");
        assertTrue(html.contains("berdasarkan kode atau nama"), "pencarian by kode atau nama");
        assertFalse(html.contains("<datalist id=\"dlItem\">"), "daftar bawaan browser diganti jendela mini");
        assertTrue(html.contains("name=\"kode\" id=\"siKode\" required"), "isian kode tetap bisa diketik / dipindai");
    }

    @Test
    void stockInPunyaVolumeAngkaDanSatuan() throws IOException {
        String html = baca("inv-stock-in.html");
        assertTrue(html.contains("name=\"volume\"") && html.contains("name=\"volSatuan\""), "volume + satuan ada");
        String detail = baca("inv-item-detail.html");
        assertTrue(detail.contains("<th>Volume</th>"), "volume tampil di daftar batch");
    }
}
