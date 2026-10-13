package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.ui.ConcurrentModel;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/** Tabel ringkas Reception & Sample List Register (13 Okt 2026): ikon status, ukuran sample. */
class BlimsTabelRingkasRenderTest {

    private static String render(String tpl, ConcurrentModel model) {
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        eng.addDialect(new org.thymeleaf.extras.java8time.dialect.Java8TimeDialect());
        MockServletContext sc = new MockServletContext();
        MockHttpServletRequest req = new MockHttpServletRequest(sc);
        req.setContextPath("/blims");
        WebContext ctx = new WebContext(req, new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        return eng.process(tpl, ctx);
    }

    private static List<BlimsSample> contoh() {
        BlimsSample a = BlimsSample.builder().id(1L).sampleCode("WL-P31-BW-2026-0002").batchCode("RLS-2026-00008")
                .substanceCode("WL-P31-BW").status("Received").sampleSize(100.0).sizeUnit("ml")
                .containerType("Bottle").dateOfSampling(LocalDate.of(2026, 10, 5)).build();
        BlimsSample b = BlimsSample.builder().id(2L).sampleCode("1E-1-2026-0005").batchCode("RLS-2026-00009")
                .substanceCode("1E-1").status("Status Aneh").sampleSize(2.5).build();
        BlimsSample c = BlimsSample.builder().id(3L).sampleCode("X-1").status("Approved").build();
        return Arrays.asList(a, b, c);
    }

    @Test
    void reception() {
        ConcurrentModel m = new ConcurrentModel();
        m.addAttribute("active", "reception");
        m.addAttribute("tab", "allocation");
        m.addAttribute("samples", contoh());
        m.addAttribute("substances", Collections.emptyList());
        String html = render("blims/reception", m);
        assertTrue(html.contains("xl-stico"), "status jadi ikon");
        assertTrue(html.contains("inventory_2"), "ikon Received");
        assertTrue(html.contains("100 ml"));
        assertTrue(html.contains("2.5"));
        assertFalse(html.contains("null null"), "ukuran kosong tidak tampil 'null null'");
        assertFalse(html.contains("class=\"re-progres\""), "kolom Sample progress dibuang");
        assertFalse(html.contains("MUSTAHIL disuruh membungkus"), "sisa komentar rusak tidak lagi tampil");
    }

    @Test
    void registerSampleList() {
        ConcurrentModel m = new ConcurrentModel();
        m.addAttribute("active", "register");
        m.addAttribute("tab", "single");
        m.addAttribute("batchSamples", contoh());
        m.addAttribute("substNames", new HashMap<String, String>());
        String html = render("blims/register", m);
        assertTrue(html.contains("xl-stico"));
        assertTrue(html.contains("g-lain"), "status tak dikenal tetap tampil netral");
        assertTrue(html.contains("Sample Area"));
        assertTrue(html.contains(".xl-stage.g-recv"), "CSS warna tahap ikut dimuat");
    }
}
