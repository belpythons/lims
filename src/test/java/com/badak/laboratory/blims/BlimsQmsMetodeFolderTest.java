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
 * Tabel folder Metode Uji (revisi #30).
 *
 * <p>Satu template {@code qms-metode-tabel} melayani SEMUA folder
 * ({@code /qms/metode/{jenis}/{lab}}), termasuk TKI/gas yang dijadikan acuan.
 * Jadi yang diperiksa di sini berlaku untuk seluruh folder sekaligus.
 */
class BlimsQmsMetodeFolderTest {

    private static String render(boolean admin) {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem e = BlimsMasterItem.builder()
                .id(Long.valueOf(501L)).module("QMS_METODE")
                .code("IK-GAS-001").name("Penentuan Kadar Air pada Gas Alam")
                /* c2 menyimpan NAMA lab, bukan slug URL-nya: entries() mencocokkan
                   dengan labName("gas") = "Gas Laboratory". c4 = Tgl Terbit,
                   c5 = No. Terbit -- urutannya mudah tertukar. */
                .c1("TKI").c2("Gas Laboratory").c3("2").c4("2026-03-12").c5("1")
                .description("Revisi berkala").status("Active")
                .orderNo(Integer.valueOf(1)).build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_METODE")).thenReturn(Arrays.asList(e));
        /* berkas terlampir: tanpa ini, ikon Preview dan Download tidak dirender
           sama sekali (th:if="${r.file != null}"). code= menyimpan JENIS, bukan
           kode dokumen -- itulah yang dicocokkan files(). */
        when(svc.masters("QMS_METODEFILE")).thenReturn(Arrays.asList(
                BlimsMasterItem.builder().id(Long.valueOf(801L)).module("QMS_METODEFILE")
                        .parentId(Long.valueOf(501L)).code("TKI")
                        .name("IK-GAS-001-rev2.pdf").c1("simpan/ik-gas-001.pdf")
                        .c4("2026-03-12 09:00").status("Active").build()));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());

        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsMetodeController(svc).tabel("TKI", "gas", m,
                new UsernamePasswordAuthenticationToken("u", "x",
                        Arrays.asList(new SimpleGrantedAuthority(
                                admin ? "ROLE_ADMIN" : "ROLE_USER"))));
        assertEquals("blims/qms-metode-tabel", view);

        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();
        WebContext ctx = new WebContext(new MockHttpServletRequest(sc),
                new MockHttpServletResponse(), sc, Locale.US, m.asMap());
        return eng.process(view, ctx).replaceAll("(?s)<!--.*?-->", "");
    }

    @Test
    void filterBerupaDropdownBukanIsianBebas() {
        String html = render(true);
        /* enam kolom teks memakai <select class="mu-flt">, Status memakai
           dropdown Active/Withdrawn yang sudah ada sebelumnya. */
        int n = html.split("class=\"mu-flt\"", -1).length - 1;
        assertEquals(6, n, "enam kolom harus memakai dropdown filter");
        assertFalse(html.contains("placeholder=\"Filter...\""),
                "isian filter bebas tidak boleh tersisa");
        assertTrue(html.contains("filterMetodeTable(7"), "filter Status tetap ada");
    }

    @Test
    void kolomNoTerbitDanStatusAda() {
        String html = render(true);
        assertTrue(html.contains("No. Terbit"), "kolom No. Terbit");
        assertTrue(html.contains("<th>Status</th>"), "kolom Status");
        assertTrue(html.contains(">Active<"), "pilihan Active");
        assertTrue(html.contains(">Withdrawn<"), "pilihan Withdrawn");
    }

    @Test
    void seluruhAksiBerupaIkon() {
        String html = render(true);
        for (String ikon : new String[]{"visibility", "download", "edit", "delete"}) {
            assertTrue(html.contains(">" + ikon + "</span>"),
                    "ikon " + ikon + " harus ada di kolom Aksi");
        }
        /* teks aksi lama tidak boleh tersisa sebagai isi tombol */
        for (String teks : new String[]{">Preview</a>", ">Download</a>",
                                        ">Edit</button>", ">Hapus</button>"}) {
            assertFalse(html.contains(teks), "aksi teks \"" + teks + "\" harus sudah jadi ikon");
        }
        assertTrue(html.contains("confirm('Hapus entri ini dari register?')"),
                "hapus wajib tetap memakai dialog konfirmasi");
    }

    @Test
    void nonAdminTidakBisaInput() {
        String html = render(false);
        assertFalse(html.contains("/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("openEditModal(this)"), "tombol edit tidak boleh muncul");
        assertFalse(html.contains("class=\"mu-add\""), "form tambah tidak boleh muncul");
        /* tetap bisa MELIHAT: tabel dan filternya harus tetap ada */
        assertTrue(html.contains("class=\"mu-flt\""), "filter tetap tersedia untuk pembaca");
        assertTrue(html.contains("No. Terbit"), "tabel tetap tampil untuk pembaca");
    }
}
