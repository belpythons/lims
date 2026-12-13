package com.lims.laboratory.lims;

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

class LimsQmsAcuanControllerTest {

    @Test
    void testLandingFiveCards() {
        LimsService svc = mock(LimsService.class);
        LimsMasterItem a1 = LimsMasterItem.builder().id(1L).module("QMS_ACUAN").code("SNI").c1("SNI 01").name("Standar 1").orderNo(1).status("Active").build();
        LimsMasterItem a2 = LimsMasterItem.builder().id(2L).module("QMS_ACUAN").code("ASTM").c1("ASTM D1945").name("Gas Analysis").orderNo(1).status("Active").build();
        when(svc.masters("QMS_ACUAN")).thenReturn(Arrays.asList(a1, a2));
        when(svc.masters("QMS_ACUANFILE")).thenReturn(Arrays.asList());

        LimsQmsAcuanController ctrl = new LimsQmsAcuanController(svc);
        UsernamePasswordAuthenticationToken authAdmin = new UsernamePasswordAuthenticationToken(
                "admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        ConcurrentModel model = new ConcurrentModel();
        String view = ctrl.index(model, authAdmin);
        assertEquals("lims/qms-acuan", view);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> cards = (List<Map<String, Object>>) model.get("cards");
        assertNotNull(cards);
        assertEquals(5, cards.size());
        assertEquals("SNI", cards.get(0).get("kode"));
        assertEquals("ASTM", cards.get(1).get("kode"));
        assertEquals("GPA", cards.get(2).get("kode"));
        assertEquals("SM", cards.get(3).get("kode"));
        assertEquals("ISO", cards.get(4).get("kode"));

        assertEquals(1, cards.get(0).get("count"));
        assertEquals(1, cards.get(1).get("count"));
        assertEquals(0, cards.get(2).get("count"));
    }

    @Test
    void testFolderTabelAndRendering() {
        LimsService svc = mock(LimsService.class);
        LimsMasterItem doc1 = LimsMasterItem.builder()
                .id(10L).module("QMS_ACUAN").code("ASTM")
                .c1("ASTM D1945-14").name("Standard Test Method for Analysis of Natural Gas")
                .c2("2014").c3("1").c4("15/04/2014").description("Metode GC")
                .orderNo(1).status("Active").build();

        LimsMasterItem doc2 = LimsMasterItem.builder()
                .id(11L).module("QMS_ACUAN").code("ASTM")
                .c1("ASTM D3588-98").name("Standard Practice for Calculating Heat Value")
                .c2("1998").c3("2").c4("10/10/1998").description("Metode perhitungan nilai kalor")
                .orderNo(2).status("Withdrawn").build();

        when(svc.masters("QMS_ACUAN")).thenReturn(Arrays.asList(doc1, doc2));
        when(svc.masters("QMS_ACUANFILE")).thenReturn(Arrays.asList());

        LimsQmsAcuanController ctrl = new LimsQmsAcuanController(svc);
        UsernamePasswordAuthenticationToken authAdmin = new UsernamePasswordAuthenticationToken(
                "admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        ConcurrentModel model = new ConcurrentModel();
        String view = ctrl.folder("ASTM", model, authAdmin);
        assertEquals("lims/qms-acuan-tabel", view);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) model.get("rows");
        assertNotNull(rows);
        assertEquals(2, rows.size());
        assertEquals("ASTM D1945-14", rows.get(0).get("docno"));
        assertEquals("1", rows.get(0).get("noTerbit"));
        assertEquals("Active", rows.get(0).get("status"));
        assertEquals("Withdrawn", rows.get(1).get("status"));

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
        String html = eng.process("lims/qms-acuan-tabel", ctx);
        assertTrue(html.contains("No. Terbit"));
        assertTrue(html.contains("Status"));
        assertTrue(html.contains("tr class=\"flt\""));
        assertTrue(html.contains("ASTM D1945-14"));
        assertTrue(html.contains("st-active"));
        assertTrue(html.contains("st-withdrawn"));
    }

    @Test
    void testLegacyMigrationIdempotent() {
        LimsService svc = mock(LimsService.class);

        LimsMasterItem legacyFile = LimsMasterItem.builder()
                .id(100L).module("QMS_ACUANFILE").code("GPA")
                .c2("GPA 2145").description("Table of Physical Properties")
                .name("GPA 2145.pdf").c1("gpa-2145.pdf")
                .parentId(null).build();

        List<LimsMasterItem> files = new ArrayList<>(Arrays.asList(legacyFile));
        List<LimsMasterItem> entries = new ArrayList<>();

        when(svc.masters("QMS_ACUANFILE")).thenReturn(files);
        when(svc.masters("QMS_ACUAN")).thenReturn(entries);
        when(svc.save(any(LimsMasterItem.class))).thenAnswer(inv -> {
            LimsMasterItem it = inv.getArgument(0);
            if (it.getId() == null) it.setId(200L);
            if ("QMS_ACUAN".equals(it.getModule())) entries.add(it);
            return it;
        });

        LimsQmsAcuanController ctrl = new LimsQmsAcuanController(svc);
        ctrl.migrateLegacyAcuanFiles();

        assertEquals(1, entries.size());
        assertEquals("GPA", entries.get(0).getCode());
        assertEquals("GPA 2145", entries.get(0).getC1());
        assertEquals("Table of Physical Properties", entries.get(0).getName());
        assertEquals("ACUANFILE:100", entries.get(0).getC5());
        assertEquals(200L, legacyFile.getParentId());

        // Run second time -> no duplicate entry
        ctrl.migrateLegacyAcuanFiles();
        assertEquals(1, entries.size());
    }

    @Test
    void testAdminOnlyAuthorization() {
        LimsService svc = mock(LimsService.class);
        LimsQmsAcuanController ctrl = new LimsQmsAcuanController(svc);

        UsernamePasswordAuthenticationToken authUser = new UsernamePasswordAuthenticationToken(
                "user", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_USER")));
        UsernamePasswordAuthenticationToken authAdmin = new UsernamePasswordAuthenticationToken(
                "admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        // 1. Non-admin add -> rejected
        String r1 = ctrl.add("SNI", "SNI 19-0428-1998", "Petunjuk pengambilan contoh", "1998", "1", "01/01/1998", "", "Active", authUser, ra);
        assertTrue(r1.contains("/qms/acuan/SNI"));
        assertNotNull(ra.getFlashAttributes().get("err"));
        verify(svc, never()).save(any(LimsMasterItem.class));

        // 2. Admin add -> allowed
        RedirectAttributesModelMap raAdmin = new RedirectAttributesModelMap();
        when(svc.masters("QMS_ACUAN")).thenReturn(Arrays.asList());
        String r2 = ctrl.add("SNI", "SNI 19-0428-1998", "Petunjuk pengambilan contoh", "1998", "1", "01/01/1998", "", "Active", authAdmin, raAdmin);
        assertTrue(r2.contains("/qms/acuan/SNI"));
        assertNotNull(raAdmin.getFlashAttributes().get("msg"));
        verify(svc, times(1)).save(any(LimsMasterItem.class));

        // 3. Non-admin delete -> rejected
        LimsMasterItem entry = LimsMasterItem.builder().id(50L).module("QMS_ACUAN").code("SNI").build();
        when(svc.master(50L)).thenReturn(entry);
        RedirectAttributesModelMap raDel = new RedirectAttributesModelMap();
        ctrl.deleteEntry(50L, authUser, raDel);
        assertNotNull(raDel.getFlashAttributes().get("err"));
        verify(svc, never()).deleteMaster(50L);
    }

    @Test
    void testExtStdMigrationAndMenuRemoval() {
        // 1. Menu check
        List<LimsQmsController.Cat> menu = LimsQmsController.menu();
        LimsQmsController.Cat methodCat = null;
        for (LimsQmsController.Cat c : menu) {
            if ("method".equals(c.slug)) methodCat = c;
        }
        assertNotNull(methodCat);
        assertEquals(4, methodCat.items.size());
        for (String[] item : methodCat.items) {
            assertNotEquals("standar-eksternal", item[0]);
        }

        // 2. Redirect check
        LimsService svc = mock(LimsService.class);
        LimsQmsAcuanController ctrl = new LimsQmsAcuanController(svc);
        assertEquals("redirect:/qms/p/standar-acuan", ctrl.redirectExtStd());

        // 3. Migration check
        LimsMasterItem ext1 = LimsMasterItem.builder()
                .id(10L).module("QMS_EXTSTD").code("ASTM D1945-14").c1("ASTM")
                .name("Gas Chromatography").c2("2014").c3("Berlaku").build();

        LimsMasterItem extFile1 = LimsMasterItem.builder()
                .id(1001L).module("QMS_EXTSTDFILE").parentId(10L).code("ASTM D1945-14")
                .name("ASTM_D1945.pdf").c1("astm-d1945.pdf").build();

        LimsMasterItem ext2 = LimsMasterItem.builder()
                .id(20L).module("QMS_EXTSTD").code("SNI 6989.2:2019").c1("SNI")
                .name("COD Test").c2("2019").c3("Ditarik").build();

        LimsMasterItem ext3 = LimsMasterItem.builder()
                .id(30L).module("QMS_EXTSTD").code("XYZ-999").c1("UNKNOWN_BODY")
                .name("Unknown Standard").c2("2020").c3("Berlaku").build();

        List<LimsMasterItem> extList = Arrays.asList(ext1, ext2, ext3);
        List<LimsMasterItem> extFileList = Arrays.asList(extFile1);
        List<LimsMasterItem> acuanEntries = new ArrayList<>();
        List<LimsMasterItem> acuanFiles = new ArrayList<>();

        when(svc.masters("QMS_EXTSTD")).thenReturn(extList);
        when(svc.masters("QMS_EXTSTDFILE")).thenReturn(extFileList);
        when(svc.masters("QMS_ACUAN")).thenReturn(acuanEntries);
        when(svc.masters("QMS_ACUANFILE")).thenReturn(acuanFiles);

        when(svc.save(any(LimsMasterItem.class))).thenAnswer(inv -> {
            LimsMasterItem item = inv.getArgument(0);
            if (item.getId() == null) item.setId((long) (acuanEntries.size() + acuanFiles.size() + 500));
            if ("QMS_ACUAN".equals(item.getModule())) acuanEntries.add(item);
            if ("QMS_ACUANFILE".equals(item.getModule())) acuanFiles.add(item);
            return item;
        });

        ctrl.migrateLegacyExtStd();

        assertEquals(2, acuanEntries.size()); // ext1 (ASTM) & ext2 (SNI), ext3 skipped
        assertEquals("ASTM", acuanEntries.get(0).getCode());
        assertEquals("Active", acuanEntries.get(0).getStatus());
        assertEquals("EXTSTD:10", acuanEntries.get(0).getC5());

        assertEquals("SNI", acuanEntries.get(1).getCode());
        assertEquals("Withdrawn", acuanEntries.get(1).getStatus());
        assertEquals("EXTSTD:20", acuanEntries.get(1).getC5());

        assertEquals(1, acuanFiles.size());
        assertEquals("ASTM", acuanFiles.get(0).getCode());
        assertEquals("ASTM_D1945.pdf", acuanFiles.get(0).getName());

        // Idempotent test
        ctrl.migrateLegacyExtStd();
        assertEquals(2, acuanEntries.size());
        assertEquals(1, acuanFiles.size());
    }
}
