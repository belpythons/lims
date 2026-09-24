package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.security.Principal;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

class BlimsQmsAuditControllerTest {

    @Test
    void testAuditMetadataUpdateAndRender() throws Exception {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem audit = BlimsMasterItem.builder()
                .id(10L)
                .module("QMS_AUDIT")
                .code("IA-2026-01")
                .name("Audit Internal Laboratorium Pengujian")
                .c1("2026")
                .c2("2026-09-24")
                .c3("Wet Lab")
                .c4("Asesor 1\nAsesor 2\nAsesor 3\nAsesor 4")
                .c5("ISO/IEC 17025:2017")
                .status("Planned")
                .orderNo(202601)
                .description("Catatan lingkup audit")
                .build();

        when(svc.masters("QMS_AUDIT")).thenReturn(Collections.singletonList(audit));
        when(svc.master(10L)).thenReturn(audit);
        BlimsMasterItem dummyFinding = BlimsMasterItem.builder()
                .id(101L)
                .parentId(10L)
                .module("QMS_FINDING")
                .code("LKS-01")
                .name("Klausul 7.5 rekaman teknis tidak lengkap")
                .c1("Observasi")
                .c2("7.5")
                .c3("Analytical Lab")
                .c4("2026-10-31")
                .c5("Kategori 1")
                .c6("Dr. Pratama")
                .c7("Ruang Lingkup")
                .status("Dalam Tindakan")
                .build();
        when(svc.children(eq("QMS_FINDING"), eq(10L))).thenReturn(Collections.singletonList(dummyFinding));
        when(svc.children(eq("QMS_AUDITFACT"), eq(101L))).thenReturn(Collections.emptyList());
        when(svc.children(eq("QMS_AUDITCFILE"), eq(10L))).thenReturn(Collections.emptyList());
        when(svc.children(eq("QMS_AUDITAGENDA"), eq(10L))).thenReturn(Collections.emptyList());
        when(svc.children(eq("QMS_AUDITVER"), eq(10L))).thenReturn(Collections.emptyList());
        when(svc.children(eq("QMS_AUDITLOG"), eq(10L))).thenReturn(Collections.emptyList());
        when(svc.save(any(BlimsMasterItem.class))).thenAnswer(inv -> inv.getArgument(0));

        BlimsQmsAuditController controller = new BlimsQmsAuditController(svc);
        UsernamePasswordAuthenticationToken adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "x", Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")));
        Principal principal = () -> "admin";

        // 1. Test update metadata via POST
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        String redirect = controller.update(10L,
                "Audit Internal Terpadu Revisi",
                "IA-2026-01-REV",
                "2026",
                "2026-10-01",
                "Analytical Lab",
                "Dr. Pratama\nIr. Santoso\nNovi S.Si\nFerry A.Md",
                "ISO/IEC 17025:2017 & ISO 9001:2015",
                "In Progress",
                "Catatan audit diperbarui",
                principal, adminAuth, ra);

        assertEquals("redirect:/qms/audit/10", redirect);
        assertEquals("Audit Internal Terpadu Revisi", audit.getName());
        assertEquals("IA-2026-01-REV", audit.getCode());
        assertEquals("In Progress", audit.getStatus());
        assertTrue(audit.getC4().contains("Dr. Pratama"));
        assertTrue(audit.getC4().contains("Ferry A.Md"));

        // 2. Test template rendering with Thymeleaf
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();

        ConcurrentModel model = new ConcurrentModel();
        String view = controller.detail(10L, model, adminAuth);
        WebContext ctx = new WebContext(new MockHttpServletRequest(sc), new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        String html = eng.process(view, ctx);

        assertTrue(html.contains("Edit Metadata"), "Tombol Edit Metadata harus muncul untuk canWrite");
        assertTrue(html.contains("Dr. Pratama"), "Auditor multi-baris harus ada di HTML");
        assertTrue(html.contains("white-space:pre-line"), "Auditor harus memiliki style pre-line");

        // 3. Verifikasi QA-02 (6 slots checklist, tidak ada kartu Agenda Baku / Riwayat Berkas Checklist)
        assertEquals(6, BlimsQmsAuditController.SLOTS.length, "SLOTS harus berjumlah 6 dokumen");
        assertEquals("agenda", BlimsQmsAuditController.SLOTS[1][0], "Slot kedua harus agenda");
        assertEquals("Agenda Internal Audit", BlimsQmsAuditController.SLOTS[1][1]);
        assertTrue(html.contains("Agenda Internal Audit"), "Checklist harus memuat slot Agenda Internal Audit");
        assertFalse(html.contains("Isi Agenda Baku"), "Kartu agenda baku harus sudah dihapus");
        assertFalse(html.contains("Riwayat Berkas Checklist"), "Kartu riwayat berkas checklist harus sudah dihapus");

        // 4. Verifikasi QA-03 (Tabel temuan GAMBAR 2 & status temuan)
        assertTrue(html.contains("Jenis Temuan"), "Tabel temuan harus memuat header Jenis Temuan");
        assertTrue(html.contains("Nama Bagian"), "Tabel temuan harus memuat header Nama Bagian");
        assertTrue(html.contains("PIC"), "Tabel temuan harus memuat header PIC (bukan Wakil LPK)");
        assertFalse(html.contains("Wakil LPK"), "Header Wakil LPK tidak boleh ada");
        assertTrue(html.contains("Tgl Rencana"), "Tabel temuan harus memuat header Tgl Rencana");
        assertTrue(html.contains("Tindakan Perbaikan Terbaru"), "Tabel temuan harus memuat header Tindakan Perbaikan Terbaru");
        assertFalse(html.contains("PM/008:"), "Baris info PM/008 di atas tabel temuan harus sudah dihapus");
        assertFalse(html.contains("Bukti Objektif / Evidence"), "Field Bukti Objektif di modal temuan harus sudah dihapus");
        assertTrue(BlimsQmsAuditController.FINDING_STATUS.contains("Dalam Tindakan"), "FINDING_STATUS harus memuat Dalam Tindakan");
        assertFalse(BlimsQmsAuditController.FINDING_STATUS.contains("In Progress"), "FINDING_STATUS tidak boleh memuat In Progress");
    }
}
