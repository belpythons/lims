package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Mesin hitung Survei Kepuasan Pelanggan.
 *
 * <p>Yang dijaga di sini adalah tiga hal yang kalau salah menghasilkan angka
 * yang terlihat masuk akal tetapi keliru: pemetaan skala Likert, pengaruh
 * pengecualian responden pencilan, dan normalisasi nama departemen yang di data
 * sungguhan berupa teks bebas berantakan.
 */
class BlimsQmsCsatTest {

    /* ------------------------------------------------------------ Likert */

    @Test
    @DisplayName("kesepuluh label Likert terpetakan; label asing jadi 0")
    void pemetaanLikert() {
        assertEquals(5, BlimsQmsCsat.nilai("Sangat Setuju"));
        assertEquals(4, BlimsQmsCsat.nilai("Setuju"));
        assertEquals(3, BlimsQmsCsat.nilai("Cukup Setuju"));
        assertEquals(2, BlimsQmsCsat.nilai("Tidak Setuju"));
        assertEquals(1, BlimsQmsCsat.nilai("Sangat Tidak Setuju"));
        assertEquals(5, BlimsQmsCsat.nilai("Sangat Sesuai"));
        assertEquals(4, BlimsQmsCsat.nilai("Sesuai"));
        assertEquals(3, BlimsQmsCsat.nilai("Cukup Sesuai"));
        assertEquals(2, BlimsQmsCsat.nilai("Tidak Sesuai"));
        assertEquals(1, BlimsQmsCsat.nilai("Sangat Tidak Sesuai"));

        /* huruf besar-kecil dan spasi berlebih tidak boleh mengubah hasil */
        assertEquals(5, BlimsQmsCsat.nilai("  sangat setuju  "));
        /* label asing TIDAK ditebak jadi angka - dilaporkan sebagai tak dikenal */
        assertEquals(0, BlimsQmsCsat.nilai("Netral"));
        assertEquals(0, BlimsQmsCsat.nilai(""));
        assertEquals(0, BlimsQmsCsat.nilai(null));
    }

    @Test
    @DisplayName("legenda PDF terbalik TIDAK dipakai: Sangat Setuju tetap yang tertinggi")
    void legendaTerbalikTidakDipakai() {
        /* Laporan resmi 2025 halaman 2 mencetak "1: Sangat Setuju ... 5: Sangat
           Kurang Setuju", padahal skor akhirnya 4,51 dan disebut Excellent.
           Legenda itu salah tulis; kalau suatu saat ada yang "membetulkan" kode
           mengikuti legenda tersebut, uji ini yang gagal lebih dulu. */
        assertTrue(BlimsQmsCsat.nilai("Sangat Setuju") > BlimsQmsCsat.nilai("Sangat Tidak Setuju"));
    }

    /* ------------------------------------------------------------ vektor */

    @Test
    @DisplayName("vektor jawaban bolak-balik tanpa kehilangan isi")
    void vektorBolakBalik() {
        int[] v = {5, 4, 3, 2, 1, 0, 5};
        String s = BlimsQmsCsat.vektor(v);
        assertEquals("5432105", s);
        assertTrue(Arrays.equals(v, BlimsQmsCsat.vektor(s)));
    }

    @Test
    @DisplayName("jawaban kosong (0) tidak ikut menurunkan rata-rata")
    void jawabanKosongDiabaikan() {
        int[] v = {5, 0, 5};
        List<Integer> idx = Arrays.asList(Integer.valueOf(0), Integer.valueOf(1), Integer.valueOf(2));
        assertEquals(5.0d, BlimsQmsCsat.rerata(v, idx), 0.0001d,
                "0 berarti tidak dijawab, bukan nilai nol");
    }

    /* ------------------------------------------ pengaruh responden pencilan */

    @Test
    @DisplayName("mengecualikan satu responden pencilan menaikkan indeks secara nyata")
    void pengecualianPencilanMenaikkanIndeks() {
        /* Meniru keadaan data client 2025: mayoritas menjawab tinggi, tepat satu
           responden salah membaca arah skala dan menjawab semuanya terendah. */
        List<int[]> semua = new ArrayList<int[]>();
        for (int i = 0; i < 58; i++) {
            semua.add(new int[]{5, 4, 5, 4, 5});
        }
        int[] pencilan = {1, 1, 1, 1, 1};
        semua.add(pencilan);

        double denganPencilan = rerataSemua(semua);
        List<int[]> tanpa = new ArrayList<int[]>(semua);
        tanpa.remove(pencilan);
        double tanpaPencilan = rerataSemua(tanpa);

        assertTrue(tanpaPencilan > denganPencilan,
                "indeks tanpa pencilan harus lebih tinggi");
        assertEquals(4.6d, tanpaPencilan, 0.0001d);
        assertTrue(denganPencilan < 4.6d, "pencilan memang menekan indeks ke bawah");
    }

    private static double rerataSemua(List<int[]> resp) {
        int jml = 0;
        int n = 0;
        for (int[] v : resp) {
            for (int i = 0; i < v.length; i++) {
                if (v[i] > 0) {
                    jml += v[i];
                    n++;
                }
            }
        }
        return n == 0 ? 0.0d : (double) jml / n;
    }

    /* ------------------------------------------------- normalisasi dept */

    @Test
    @DisplayName("string departemen paling berantakan dari data client terpetakan benar")
    void normalisasiDepartemen() {
        List<BlimsMasterItem> rules = new ArrayList<BlimsMasterItem>();
        for (String[] r : BlimsQmsCsat.DEPT_DEFAULT) {
            rules.add(BlimsMasterItem.builder()
                    .module("QMS_CSDEPT").code(r[1]).name(r[2])
                    .orderNo(Integer.valueOf(Integer.parseInt(r[0]))).build());
        }

        /* {isian mentah, kelompok yang diharapkan} - diambil dari ekspor nyata 2025 */
        String[][] kasus = {
            {"Operation/Trains",                      "Operation"},
            {"Operations / Utilities",                "Operation"},
            {"OPR/UTL",                               "Operation"},
            {"Opeation",                              "Operation"},
            {"operation",                             "Operation"},
            {"Trains",                                "Operation"},
            {"Operation /utl",                        "Operation"},
            {"Maint. / ELINS",                        "Maintenance"},
            {"maintenance / elins",                   "Maintenance"},
            {"Maintenance/MP&TA",                     "Maintenance"},
            {"Technical / PE&EC",                     "Technical"},
            {"TECHNICAL/PSE",                         "Technical"},
            {"Technology",                            "Sustainability"},
            {"Sustainability",                        "Sustainability"},
            {"Supply chain/warehouse",                "Supply Chain"},
            {"Warehouse / Supply Chain",              "Supply Chain"},
            {"supplychain/warehouse",                 "Supply Chain"},
            {"Surveyor",                              "Surveyor"},
            {"EMT / Fieldwork ",                      "EMT"},
        };
        for (String[] k : kasus) {
            assertEquals(k[1], BlimsQmsCsat.normalizeDept(k[0], rules),
                    "isian '" + k[0] + "' seharusnya masuk kelompok " + k[1]);
        }
    }

    @Test
    @DisplayName("departemen tak dikenal jatuh ke Lainnya, tidak dibuang diam-diam")
    void departemenTakDikenalTidakHilang() {
        List<BlimsMasterItem> rules = new ArrayList<BlimsMasterItem>();
        for (String[] r : BlimsQmsCsat.DEPT_DEFAULT) {
            rules.add(BlimsMasterItem.builder()
                    .module("QMS_CSDEPT").code(r[1]).name(r[2])
                    .orderNo(Integer.valueOf(Integer.parseInt(r[0]))).build());
        }
        assertEquals(BlimsQmsCsat.DEPT_LAINNYA, BlimsQmsCsat.normalizeDept("Legal Counsel", rules));
        assertEquals(BlimsQmsCsat.DEPT_LAINNYA, BlimsQmsCsat.normalizeDept("", rules));
    }

    /* ------------------------------------------------------------ kategori */

    @Test
    @DisplayName("ambang kategori mutu")
    void kategoriMutu() {
        assertEquals("Excellent", BlimsQmsCsat.kategori(4.51d));
        assertEquals("Excellent", BlimsQmsCsat.kategori(4.20d));
        assertEquals("Good", BlimsQmsCsat.kategori(4.19d));
        assertEquals("Fair", BlimsQmsCsat.kategori(3.0d));
        assertEquals("Poor", BlimsQmsCsat.kategori(2.0d));
    }
}
