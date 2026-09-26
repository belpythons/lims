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
 * Keseragaman tombol aksi pada halaman detail audit (revisi #25 &amp; #27).
 *
 * <p>Dua hal yang dijaga, dan keduanya mudah rusak diam-diam:
 *
 * <ol>
 *   <li>Kolom Aksi tabel temuan memakai {@code .au-acts.tight}. Tanpa modifier
 *       itu ia mewarisi {@code flex-wrap:wrap} dari .qms-acts, dan ketiga tombol
 *       menumpuk ke bawah begitu kolomnya menyempit -- bukan "jejer 3" lagi.
 *   <li>Badan halaman tidak lagi memakai .qms-btn. Tombol di dalam MODAL
 *       dikecualikan dengan sengaja: dialog punya konteksnya sendiri, dan
 *       Simpan/Batal di sana memang tombol penuh.
 * </ol>
 *
 * <p>Ikut diperiksa bahwa tidak ada aksi yang hilang: ketiga tombol temuan tetap
 * membawa onclick dan rute hapusnya masing-masing.
 */
class BlimsQmsAuditAksiTest {

    private static BlimsMasterItem audit(long id, String modul) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module(modul)
                .code("IA-2026-01").name("Audit Internal Laboratorium Pengujian")
                .c1("2026").c2("2026-03-12").c3("Wet Lab").c4("Ratu, Aulia, Ferry, Dwi")
                .c5("ISO/IEC 17025:2017").description("Catatan audit")
                .status("Planned").build();
    }

    private static BlimsMasterItem temuan(long id, long parent, String modul) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module(modul)
                .parentId(Long.valueOf(parent)).code("T-01")
                .name("Rekaman kalibrasi tidak lengkap pada periode Maret")
                .c1("Ketidaksesuaian Minor").c2("Wet Lab").c3("Analis Proses")
                .c4("2026-04-30").status("Open").build();
    }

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
        return eng.process(view, ctx).replaceAll("(?s)<!--.*?-->", "");
    }

    private static UsernamePasswordAuthenticationToken admin() {
        return new UsernamePasswordAuthenticationToken("admin", "x",
                Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private static String halamanInternal() {
        BlimsService svc = mock(BlimsService.class);
        when(svc.master(841L)).thenReturn(audit(841L, "QMS_AUDIT"));
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        /* versi laporan aktif (c6=Y) supaya deretan Laporan/Download/Unggah
           ikut dirender -- tanpa ini th:if="${ver != null}" melewatinya. */
        when(svc.children("QMS_AUDITVER", 841L)).thenReturn(Arrays.asList(
                BlimsMasterItem.builder().id(Long.valueOf(7001L)).module("QMS_AUDITVER")
                        .parentId(Long.valueOf(841L)).code("1").name("laporan-audit.pdf")
                        .c6("Y").status("Active").build()));
        when(svc.children("QMS_FINDING", 841L))
                .thenReturn(Arrays.asList(temuan(9001L, 841L, "QMS_FINDING")));
        ConcurrentModel m = new ConcurrentModel();
        String v = new BlimsQmsAuditController(svc).detail(Long.valueOf(841L), m, admin());
        return render(v, m);
    }

    private static String halamanEksternal() {
        BlimsService svc = mock(BlimsService.class);
        when(svc.master(843L)).thenReturn(audit(843L, "QMS_EXTAUDIT"));
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.children("QMS_EXTAUDITVER", 843L)).thenReturn(Arrays.asList(
                BlimsMasterItem.builder().id(Long.valueOf(7002L)).module("QMS_EXTAUDITVER")
                        .parentId(Long.valueOf(843L)).code("1").name("laporan-audit.pdf")
                        .c6("Y").status("Active").build()));
        when(svc.children("QMS_EXTFINDING", 843L))
                .thenReturn(Arrays.asList(temuan(9002L, 843L, "QMS_EXTFINDING")));
        ConcurrentModel m = new ConcurrentModel();
        String v = new BlimsQmsExtAuditController(svc).detail(Long.valueOf(843L), m, admin());
        return render(v, m);
    }

    /**
     * Isi &lt;main&gt; sampai sebelum dialog pertama.
     *
     * <p>Dibatasi dua sisi dengan sengaja. Di depan: kerangka QMS bersama
     * (qms-layout) memang memakai .qms-btn untuk tombol-tombol navigasinya
     * sendiri, dan itu di luar cakupan revisi ini. Di belakang: tombol
     * Simpan/Batal di dalam modal memang tombol penuh.
     */
    private static String badanHalaman(String html) {
        int a = html.indexOf("<main");
        if (a < 0) {
            a = 0;
        }
        /* dicari SESUDAH <main>: nama kelas .qms-modalbg juga muncul di blok
           <style> kerangka QMS, yang letaknya jauh di atas <main>. */
        int b = html.indexOf("qms-modalbg", a);
        return b < 0 ? html.substring(a) : html.substring(a, b);
    }

    private static void periksaSatuHalaman(String html, String label, String ruteHapus) {
        /* 1. kolom Aksi tabel temuan: jejer 3, tidak menumpuk */
        assertTrue(html.contains("au-acts tight"),
                label + ": kolom Aksi harus memakai .au-acts.tight agar ketiga "
                        + "tombol tetap sejajar");
        assertFalse(html.contains("class=\"qms-acts\""),
                label + ": .qms-acts lama (flex-wrap:wrap) tidak boleh tersisa");

        /* 2. ketiga aksi temuan tetap ada dan tetap berfungsi */
        assertTrue(html.contains("fdActOpen(this)"), label + ": Tindakan Perbaikan tetap ada");
        assertTrue(html.contains("fdEdit(this)"), label + ": Ubah Temuan tetap ada");
        assertTrue(html.contains(ruteHapus), label + ": rute Hapus Temuan tetap ada");
        assertTrue(html.contains("confirm('Hapus temuan ini?')"),
                label + ": dialog konfirmasi hapus tetap ada");

        /* 3. badan halaman seragam -- .qms-btn hanya boleh tersisa di modal */
        String badan = badanHalaman(html);
        assertFalse(badan.contains("qms-btn"),
                label + ": badan halaman tidak boleh lagi memakai .qms-btn");

        /* 4. aksi lain sudah ikut bentuk yang sama, lengkap dengan tooltip */
        for (String t : new String[]{"Ubah metadata audit", "Unggah laporan audit",
                                     "Simpan perubahan status audit", "Tambah temuan baru"}) {
            assertTrue(html.contains(t), label + ": tooltip \"" + t + "\" harus ada");
        }

        /* 5. revisi30b-26sep: CAA minta SEMUA aksi ikon-saja ("biar ga pusing
           liatnya"). Label teks kini hidup hanya sebagai tooltip (title), jadi
           pola lama <ikon> Teks</button|a> tidak boleh tersisa. Modal Simpan/
           Batal tetap dikecualikan seperti pada butir 3. */
        for (String pola : new String[]{"</span> Tambah Temuan</button>",
                                        "</span> Simpan Status</button>",
                                        "</span> Edit Metadata</button>",
                                        "</span> Unggah Laporan</button>",
                                        "</span> Laporan Audit</a>",
                                        "</span> Preview</a>",
                                        "</span> Download</a>"}) {
            assertFalse(html.contains(pola),
                    label + ": aksi berlabel teks harus sudah ikon-saja: " + pola);
        }
    }

    @Test
    void internalAuditAksinyaSeragam() {
        periksaSatuHalaman(halamanInternal(), "Internal Audit",
                "/qms/audit/841/finding/9001/delete");
    }

    @Test
    void externalAuditAksinyaSeragam() {
        periksaSatuHalaman(halamanEksternal(), "External Audit",
                "/qms/extaudit/843/finding/9002/delete");
    }

    @Test
    void keduaHalamanMemakaiBentukTombolYangSama() {
        /* Revisi #27 meminta External Audit "sama persis" dengan Internal Audit.
           Yang dibandingkan bentuk tombolnya, bukan isi datanya. */
        String in = halamanInternal();
        String ex = halamanEksternal();
        for (String penanda : new String[]{"au-acts tight", "class=\"au-acts\"",
                                           "Buka laporan audit di tab baru",
                                           "Unduh laporan audit",
                                           /* checklist di data uji ini belum terisi,
                                              jadi tooltipnya berbunyi "Unggah" */
                                           "Unggah dokumen ini",
                                           "Buka versi ini di tab baru"}) {
            assertTrue(in.contains(penanda), "Internal Audit kehilangan penanda: " + penanda);
            assertTrue(ex.contains(penanda), "External Audit kehilangan penanda: " + penanda);
        }
    }
}
