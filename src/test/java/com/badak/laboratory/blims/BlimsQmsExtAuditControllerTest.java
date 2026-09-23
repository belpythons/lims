package com.badak.laboratory.blims;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.spring5.context.webflux.SpringWebFluxContext;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.security.Principal;
import java.util.Collections;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class BlimsQmsExtAuditControllerTest {

    @Test
    public void testExtAuditControllerAndRendering() {
        BlimsService svc = mock(BlimsService.class);

        BlimsMasterItem audit = BlimsMasterItem.builder()
                .id(20L)
                .module("QMS_EXTAUDIT")
                .name("Asesmen Surveilans KAN ISO/IEC 17025")
                .code("EA-2026-01")
                .c1("2026")
                .c2("2026-10-15")
                .c3("Komite Akreditasi Nasional (KAN)")
                .c4("Dr. Budi Santoso\nIr. Rahmat Hidayat")
                .c5("ISO/IEC 17025:2017")
                .c6("Direkomendasikan Lanjut Akreditasi")
                .c7("Surveillance")
                .status("Planned")
                .orderNo(202601)
                .description("Asesmen surveilans tahun ke-2")
                .build();

        when(svc.masters("QMS_EXTAUDIT")).thenReturn(Collections.singletonList(audit));
        when(svc.master(20L)).thenReturn(audit);

        BlimsMasterItem dummyFinding = BlimsMasterItem.builder()
                .id(201L)
                .parentId(20L)
                .module("QMS_EXTFINDING")
                .code("F-01")
                .name("Sertifikat kalibrasi timbangan analitik kadaluarsa")
                .c1("Ketidaksesuaian Minor")
                .c2("6.4.7")
                .c3("Analytical Lab")
                .c4("Dalam Tindakan")
                .c5("2026-11-15")
                .c6("Kategori 1")
                .c7("Dr. Budi Santoso")
                .c8("Peralatan")
                .status("Dalam Tindakan")
                .build();

        when(svc.children(eq("QMS_EXTFINDING"), eq(20L))).thenReturn(Collections.singletonList(dummyFinding));
        when(svc.children(eq("QMS_FINDACTION"), eq(201L))).thenReturn(Collections.emptyList());
        when(svc.children(eq("QMS_FINDFILE"), eq(201L))).thenReturn(Collections.emptyList());
        when(svc.children(eq("QMS_EXTAUDITFILE"), eq(20L))).thenReturn(Collections.emptyList());
        when(svc.children(eq("QMS_EXTAUDITVER"), eq(20L))).thenReturn(Collections.emptyList());
        when(svc.children(eq("QMS_EXTAUDITLOG"), eq(20L))).thenReturn(Collections.emptyList());
        when(svc.save(any(BlimsMasterItem.class))).thenAnswer(inv -> inv.getArgument(0));

        BlimsQmsExtAuditController controller = new BlimsQmsExtAuditController(svc);
        UsernamePasswordAuthenticationToken adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "x", Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")));
        Principal principal = () -> "admin";

        // 1. Test update metadata via POST
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        String redirect = controller.update(20L,
                "Asesmen Surveilans KAN ISO/IEC 17025 Revisi",
                "EA-2026-01-REV",
                "2026",
                "2026-10-20",
                "KAN",
                "Dr. Budi Santoso\nIr. Rahmat Hidayat\nSiti Aminah M.Si",
                "ISO/IEC 17025:2017 & SNI",
                "Reakreditasi Diterima",
                "Asesmen Ulang / Reakreditasi",
                "In Progress",
                "Catatan audit eksternal diperbarui",
                principal, adminAuth, ra);

        assertEquals("redirect:/qms/extaudit/20", redirect);
        assertEquals("Asesmen Surveilans KAN ISO/IEC 17025 Revisi", audit.getName());
        assertEquals("EA-2026-01-REV", audit.getCode());
        assertEquals("In Progress", audit.getStatus());
        assertEquals("Asesmen Ulang / Reakreditasi", audit.getC7());
        assertTrue(audit.getC4().contains("Dr. Budi Santoso"));
        assertTrue(audit.getC4().contains("Siti Aminah M.Si"));

        // 2. Test Thymeleaf template rendering for detail page
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();

        ConcurrentModel model = new ConcurrentModel();
        String view = controller.detail(20L, model, adminAuth);
        WebContext ctx = new WebContext(new MockHttpServletRequest(sc), new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        String html = eng.process(view, ctx);

        // Header and metadata
        assertTrue(html.contains("Edit Metadata"), "Tombol Edit Metadata harus ada");
        assertTrue(html.contains("Dr. Budi Santoso"), "Auditor harus ada");
        assertTrue(html.contains("Asesmen Ulang / Reakreditasi"), "Jenis Asesmen harus tampil");

        // 6 Checklist slots
        assertEquals(6, BlimsQmsExtAuditController.SLOTS.length, "SLOTS harus berjumlah 6");
        assertEquals("agenda", BlimsQmsExtAuditController.SLOTS[1][0], "Slot kedua harus agenda");
        assertTrue(html.contains("Agenda External Audit"), "Checklist harus memuat Agenda External Audit");

        // Cards that must be removed
        assertFalse(html.contains("Tambah Memo"), "Kartu memo harus sudah dihapus");
        assertFalse(html.contains("Siklus Asesmen Ulang"), "Kartu siklus asesmen ulang harus sudah dihapus");
        assertFalse(html.contains("Riwayat Berkas Checklist"), "Kartu riwayat berkas checklist harus sudah dihapus");

        // Table temuan GAMBAR 2
        assertTrue(html.contains("Jenis Temuan"), "Tabel temuan harus memuat header Jenis Temuan");
        assertTrue(html.contains("Nama Bagian"), "Tabel temuan harus memuat header Nama Bagian");
        assertTrue(html.contains("PIC"), "Tabel temuan harus memuat header PIC");
        assertTrue(html.contains("Tgl Rencana"), "Tabel temuan harus memuat header Tgl Rencana");
        assertTrue(html.contains("Tindakan Perbaikan Terbaru"), "Tabel temuan harus memuat header Tindakan Perbaikan Terbaru");

        // Status findings
        assertTrue(BlimsQmsExtAuditController.FINDING_STATUS.contains("Dalam Tindakan"));
        assertFalse(BlimsQmsExtAuditController.FINDING_STATUS.contains("In Progress"));
    }
}
