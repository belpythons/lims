package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;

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
 *
 * <p><b>Satuannya BITA, bukan karakter.</b> Kolomnya {@code VARCHAR2(4000)} di
 * Oracle, dan Oracle 11g menghitung batas itu dalam bita atas basis data
 * AL32UTF8. Setiap baris jejak memuat em-dash yang makan 3 bita, jadi menguji
 * dengan {@code String.length()} akan lolos di sini tapi gagal
 * {@code ORA-12899} di Oracle. Semua pemeriksaan di bawah memakai panjang
 * UTF-8.
 */
class BlimsCatatanSampleTest {

    /** Sama dengan {@code BlimsService.NOTES_MAKS_BITA}. */
    private static final int MAKS_BITA = 3900;

    /** Daya tampung kolomnya sendiri; pemangkasan harus berhenti jauh sebelum ini. */
    private static final int BATAS_KOLOM_ORACLE = 4000;

    private static final String PENANDA = "… (catatan lama dipangkas karena kolomnya penuh)";

    private static int bita(String s) {
        return s.getBytes(StandardCharsets.UTF_8).length;
    }

    /** Baris jejak impor GC sungguhan, lengkap dengan em-dash 3 bita-nya. */
    private static String jejakGc(int nomor) {
        return "2026-08-21T14:35:26.507 — IMPOR GC: rata-rata dari injeksi "
                + "1150 LCS 20260820 071912_2_3 Decimal.csv, "
                + "1151 LCS 20260820 071914_2_3 Decimal.csv"
                + " | Manual Mod. pada: 1150 LCS 20260820 071912_2_3 Decimal.csv"
                + " | oleh admin #" + nomor;
    }

    @Test
    void barisJejakMemangMultibita() {
        String satu = jejakGc(1);
        assertTrue(bita(satu) > satu.length(),
                "kalau ini gagal, em-dash-nya hilang dan uji lainnya jadi tidak berarti");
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
    void duaRatusImporBerturutTurutTidakPernahMelewatiBatasBita() {
        String notes = "";
        for (int i = 1; i <= 200; i++) {
            notes = BlimsService.rapikanCatatan(notes, jejakGc(i));
            assertTrue(bita(notes) <= MAKS_BITA,
                    "melewati batas di impor ke-" + i + " (" + bita(notes) + " bita)");
            assertTrue(bita(notes) <= BATAS_KOLOM_ORACLE,
                    "melewati daya tampung kolom Oracle di impor ke-" + i);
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

        assertTrue(bita(hasil) <= MAKS_BITA,
                "satu baris raksasa pun tidak boleh lolos melewati batas (" + bita(hasil) + " bita)");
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
        assertTrue(bita(hasil) <= MAKS_BITA, "panjang=" + bita(hasil) + " bita");
    }

    /**
     * Teks yang SETIAP karakternya multi-bita. Kalau pemangkasannya menghitung
     * karakter, hasilnya lolos di sini tapi tiga kali lipat batas di Oracle.
     */
    @Test
    void teksYangSeluruhnyaMultibitaTetapDipangkasPerBita() {
        StringBuilder emdash = new StringBuilder();
        for (int i = 0; i < 3000; i++) {
            emdash.append('—');
        }
        assertEquals(9000, bita(emdash.toString()), "prasyarat: 3000 em-dash = 9000 bita");

        String hasil = BlimsService.rapikanCatatan("", emdash.toString());

        assertTrue(bita(hasil) <= MAKS_BITA,
                "dipangkas per karakter, bukan per bita: " + bita(hasil) + " bita");
    }

    /** Pemotongan tidak boleh membelah rangkaian UTF-8 jadi karakter rusak. */
    @Test
    void pemotonganTidakMerusakKarakter() {
        StringBuilder emdash = new StringBuilder();
        for (int i = 0; i < 3000; i++) {
            emdash.append('—');
        }

        String hasil = BlimsService.rapikanCatatan("", emdash.toString());

        assertFalse(hasil.contains("�"), "ada karakter pengganti — berarti terpotong di tengah rangkaian");
        for (int i = 0; i < hasil.length(); i++) {
            assertEquals('—', hasil.charAt(i), "karakter ke-" + i + " berubah");
        }
    }

    /* =================================================================
       Jejak per parameter (raw_data_history, VARCHAR2(2000)) memakai batas
       sendiri yang jauh lebih sempit daripada catatan sample.

       Ini yang benar-benar terjadi sebelum diperbaiki: setiap penimpaan nilai
       menambah satu baris ke jejak, dan penghitungan ulang rata-rata GC
       memanggilnya setiap kali satu injeksi ditambah atau dikeluarkan.
       Sesudah cukup banyak kali, penyimpanan hasil gagal dengan
       "Value too long for column RAW_DATA_HISTORY" -- dan karena halaman 500
       platform ikut melempar galat sendiri, yang terlihat malah EL1007E soal
       _csrf. Result Entry sample itu mati permanen.
       ================================================================= */

    private static final int RIWAYAT_MAKS = 1900;

    @Test
    void jejakParameterTidakPernahMelewatiBatasKolomnya() {
        String jejak = "";
        for (int i = 0; i < 400; i++) {
            jejak = BlimsService.rapikanCatatan(jejak,
                    "0.0485 % (admin 2026-08-21T14:35:26.486)", RIWAYAT_MAKS);
            assertTrue(bita(jejak) <= RIWAYAT_MAKS,
                    "penimpaan ke-" + i + " sudah " + bita(jejak) + " bita");
        }
    }

    @Test
    void jejakParameterMempertahankanBarisTerbaru() {
        String jejak = "";
        for (int i = 0; i < 200; i++) {
            jejak = BlimsService.rapikanCatatan(jejak, "nilai-" + i, RIWAYAT_MAKS);
        }
        assertTrue(jejak.endsWith("nilai-199"), "baris terbaru harus selalu bertahan: " + jejak);
    }

    @Test
    void batasCatatanSampleDanJejakParameterTidakSalingMengikat() {
        StringBuilder panjang = new StringBuilder();
        for (int i = 0; i < 120; i++) {
            panjang.append("baris jejak nomor ").append(i).append('\n');
        }
        String isi = panjang.toString();

        String jejak = BlimsService.rapikanCatatan(isi, "terbaru", RIWAYAT_MAKS);
        String catatan = BlimsService.rapikanCatatan(isi, "terbaru");

        assertTrue(bita(jejak) <= RIWAYAT_MAKS, "jejak: " + bita(jejak));
        assertTrue(bita(catatan) <= MAKS_BITA, "catatan: " + bita(catatan));
        assertTrue(bita(catatan) > bita(jejak),
                "catatan sample punya ruang lebih luas: catatan=" + bita(catatan)
                        + " jejak=" + bita(jejak));
    }
}
