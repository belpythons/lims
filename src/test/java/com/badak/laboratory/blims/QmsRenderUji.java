package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.ui.Model;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Perkakas bersama uji render halaman QMS (paket revisi #31-#44).
 *
 * <p>Menjalankan template Thymeleaf sungguhan, bukan sekadar memeriksa nama
 * view. Ini penting: satu karakter {@code <} mentah atau satu fragment yang
 * tidak ada membuat SELURUH halaman gagal dirender, dan kegagalan seperti itu
 * hanya terlihat kalau templatenya benar-benar diproses.
 */
final class QmsRenderUji {

    private QmsRenderUji() { }

    static Authentication admin() {
        return new UsernamePasswordAuthenticationToken("admin", "x",
                Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    static Authentication pembaca() {
        return new UsernamePasswordAuthenticationToken("user", "x",
                Arrays.asList(new SimpleGrantedAuthority("ROLE_USER")));
    }

    /** Render view + model, komentar HTML dibuang supaya tidak mengecoh assertion. */
    static String render(String view, Model model) {
        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();
        WebContext ctx = new WebContext(new MockHttpServletRequest(sc),
                new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        return eng.process(view, ctx).replaceAll("(?s)<!--.*?-->", "");
    }

    /** Potongan baris filter saja, bukan seluruh halaman. */
    static String barisFilter(String html) {
        int a = html.indexOf("<tr class=\"flt\">");
        assertTrue(a > 0, "baris filter harus ada di atas header tabel");
        return html.substring(a, html.indexOf("</tr>", a));
    }

    /** Teks tiap sel per baris tbody, meniru textContent.trim() di peramban. */
    static List<List<String>> barisTabel(String html) {
        int a = html.indexOf("<tbody>");
        int b = html.indexOf("</tbody>", a);
        String body = a < 0 || b < 0 ? "" : html.substring(a, b);
        List<List<String>> out = new ArrayList<>();
        java.util.regex.Matcher tr = java.util.regex.Pattern
                .compile("(?s)<tr\\b.*?</tr>").matcher(body);
        while (tr.find()) {
            List<String> sel = new ArrayList<>();
            java.util.regex.Matcher td = java.util.regex.Pattern
                    .compile("(?s)<td\\b[^>]*>(.*?)</td>").matcher(tr.group());
            while (td.find()) {
                sel.add(td.group(1).replaceAll("(?s)<[^>]+>", " ")
                        .replace("&amp;", "&").replaceAll("\\s+", " ").trim());
            }
            if (!sel.isEmpty()) {
                out.add(sel);
            }
        }
        return out;
    }

    /**
     * Konvensi C: seluruh aksi berupa ikon, dan hapus memakai konfirmasi.
     * Yang diperiksa adalah ikonnya ADA dan teks aksi lama sudah tidak tersisa.
     */
    static void aksiBerupaIkon(String html, String... ikon) {
        for (String i : ikon) {
            assertTrue(html.contains(">" + i + "</span>"),
                    "ikon " + i + " harus ada di kolom Aksi");
        }
        for (String teks : new String[]{">Preview</a>", ">Download</a>", ">Unduh</a>",
                ">Edit</button>", ">Hapus</button>", ">Unggah</button>"}) {
            assertFalse(html.contains(teks),
                    "aksi teks \"" + teks + "\" harus sudah berupa ikon");
        }
        assertTrue(html.contains("onsubmit=\"return confirm("),
                "ikon hapus wajib memakai dialog konfirmasi");
    }

    /** Konvensi A: baris filter hanya berisi dropdown buatan sendiri. */
    static void filterSemuanyaDropdown(String html, int jumlahKolom) {
        String flt = barisFilter(html);
        assertEquals(jumlahKolom, flt.split("class=\"mu-dd\"", -1).length - 1,
                "jumlah kolom yang punya filter dropdown");
        assertFalse(flt.contains("<input"), "tidak boleh ada isian bebas di baris filter");
        assertFalse(flt.contains("<select"),
                "tidak boleh memakai <select> bawaan: daftarnya digambar browser "
                        + "dan kerap membuka ke ATAS menutupi form di atasnya");
        assertTrue(html.contains("top:calc(100% + 2px)"),
                "menu dropdown harus muncul TEPAT di bawah kotak filternya");
        assertTrue(html.contains("min-width:0"),
                "tombol filter harus boleh menyusut di bawah panjang nilainya");
    }
}
