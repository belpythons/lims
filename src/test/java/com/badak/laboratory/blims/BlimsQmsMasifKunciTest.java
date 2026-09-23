package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Kunci ganda seeder masif QMS: properti menyala DAN basis datanya H2.
 *
 * <p>Diuji lewat refleksi karena kedua nilainya disuntik {@code @Value} dan
 * seluruh seeder memanggil satu gerbang yang sama
 * ({@code BlimsQmsMasifKit.bolehJalan}). Uji ini menggantikan pembuktian
 * manual "jalankan tanpa profil h2 lalu lihat pesan DILEWATI" yang hanya bisa
 * dilakukan kalau ada instans Oracle - di laptop pengembang biasanya tidak
 * ada, sehingga pemeriksaannya diam-diam terlewat.
 *
 * <p>Yang dijaga: berkas properti yang ikut tersalin ke mesin produksi tidak
 * boleh membuat satu baris pun tertulis ke Oracle.
 */
class BlimsQmsMasifKunciTest {

    private static BlimsQmsMasifKit kit(boolean aktif, String url) {
        BlimsQmsMasifKit k = new BlimsQmsMasifKit(null);
        set(k, "aktif", Boolean.valueOf(aktif));
        set(k, "urlBasisData", url);
        return k;
    }

    private static void set(Object target, String nama, Object nilai) {
        try {
            Field f = BlimsQmsMasifKit.class.getDeclaredField(nama);
            f.setAccessible(true);
            f.set(target, nilai);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("field " + nama + " hilang - gerbang seeder berubah?", e);
        }
    }

    @Test
    @DisplayName("Oracle ditolak walau propertinya menyala")
    void oracleDitolak() {
        assertFalse(kit(true, "jdbc:oracle:thin:@//localhost:1521/XE").bolehJalan("uji"));
        assertFalse(kit(true, "jdbc:postgresql://localhost:5432/lims").bolehJalan("uji"));
        assertFalse(kit(true, "jdbc:mysql://localhost:3306/lims").bolehJalan("uji"));
    }

    @Test
    @DisplayName("properti mati menolak walau basis datanya H2")
    void propertiMatiDitolak() {
        assertFalse(kit(false, "jdbc:h2:file:./data-lokal/blims_lokal").bolehJalan("uji"));
    }

    @Test
    @DisplayName("url kosong atau null ditolak")
    void urlTidakJelasDitolak() {
        assertFalse(kit(true, "").bolehJalan("uji"));
        assertFalse(kit(true, null).bolehJalan("uji"));
    }

    @Test
    @DisplayName("hanya H2 dengan properti menyala yang boleh jalan")
    void h2Diizinkan() {
        assertTrue(kit(true, "jdbc:h2:file:./data-lokal/blims_lokal").bolehJalan("uji"));
        assertTrue(kit(true, "jdbc:h2:mem:testdb").bolehJalan("uji"));
    }
}
