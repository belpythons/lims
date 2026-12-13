package com.lims.laboratory.lims;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Menjaga kosakata status temuan audit sesudah alur F (23 Sep 2026).
 *
 * <p>Kosakata client bertambah {@code Memenuhi}/{@code Tidak Memenuhi} di
 * samping {@code Closed} yang lama. Pemeriksaan lama berbunyi
 * {@code !"Closed".equals(c4)} dan tersebar di lima tempat - akibatnya temuan
 * yang sudah MEMENUHI tetap terhitung terbuka, auditnya tidak bisa ditutup,
 * dan KPI-nya menghitungnya sebagai pekerjaan tersisa. Uji ini mengunci
 * satu-satunya sumber kebenaran yang sekarang dipakai kelima tempat itu.
 */
class LimsQmsTemuanStatusTest {

    @Test
    @DisplayName("Closed dan Memenuhi sama-sama berarti selesai")
    void statusSelesai() {
        assertTrue(LimsQmsAuditController.temuanSelesai("Closed"));
        assertTrue(LimsQmsAuditController.temuanSelesai("Memenuhi"));
        assertTrue(LimsQmsAuditController.temuanSelesai(" closed "));
        assertTrue(LimsQmsAuditController.temuanSelesai("MEMENUHI"));
    }

    @Test
    @DisplayName("Tidak Memenuhi bukan selesai - vonisnya justru belum memadai")
    void tidakMemenuhiMasihTerbuka() {
        assertFalse(LimsQmsAuditController.temuanSelesai("Tidak Memenuhi"));
        assertFalse(LimsQmsAuditController.temuanSelesai("tidak memenuhi"));
    }

    @Test
    @DisplayName("Open, In Progress, kosong, dan null masih terbuka")
    void statusTerbuka() {
        assertFalse(LimsQmsAuditController.temuanSelesai("Open"));
        assertFalse(LimsQmsAuditController.temuanSelesai("In Progress"));
        assertFalse(LimsQmsAuditController.temuanSelesai(""));
        assertFalse(LimsQmsAuditController.temuanSelesai(null));
    }

    @Test
    @DisplayName("audit internal dan eksternal memakai aturan yang sama persis")
    void duaControllerSepakat() {
        String[] semua = {"Closed", "Memenuhi", "Tidak Memenuhi", "Open", "In Progress", "", null};
        for (String s : semua) {
            if (LimsQmsAuditController.temuanSelesai(s) != LimsQmsExtAuditController.temuanSelesai(s)) {
                throw new AssertionError("aturan berbeda untuk status: " + s);
            }
        }
    }
}
