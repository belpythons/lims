package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ConcurrentModel;

/**
 * Bomb Cylinder Monitoring (26-10): katalog bergambar + riwayat inspeksi ketebalan
 * mengikuti lembar kerja Lab, ditambah Tanggal dan unggah report.
 */
class BlimsMntCylinderTest {

    private static final Long CYL = Long.valueOf(9601L);

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem c = BlimsMasterItem.builder().id(CYL).module("MNT_CYL")
                .code("UJI-BC-01").name("117").c1("300 cc").c2("1800 psig")
                .c3("Swagelok").c4("Routine").c5("LNG").c7("300-117").description("GUDANG PARKIRAN").build();
        /* baris 1 & 2 lembar kerja Lab: 2,49 > 2,4 = Good; 2,4 = 2,4 = Not Good */
        BlimsMasterItem i1 = BlimsMasterItem.builder().id(Long.valueOf(9701L)).module("MNT_CYLINSP")
                .parentId(CYL).c1("2026-10-01")
                .c2("2.5;2.57;2.49;2.5;2.69;2.76;2.69;2.57;2.57;2.54;2.84;2.83")
                .num1(2.4).c3("Good").build();
        BlimsMasterItem i2 = BlimsMasterItem.builder().id(Long.valueOf(9702L)).module("MNT_CYLINSP")
                .parentId(CYL).c1("2026-10-20")
                .c2("2.4;2.45;2.55;2.51;2.5;2.41;2.52;2.59;2.4;2.46;2.42;2.45")
                .num1(2.4).c3("Good").build();
        when(svc.master(CYL)).thenReturn(c);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.masters("MNT_CYL")).thenReturn(Collections.singletonList(c));
        when(svc.masters("MNT_CYLINSP")).thenReturn(Arrays.asList(i1, i2));
        when(svc.masters("MNT_FILE")).thenReturn(Arrays.asList(
                BlimsMasterItem.builder().id(Long.valueOf(9801L)).module("MNT_FILE")
                        .parentId(CYL).code("CYL").c2("FOTO").name("bc-01.jpg").c4("2026-10-26 09:00").build(),
                BlimsMasterItem.builder().id(Long.valueOf(9802L)).module("MNT_FILE")
                        .parentId(Long.valueOf(9701L)).code("CYLINSP").c2("REPORT")
                        .name("report-bc-01.pdf").c4("2026-10-26 09:05").build(),
                BlimsMasterItem.builder().id(Long.valueOf(9803L)).module("MNT_FILE")
                        .parentId(Long.valueOf(9702L)).code("CYLINSP").c2("BOROSCOPE")
                        .name("boro-1.jpg").c4("2026-10-27 08:00").build()));
        return svc;
    }

    @Test
    void aturanHasilSamaDenganLembarKerjaLab() {
        assertEquals("Good", BlimsMntCylinderController.hasilTebal(2.49, 2.4));
        assertEquals("Not Good", BlimsMntCylinderController.hasilTebal(2.4, 2.4));
        assertEquals("Not Good", BlimsMntCylinderController.hasilTebal(2.32, 2.4));
        assertEquals("Good", BlimsMntCylinderController.hasilAkhir("Good", "Good"));
        assertEquals("Not Good", BlimsMntCylinderController.hasilAkhir("Not Good", "Good"));
        assertEquals("Not Good", BlimsMntCylinderController.hasilAkhir("Good", "Not Good"));
        assertEquals(Double.valueOf(2.32), BlimsMntCylinderController.minimum(
                BlimsMntCylinderController.nilai("2.4;2.5;2.32;2.45")));
        assertEquals(Double.valueOf(2.5), BlimsMntCylinderController.angka("2,5"));
        assertEquals("2.5", BlimsMntCylinderController.fmt(2.50));
    }

    @Test
    void katalogBergambarDenganFinalResultTerakhir() {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMntCylinderController(svcContoh()).list(null, null, null, m, QmsRenderUji.admin());
        assertEquals("blims/mnt-cylinder", view);
        String html = QmsRenderUji.render(view, m);
        assertTrue(html.contains("UJI-BC-01"), "Unique Number tampil");
        assertTrue(html.contains("No. 117 - 300-117"), "judul kartu = Cylinder Number + Kode Unik Final");
        assertTrue(html.contains("/mnt/file/9801"), "foto silinder tampil");
        assertTrue(html.contains(">Not Good</span>"), "Final Result inspeksi terbaru (20-10) = Not Good");
        assertTrue(html.contains("New Cylinder Register"), "admin bisa mendaftarkan silinder");
    }

    @Test
    void detailMemuatKolomLembarKerjaTanggalDanReport() {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMntCylinderController(svcContoh()).detail(CYL, null, m, QmsRenderUji.admin());
        assertEquals("blims/mnt-cylinder-detail", view);
        String html = QmsRenderUji.render(view, m);
        for (String k : new String[]{"Tanggal", "S1 A", "S3 D", "Minimal Thickness", "Swagelok",
                "Thickness<br>Result", "Shell", "boroscope", "Final Result", "Report"}) {
            assertTrue(html.contains(k), "kolom " + k);
        }
        assertTrue(html.contains("2026-10-01") && html.contains("2026-10-20"), "tanggal inspeksi tampil");
        assertTrue(html.contains("2.49"), "Minimal Thickness dihitung");
        assertTrue(html.contains("report-bc-01.pdf"), "nama report tampil");
        assertTrue(html.contains("/mnt/cylinder/inspeksi/9701/report"), "upload report per inspeksi");
        assertTrue(html.contains("name=\"tgl\""), "formulir punya tanggal");
        assertTrue(html.contains("type=\"file\""), "formulir bisa upload report");
        assertTrue(html.contains("name=\"boro\""), "formulir bisa unggah foto boroscope");
        assertTrue(html.contains("/mnt/file/9803"), "foto boroscope tampil di riwayat");
        assertTrue(html.contains("/mnt/cylinder/inspeksi/9702/boroscope"), "tambah foto boroscope per inspeksi");
        assertFalse(html.contains("name=\"boroscope\""), "boroscope bukan lagi isian teks");
        assertTrue(html.contains("Kode Unik Final") && html.contains("300-117"), "kolom Excel E-G tampil");
    }

    @Test
    void hasilDariExcelDipakaiBilaBrosurKosong() {
        /* silinder Hoke di Excel: tanpa brosur, Thickness Result = Good apa adanya */
        assertEquals("Good", BlimsMntCylinderController.atau(
                BlimsMntCylinderController.hasilTebal(3.02, null), "Good"));
        assertEquals("Not Good", BlimsMntCylinderController.atau(
                BlimsMntCylinderController.hasilTebal(2.4, 2.4), "Good"), "hitungan menang atas salinan");
        assertEquals("Not Good", BlimsMntCylinderController.hasilAkhir("Good", "Bulging"));
        assertEquals("Not Good", BlimsMntCylinderController.hasilAkhir("Good", "Dent"));
    }

    @Test
    void seedExcelLabSekaliSaja() throws Exception {
        BlimsService svc = mock(BlimsService.class);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        java.util.List<BlimsMasterItem> tersimpan = new java.util.ArrayList<>();
        when(svc.save(any(BlimsMasterItem.class))).thenAnswer(a -> {
            BlimsMasterItem x = a.getArgument(0);
            x.setId(Long.valueOf(100000L + tersimpan.size()));
            tersimpan.add(x);
            return x;
        });
        new BlimsMntCylinderSeeder(svc).seed();
        long cyl = tersimpan.stream().filter(x -> "MNT_CYL".equals(x.getModule())).count();
        long ins = tersimpan.stream().filter(x -> "MNT_CYLINSP".equals(x.getModule())).count();
        assertEquals(193, cyl, "193 silinder dari Bomb Cylinder.xlsx");
        assertEquals(141, ins, "141 baris berisi data inspeksi");
        BlimsMasterItem no2 = tersimpan.stream().filter(x -> "MNT_CYL".equals(x.getModule()) && "2".equals(x.getName()))
                .findFirst().get();
        assertEquals("75-001", no2.getC7());
        assertEquals("H3C-9", no2.getDescription());
        assertTrue(tersimpan.stream().anyMatch(x -> "MNT_CYL_SEED".equals(x.getModule())), "penanda seed dicatat");

        /* sudah ada penanda -> tidak menyimpan apa pun lagi */
        BlimsService svc2 = mock(BlimsService.class);
        when(svc2.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc2.masters("MNT_CYL_SEED")).thenReturn(Collections.singletonList(
                BlimsMasterItem.builder().module("MNT_CYL_SEED").code(BlimsMntCylinderSeeder.PENANDA).build()));
        new BlimsMntCylinderSeeder(svc2).seed();
        verify(svc2, never()).save(any(BlimsMasterItem.class));
    }

    @Test
    void pembacaTidakBisaMengubah() {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMntCylinderController(svcContoh()).detail(CYL, null, m, QmsRenderUji.pembaca());
        String html = QmsRenderUji.render(view, m);
        assertFalse(html.contains("type=\"file\""), "pembaca tidak bisa mengunggah");
        assertFalse(html.contains("/delete"), "pembaca tidak bisa menghapus");
        assertTrue(html.contains("/mnt/file/9802"), "pembaca tetap bisa melihat report");
    }

    @Test
    void menuMaintenancePunyaBombCylinder() {
        boolean ada = false;
        for (BlimsQmsController.Cat cat : BlimsQmsController.menu())
            for (String[] it : cat.items)
                if ("/mnt/cylinder".equals(it[0]) && "Bomb Cylinder Monitoring".equals(it[1])) ada = true;
        assertTrue(ada, "menu Bomb Cylinder Monitoring di Maintenance & Calibration");
    }
}
