package com.badak.laboratory.blims;

import static org.mockito.ArgumentMatchers.*;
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

/** Render 4 halaman Laboratorium Subkontrak + cek nilai evaluasi FL/CTR.03. */
class BlimsQmsSubkControllerTest {
    @Test
    void render() throws Exception {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem y = BlimsMasterItem.builder().id(1L).module("QMS_SUBK").c1("2026").build();
        BlimsMasterItem r = BlimsMasterItem.builder().id(2L).module("QMS_SUBKROW").parentId(1L)
                .c1("PT Mutuagung Lestari").c2("Jl. Raya Bogor No. 19 KM-33, Cimanggis – Depok").c3("(021) 8740202")
                .description("Laboratorium Penguji dan Kalibrasi").build();
        BlimsMasterItem f = BlimsMasterItem.builder().id(3L).module("QMS_SUBKFILE").parentId(2L).code("sow").name("sow.pdf").c6("Y").c3("admin").c4("2026-09-24 10:00").status("Active").build();
        BlimsMasterItem e = BlimsMasterItem.builder().id(4L).module("QMS_SUBKEVAL").parentId(2L).code("FL/CTR.03/01/2026").c1("2026-12-31").c2("5,5,4,5,4,5").c5("Liesli|Day Supervisor").c6("Ronggo|Laboratory & EC Manager").num1(4.7).build();
        when(svc.masters("QMS_SUBK")).thenReturn(Arrays.asList(y));
        when(svc.master(1L)).thenReturn(y);
        when(svc.master(2L)).thenReturn(r);
        when(svc.children("QMS_SUBKROW", 1L)).thenReturn(Arrays.asList(r));
        when(svc.children("QMS_SUBKFILE", 2L)).thenReturn(Arrays.asList(f));
        when(svc.children("QMS_SUBKEVAL", 2L)).thenReturn(Arrays.asList(e));
        BlimsQmsSubkController c = new BlimsQmsSubkController(svc);
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken("admin", "x", Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/"); res.setSuffix(".html"); res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine(); eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();
        String[][] pages = {{"list"}, {"year"}, {"row"}, {"print"}};
        for (String[] p : pages) {
            ConcurrentModel m = new ConcurrentModel();
            String view = p[0].equals("list") ? c.list(m, auth) : p[0].equals("year") ? c.year(1L, m, auth)
                    : p[0].equals("row") ? c.row(2L, m, auth) : c.print(2L, m);
            WebContext ctx = new WebContext(new MockHttpServletRequest(sc), new MockHttpServletResponse(), sc, Locale.US, m.asMap());
            String html = eng.process(view, ctx);
            if (p[0].equals("year")) {
                org.junit.jupiter.api.Assertions.assertTrue(html.contains("Nama Perusahaan / Instansi"));
                org.junit.jupiter.api.Assertions.assertTrue(html.contains("No. Telp/Fax"));
                org.junit.jupiter.api.Assertions.assertTrue(html.contains("Laboratorium Penguji dan Kalibrasi"));
            }
            if (p[0].equals("print")) {
                org.junit.jupiter.api.Assertions.assertEquals(6, html.split("<td class=\"c\">X</td>", -1).length - 1);
                org.junit.jupiter.api.Assertions.assertTrue(html.contains("Sangat Baik &amp; Mampu"));
                org.junit.jupiter.api.Assertions.assertTrue(html.contains("31 Desember 2026"));
            }
        }
        org.junit.jupiter.api.Assertions.assertEquals("Baik & Mampu", BlimsQmsSubkController.kategori(3.0));
        org.junit.jupiter.api.Assertions.assertEquals("Kurang & Tidak Mampu", BlimsQmsSubkController.kategori(1.9));
    }
}
