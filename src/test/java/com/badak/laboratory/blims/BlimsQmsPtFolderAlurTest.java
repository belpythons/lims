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
 * Alur halaman daftar Uji Banding vs Uji Profisiensi.
 *
 * <p>Uji Banding: kategori -> TAHUN -> daftar item -> checklist. Tingkat
 * "daftar item lintas tahun" sudah dihapus, jadi membuka sebuah kategori harus
 * langsung memunculkan kartu tahun.
 *
 * <p>Uji Profisiensi TIDAK ikut berubah: kategori -> subfolder -> tahun ->
 * checklist. Uji ini ada supaya perubahan Uji Banding tidak diam-diam menyeret
 * Uji Profisiensi -- keduanya memakai satu metode {@code daftar()} yang sama.
 */
class BlimsQmsPtFolderAlurTest {

    private static BlimsMasterItem root(long id, String jenis, String tahun, String kategori) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module("QMS_PTFOLDER")
                .c1(jenis).c2(tahun).c3(kategori).name(kategori + " " + tahun)
                .status("Active").build();
    }

    private static BlimsMasterItem item(long id, long parent, String jenis, String tahun,
                                        String kategori, String nama, int urut) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module("QMS_PTFOLDER")
                .parentId(Long.valueOf(parent)).c1(jenis).c2(tahun).c3(kategori)
                .name(nama).orderNo(Integer.valueOf(urut)).status("Active").build();
    }

    private BlimsQmsPtFolderController controller() {
        BlimsService svc = mock(BlimsService.class);

        BlimsMasterItem ilm26 = root(1L, "UB", "2026", "ILM");
        BlimsMasterItem ilm25 = root(2L, "UB", "2025", "ILM");
        BlimsMasterItem atct26 = root(3L, "UB", "2026", "ATCT");
        BlimsMasterItem wet26 = root(10L, "UP", "2026", "WET LAB");

        when(svc.masters("QMS_PTFOLDER"))
                .thenReturn(Arrays.asList(ilm26, ilm25, atct26, wet26));

        /* bawaan: tidak punya anak dan tidak punya dokumen/peserta */
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());

        when(svc.children("QMS_PTFOLDER", 1L)).thenReturn(Arrays.asList(
                item(101L, 1L, "UB", "2026", "ILM", "ILM 138 PKT", 1),
                item(102L, 1L, "UB", "2026", "ILM", "ILM 119 PHSS", 2),
                item(103L, 1L, "UB", "2026", "ILM", "ILM 120 PERTAGAS", 3),
                item(104L, 1L, "UB", "2026", "ILM", "ILM 121 PHKT Lawe-Lawe", 4)));
        when(svc.children("QMS_PTFOLDER", 2L)).thenReturn(Arrays.asList(
                item(201L, 2L, "UB", "2025", "ILM", "ILM 138 PKT", 1)));
        /* ATCT memang tanpa item -- kategori -> tahun -> langsung checklist */
        when(svc.children("QMS_PTFOLDER", 3L)).thenReturn(Collections.emptyList());
        when(svc.children("QMS_PTFOLDER", 10L)).thenReturn(Arrays.asList(
                item(110L, 10L, "UP", "2026", "WET LAB", "Water Pollutant", 1)));

        return new BlimsQmsPtFolderController(svc);
    }

    private static UsernamePasswordAuthenticationToken admin() {
        return new UsernamePasswordAuthenticationToken("admin", "x",
                Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> daftar(ConcurrentModel m, String kunci) {
        return (List<Map<String, Object>>) m.asMap().get(kunci);
    }

    /**
     * Buang komentar HTML sebelum memeriksa isi halaman.
     *
     * <p>Komentar penjelas di template ikut terkirim ke keluaran, dan beberapa di
     * antaranya menyebut nama item sebagai contoh ("ILM 138 PKT dkk"). Tanpa
     * penyaringan ini, uji "nama item tidak muncul" gagal oleh kalimat
     * penjelasnya sendiri, bukan oleh isi yang benar-benar dirender.
     */
    private static String tanpaKomentar(String html) {
        return html.replaceAll("(?s)<!--.*?-->", "");
    }

    /** Potongan di sekitar kata kunci -- supaya pesan gagal menunjukkan sebabnya. */
    private static String sekitar(String html, String kunci) {
        int i = html.indexOf(kunci);
        if (i < 0) {
            return "(tidak ketemu)";
        }
        return html.substring(Math.max(0, i - 200), Math.min(html.length(), i + 120))
                .replaceAll("\\s+", " ");
    }

    /** Render halaman supaya kesalahan Thymeleaf ikut ketahuan, bukan cuma model. */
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
        return eng.process(view, ctx);
    }

    @Test
    void ujiBandingKategoriLangsungKeTahun() {
        BlimsQmsPtFolderController c = controller();

        /* 1. tanpa parameter -> kartu kategori */
        ConcurrentModel m0 = new ConcurrentModel();
        c.banding(null, null, null, null, m0, admin());
        assertEquals(Boolean.TRUE, m0.asMap().get("modeKategori"));
        assertEquals(2, daftar(m0, "katCards").size(), "ILM dan ATCT");

        /* 2. buka ILM -> LANGSUNG kartu tahun, bukan daftar item lintas tahun */
        ConcurrentModel m1 = new ConcurrentModel();
        String v1 = c.banding(null, null, "ILM", null, m1, admin());
        assertEquals(Boolean.FALSE, m1.asMap().get("modeSub"),
                "tingkat daftar item lintas tahun harus sudah hilang untuk Uji Banding");
        assertEquals(Boolean.TRUE, m1.asMap().get("modeTahun"));
        List<Map<String, Object>> tahun = daftar(m1, "cards");
        assertEquals(2, tahun.size(), "2026 dan 2025");
        assertEquals("2026", tahun.get(0).get("year"));
        assertEquals(Boolean.TRUE, tahun.get(0).get("keDaftarItem"),
                "kartu tahun ILM harus menuju daftar item, bukan salah satu item");
        String html1 = tanpaKomentar(render(v1, m1));
        assertTrue(html1.contains("kategori=ILM&amp;year=2026"),
                "tautan kartu tahun menuju daftar item tahun itu");
        assertFalse(html1.contains("ILM 138 PKT"),
                "nama item tidak boleh muncul di tingkat daftar tahun; konteks: "
                        + sekitar(html1, "ILM 138 PKT"));
        /* revisi-tahunperitem-25sep: kata "keikutsertaan" diminta untuk Uji
           Profisiensi saja. Formulirnya dipakai BERSAMA kedua jenis, jadi tanpa
           asersi ini perubahan teks di sana akan diam-diam menyeret Uji Banding. */
        assertFalse(html1.contains("keikutsertaan"),
                "judul formulir Uji Banding tidak boleh ikut berubah");
        assertTrue(html1.contains("Tambah tahun"), "Uji Banding tetap punya formulirnya");

        /* 3. buka tahun 2026 -> daftar item tahun itu, lengkap dengan progres */
        ConcurrentModel m2 = new ConcurrentModel();
        String v2 = c.banding("2026", null, "ILM", null, m2, admin());
        assertEquals(Boolean.FALSE, m2.asMap().get("modeTahun"));
        assertEquals(Boolean.FALSE, m2.asMap().get("modeKategori"));
        assertEquals(Boolean.FALSE, m2.asMap().get("modeSub"));
        List<Map<String, Object>> kat = daftar(m2, "kategori");
        assertEquals(1, kat.size(), "hanya folder ILM tahun 2026");
        assertEquals(Integer.valueOf(4), kat.get(0).get("subCount"));
        String html2 = tanpaKomentar(render(v2, m2));
        for (String nama : new String[]{"ILM 138 PKT", "ILM 119 PHSS",
                                        "ILM 120 PERTAGAS", "ILM 121 PHKT Lawe-Lawe"}) {
            assertTrue(html2.contains(nama), "item " + nama + " harus tampil");
        }
        assertTrue(html2.contains("/qms/pt/f/101"), "item menuju halaman checklist-nya");
        /* tombol kembali: ke daftar tahun, dan ke daftar kategori */
        assertTrue(html2.contains("Semua tahun"), "tombol kembali ke daftar tahun");
        assertTrue(html2.contains("Semua kategori"));
        assertFalse(html2.contains("Semua folder"),
                "label tingkat yang sudah dihapus tidak boleh muncul di Uji Banding");
    }

    @Test
    void kategoriTanpaItemTetapLangsungKeChecklist() {
        BlimsQmsPtFolderController c = controller();
        ConcurrentModel m = new ConcurrentModel();
        c.banding(null, null, "ATCT", null, m, admin());
        assertEquals(Boolean.TRUE, m.asMap().get("modeTahun"));
        Map<String, Object> kartu = daftar(m, "cards").get(0);
        assertEquals(Boolean.FALSE, kartu.get("keDaftarItem"));
        assertEquals(Long.valueOf(3L), kartu.get("folderId"),
                "ATCT langsung ke checklist folder tahunnya");
    }

    @Test
    void ujiProfisiensiTidakBerubah() {
        BlimsQmsPtFolderController c = controller();

        ConcurrentModel m0 = new ConcurrentModel();
        c.uji(null, null, null, null, m0, admin());
        assertEquals(Boolean.TRUE, m0.asMap().get("modeKategori"));

        /* buka WET LAB -> tetap tingkat subfolder lebih dulu, BUKAN tahun */
        ConcurrentModel m1 = new ConcurrentModel();
        String v1 = c.uji(null, null, "WET LAB", null, m1, admin());
        assertEquals(Boolean.TRUE, m1.asMap().get("modeSub"),
                "Uji Profisiensi harus tetap memakai tingkat subfolder");
        assertEquals(Boolean.FALSE, m1.asMap().get("modeTahun"));
        /* 27-10: ketiga item baku WET LAB selalu tampil, termasuk yang belum
           punya folder tahun (Water Supply, Air Emission). */
        assertEquals(3, daftar(m1, "subCards").size());
        assertTrue(render(v1, m1).contains("Water Pollutant"));
        assertTrue(render(v1, m1).contains("Water Supply"));

        /* subfolder dipilih -> baru kartu tahun, dan tahun menuju checklist */
        ConcurrentModel m2 = new ConcurrentModel();
        c.uji(null, null, "WET LAB", "Water Pollutant", m2, admin());
        assertEquals(Boolean.TRUE, m2.asMap().get("modeTahun"));
        Map<String, Object> kartu = daftar(m2, "cards").get(0);
        assertEquals(Boolean.FALSE, kartu.get("keDaftarItem"),
                "Uji Profisiensi tidak pernah berhenti di daftar item");
        assertEquals(Long.valueOf(110L), kartu.get("folderId"));
    }

    @Test
    void parameterSubLamaDiabaikanUjiBanding() {
        /* Tautan/bookmark lama ?kategori=ILM&sub=ILM+138+PKT tidak boleh
           menghidupkan kembali alur yang sudah dihapus. */
        BlimsQmsPtFolderController c = controller();
        ConcurrentModel m = new ConcurrentModel();
        c.banding(null, null, "ILM", "ILM 138 PKT", m, admin());
        assertEquals("", m.asMap().get("fSub"), "parameter sub diabaikan untuk Uji Banding");
        assertEquals(Boolean.TRUE, m.asMap().get("modeTahun"));
        assertEquals(Boolean.TRUE, daftar(m, "cards").get(0).get("keDaftarItem"));
    }
}
