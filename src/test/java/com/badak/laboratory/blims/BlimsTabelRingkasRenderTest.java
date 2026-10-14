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
        BlimsSample d = BlimsSample.builder().id(4L).sampleCode(BlimsSample.kodeSementara()).batchCode("RLS-2026-00099").status("Submitted").build();
        return Arrays.asList(a, b, c, d);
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
        assertFalse(html.contains(">TMP-"), "kode sementara tidak tampil");
    }

    @Test
    void registerSampleList() {
        ConcurrentModel m = new ConcurrentModel();
        m.addAttribute("active", "register");
        m.addAttribute("tab", "single");
        m.addAttribute("batchSamples", contoh());
        m.addAttribute("substNames", new HashMap<String, String>());
        m.addAttribute("opsiArea", Arrays.asList("Utilities", "Area Isian Admin"));
        m.addAttribute("titikMaster", Arrays.asList(BlimsMasterItem.builder().code("WL-P31-BW-B1").name("BOILER WATER - BOILER #1")
                .c1("Water").c6("Utilities").c3("Plant #31").c4("BOILER WATER").c5("BOILER #1").c8("MP").build()));
        String html = render("blims/register", m);
        assertTrue(html.contains("xl-stico"));
        assertTrue(html.contains("g-lain"), "status tak dikenal tetap tampil netral");
        assertTrue(html.contains("Sample Area"));
        assertTrue(html.contains(".xl-stage.g-recv"), "CSS warna tahap ikut dimuat");
        assertTrue(html.contains("data-code=\"WL-P31-BW-B1\""), "titik master untuk dropdown bertingkat");
        assertTrue(html.contains("id=\"mpUnit\""));
    }

    private static ConcurrentModel dasar(String active) {
        ConcurrentModel m = new ConcurrentModel();
        m.addAttribute("active", active);
        m.addAttribute("samples", contoh());
        m.addAttribute("substances", Collections.emptyList());
        m.addAttribute("substNames", new HashMap<String, String>());
        for (String b : new String[]{"adminSekarang", "canValidate", "selectedSudah", "canApprove", "canWrite"}) {
            m.addAttribute(b, Boolean.FALSE);
        }
        return m;
    }

    @Test
    void preparation() {
        String html = render("blims/preparation", dasar("preparation"));
        assertTrue(html.contains("class=\"pr-cb\""), "checklist");
        assertFalse(html.contains("onclick=\"xlChangeSubstance();"));
        assertTrue(html.contains("id=\"xlEsModal\""));
        assertTrue(html.contains("xl-ringkas"));
        assertTrue(html.contains("xl-stico"));
        assertTrue(html.contains("100 ml"));
        assertFalse(html.contains("null null"));
    }

    @Test
    void resultEntry() {
        String html = render("blims/result-entry", dasar("result-entry"));
        assertTrue(html.contains("xl-ringkas"));
        assertTrue(html.contains("xl-stico"));
        assertFalse(html.contains("null null"));
    }

    @Test
    void sampleApproval() {
        String html = render("blims/sample-approval", dasar("sample-approval"));
        assertTrue(html.contains("xl-ringkas"));
        assertTrue(html.contains("xl-stico"));
    }

    @Test
    void validationOnSpec() {
        ConcurrentModel m = dasar("validation");
        List<BlimsSample> c = contoh();
        m.addAttribute("belum", c.subList(0, 1));
        m.addAttribute("sudah", c.subList(1, 3));
        java.util.Map<Long, String> lolos = new HashMap<Long, String>();
        lolos.put(1L, "1/2");
        lolos.put(2L, "3/3");
        java.util.Map<Long, Boolean> off = new HashMap<Long, Boolean>();
        off.put(1L, Boolean.TRUE);
        off.put(2L, Boolean.FALSE);
        m.addAttribute("lolosDari", lolos);
        m.addAttribute("adaOffSpec", off);
        m.addAttribute("validatorInfo", new HashMap<Long, String>());
        String html = render("blims/validation", m);
        assertTrue(html.contains(">On Spec<"));
        assertFalse(html.contains(">Lolos<"));
        assertTrue(html.contains("va-lolos-off"), "sample dengan off-spec berwarna merah");
        assertTrue(html.contains("va-lolos-ok"));
    }

    @Test
    void labelPerParameter() {
        ConcurrentModel m = new ConcurrentModel();
        java.util.Map<String, String> l = new java.util.LinkedHashMap<>();
        l.put("barcode", "data:image/png;base64,AAAA"); l.put("kode", "B26-301-0001");
        l.put("jenis", "Gas"); l.put("subUnit", "Feed Gas"); l.put("parameter", "Methane");
        m.addAttribute("label", Arrays.asList(l, l));
        m.addAttribute("dilewati", Arrays.asList("RLS-2026-00099"));
        String html = render("blims/reception-labels", m);
        assertTrue(html.contains("B26-301-0001") && html.contains("Methane") && html.contains("Feed Gas"));
        assertTrue(html.contains("RLS-2026-00099"), "sample belum diterima disebut");
    }

    @Test
    void receptionTanpaChangeSubstance() {
        ConcurrentModel m = dasar("reception");
        m.addAttribute("tab", "allocation");
        String html = render("blims/reception", m);
        assertFalse(html.contains("onclick=\"xlChangeSubstance();"), "tombol Change Substance dihapus");
        assertTrue(html.contains("rcEditSample()") && html.contains("rcCetakLabel()"));
        assertTrue(html.contains("id=\"xlEsModal\""), "popup Edit Sample bersama");
    }
}
