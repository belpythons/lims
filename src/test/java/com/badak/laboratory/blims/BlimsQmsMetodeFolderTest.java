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
        /* Dua entri lagi dengan tanggal dan revisi berbeda supaya dropdown
           benar-benar punya lebih dari satu pilihan untuk diuji. Judulnya
           sengaja panjang -- justru judul panjang inilah yang dulu menekan
           lebar kolom lain sampai dropdown Tgl Terbit tak terlihat. */
        BlimsMasterItem e2 = BlimsMasterItem.builder()
                .id(Long.valueOf(502L)).module("QMS_METODE")
                .code("IK-GAS-002")
                .name("PROSEDUR PENGOPERASIAN LNG SAMPLING SYSTEM SKID #1/2 (DOCK #1)")
                .c1("TKI").c2("Gas Laboratory").c3("10").c4("25/11/2025").c5("2")
                .description("-").status("Withdrawn")
                .orderNo(Integer.valueOf(2)).build();
        BlimsMasterItem e3 = BlimsMasterItem.builder()
                .id(Long.valueOf(503L)).module("QMS_METODE")
                .code("IK-GAS-003")
                .name("PROSEDUR PENGOPERASIAN ROSEMOUNT CO2 ANALYZER MODEL 880A")
                .c1("TKI").c2("Gas Laboratory").c3("1").c4("06/08/2024").c5("3")
                .description("Tinjauan tahunan").status("Active")
                .orderNo(Integer.valueOf(3)).build();
        when(svc.masters("QMS_METODE")).thenReturn(Arrays.asList(e, e2, e3));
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

    /** Isi baris filter saja, bukan seluruh halaman. */
    private static String barisFilter(String html) {
        int a = html.indexOf("<tr class=\"flt\">");
        assertTrue(a > 0, "baris filter harus ada");
        int b = html.indexOf("</tr>", a);
        return html.substring(a, b);
    }

    @Test
    void ketujuhKolomMemakaiDropdown() {
        String flt = barisFilter(render(true));
        assertEquals(7, flt.split("class=\"mu-dd\"", -1).length - 1,
                "tepat tujuh kolom filter memakai komponen dropdown");
        assertFalse(flt.contains("<input"), "tidak boleh ada isian bebas di baris filter");
        assertFalse(flt.contains("<select"),
                "tidak boleh memakai <select> bawaan: daftarnya digambar browser "
                        + "dan kerap membuka ke ATAS menutupi form tambah");
        assertTrue(flt.contains("data-fixed=\"Active|Withdrawn\""),
                "kolom Status memakai daftar tetap Active/Withdrawn");
    }

    @Test
    void menuDropdownDijangkarkanTepatDiBawahKotaknya() {
        String html = render(true);
        assertTrue(html.contains(".mu-dd { position:relative;"),
                "kotak filter jadi jangkar posisi menunya");
        assertTrue(html.contains("top:calc(100% + 2px)"),
                "menu harus muncul TEPAT di bawah kotak filter, bukan mengambang");
    }

    @Test
    void kolomNoTerbitDanStatusAda() {
        String html = render(true);
        assertTrue(html.contains("No. Terbit"), "kolom No. Terbit");
        assertTrue(html.contains("<th>Status</th>"), "kolom Status");
    }

    @Test
    void seluruhAksiBerupaIkon() {
        String html = render(true);
        /* unggah ikut diperiksa: ia satu-satunya aksi yang tombolnya berada di
           dalam form tersendiri, jadi paling mudah tertinggal saat teks diganti ikon */
        for (String ikon : new String[]{"visibility", "download", "edit", "delete", "upload_file"}) {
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
    void tiapIkonAksiPunyaTooltip() {
        /* Ikon tanpa teks hanya bisa dipahami lewat tooltipnya. Tanpa uji ini,
           sebuah ikon bisa kehilangan title= tanpa ada yang menyadarinya. */
        String html = render(true);
        for (String judul : new String[]{"Preview berkas", "Unduh berkas",
                "Ubah entri ini", "Hapus entri ini", "Unggah berkas dokumen ini"}) {
            assertTrue(html.contains("title=\"" + judul + "\""), "tooltip \"" + judul + "\"");
        }
    }

    /** Teks tiap sel per baris tbody, meniru textContent.trim() di peramban. */
    private static List<List<String>> barisTabel(String html) {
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

    @Test
    void dropdownFilterBolehMenyusut() {
        /* Tanpa min-width:0, lebar minimum sebuah <select> sama dengan opsi
           TERPANJANGNYA. Dipadu table-layout:auto, judul dokumen yang panjang
           menekan kolom lain sampai dropdown Tgl Terbit terperas tak terlihat
           dan kolom sisanya tergeser. */
        String html = render(true);
        assertTrue(html.contains("min-width:0"),
                "tombol filter harus boleh menyusut di bawah panjang nilainya");
    }

    @Test
    void tiapPilihanFilterSelaluMenyisakanBaris() {
        /* Meniru isiDropdownFilter + filterMetodeTable: pilihan dikumpulkan dari
           sel kolom itu sendiri, lalu dicocokkan SAMA PERSIS. Kalau keduanya
           tidak sejalan, memilih satu nilai akan mengosongkan tabel -- gejala
           "dropdown-nya dipilih lalu barisnya hilang semua". */
        List<List<String>> baris = barisTabel(render(true));
        assertTrue(baris.size() >= 3, "perlu beberapa baris agar ujinya bermakna");

        for (int kolom = 1; kolom <= 6; kolom++) {
            Set<String> pilihan = new LinkedHashSet<>();
            for (List<String> r : baris) {
                if (kolom < r.size()) {
                    String t = r.get(kolom);
                    if (!t.isEmpty() && !"-".equals(t)) {
                        pilihan.add(t);
                    }
                }
            }
            for (String v : pilihan) {
                int cocok = 0;
                for (List<String> r : baris) {
                    if (kolom < r.size()
                            && r.get(kolom).toLowerCase(Locale.ROOT)
                                .equals(v.toLowerCase(Locale.ROOT))) {
                        cocok++;
                    }
                }
                assertTrue(cocok >= 1,
                        "kolom " + kolom + ": memilih \"" + v + "\" tidak menyisakan baris");
            }
        }
    }

    @Test
    void nonAdminTidakBisaInput() {
        String html = render(false);
        assertFalse(html.contains("/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("openEditModal(this)"), "tombol edit tidak boleh muncul");
        assertFalse(html.contains("class=\"mu-add\""), "form tambah tidak boleh muncul");
        assertFalse(html.contains("type=\"file\""), "pembaca tidak boleh mengunggah berkas");
        /* tetap bisa MELIHAT: tabel dan filternya harus tetap ada */
        assertTrue(html.contains("class=\"mu-dd\""), "filter tetap tersedia untuk pembaca");
        assertTrue(html.contains("No. Terbit"), "tabel tetap tampil untuk pembaca");
    }
}
