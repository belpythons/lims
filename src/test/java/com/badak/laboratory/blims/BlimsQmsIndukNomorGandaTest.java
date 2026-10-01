package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ConcurrentModel;

/**
 * Induk Dokumen: nomor dokumen yang sama BOLEH didaftarkan lebih dari satu kali
 * (versi lama yang kadaluarsa di samping yang berlaku). Yang membedakan adalah Status.
 * Sebelumnya ditolak dengan "Nomor dokumen ... sudah ada. Gunakan Upload Revisi".
 */
class BlimsQmsIndukNomorGandaTest {

    private static BlimsMasterItem doc(long id, String code, String judul, String status) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module("QMS_INDUK").code(code).name(judul)
                .c1("Prosedur").c2("Laboratory & Environment Control").status(status).build();
    }

    private static ConcurrentModel daftar() {
        BlimsService svc = mock(BlimsService.class);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_INDUK")).thenReturn(Arrays.asList(
                doc(1L, "PM / 004", "Prosedur Pembelian Jasa & Perbekalan", "Berlaku"),
                doc(2L, "PM / 004", "Prosedur Pembelian Jasa & Perbekalan (lama)", "Kadaluarsa"),
                doc(3L, "PM / 001", "Prosedur Pengendalian Dokumen", "Berlaku")));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsIndukController(svc).list(null, null, null, null, "code", 1, m,
                QmsRenderUji.admin());
        assertEquals("blims/qms-induk", view);
        return m;
    }

    @Test
    @SuppressWarnings("unchecked")
    void nomorYangDipakaiLebihDariSatuEntriDitandai() {
        List<Map<String, Object>> rows = (List<Map<String, Object>>) daftar().asMap().get("rows");
        assertEquals(3, rows.size(), "kedua entri PM / 004 tampil, tidak digabung");
        int kembar = 0;
        for (Map<String, Object> r : rows) {
            if ("PM / 004".equals(r.get("code"))) {
                assertEquals(2, r.get("kembar"));
                kembar++;
            } else {
                assertEquals(1, r.get("kembar"));
            }
        }
        assertEquals(2, kembar);
    }

    @Test
    @SuppressWarnings("unchecked")
    void nomorSamaBerdampinganDanStatusTerlihat() {
        ConcurrentModel m = daftar();
        List<Map<String, Object>> rows = (List<Map<String, Object>>) m.asMap().get("rows");
        assertEquals("PM / 001", rows.get(0).get("code"));
        assertEquals("PM / 004", rows.get(1).get("code"));
        assertEquals("PM / 004", rows.get(2).get("code"));
        String html = QmsRenderUji.render("blims/qms-induk", m);
        assertFalse(html.contains("2 entri"), "tulisan jumlah entri sudah dihapus atas permintaan CAA");
        assertTrue(html.contains(">Kadaluarsa<") && html.contains(">Berlaku<"), "status membedakan kedua entri");
    }

    @Test
    void penolakanNomorGandaSudahDihapusDariPengendali() throws Exception {
        String src = new String(Files.readAllBytes(Paths.get(
                "src/main/java/com/badak/laboratory/blims/BlimsQmsIndukController.java")), StandardCharsets.UTF_8);
        assertFalse(src.contains("sudah ada. Gunakan Upload Revisi"), "nomor ganda tidak boleh ditolak lagi");
    }
}
