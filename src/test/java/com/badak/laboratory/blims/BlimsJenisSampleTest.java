package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pembagian Routine / Non-Routine.
 *
 * <p>Client 26 Agu 2026: <i>"saya ingin itu di bedakan tabel non-routine dan
 * routine, agar saya bisa tau dengan mudah"</i>.
 *
 * <p>"Rutin" BUKAN kolom di basis data: ia dibaca dari jatah nomor RLS-nya -
 * 1..5000 non-rutin, 5001 ke atas rutin (lihat {@code BlimsService.nextRlsNumber}).
 * Karena itu aturannya diuji di sini, bukan lewat layar: kalau pembacaan nomor
 * ini meleset, SELURUH lencana dan SELURUH penyaring di delapan layar ikut
 * salah sekaligus, dan salahnya tidak kelihatan - barisnya tetap tampil, cuma
 * di kelompok yang keliru.
 *
 * <p>Uji ini murni logika: tidak ada Spring, tidak ada basis data, jadi ia ikut
 * berjalan di setiap {@code mvn test} tanpa syarat apa pun.
 */
class BlimsJenisSampleTest {

    private static BlimsSample sample(String kode, String batch) {
        BlimsSample s = new BlimsSample();
        s.setSampleCode(kode);
        s.setBatchCode(batch);
        return s;
    }

    /* ============================================================
       isRutin() - pembacaan nomor RLS
       ============================================================ */

    @Test
    @DisplayName("5001 ke atas rutin, 5000 ke bawah non-rutin")
    void batasJatahNomor() {
        assertFalse(sample("A", "RLS-2026-0001").isRutin(), "1 harus non-rutin");
        assertFalse(sample("A", "RLS-2026-4999").isRutin(), "4999 harus non-rutin");
        /* 5000 adalah nomor TERAKHIR jatah non-rutin, bukan yang pertama jatah
           rutin. Batas yang meleset satu di sini membuat tepat satu sample per
           tahun masuk kelompok yang salah -- jenis kesalahan yang paling lama
           tidak ketahuan. */
        assertFalse(sample("A", "RLS-2026-5000").isRutin(), "5000 masih non-rutin");
        assertTrue(sample("A", "RLS-2026-5001").isRutin(), "5001 sudah rutin");
        assertTrue(sample("A", "RLS-2026-99999").isRutin(), "99999 rutin");
    }

    @Test
    @DisplayName("batch yang tidak bisa dibaca dianggap non-rutin, bukan melempar")
    void batchAneh() {
        /* Sample lama dari sebelum seri RLS dipakai, dan sample yang belum punya
           batch sama sekali, tetap harus tampil di layar. Melempar exception di
           sini berarti SATU baris aneh mematikan seluruh halaman. */
        assertFalse(sample("A", null).isRutin(), "batch null");
        assertFalse(sample("A", "").isRutin(), "batch kosong");
        assertFalse(sample("A", "RLS-2026-").isRutin(), "tanpa nomor");
        assertFalse(sample("A", "RLS-2026-ABC").isRutin(), "nomor bukan angka");
        assertFalse(sample("A", "2607-0044").isRutin(), "format lama tanpa RLS");
        assertFalse(sample("A", "RLS").isRutin(), "tanpa tanda hubung");
    }

    @Test
    @DisplayName("spasi di sekitar nomor tidak membuatnya salah baca")
    void spasiDiNomor() {
        assertTrue(sample("A", "RLS-2026- 5001 ").isRutin());
        assertFalse(sample("A", "RLS-2026- 12 ").isRutin());
    }

    /* ============================================================
       jenisDipakai() - nilai penyaring
       ============================================================ */

    @Test
    @DisplayName("nilai penyaring yang tidak dikenal jatuh ke \"semua\"")
    void nilaiPenyaring() {
        assertEquals("semua", BlimsController.jenisDipakai(null));
        assertEquals("semua", BlimsController.jenisDipakai(""));
        assertEquals("semua", BlimsController.jenisDipakai("semua"));
        /* Alamat yang diketik tangan atau tautan lama tidak boleh menghasilkan
           daftar kosong tanpa sebab; yang tidak dikenal berarti "jangan saring". */
        assertEquals("semua", BlimsController.jenisDipakai("routine"));
        assertEquals("semua", BlimsController.jenisDipakai("xyz"));
        assertEquals("rutin", BlimsController.jenisDipakai("rutin"));
        assertEquals("rutin", BlimsController.jenisDipakai("  RUTIN  "));
        assertEquals("non", BlimsController.jenisDipakai("Non"));
    }

    /* ============================================================
       saringJenis() - penyaringnya sendiri
       ============================================================ */

    private static List<BlimsSample> contoh() {
        return new ArrayList<>(Arrays.asList(
                sample("UJI-NON-1", "RLS-2026-0007"),
                sample("UJI-RUT-1", "RLS-2026-5001"),
                sample("UJI-NON-2", "RLS-2026-5000"),
                sample("UJI-RUT-2", "RLS-2026-6120"),
                sample("UJI-LAMA",  null)));
    }

    private static List<String> kode(List<BlimsSample> daftar) {
        List<String> k = new ArrayList<>();
        for (BlimsSample s : daftar) {
            k.add(s.getSampleCode());
        }
        return k;
    }

    @Test
    @DisplayName("rutin dan non-rutin memilih baris yang benar")
    void menyaring() {
        assertEquals(Arrays.asList("UJI-RUT-1", "UJI-RUT-2"),
                kode(BlimsController.saringJenis(contoh(), "rutin")));
        /* Sample tanpa batch ikut ke NON-rutin, bukan hilang dari kedua-duanya:
           baris yang tidak muncul di "Routine" maupun "Non-Routine" berarti ada
           sample yang tidak bisa ditemukan lewat penyaring mana pun. */
        assertEquals(Arrays.asList("UJI-NON-1", "UJI-NON-2", "UJI-LAMA"),
                kode(BlimsController.saringJenis(contoh(), "non")));
    }

    @Test
    @DisplayName("rutin + non-rutin = seluruh daftar, tidak ada yang tercecer")
    void tidakAdaYangHilang() {
        List<BlimsSample> semua = contoh();
        int rutin = BlimsController.saringJenis(contoh(), "rutin").size();
        int non = BlimsController.saringJenis(contoh(), "non").size();
        assertEquals(semua.size(), rutin + non,
                "setiap sample harus masuk tepat satu kelompok");
    }

    @Test
    @DisplayName("\"semua\" tidak membuang apa pun, tapi mengelompokkan rutin dulu")
    void semuaTidakMenyaring() {
        /* Sampai 26 Agu malam uji ini menuntut assertSame -- daftar yang SAMA
           PERSIS dikembalikan. Lalu client minta rutin dan non-rutin DIPISAH,
           bukan cuma bisa disaring, dan pemisahan itu paling dibutuhkan justru
           saat keduanya muncul bersama. Jadi "semua" sekarang mengembalikan
           daftar yang sudah dikelompokkan: daftar baru, bukan daftar yang sama.

           Yang dijaga sekarang lebih tepat daripada identitas objeknya. */
        for (String jenis : new String[]{"semua", null, "tidak-dikenal"}) {
            List<BlimsSample> asli = contoh();
            List<BlimsSample> hasil = BlimsController.saringJenis(asli, jenis);

            assertEquals(asli.size(), hasil.size(), "tidak ada yang hilang: " + jenis);
            assertTrue(hasil.containsAll(asli), "isinya sama persis: " + jenis);

            /* Rutin harus mendahului seluruh non-rutin, tanpa terselang. */
            boolean sudahNon = false;
            for (BlimsSample s : hasil) {
                if (!s.isRutin()) {
                    sudahNon = true;
                } else {
                    assertFalse(sudahNon, "rutin muncul sesudah non-rutin: " + jenis);
                }
            }
        }
    }

    @Test
    @DisplayName("mengelompokkan tidak mengubah daftar asalnya")
    void mengelompokkanTidakMerusakAsal() {
        /* Daftar ini datang langsung dari query dan di beberapa layar dipakai
           lagi sesudahnya untuk menghitung ringkasan. Mengurutkan di tempat akan
           mengubah angka-angka itu diam-diam. */
        List<BlimsSample> asli = contoh();
        List<String> sebelum = kode(asli);
        BlimsController.saringJenis(asli, "semua");
        assertEquals(sebelum, kode(asli));
    }

    @Test
    @DisplayName("daftar berisi satu baris atau kosong tidak dijamah")
    void terlaluPendekUntukDikelompokkan() {
        List<BlimsSample> satu = new ArrayList<>();
        satu.add(sample("UJI-1", "RLS-2026-9"));
        assertSame(satu, BlimsController.urutRutinDulu(satu));
        assertEquals(null, BlimsController.urutRutinDulu(null));
    }

    @Test
    @DisplayName("daftar kosong dan null tidak membuatnya jatuh")
    void daftarKosong() {
        assertTrue(BlimsController.saringJenis(Collections.<BlimsSample>emptyList(), "rutin").isEmpty());
        assertEquals(null, BlimsController.saringJenis(null, "rutin"));
    }

    @Test
    @DisplayName("daftar asal tidak ikut berubah waktu disaring")
    void tidakMengubahAsalnya() {
        /* Daftar yang dikirim ke penyaring ini datang langsung dari query dan
           di beberapa layar dipakai lagi sesudahnya (mis. menghitung ringkasan).
           Menyaring di tempat akan mengubah angka-angka itu diam-diam. */
        List<BlimsSample> asli = contoh();
        int sebelum = asli.size();
        BlimsController.saringJenis(asli, "rutin");
        assertEquals(sebelum, asli.size());
    }
}
