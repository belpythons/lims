package com.badak.laboratory.blims;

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

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class BlimsQmsFeedbackControllerTest {

    @Test
    public void testCustomerFeedbackAnnualLandingAndRendering() {
        BlimsService svc = mock(BlimsService.class);
        BlimsQmsCsat csat = mock(BlimsQmsCsat.class);

        BlimsMasterItem s2024 = BlimsMasterItem.builder()
                .id(1L)
                .module("QMS_SURVEY")
                .code("CS-2024")
                .name("Customer Satisfaction Survey 2024")
                .c1("2024")
                .num1(4.35)
                .num2(45.0)
                .status("Published")
                .orderNo(202401)
                .build();

        BlimsMasterItem s2025 = BlimsMasterItem.builder()
                .id(2L)
                .module("QMS_SURVEY")
                .code("CS-2025")
                .name("Customer Satisfaction Survey 2025")
                .c1("2025")
                .num1(4.51)
                .num2(59.0)
                .status("Published")
                .orderNo(202501)
                .build();

        when(svc.masters("QMS_SURVEY")).thenReturn(Arrays.asList(s2024, s2025));
        when(svc.masters("QMS_FEEDBACK")).thenReturn(Collections.emptyList());
        when(svc.save(any(BlimsMasterItem.class))).thenAnswer(inv -> inv.getArgument(0));

        BlimsQmsFeedbackController controller = new BlimsQmsFeedbackController(svc, csat);
        UsernamePasswordAuthenticationToken adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "x", Collections.singletonList(new SimpleGrantedAuthority("ROLE_ADMIN")));

        // 1. Test list() model
        ConcurrentModel model = new ConcurrentModel();
        String view = controller.list(model, adminAuth);
        assertEquals("blims/qms-cr-years", view);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> cards = (List<Map<String, Object>>) model.get("cards");
        assertNotNull(cards);
        assertTrue(cards.size() >= 2, "Harus memuat minimal tahun 2024 dan 2025");
        // Urutan menurun
        assertTrue((Integer) cards.get(0).get("year") > (Integer) cards.get(cards.size() - 1).get("year"));

        // 2. Test template rendering
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();

        WebContext ctx = new WebContext(new MockHttpServletRequest(sc), new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        String html = eng.process(view, ctx);

        assertTrue(html.contains("Customer Related"), "Halaman harus memuat judul Customer Related");
        assertTrue(html.contains("2024"), "Kartu tahun 2024 harus tampil");
        assertTrue(html.contains("2025"), "Kartu tahun 2025 harus tampil");
        assertTrue(html.contains("Customer Satisfaction Survey 2025"), "Judul survei harus tampil di kartu");

        // 3. Test addYear POST
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        String redirect = controller.addYear(2027, adminAuth, ra);
        assertEquals("redirect:/qms/p/customer-feedback/year/2027", redirect);
    }
}
