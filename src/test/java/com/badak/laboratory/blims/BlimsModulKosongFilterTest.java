package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import javax.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.ConcurrentModel;

/** Modul Environment Control dan Library dikosongkan sementara: dialihkan ke halaman "belum tersedia". */
class BlimsModulKosongFilterTest {

    private static BlimsModulKosongFilter filter(boolean env, boolean lib) {
        BlimsModulKosongFilter f = new BlimsModulKosongFilter();
        ReflectionTestUtils.setField(f, "envAktif", env);
        ReflectionTestUtils.setField(f, "libraryAktif", lib);
        return f;
    }

    private static MockHttpServletResponse jalan(BlimsModulKosongFilter f, String path) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/blims" + path);
        req.setContextPath("/blims");
        req.setServletPath(path);
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = new MockFilterChain();
        f.doFilter(req, res, chain);
        return res;
    }

    @Test
    void envDanLibraryDanSubhalamannyaDialihkan() throws Exception {
        for (String p : new String[]{"/env", "/env/", "/env/12", "/env/doc/3", "/library", "/library/faq", "/library/files"}) {
            MockHttpServletResponse r = jalan(filter(false, false), p);
            assertEquals(302, r.getStatus(), p);
            assertTrue(r.getRedirectedUrl().startsWith("/blims" + BlimsModulKosongFilter.HALAMAN), p + " -> " + r.getRedirectedUrl());
        }
        assertTrue(jalan(filter(false, false), "/env").getRedirectedUrl().contains("Environment+Control"));
        assertTrue(jalan(filter(false, false), "/library").getRedirectedUrl().contains("Library"));
    }

    @Test
    void modulLainDanAwalanMiripTidakTerganggu() throws Exception {
        for (String p : new String[]{"/qms", "/inv", "/mnt", "/environment-x", "/libraryx", "/modules-select"}) {
            assertEquals(200, jalan(filter(false, false), p).getStatus(), p);
        }
    }

    @Test
    void bisaDinyalakanKembaliLewatKonfigurasi() throws Exception {
        assertEquals(200, jalan(filter(true, true), "/env").getStatus());
        assertEquals(200, jalan(filter(true, true), "/library").getStatus());
        assertEquals(302, jalan(filter(true, false), "/library").getStatus(), "masing-masing modul berdiri sendiri");
    }

    @Test
    void halamanBelumTersediaTampilTanpaMemantulkanParameterBebas() {
        ConcurrentModel m = new ConcurrentModel();
        assertEquals("blims/modul-belum-tersedia", new BlimsModulKosongController().belumTersedia("<script>x</script>", m));
        assertEquals("Modul ini", m.asMap().get("nama"));
        new BlimsModulKosongController().belumTersedia("Library", m);
        assertEquals("Library", m.asMap().get("nama"));
        String html = QmsRenderUji.render("blims/modul-belum-tersedia", m);
        assertTrue(html.contains(">Library</span> belum tersedia"), "pesan menyebut modulnya");
        assertTrue(html.contains("Menu ini saat ini belum tersedia"), "pesan sesuai permintaan");
    }
}
