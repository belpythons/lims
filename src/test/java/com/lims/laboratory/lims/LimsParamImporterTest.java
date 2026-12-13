package com.lims.laboratory.lims;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Importer Master Parameter (13 Okt 2026): parameter dibedakan per nama + satuan. */
class LimsParamImporterTest {

    private static LimsMasterItem t(Long id, String kode, String nama, String satuan, Long induk) {
        LimsMasterItem m = LimsMasterItem.builder().id(id).module("TEST").code(kode).name(nama).c4(satuan).build();
        m.setParentId(induk);
        return m;
    }

    @Test
    void namaSamaSatuanBedaJadiParameterBerbeda() {
        LimsMasterItem iron = t(1L, "IRON", "Iron", "mg/l, Fe", null);
        List<LimsMasterItem> tests = Arrays.asList(iron, t(2L, "PH", "pH", null, null));
        assertSame(iron, LimsParamImporter.cariNamaSatuan(tests, "iron", "mg/l,Fe"));
        assertNull(LimsParamImporter.cariNamaSatuan(tests, "Iron", "μg/l, Fe"));
        assertEquals("PH", LimsParamImporter.cariNamaSatuan(tests, "pH", "").getCode());
    }

    @Test
    void kodeBaruUnik() {
        Set<String> dipakai = new HashSet<>(Arrays.asList("IRON"));
        assertEquals("IRON-UG-L-FE", LimsParamImporter.kodeBaru("Iron", "μg/l, Fe", dipakai));
        assertEquals("FREE-CL2", LimsParamImporter.kodeBaru("Free Cl2", "mg/l", dipakai));
        assertEquals("FREE-CL2-MG-L", LimsParamImporter.kodeBaru("Free Cl2", "mg/l", dipakai));
        assertEquals("FREE-CL2-MG-L-2", LimsParamImporter.kodeBaru("Free Cl2", "mg/l", dipakai));
    }

    @Test
    void komposisiDipetakanKeSubParameterGc() {
        List<LimsMasterItem> tests = Arrays.asList(
                t(10L, "G-KOMP", "Komposisi Gas (GC)", null, null),
                t(11L, "G-N2", "Nitrogen", "%", 10L),
                t(12L, "G-C1", "Methane", "%", 10L),
                t(13L, "PH", "pH", null, null));
        assertEquals(Arrays.asList("G-N2", "G-C1"), LimsParamImporter.anakKomposisi(tests));
    }

    @Test
    void singkatanKodeTitikSamaDenganSkripImpor() {
        assertEquals("B1", LimsParamAdminController.singkat("BOILER #1"));
        assertEquals("CLW", LimsParamAdminController.singkat("COOLING WATER"));
        assertEquals("IR36V1", LimsParamAdminController.singkat("IRON REMOVAL 36V-1"));
        assertEquals("FOA", LimsParamAdminController.singkat("FILTER OUTLET A/B/C"));
        assertEquals("AERATOR", LimsParamAdminController.singkat("AERATOR"));
    }
}
