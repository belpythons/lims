package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.*;
import org.springframework.ui.ConcurrentModel;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Ringkasan dashboard QMS ("QMS Control Center", revisi DASHBOARD 28 Sep 2026)
 * harus benar-benar TERENDER - sama alasannya dengan BlimsQmsCsatHalamanTahunTest:
 * satu ekspresi Thymeleaf yang salah membuat seluruh halaman /qms tidak bisa
 * dibuka sementara uji lain tetap hijau.
 */
class BlimsQmsControlCenterTest {

    private static BlimsMasterItem item(String module, String status, String c1, String c2, String c4) {
        return BlimsMasterItem.builder().id(Long.valueOf(new Random().nextInt(100000)))
                .module(module).name(module + " contoh").status(status)
                .c1(c1).c2(c2).c4(c4).build();
    }

    private static ConcurrentModel modelRingkas(boolean kosong) {
        BlimsService svc = mock(BlimsService.class);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        LocalDate hariIni = LocalDate.now();
        if (!kosong) {
            String bln = hariIni.toString();
            when(svc.masters("QMS_DOC")).thenReturn(Arrays.asList(
                    item("QMS_DOC", "Active", null, null, null), item("QMS_DOC", "Expired", null, null, null)));
            when(svc.masters("QMS_DOCLOG")).thenReturn(Arrays.asList(item("QMS_DOCLOG", "Logged", "admin", bln, null)));
            when(svc.masters("QMS_AUDIT")).thenReturn(Arrays.asList(item("QMS_AUDIT", "Planned", "2026", null, null)));
            when(svc.masters("QMS_FINDING")).thenReturn(Arrays.asList(item("QMS_FINDING", "Active", null, null, "Open")));
            when(svc.masters("QMS_TRAINING")).thenReturn(Arrays.asList(
                    item("QMS_TRAINING", "Planned", null, null, null), item("QMS_TRAINING", "Completed", null, null, null)));
            when(svc.masters("QMS_METODE")).thenReturn(Arrays.asList(
                    item("QMS_METODE", "Active", "TKI", null, null), item("QMS_METODE", "Active", "TKPA", null, null)));
            when(svc.masters("QMS_PTFOLDER")).thenReturn(Arrays.asList(item("QMS_PTFOLDER", "Active", "UP", "2024", null)));
            when(svc.masters("QMS_VENDORDOC")).thenReturn(Arrays.asList(item("QMS_VENDORDOC", "Verified", "2024", null, null)));
            when(svc.masters("QMS_KUM")).thenReturn(Arrays.asList(item("QMS_KUM", "Draft", "2026", null, null)));
        }
        BlimsMntController mnt = mock(BlimsMntController.class);
        when(mnt.ringkasSemua()).thenReturn(new ArrayList<Map<String, Object>>());

        ConcurrentModel model = new ConcurrentModel();
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "");
        model.addAttribute("tab", "ringkas");
        model.addAttribute("todayLabel", "Senin");
        model.addAttribute("displayName", "Admin");
        Map<String, Object> kpi = new LinkedHashMap<String, Object>();
        for (String k : new String[]{"docActive", "docExpiring", "auditUpcoming", "findingOpen",
                                     "feedback", "vendorDue", "ptUpcoming"}) {
            kpi.put(k, Integer.valueOf(0));
        }
        model.addAttribute("kpi", kpi);
        for (String k : new String[]{"activities", "documents", "findings", "feedbacks", "alerts", "pts"}) {
            model.addAttribute(k, new ArrayList<Object>());
        }
        new BlimsQmsDashboardTabs(svc, mock(BlimsQmsController.class), mnt).kendali(model, hariIni);
        return model;
    }

    private static String render(ConcurrentModel model) {
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();
        WebContext ctx = new WebContext(new MockHttpServletRequest(sc),
                new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        return eng.process("blims/qms-dashboard", ctx);
    }

    @Test
    void controlCenterTerenderDenganData() {
        String html = render(modelRingkas(false));
        assertTrue(html.contains("QMS Control Center"));
        for (String id : new String[]{"ccTrenC", "ccDocC", "ccAuditC", "ccTrainC", "ccMetodeC", "ccPtC", "ccVendorC"}) {
            assertTrue(html.contains("id=\"" + id + "\""), "kanvas grafik hilang: " + id);
        }
        assertTrue(html.contains("var cc"), "data grafik ikut dirender");
    }

    @Test
    void controlCenterTerenderSaatSemuaModulKosong() {
        String html = render(modelRingkas(true));
        assertTrue(html.contains("QMS Control Center"));
        assertTrue(html.contains("Belum ada aktivitas tahun ini"));
        assertFalse(html.contains("id=\"ccTrenC\""), "grafik kosong tidak digambar");
    }
}
