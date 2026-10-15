package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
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

/**
 * Form "New Register Audit Internal" pada halaman Internal Audit (revisi #21).
 *
 * <p>Dua hal yang dijaga: isian Standar Acuan tidak lagi ada di form BUAT, dan
 * isian Auditor berupa textarea -- bukan input satu baris -- karena asesornya
 * biasanya empat orang.
 *
 * <p>Halaman detail audit sengaja TIDAK disentuh revisi ini; yang menjaganya
 * adalah {@code BlimsQmsAuditControllerTest} yang merender halaman itu.
 */
class BlimsQmsAuditFormTest {

    private static String render(String view, ConcurrentModel m) {
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();
        WebContext ctx = new WebContext(new MockHttpServletRequest(sc),
                new MockHttpServletResponse(), sc, Locale.US, m.asMap());
        /* komentar penjelas ikut terkirim ke keluaran dan menyebut "Standar
           Acuan" sebagai penjelasan; disaring supaya yang diperiksa benar-benar
           isi yang dirender. */
        return eng.process(view, ctx).replaceAll("(?s)<!--.*?-->", "");
    }

    private static String halamanInternalAudit() {
        BlimsService svc = mock(BlimsService.class);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        BlimsQmsAuditController c = new BlimsQmsAuditController(svc);
        ConcurrentModel m = new ConcurrentModel();
        String view = c.list(null, null, null, m,
                new UsernamePasswordAuthenticationToken("admin", "x",
                        Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN"))));
        return render(view, m);
    }

    /**
     * Isi modal "New Register Audit Internal" saja.
     *
     * <p>Diperlukan karena halaman ini juga memuat menu samping QMS yang punya
     * butir "Standar Acuan (Reference Standard)" menuju halaman lain. Memeriksa
     * seluruh HTML akan menuduh menu itu sebagai sisa isian form.
     */
    private static String isiFormBuat(String html) {
        int a = html.indexOf("New Register Audit Internal");
        assertTrue(a > 0, "modal New Register Audit Internal harus ada di halaman ini");
        int b = html.indexOf("</form>", a);
        assertTrue(b > a, "form-nya harus tertutup dengan benar");
        return html.substring(a, b);
    }

    @Test
    void formBuatAuditTidakLagiPunyaStandarAcuan() {
        String form = isiFormBuat(halamanInternalAudit());
        assertFalse(form.contains("name=\"standard\""),
                "isian Standar Acuan harus sudah hilang dari form buat audit");
        assertFalse(form.contains("Standar Acuan"),
                "label Standar Acuan tidak boleh tersisa di dalam form buat audit");
    }

    @Test
    void menuStandarAcuanDiLuarFormTidakIkutHilang() {
        /* Yang diminta hanya isian di FORM. Halaman Standar Acuan sendiri dan
           jalan menujunya tidak boleh ikut terbawa. */
        String html = halamanInternalAudit();
        assertTrue(html.contains("/qms/p/standar-acuan"),
                "menu menuju halaman Standar Acuan tetap ada");
    }

    @Test
    void auditorBerupaKotakPanjangMultiBaris() {
        String html = halamanInternalAudit();
        int i = html.indexOf("name=\"auditor\"");
        assertTrue(i > 0, "isian auditor harus ada");
        /* potongan sekitar cukup untuk memastikan elemennya <textarea>, bukan
           <input> satu baris, dan tingginya beberapa baris. */
        String sekitar = html.substring(Math.max(0, i - 120), Math.min(html.length(), i + 120));
        assertTrue(sekitar.contains("<textarea"),
                "auditor harus textarea, bukan input satu baris; sekitar: " + sekitar);
        assertTrue(sekitar.contains("rows=\"3\""),
                "textarea auditor tingginya 3 baris; sekitar: " + sekitar);
    }

    @Test
    void isianLainTetapUtuh() {
        String html = halamanInternalAudit();
        for (String n : new String[]{"name=\"title\"", "name=\"year\"",
                                     "name=\"date\"", "name=\"area\"", "name=\"status\"",
                                     "name=\"notes\""}) {
            assertTrue(html.contains(n), "isian " + n + " tidak boleh ikut hilang");
        }
    }

    @Test
    void kodeAuditTidakDitampilkan() {
        /* 15-10: No. Audit (IA-yyyy-nn) dibuat otomatis oleh server dan tidak
           lagi tampil maupun bisa diisi di form. */
        String form = isiFormBuat(halamanInternalAudit());
        assertFalse(form.contains("name=\"code\""), "isian No. Audit harus sudah hilang");
        assertFalse(form.contains("No. Audit"), "label No. Audit tidak boleh tersisa");
        assertTrue(form.contains("Nama Auditee"), "label Nama Auditee");
        assertTrue(form.contains("Nama Auditor"), "label Nama Auditor");
    }
}
