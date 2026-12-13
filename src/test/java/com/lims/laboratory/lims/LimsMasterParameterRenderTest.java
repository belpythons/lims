package com.lims.laboratory.lims;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.ui.ConcurrentModel;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Master Parameter terpusat (13 Okt 2026): halaman benar-benar dirender dengan
 * data contoh, kedua tab, supaya galat template ketahuan sebelum deploy.
 */
class LimsMasterParameterRenderTest {

    private static String render(String tpl, ConcurrentModel model) {
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();
        MockHttpServletRequest req = new MockHttpServletRequest(sc);
        req.setContextPath("/lims");
        WebContext ctx = new WebContext(req, new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        return eng.process(tpl, ctx);
    }

    private static LimsParamAdminController controller() {
        LimsService svc = mock(LimsService.class);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.allTests()).thenReturn(Collections.emptyList());
        when(svc.masters("TEST")).thenReturn(Arrays.asList(
                LimsMasterItem.builder().id(1L).module("TEST").code("PH").name("pH").c4("-").num1(6.5).num2(8.5).build(),
                LimsMasterItem.builder().id(2L).module("TEST").code("COND").name("Conductivity").c4("uS/cm").build()));
        when(svc.masters("SUBSTANCE")).thenReturn(Arrays.asList(
                LimsMasterItem.builder().id(10L).module("SUBSTANCE").code("WL-P31-BW").name("Boiler Water")
                        .c1("Water").c2("PH,COND").c3("Plant 31").c4("Boiler").c5("BW-1").c6("Utilities").c8("MP").status("Active").build(),
                LimsMasterItem.builder().id(12L).module("SUBSTANCE").code("LAMA-01").name("Titik Lama").c1("Water").status("Active").build(),
                LimsMasterItem.builder().id(11L).module("SUBSTANCE").code("1E-1").name("Feed Gas")
                        .c1("Gas").c7("Train E").c6("Process Train").c8("MP").status("Active").build()));
        when(svc.masters("SAMPLETYPE")).thenReturn(Arrays.asList(
                LimsMasterItem.builder().id(133L).module("SAMPLETYPE").name("Water").status("Active").build()));
        when(svc.masters(LimsSpecTitik.MOD)).thenReturn(Arrays.asList(
                LimsMasterItem.builder().module(LimsSpecTitik.MOD).code("WL-P31-BW").c1("PH").num1(9.0).num2(11.0).c2("24").build()));
        return new LimsParamAdminController(svc, new LimsSpecTitik(svc));
    }

    private static Authentication admin() {
        return new UsernamePasswordAuthenticationToken("admin", "x",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @Test
    void tabDaftarTerpusat() {
        ConcurrentModel m = new ConcurrentModel();
        String v = controller().index(null, null, null, null, m, admin());
        String html = render(v, m);
        assertTrue(html.contains("New Register"));
        assertTrue(html.contains("WL-P31-BW"));
        assertTrue(html.contains("9 – 11"), "spesifikasi khusus titik tampil");
        assertTrue(html.contains("1440 menit"), "TAT 24 jam tampil dalam menit (16-10)");
        assertTrue(html.contains("Train E"));
        assertTrue(html.contains(">Uncertainty<") && html.contains(">LoQ<"), "kolom tautan QMS");
        assertTrue(html.contains("id=\"fMetode\""));
        assertTrue(html.contains("name=\"berkasVv\"") && html.contains("multipart/form-data"), "VV & Uncertainty = upload");
        assertTrue(html.contains("id=\"fType\" list=\"dlType\""), "Sample Type = isian");
        assertTrue(html.contains("<datalist id=\"dlArea\">"));
        assertTrue(html.contains("belum ada parameter"), "titik tanpa parameter tetap tampil");
        assertTrue(html.contains("/lims/laboratory/access/parameter/daftar"));
        assertFalse(html.contains("LAMA-01"), "titik lama disembunyikan");
        assertTrue(html.contains("1 sample point lama"));
        ConcurrentModel m2 = new ConcurrentModel();
        String html2 = render(controller().index(null, null, null, "1", m2, admin()), m2);
        assertTrue(html2.contains("LAMA-01"), "?lama=1 menampilkan titik lama");
    }

    @Test
    void tabKodeParameter() {
        ConcurrentModel m = new ConcurrentModel();
        String v = controller().index(null, null, "kode", null, m, admin());
        String html = render(v, m);
        assertTrue(html.contains("Nonaktifkan"));
        assertTrue(html.contains("Conductivity"));
        ConcurrentModel m3 = new ConcurrentModel();
        String html3 = render(controller().index(null, null, "kodesampel", null, m3, admin()), m3);
        assertTrue(html3.contains("B26-304-0001"), "tab Kode Sampel tampil");
    }

    @Test
    void adminLainHanyaLihat() {
        ConcurrentModel m = new ConcurrentModel();
        Authentication adminBiasa = new UsernamePasswordAuthenticationToken("otheradmin", "x",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")));
        java.util.Set<String> simpan = LimsParamAdminController.EDITOR;
        LimsParamAdminController.EDITOR = new java.util.LinkedHashSet<>(Collections.singletonList("admin"));
        String html;
        try {
            html = render(controller().index(null, null, null, null, m, adminBiasa), m);
        } finally {
            LimsParamAdminController.EDITOR = simpan;
        }
        assertTrue(html.contains("WL-P31-BW"), "tetap bisa melihat");
        assertFalse(html.contains("onclick=\"pdBuka(null)\""), "bukan editor: tanpa tombol New Register");
        assertTrue(html.contains("Hanya-lihat"));
    }
}
