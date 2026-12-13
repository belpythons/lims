package com.lims.laboratory.lims;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

/** Spesifikasi per sample point (13 Okt 2026): titik menimpa TEST, kosong = TEST. */
class LimsSpecTitikTest {

    private static LimsMasterItem test(String kode, Double min, Double max) {
        return LimsMasterItem.builder().id(1L).module("TEST").code(kode).name("pH").c4("-")
                .num1(min).num2(max).build();
    }

    private static LimsMasterItem spec(String titik, String kode, Double min, Double max, String tat) {
        return LimsMasterItem.builder().module(LimsSpecTitik.MOD).code(titik).c1(kode)
                .num1(min).num2(max).c2(tat).build();
    }

    private static LimsSpecTitik layanan(LimsMasterItem... baris) {
        LimsService svc = mock(LimsService.class);
        when(svc.masters(LimsSpecTitik.MOD)).thenReturn(Arrays.asList(baris));
        return new LimsSpecTitik(svc);
    }

    @Test
    void titikDenganSpesifikasiMenimpaTest() {
        LimsSpecTitik st = layanan(spec("WL-P31-BW", "PH", 9.0, 11.0, "24"));
        LimsMasterItem tm = test("PH", 6.5, 8.5);
        LimsMasterItem e = st.efektif(tm, "wl-p31-bw");
        assertNotSame(tm, e);
        assertEquals(9.0, e.getNum1());
        assertEquals(11.0, e.getNum2());
        assertEquals("pH", e.getName());
        assertEquals(6.5, tm.getNum1(), "master TEST asli tidak boleh berubah");
    }

    @Test
    void titikTanpaSpesifikasiMemakaiTest() {
        LimsSpecTitik st = layanan(spec("WL-P31-BW", "PH", null, null, "24"));
        LimsMasterItem tm = test("PH", 6.5, 8.5);
        assertSame(tm, st.efektif(tm, "WL-P31-BW"));
        assertSame(tm, st.efektif(tm, "TITIK-LAIN"));
        assertSame(tm, st.efektif(tm, (String) null));
        assertNull(st.efektif(null, "WL-P31-BW"));
    }

    @Test
    void angkaMenerimaKomaDesimal() {
        assertEquals(6.5, LimsParamAdminController.angka("6,5"));
        assertEquals(8.5, LimsParamAdminController.angka(" 8.5 "));
        assertNull(LimsParamAdminController.angka(""));
        assertThrows(NumberFormatException.class, () -> LimsParamAdminController.angka("abc"));
    }

    @Test
    void masterGenerikMenolakModulTerpusat() {
        assertTrue(LimsController.masterTerpusat("SUBSTANCE"));
        assertTrue(LimsController.masterTerpusat("test"));
        assertTrue(LimsController.masterTerpusat(LimsSpecTitik.MOD));
        assertFalse(LimsController.masterTerpusat("INSTRUMENT"));
        assertFalse(LimsController.masterTerpusat(null));
    }

    @Test
    void metodeTeksDanNamaBerkas() {
        LimsMasterItem sp = spec("WL-1", "PH", null, null, null);
        sp.setC3("ASTM D1945, Rev 2; ASTM D6667 ;  ; ASTM D1945, Rev 2");
        assertEquals(java.util.Arrays.asList("ASTM D1945, Rev 2", "ASTM D6667"), LimsSpecTitik.daftarMetode(sp));
        assertTrue(LimsSpecTitik.daftarMetode(null).isEmpty());
        assertEquals("Laporan VV.pdf", LimsParamAdminController.namaBerkas("1700_vv_Laporan_VV.pdf|Laporan VV.pdf"));
        assertEquals("", LimsParamAdminController.namaBerkas(null));
    }
}
