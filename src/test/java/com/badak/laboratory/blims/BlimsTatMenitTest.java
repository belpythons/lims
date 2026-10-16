package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** 16-10: TAT di Master Parameter diisi & ditampilkan dalam MENIT, disimpan dalam JAM. */
class BlimsTatMenitTest {

    @Test
    void menitKeJamDanSebaliknya() {
        assertEquals("1", BlimsParamAdminController.menitKeJam("60"));
        assertEquals("1.5", BlimsParamAdminController.menitKeJam("90"));
        assertEquals("0.75", BlimsParamAdminController.menitKeJam("45"));
        assertEquals("", BlimsParamAdminController.menitKeJam(""));
        assertNull(BlimsParamAdminController.menitKeJam(null));
        assertEquals("abc", BlimsParamAdminController.menitKeJam("abc"), "bukan angka: biar ditolak validasi");
        assertEquals("60", BlimsParamAdminController.jamKeMenit("1"));
        assertEquals("50", BlimsParamAdminController.jamKeMenit(BlimsParamAdminController.menitKeJam("50")));
        assertEquals("1440", BlimsParamAdminController.jamKeMenit("24"));
        assertEquals("", BlimsParamAdminController.jamKeMenit(null));
    }
}
