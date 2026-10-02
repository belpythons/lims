package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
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

class BlimsQmsVvControllerTest {

    @Test
    void testIndexVvKpiAndRendering() {
        BlimsService svc = mock(BlimsService.class);

        BlimsMasterItem p1 = BlimsMasterItem.builder()
                .id(1L).module("QMS_PARAMREG").c1("Gas Laboratory").c2("Natural Gas")
                .name("Komposisi Gas").c3("% mol").c4("ASTM D1945").orderNo(1).status("Active").build();

        BlimsMasterItem p2 = BlimsMasterItem.builder()
                .id(2L).module("QMS_PARAMREG").c1("Wet Chemical").c2("Air Limbah")
                .name("BOD 5 Hari").c3("mg/L").c4("SNI 6989.72").orderNo(2).status("Active").build();

        BlimsMasterItem p3 = BlimsMasterItem.builder()
                .id(3L).module("QMS_PARAMREG").c1("Environmental").c2("Udara Ambien")
                .name("NO2").c3("ug/Nm3").c4("SNI 19-7119.6").orderNo(3).status("Active").build();

        // p1 has active VV report file
        BlimsMasterItem f1 = BlimsMasterItem.builder()
                .id(101L).module("QMS_PARAMREGFILE").parentId(1L).code("vv")
                .name("Report_VV_Gas.pdf").c1("vv-101.pdf").c6("Y").status("Active").build();

        // p2 has only KP report file (no VV)
        BlimsMasterItem f2 = BlimsMasterItem.builder()
                .id(102L).module("QMS_PARAMREGFILE").parentId(2L).code("kp")
                .name("Budget_KP_BOD.pdf").c1("kp-102.pdf").c6("Y").status("Active").build();

        when(svc.masters("QMS_PARAMREG")).thenReturn(Arrays.asList(p1, p2, p3));
        when(svc.masters("QMS_PARAMREGFILE")).thenReturn(Arrays.asList(f1, f2));

        BlimsQmsVvController ctrl = new BlimsQmsVvController(svc);
        UsernamePasswordAuthenticationToken authAdmin = new UsernamePasswordAuthenticationToken(
                "admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        ConcurrentModel model = new ConcurrentModel();
        String view = ctrl.indexVv(model, authAdmin);
        assertEquals("blims/qms-vv", view);

        assertEquals(3, model.get("totalParam"));
        assertEquals(1, model.get("sudahCount")); // only p1 has 'vv' file
        assertEquals(2, model.get("belumCount")); // p2 and p3 don't have 'vv' file

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) model.get("rows");
        assertNotNull(rows);
        assertEquals(3, rows.size());
        assertEquals("Komposisi Gas", rows.get(0).get("nama"));
        assertNotNull(rows.get(0).get("file"));
        assertNull(rows.get(1).get("file"));
        assertNull(rows.get(2).get("file"));

        // Test Thymeleaf rendering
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
        String html = eng.process("blims/qms-vv", ctx);
        assertTrue(html.contains("TOTAL PARAMETER UJI"));
        assertTrue(html.contains("Sudah Ada Verifikasi/Validasi"));
        assertTrue(html.contains("Belum Ada Verifikasi/Validasi"));
        assertTrue(html.contains("tr class=\"flt\""));
        assertTrue(html.contains("Komposisi Gas"));
        assertTrue(html.contains("Preview"));
        assertTrue(html.contains("Belum ada"));
    }

    @Test
    void testAdminOnlyAuthorization() {
        BlimsService svc = mock(BlimsService.class);
        BlimsQmsVvController ctrl = new BlimsQmsVvController(svc);

        UsernamePasswordAuthenticationToken authUser = new UsernamePasswordAuthenticationToken(
                "user", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_USER")));
        UsernamePasswordAuthenticationToken authAdmin = new UsernamePasswordAuthenticationToken(
                "admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        // 1. Non-admin add -> rejected
        String r1 = ctrl.addParam("Gas Lab", "LNG", "Metana", "% mol", "GPA 2261", "2022", "2026-01-31", "0,05 mg/L", "", "vv", authUser, ra);
        assertTrue(r1.contains("/qms/p/validasi-metode"));
        assertNotNull(ra.getFlashAttributes().get("err"));
        verify(svc, never()).save(any(BlimsMasterItem.class));

        // 2. Admin add -> allowed
        RedirectAttributesModelMap raAdmin = new RedirectAttributesModelMap();
        when(svc.masters("QMS_PARAMREG")).thenReturn(new ArrayList<>());
        String r2 = ctrl.addParam("Gas Lab", "LNG", "Metana", "% mol", "GPA 2261", "2022", "2026-01-31", "0,05 mg/L", "", "vv", authAdmin, raAdmin);
        assertTrue(r2.contains("/qms/p/validasi-metode"));
        assertNotNull(raAdmin.getFlashAttributes().get("msg"));
        verify(svc, times(1)).save(any(BlimsMasterItem.class));

        // 3. Non-admin delete -> rejected
        BlimsMasterItem p = BlimsMasterItem.builder().id(50L).module("QMS_PARAMREG").name("Metana").build();
        when(svc.master(50L)).thenReturn(p);
        RedirectAttributesModelMap raDel = new RedirectAttributesModelMap();
        ctrl.deleteParam(50L, "vv", authUser, raDel);
        assertNotNull(raDel.getFlashAttributes().get("err"));
        verify(svc, never()).deleteMaster(50L);
    }

    @Test
    void testIndexKpKpiAndIndependence() {
        BlimsService svc = mock(BlimsService.class);

        BlimsMasterItem p1 = BlimsMasterItem.builder()
                .id(1L).module("QMS_PARAMREG").c1("Gas Laboratory").c2("Natural Gas")
                .name("Komposisi Gas").c3("% mol").c4("ASTM D1945").orderNo(1).status("Active").build();

        BlimsMasterItem p2 = BlimsMasterItem.builder()
                .id(2L).module("QMS_PARAMREG").c1("Wet Chemical").c2("Air Limbah")
                .name("BOD 5 Hari").c3("mg/L").c4("SNI 6989.72").orderNo(2).status("Active").build();

        // p1 has only VV report file
        BlimsMasterItem f1 = BlimsMasterItem.builder()
                .id(101L).module("QMS_PARAMREGFILE").parentId(1L).code("vv")
                .name("Report_VV_Gas.pdf").c1("vv-101.pdf").c6("Y").status("Active").build();

        // p2 has only KP report file
        BlimsMasterItem f2 = BlimsMasterItem.builder()
                .id(102L).module("QMS_PARAMREGFILE").parentId(2L).code("kp")
                .name("Budget_KP_BOD.pdf").c1("kp-102.pdf").c6("Y").status("Active").build();

        when(svc.masters("QMS_PARAMREG")).thenReturn(Arrays.asList(p1, p2));
        when(svc.masters("QMS_PARAMREGFILE")).thenReturn(Arrays.asList(f1, f2));

        BlimsQmsVvController ctrl = new BlimsQmsVvController(svc);
        UsernamePasswordAuthenticationToken authAdmin = new UsernamePasswordAuthenticationToken(
                "admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        ConcurrentModel model = new ConcurrentModel();
        String view = ctrl.indexKp(model, authAdmin);
        assertEquals("blims/qms-vv", view);

        assertEquals(2, model.get("totalParam"));
        assertEquals(1, model.get("sudahCount")); // only p2 has 'kp' file
        assertEquals(1, model.get("belumCount")); // p1 doesn't have 'kp' file

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) model.get("rows");
        assertNotNull(rows);
        assertNull(rows.get(0).get("file")); // p1 has no kp file
        assertNotNull(rows.get(1).get("file")); // p2 has kp file

        // Test Thymeleaf rendering with kp config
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
        String html = eng.process("blims/qms-vv", ctx);
        assertTrue(html.contains("TOTAL PARAMETER UJI"));
        assertTrue(html.contains("Sudah Ada Ketidakpastian"));
        assertTrue(html.contains("Belum Ada Ketidakpastian"));
        assertTrue(html.contains("Report Ketidakpastian"));
    }

    @Test
    void tahunHarusEmpatDigitAtauKosong() {
        assertTrue(BlimsQmsVvController.tahunValid(""));
        assertTrue(BlimsQmsVvController.tahunValid(null));
        assertTrue(BlimsQmsVvController.tahunValid("2022"));
        assertFalse(BlimsQmsVvController.tahunValid("22"));
        assertFalse(BlimsQmsVvController.tahunValid("20x2"));
        assertFalse(BlimsQmsVvController.tahunValid("1800"));
    }

    @Test
    void tanggalBerlakuDanStatus() {
        assertTrue(BlimsQmsVvController.tanggalValid(""));
        assertTrue(BlimsQmsVvController.tanggalValid("2026-01-31"));
        assertFalse(BlimsQmsVvController.tanggalValid("31/01/2026"));
        assertFalse(BlimsQmsVvController.tanggalValid("2026-02-30"));
        assertEquals("-", BlimsQmsVvController.statusBerlaku(""));
        assertEquals("Kadaluarsa", BlimsQmsVvController.statusBerlaku("2000-01-01"));
        assertEquals("Berlaku", BlimsQmsVvController.statusBerlaku("2999-01-01"));
    }
}
