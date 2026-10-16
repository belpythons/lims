package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Revisi Lab 16-10: Routine Result, Trending Data, View Report rutin/non-rutin. */
class BlimsRoutineResultTest {

    @Test
    void jenisDariSampleType() {
        assertEquals("water", BlimsRoutineResultController.jenisSample("Water"));
        assertEquals("water", BlimsRoutineResultController.jenisSample("Air Bersih"));
        assertEquals("gas", BlimsRoutineResultController.jenisSample("Gas"));
        assertEquals("shipment", BlimsRoutineResultController.jenisSample("LNG Shipment"));
        assertEquals("amine", BlimsRoutineResultController.jenisSample("Amine"));
        assertEquals("lube-oil", BlimsRoutineResultController.jenisSample("Lube Oil"));
        assertEquals("condensate", BlimsRoutineResultController.jenisSample("Condensate"));
        assertNull(BlimsRoutineResultController.jenisSample("Udara dan Emisi"));
        assertNull(BlimsRoutineResultController.jenisSample(null));
        /* "air" harus kata utuh, bukan bagian kata lain */
        assertNull(BlimsRoutineResultController.jenisSample("Repair Kit"));
    }

    @Test
    void shiftDariJamSampling() {
        LocalDate d = LocalDate.of(2026, 10, 15);
        assertArrayEquals(new Object[]{d, 1}, BlimsRoutineResultController.shiftDari(d, "07:30"));
        assertArrayEquals(new Object[]{d, 2}, BlimsRoutineResultController.shiftDari(d, "15:30"));
        assertArrayEquals(new Object[]{d, 3}, BlimsRoutineResultController.shiftDari(d, "23:30"));
        /* jam 00-07 = shift 3 milik tanggal sebelumnya */
        assertArrayEquals(new Object[]{d.minusDays(1), 3}, BlimsRoutineResultController.shiftDari(d, "02:00"));
        assertArrayEquals(new Object[]{d, 1}, BlimsRoutineResultController.shiftDari(d, null));
        assertArrayEquals(new Object[]{d, 1}, BlimsRoutineResultController.shiftDari(d, "7:45"));
    }

    @Test
    void menuOverviewPunyaRoutineResult() {
        boolean ada = false;
        for (BlimsQmsController.Cat c : BlimsController.navMenu()) {
            for (String[] it : c.items) if ("rr-water".equals(it[0])) ada = true;
        }
        assertTrue(ada, "Overview > Routine Result > Water ada di menu");
        assertEquals("overview", BlimsController.activeCategoryFor("rr-lube-oil"));
    }

    @Test
    void templateTanpaJebakanInlineThymeleaf() throws IOException {
        for (String n : new String[]{"trending.html", "routine-result.html", "report.html"}) {
            String html = new String(Files.readAllBytes(Paths.get("src/main/resources/templates/blims", n)), StandardCharsets.UTF_8);
            String tanpaKomentarInline = html.replaceAll("/\\*\\[\\[.*?\\]\\]\\*/", "");
            assertFalse(tanpaKomentarInline.contains("[["), n + ": '[[' dibaca Thymeleaf sebagai inline");
            assertFalse(tanpaKomentarInline.contains("[("), n + ": '[(' dibaca Thymeleaf sebagai inline");
        }
    }

    @Test
    void reportMengikutiTemplateLab() throws IOException {
        String html = new String(Files.readAllBytes(Paths.get("src/main/resources/templates/blims/report.html")), StandardCharsets.UTF_8);
        assertTrue(html.contains("'SUMMARY OF REPORT'") && html.contains("'LAPORAN HASIL UJI'"), "judul rutin / non-rutin");
        assertTrue(html.contains("NON ROUTINE"), "label NON ROUTINE untuk non-rutin");
        assertTrue(html.contains("Halaman 1 dari 1"));
    }
}
