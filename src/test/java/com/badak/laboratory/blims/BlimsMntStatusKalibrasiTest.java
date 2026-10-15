package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;

/**
 * 15-10 (permintaan Lab): status kalibrasi per alat = Calibration Valid /
 * Due for Calibration / Calibration Overdue / Not in Service, selalu dengan
 * jumlah hari; tanggal bertahun salah ketik (0024) = "Tanggal tidak valid".
 */
class BlimsMntStatusKalibrasiTest {

    private static Map<String, Object> kal(int hari) {
        return BlimsMntController.tempo(LocalDate.now().plusDays(hari).toString(), "kalibrasi");
    }

    @Test
    void empatStatusDenganHari() {
        assertEquals("Calibration Valid · 120 hari lagi", kal(120).get("label"));
        assertEquals("aman", kal(120).get("kelas"));
        assertEquals("Due for Calibration · 30 hari lagi", kal(30).get("label"));
        assertEquals("Due for Calibration · 5 hari lagi", kal(5).get("label"));
        assertEquals("Calibration Overdue · 14 hari", kal(-14).get("label"));
        assertEquals("over", kal(-14).get("kelas"));

        Map<String, Object> nis = BlimsMntController.statusKalibrasi(kal(120), "Out of Service");
        assertEquals("nis", nis.get("kelas"));
        assertTrue(String.valueOf(nis.get("label")).startsWith("Not in Service"));
        /* status lama berbahasa Indonesia ikut dipetakan */
        assertEquals("aman", BlimsMntController.statusKalibrasi(kal(120), "Aktif").get("kelas"));
    }

    @Test
    void tahunSalahKetikTidakJadiRibuanHari() {
        Map<String, Object> t = BlimsMntController.tempo("0024-09-29", "kalibrasi");
        assertEquals("invalid", t.get("kelas"));
        assertEquals("Tanggal tidak valid", t.get("label"));
        assertNull(t.get("sisa"));
        assertTrue(BlimsMntController.tanggalSalah("0018-09-29"));
        assertTrue(!BlimsMntController.tanggalSalah("2026-09-29"));
        assertTrue(!BlimsMntController.tanggalSalah(""));
    }

    @Test
    void pmTetapLabelLama() {
        Map<String, Object> t = BlimsMntController.tempo(LocalDate.now().minusDays(3).toString(), "pm");
        assertEquals("Terlewat 3 hari", t.get("label"));
    }
}
