package com.lims.laboratory.lims;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** 16-10: TAT di Master Parameter diisi & ditampilkan dalam MENIT, disimpan dalam JAM. */
class LimsTatMenitTest {

    @Test
    void menitKeJamDanSebaliknya() {
        assertEquals("1", LimsParamAdminController.menitKeJam("60"));
        assertEquals("1.5", LimsParamAdminController.menitKeJam("90"));
        assertEquals("0.75", LimsParamAdminController.menitKeJam("45"));
        assertEquals("", LimsParamAdminController.menitKeJam(""));
        assertNull(LimsParamAdminController.menitKeJam(null));
        assertEquals("abc", LimsParamAdminController.menitKeJam("abc"), "bukan angka: biar ditolak validasi");
        assertEquals("60", LimsParamAdminController.jamKeMenit("1"));
        assertEquals("50", LimsParamAdminController.jamKeMenit(LimsParamAdminController.menitKeJam("50")));
        assertEquals("1440", LimsParamAdminController.jamKeMenit("24"));
        assertEquals("", LimsParamAdminController.jamKeMenit(null));
    }
}
