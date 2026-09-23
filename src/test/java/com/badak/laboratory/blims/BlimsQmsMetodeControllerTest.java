package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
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

class BlimsQmsMetodeControllerTest {

    @Test
    void testTabelModelAndRendering() {
        BlimsService svc = mock(BlimsService.class);

        BlimsMasterItem doc1 = BlimsMasterItem.builder()
                .id(1L).module("QMS_METODE")
                .c1("TKI").c2("Gas Laboratory")
                .code("C4.1.1-01/BP32/2026").name("Uji Komposisi Gas Alam")
                .c3("1").c4("10/01/2026").c5("2").description("Metode standar GC")
                .orderNo(1).status("Active").build();

        BlimsMasterItem doc2 = BlimsMasterItem.builder()
                .id(2L).module("QMS_METODE")
                .c1("TKI").c2("Gas Laboratory")
                .code("C4.1.1-02/BP32/2026").name("Uji Kandungan Merkuri")
                .c3("0").c4("15/02/2026").c5("1").description("Metode lama")
                .orderNo(2).status("Withdrawn").build();

        when(svc.masters("QMS_METODE")).thenReturn(Arrays.asList(doc1, doc2));
        when(svc.masters("QMS_METODEFILE")).thenReturn(Arrays.asList());

        BlimsQmsMetodeController ctrl = new BlimsQmsMetodeController(svc);
        UsernamePasswordAuthenticationToken authAdmin = new UsernamePasswordAuthenticationToken(
                "admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        ConcurrentModel model = new ConcurrentModel();
        String view = ctrl.tabel("TKI", "gas", model, authAdmin);
        assertEquals("blims/qms-metode-tabel", view);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) model.get("rows");
        assertNotNull(rows);
        assertEquals(2, rows.size());
        assertEquals("2", rows.get(0).get("noTerbit"));
        assertEquals("Active", rows.get(0).get("status"));
        assertEquals("Withdrawn", rows.get(1).get("status"));
        assertTrue(Boolean.TRUE.equals(model.get("canWrite")));

        // Thymeleaf rendering test
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);

        MockServletContext sc = new MockServletContext();
        MockHttpServletRequest req = new MockHttpServletRequest(sc);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        WebContext ctx = new WebContext(req, resp, sc, java.util.Locale.US, model.asMap());
        String html = eng.process("blims/qms-metode-tabel", ctx);
        assertTrue(html.contains("No. Terbit"));
        assertTrue(html.contains("Status"));
        assertTrue(html.contains("tr class=\"flt\""));
        assertTrue(html.contains("Active"));
        assertTrue(html.contains("Withdrawn"));
    }

    @Test
    void testAdminOnlyAccess() {
        BlimsService svc = mock(BlimsService.class);
        BlimsQmsMetodeController ctrl = new BlimsQmsMetodeController(svc);

        UsernamePasswordAuthenticationToken authNonAdmin = new UsernamePasswordAuthenticationToken(
                "user", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_USER")));
        UsernamePasswordAuthenticationToken authAdmin = new UsernamePasswordAuthenticationToken(
                "admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        // 1. Non-admin add -> rejected
        String redirect1 = ctrl.add("TKI", "gas", "DOC-001", "Judul", "0", "1", "01/01/2026", "Ket", "Active", authNonAdmin, ra);
        assertTrue(redirect1.contains("/qms/metode/TKI/gas"));
        assertNotNull(ra.getFlashAttributes().get("err"));
        verify(svc, never()).save(any(BlimsMasterItem.class));

        // 2. Admin add -> saved
        RedirectAttributesModelMap raAdmin = new RedirectAttributesModelMap();
        when(svc.masters("QMS_METODE")).thenReturn(Arrays.asList());
        String redirect2 = ctrl.add("TKI", "gas", "DOC-001", "Judul", "0", "1", "01/01/2026", "Ket", "Active", authAdmin, raAdmin);
        assertTrue(redirect2.contains("/qms/metode/TKI/gas"));
        assertNotNull(raAdmin.getFlashAttributes().get("msg"));
        verify(svc, times(1)).save(any(BlimsMasterItem.class));

        // 3. Non-admin delete -> rejected
        BlimsMasterItem d = BlimsMasterItem.builder().id(10L).module("QMS_METODE").c1("TKI").c2("Gas Laboratory").build();
        when(svc.master(10L)).thenReturn(d);
        RedirectAttributesModelMap raDel = new RedirectAttributesModelMap();
        ctrl.deleteEntry(10L, authNonAdmin, raDel);
        assertNotNull(raDel.getFlashAttributes().get("err"));
        verify(svc, never()).deleteMaster(10L);
    }
}
