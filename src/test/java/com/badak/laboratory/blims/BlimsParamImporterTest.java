package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** Importer Master Parameter (13 Okt 2026): parameter dibedakan per nama + satuan. */
class BlimsParamImporterTest {

    private static BlimsMasterItem t(Long id, String kode, String nama, String satuan, Long induk) {
        BlimsMasterItem m = BlimsMasterItem.builder().id(id).module("TEST").code(kode).name(nama).c4(satuan).build();
        m.setParentId(induk);
        return m;
    }

    @Test
    void namaSamaSatuanBedaJadiParameterBerbeda() {
        BlimsMasterItem iron = t(1L, "IRON", "Iron", "mg/l, Fe", null);
        List<BlimsMasterItem> tests = Arrays.asList(iron, t(2L, "PH", "pH", null, null));
        assertSame(iron, BlimsParamImporter.cariNamaSatuan(tests, "iron", "mg/l,Fe"));
        assertNull(BlimsParamImporter.cariNamaSatuan(tests, "Iron", "μg/l, Fe"));
        assertEquals("PH", BlimsParamImporter.cariNamaSatuan(tests, "pH", "").getCode());
    }

    @Test
    void kodeBaruUnik() {
        Set<String> dipakai = new HashSet<>(Arrays.asList("IRON"));
        assertEquals("IRON-UG-L-FE", BlimsParamImporter.kodeBaru("Iron", "μg/l, Fe", dipakai));
        assertEquals("FREE-CL2", BlimsParamImporter.kodeBaru("Free Cl2", "mg/l", dipakai));
        assertEquals("FREE-CL2-MG-L", BlimsParamImporter.kodeBaru("Free Cl2", "mg/l", dipakai));
        assertEquals("FREE-CL2-MG-L-2", BlimsParamImporter.kodeBaru("Free Cl2", "mg/l", dipakai));
    }

    @Test
    void komposisiDipetakanKeSubParameterGc() {
        List<BlimsMasterItem> tests = Arrays.asList(
                t(10L, "G-KOMP", "Komposisi Gas (GC)", null, null),
                t(11L, "G-N2", "Nitrogen", "%", 10L),
                t(12L, "G-C1", "Methane", "%", 10L),
                t(13L, "PH", "pH", null, null));
        assertEquals(Arrays.asList("G-N2", "G-C1"), BlimsParamImporter.anakKomposisi(tests));
    }

    @Test
    void singkatanKodeTitikSamaDenganSkripImpor() {
        assertEquals("B1", BlimsParamAdminController.singkat("BOILER #1"));
        assertEquals("CLW", BlimsParamAdminController.singkat("COOLING WATER"));
        assertEquals("IR36V1", BlimsParamAdminController.singkat("IRON REMOVAL 36V-1"));
        assertEquals("FOABC", BlimsParamAdminController.singkat("FILTER OUTLET A/B/C"));
        assertEquals("AERATOR", BlimsParamAdminController.singkat("AERATOR"));
    }
}
