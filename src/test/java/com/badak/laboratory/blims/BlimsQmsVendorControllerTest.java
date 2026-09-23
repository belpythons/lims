package com.badak.laboratory.blims;

import static org.mockito.Mockito.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.ui.ConcurrentModel;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/** Test gabungan Vendor Document Tracking (QMS_VENDORDOC + QMS_SUBKFILE + QMS_SUBKEVAL). */
class BlimsQmsVendorControllerTest {

    @Test
    void listCombined() throws Exception {
        BlimsService svc = mock(BlimsService.class);

        // 1 manual doc
        BlimsMasterItem vdoc = BlimsMasterItem.builder().id(10L).module("QMS_VENDORDOC")
                .c1("2026").c2("PT Merck").name("Invoice Reagen").c3("Invoice").c4("inv.pdf").c5("vdoc-1.pdf").build();

        // 1 subk year + 1 subk row
        BlimsMasterItem subkYear = BlimsMasterItem.builder().id(1L).module("QMS_SUBK").c1("2026").build();
        BlimsMasterItem subkRow = BlimsMasterItem.builder().id(2L).module("QMS_SUBKROW").parentId(1L).c1("PT Sucofindo").build();

        // 2 subk files (sow + invoice)
        BlimsMasterItem fileSow = BlimsMasterItem.builder().id(20L).module("QMS_SUBKFILE").parentId(2L)
                .code("sow").name("sow_sucofindo.pdf").c1("subk-sow.pdf").c6("Y").c3("admin").c4("2026-01-15 10:00").build();
        BlimsMasterItem fileInv = BlimsMasterItem.builder().id(21L).module("QMS_SUBKFILE").parentId(2L)
                .code("invoice").name("inv_sucofindo.pdf").c1("subk-inv.pdf").c6("Y").c3("admin").c4("2026-02-10 11:00").build();

        // 1 subk eval (without signed file -> status 'Belum diunggah')
        BlimsMasterItem subkEval = BlimsMasterItem.builder().id(30L).module("QMS_SUBKEVAL").parentId(2L)
                .code("FL/CTR.03/01/2026").c1("2026-12-31").build();

        when(svc.masters("QMS_VENDORDOC")).thenReturn(Arrays.asList(vdoc));
        when(svc.masters("QMS_SUBK")).thenReturn(Arrays.asList(subkYear));
        when(svc.children("QMS_SUBKROW", 1L)).thenReturn(Arrays.asList(subkRow));
        when(svc.children("QMS_SUBKFILE", 2L)).thenReturn(Arrays.asList(fileSow, fileInv));
        when(svc.children("QMS_SUBKEVAL", 2L)).thenReturn(Arrays.asList(subkEval));

        BlimsQmsVendorController c = new BlimsQmsVendorController(svc);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken("admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        ConcurrentModel model = new ConcurrentModel();
        String view = c.list(null, null, null, null, model, auth);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) model.get("rows");
        org.junit.jupiter.api.Assertions.assertNotNull(rows);
        org.junit.jupiter.api.Assertions.assertEquals(4, rows.size());

        // Template render test
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/"); res.setSuffix(".html"); res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine(); eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();

        WebContext ctx = new WebContext(new MockHttpServletRequest(sc), new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        String html = eng.process(view, ctx);

        org.junit.jupiter.api.Assertions.assertTrue(html.contains("PT Merck"));
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("PT Sucofindo"));
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("Scope of Work (SOW)"));
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("Vendor Evaluation"));
        org.junit.jupiter.api.Assertions.assertTrue(html.contains("Belum diunggah"));
    }
}
