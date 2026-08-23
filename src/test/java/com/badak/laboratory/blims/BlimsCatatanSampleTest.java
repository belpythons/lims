package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Uji pemangkasan catatan sample. Murni fungsi, tanpa Spring dan tanpa basis
 * data, jadi ikut jalan setiap build.
 *
 * <p>Yang dijaga di sini adalah bug yang pernah sungguh terjadi: kolom
 * {@code blims_sample.notes} penuh, lalu SETIAP penekanan tombol Terapkan di
 * impor GC membalas halaman 500 dan hasil ujinya tidak jadi tersimpan. Bug itu
 * tidak muncul waktu fiturnya dicoba sekali dua kali — baru muncul sesudah
 * sample yang sama dipakai belasan kali, persis pola pemakaian analis. Karena
 * itu ujinya menirukan pemakaian panjang, bukan satu dua panggilan.
 */
class BlimsCatatanSampleTest {

    /** Batas yang sama dengan {@code BlimsService.NOTES_MAKS} dan lebar kolomnya. */
    private static final int MAKS = 8000;

    private static final String PENANDA = "… (catatan lama dipangkas karena kolomnya penuh)";

    /** Baris jejak impor GC sungguhan, dengan nama berkas panjang keluaran alat. */
    private static String jejakGc(int nomor) {
        return "2026-08-21T14:35:26.507 — IMPOR GC: rata-rata dari injeksi "
                + "1150 LCS 20260820 071912_2_3 Decimal.csv, "
                + "1151 LCS 20260820 071914_2_3 Decimal.csv"
                + " | Manual Mod. pada: 1150 LCS 20260820 071912_2_3 Decimal.csv"
                + " | oleh admin #" + nomor;
    }

    @Test
    void catatanPendekTidakDisentuh() {
        String satu = BlimsService.rapikanCatatan(null, "2026-08-21 — catatan pertama");
        String dua = BlimsService.rapikanCatatan(satu, "2026-08-21 — catatan kedua");

        assertEquals("2026-08-21 — catatan pertama", satu, "notes null diperlakukan sebagai kosong");
        assertEquals(2, dua.split("\n").length, "dua baris tetap utuh");
        assertFalse(dua.contains(PENANDA), "belum penuh, jadi belum boleh ada penanda pemangkasan");
    }

    @Test
    void duaRatusImporBerturutTurutTidakPernahMelewatiBatas() {
        String notes = "";
        for (int i = 1; i <= 200; i++) {
            notes = BlimsService.rapikanCatatan(notes, jejakGc(i));
            assertTrue(notes.length() <= MAKS,
                    "melewati batas di impor ke-" + i + " (" + notes.length() + " karakter)");
        }
        assertTrue(notes.endsWith("#200"), "baris terbaru harus tetap ada di paling bawah");
    }

    @Test
    void penandaPemangkasanMunculTepatSekaliDanTidakMenumpuk() {
        String notes = "";
        for (int i = 1; i <= 200; i++) {
            notes = BlimsService.rapikanCatatan(notes, jejakGc(i));
        }

        int penanda = 0;
        for (String b : notes.split("\n", -1)) {
            if (b.startsWith("…")) {
                penanda++;
            }
        }
        assertEquals(1, penanda, "penanda dari pemangkasan sebelumnya harus dibuang, bukan menumpuk");
        assertTrue(notes.startsWith(PENANDA), "pemangkasan harus diakui di baris pertama");
    }

    @Test
    void satuBarisYangLebihPanjangDariBatasIkutDipotong() {
        StringBuilder raksasa = new StringBuilder();
        for (int i = 0; i < 500; i++) {
            raksasa.append("panjangsekali");
        }

        String hasil = BlimsService.rapikanCatatan("", raksasa.toString());

        assertTrue(hasil.length() <= MAKS,
                "satu baris raksasa pun tidak boleh lolos melewati batas (" + hasil.length() + ")");
    }

    @Test
    void barisTerbaruBertahanWalauSendirian() {
        StringBuilder raksasa = new StringBuilder();
        for (int i = 0; i < 700; i++) {
            raksasa.append("catatanlama");
        }

        String hasil = BlimsService.rapikanCatatan(raksasa.toString(), jejakGc(1));

        assertTrue(hasil.endsWith("#1"),
                "baris yang barusan terjadi justru yang paling dibutuhkan waktu menelusuri masalah");
        assertTrue(hasil.length() <= MAKS, "panjang=" + hasil.length());
    }
}
