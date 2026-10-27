package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

/**
 * External Audit disamakan dengan Internal Audit (27-10): daftar tahun turun ke baris
 * bawah, kode audit tidak tampil di kartu, tombol New Register, dan folder audit bisa
 * dihapus (diarsipkan) dari halaman detail.
 */
class BlimsQmsExtAuditHapusTest {

    private static final Long ID = Long.valueOf(30L);

    private static BlimsMasterItem audit() {
        return BlimsMasterItem.builder().id(ID).module("QMS_EXTAUDIT").code("EA-2024-01")
                .name("Audit External Tahun 2024").c1("2024").c3("KAN").c4("Asep Nugraha")
                .c7("Surveillance").status("Completed").build();
    }

    private static BlimsService svc(BlimsMasterItem a, BlimsMasterItem f) {
        BlimsService svc = mock(BlimsService.class);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_EXTAUDIT")).thenReturn(Collections.singletonList(a));
        when(svc.master(ID)).thenReturn(a);
        if (f != null) when(svc.children("QMS_EXTFINDING", ID)).thenReturn(Collections.singletonList(f));
        return svc;
    }

    @Test
    void daftarSamaDenganInternalAudit() {
        ConcurrentModel m = new ConcurrentModel();
        String v = new BlimsQmsExtAuditController(svc(audit(), null)).list(null, null, null, null, m, QmsRenderUji.admin());
        String html = QmsRenderUji.render(v, m);
        assertTrue(html.contains("Audit External Tahun 2024"));
        assertTrue(html.contains("New Register"), "tombol sama dengan Internal Audit");
        assertFalse(html.contains("class=\"ac-code\""), "kode audit tidak tampil di kartu");
        assertFalse(html.contains("Asep Nugraha"), "nama asesor tidak tampil di kartu");
        assertFalse(html.contains("overflow-x:auto"), "tahun tidak lagi digeser ke samping");
        assertFalse(html.contains("name=\"code\""), "isian No. Audit dihapus dari New Register");
    }

    @Test
    void detailPunyaTombolHapus() {
        ConcurrentModel m = new ConcurrentModel();
        String v = new BlimsQmsExtAuditController(svc(audit(), null)).detail(ID, m, QmsRenderUji.admin());
        assertTrue(QmsRenderUji.render(v, m).contains("/qms/extaudit/30/delete"));
        m = new ConcurrentModel();
        v = new BlimsQmsExtAuditController(svc(audit(), null)).detail(ID, m, QmsRenderUji.pembaca());
        assertFalse(QmsRenderUji.render(v, m).contains("/qms/extaudit/30/delete"), "pembaca tidak bisa menghapus");
    }

    @Test
    void hapusMengarsipkanAuditDanTemuan() {
        BlimsMasterItem a = audit();
        BlimsMasterItem f = BlimsMasterItem.builder().id(Long.valueOf(301L)).parentId(ID).module("QMS_EXTFINDING").build();
        BlimsService svc = svc(a, f);
        String r = new BlimsQmsExtAuditController(svc).delete(ID, null, QmsRenderUji.admin(), new RedirectAttributesModelMap());
        assertEquals("redirect:/qms/p/external-audit", r);
        assertEquals("QMS_EXTAUDIT_DEL", a.getModule());
        assertEquals("QMS_EXTFINDING_DEL", f.getModule());
        verify(svc, never()).deleteMaster(any());

        BlimsMasterItem b = audit();
        String tolak = new BlimsQmsExtAuditController(svc(b, null)).delete(ID, null, QmsRenderUji.pembaca(), new RedirectAttributesModelMap());
        assertEquals("redirect:/qms/extaudit/30", tolak);
        assertEquals("QMS_EXTAUDIT", b.getModule(), "pembaca tidak bisa menghapus");
    }
}
