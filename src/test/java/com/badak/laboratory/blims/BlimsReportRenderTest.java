package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.ui.ConcurrentModel;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/** View Report (template Lab 16-10): dirender dengan data contoh, rutin & non-rutin. */
class BlimsReportRenderTest {

    private static String render(ConcurrentModel model) {
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();
        MockHttpServletRequest req = new MockHttpServletRequest(sc);
        req.setContextPath("/blims");
        WebContext ctx = new WebContext(req, new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        return eng.process("blims/report", ctx);
    }

    private static ConcurrentModel model(boolean rutin) {
        BlimsSample s = new BlimsSample();
        s.setId(527L);
        s.setSampleCode(rutin ? "B26-300-5011" : "B26-300-0002");
        s.setBatchCode(rutin ? "RLS-2026-05008" : "RLS-2026-00011");
        s.setSampleType("Water");
        s.setSubmitterCode("Rika Mustika");
        s.setDescription("Rutin KAMIS Pagi - Boiler Feed Water");
        s.setPlant("Plant 31");
        s.setUnitName("Boiler");
        s.setSubUnit("Boiler Feed Water");
        s.setTimeSampled("08:00");
        s.setDateOfSampling(LocalDate.of(2026, 10, 16));
        s.setAnalyst("Ika Dalu prasetyawan");
        s.setAnalysisType(rutin ? "Rutin" : "Non Rutin");
        s.setStatus("Approved");
        BlimsSampleTest t1 = BlimsSampleTest.builder().id(1L).testCode("W-PH-C").description("pH").result("9").build();
        BlimsSampleTest t2 = BlimsSampleTest.builder().id(2L).testCode("W-COND-A").description("Conductivity").result("5").resultUnits("µmhos/cm").build();
        BlimsSampleTest t3 = BlimsSampleTest.builder().id(3L).testCode("W-SIO2-B").description("Silica, SiO₂").result("0.05").resultUnits("mg/L").build();
        List<BlimsSampleTest> tests = Arrays.asList(t1, t2, t3);
        Map<Long, String> spec = new LinkedHashMap<>();
        spec.put(1L, "8.3 – 9");
        spec.put(2L, "≤ 5");
        spec.put(3L, "≤ 0.02");
        Map<Long, Boolean> off = new LinkedHashMap<>();
        off.put(1L, false);
        off.put(2L, false);
        off.put(3L, true);
        ConcurrentModel m = new ConcurrentModel();
        m.addAttribute("active", "approval");
        m.addAttribute("sample", s);
        m.addAttribute("tests", tests);
        m.addAttribute("specByTest", spec);
        m.addAttribute("offSpecByTest", off);
        m.addAttribute("unitByTest", new LinkedHashMap<String, String>());
        m.addAttribute("tglAnalisis", "16 Oktober 2026");
        m.addAttribute("pengawas", "admin");
        m.addAttribute("tglTerbit", "16 Oktober 2026");
        m.addAttribute("tglSampling", "16 Oktober 2026");
        m.addAttribute("noLhu", s.getKodeTampil() + "/BP32/2026");
        return m;
    }

    @Test
    void reportRutinDanNonRutin() throws Exception {
        String rutin = render(model(true));
        String non = render(model(false));
        String keluar = System.getProperty("blims.report.render-out");
        if (keluar != null && !keluar.isEmpty()) {
            Files.write(Paths.get(keluar, "report-rutin.html"), rutin.getBytes(StandardCharsets.UTF_8));
            Files.write(Paths.get(keluar, "report-non.html"), non.getBytes(StandardCharsets.UTF_8));
        }
        assertTrue(rutin.contains(">SUMMARY OF REPORT<"));
        assertFalse(rutin.contains("class=\"lhu-nr\""), "rutin tanpa label NON ROUTINE");
        assertTrue(non.contains(">LAPORAN HASIL UJI<") && non.contains("class=\"lhu-nr\"") && non.contains("Ronggo Ahmad Wikanswasto"));
    }
}
