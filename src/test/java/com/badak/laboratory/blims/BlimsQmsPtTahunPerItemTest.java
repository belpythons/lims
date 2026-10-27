package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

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

/**
 * Tahun adalah milik ITEM, bukan milik jenis Uji Profisiensi.
 *
 * <p>Sebelum revisi ini tahun dibuat serentak untuk SELURUH kategori sekaligus
 * ({@code buatTahun} memutari seluruh STRUKTUR), dan daftar tahun yang tampil di
 * dalam sebuah item disaring hanya oleh kategori -- sehingga Water Pollutant,
 * Water Supply, dan Air Emission selalu memperlihatkan daftar tahun yang sama
 * persis, termasuk tahun yang sebenarnya tidak punya folder untuk item itu.
 *
 * <p>Akibatnya menghapus satu folder tidak pernah mengubah daftar tahun, tetapi
 * justru melenyapkan ITEM-nya dari daftar ketika folder itu satu-satunya yang
 * tersisa. Itu yang terjadi pada Water Pollutant 24 Sep 2026.
 */
class BlimsQmsPtTahunPerItemTest {

    private BlimsService svc;
    private final List<BlimsMasterItem> tersimpan = new ArrayList<BlimsMasterItem>();

    private static BlimsMasterItem root(long id, String tahun, String kategori) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module("QMS_PTFOLDER")
                .c1("UP").c2(tahun).c3(kategori).name(kategori)
                .status("Active").build();
    }

    private static BlimsMasterItem item(long id, long parent, String tahun,
                                        String kategori, String nama, int urut) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module("QMS_PTFOLDER")
                .parentId(Long.valueOf(parent)).c1("UP").c2(tahun).c3(kategori)
                .name(nama).orderNo(Integer.valueOf(urut)).status("Active").build();
    }

    /**
     * WET LAB 2026 punya Water Pollutant DAN Water Supply; WET LAB 2025 hanya
     * punya Water Supply. Jadi daftar tahun kedua item itu memang harus berbeda.
     */
    private BlimsQmsPtFolderController controller() {
        this.svc = mock(BlimsService.class);
        this.tersimpan.clear();

        BlimsMasterItem wet26 = root(10L, "2026", "WET LAB");
        BlimsMasterItem wet25 = root(11L, "2025", "WET LAB");
        BlimsMasterItem gas26 = root(20L, "2026", "GAS LAB");

        when(this.svc.masters("QMS_PTFOLDER"))
                .thenReturn(Arrays.asList(wet26, wet25, gas26));
        when(this.svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(this.svc.children("QMS_PTFOLDER", 10L)).thenReturn(Arrays.asList(
                item(110L, 10L, "2026", "WET LAB", "Water Pollutant", 1),
                item(111L, 10L, "2026", "WET LAB", "Water Supply", 2)));
        when(this.svc.children("QMS_PTFOLDER", 11L)).thenReturn(Arrays.asList(
                item(120L, 11L, "2025", "WET LAB", "Water Supply", 2)));
        when(this.svc.children("QMS_PTFOLDER", 20L)).thenReturn(Arrays.asList(
                item(210L, 20L, "2026", "GAS LAB", "Natural Gas", 1)));

        final AtomicLong urut = new AtomicLong(900L);
        when(this.svc.save(any(BlimsMasterItem.class))).thenAnswer(inv -> {
            BlimsMasterItem m = inv.getArgument(0);
            if (m.getId() == null) {
                m.setId(Long.valueOf(urut.incrementAndGet()));
            }
            this.tersimpan.add(m);
            return m;
        });

        return new BlimsQmsPtFolderController(this.svc);
    }

    private static UsernamePasswordAuthenticationToken admin() {
        return new UsernamePasswordAuthenticationToken("admin", "x",
                Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    @SuppressWarnings("unchecked")
    private static List<String> tahunKartu(ConcurrentModel m) {
        List<Map<String, Object>> cards =
                (List<Map<String, Object>>) m.asMap().get("cards");
        List<String> th = new ArrayList<String>();
        for (Map<String, Object> c : cards) {
            th.add(String.valueOf(c.get("year")));
        }
        return th;
    }

    /** Folder akar (kategori x tahun) yang tercipta pada pemanggilan terakhir. */
    private List<String> akarBaru() {
        List<String> hasil = new ArrayList<String>();
        for (BlimsMasterItem m : this.tersimpan) {
            if (m.getParentId() == null) {
                hasil.add(m.getC3() + " " + m.getC2());
            }
        }
        return hasil;
    }

    /** Subfolder item yang tercipta pada pemanggilan terakhir. */
    private List<String> itemBaru() {
        List<String> hasil = new ArrayList<String>();
        for (BlimsMasterItem m : this.tersimpan) {
            if (m.getParentId() != null) {
                hasil.add(m.getC3() + " " + m.getC2() + " / " + m.getName());
            }
        }
        return hasil;
    }

    // ------------------------------------------------------------ daftar tahun

    @Test
    void tahunYangTampilHanyaTahunMilikItemItu() {
        BlimsQmsPtFolderController c = controller();

        ConcurrentModel mWp = new ConcurrentModel();
        c.uji(null, null, "WET LAB", "Water Pollutant", mWp, admin());
        assertEquals(Boolean.TRUE, mWp.asMap().get("modeTahun"));
        assertEquals(Arrays.asList("2026"), tahunKartu(mWp),
                "Water Pollutant hanya punya folder tahun 2026, jadi 2025 tidak boleh ikut tampil");

        ConcurrentModel mWs = new ConcurrentModel();
        c.uji(null, null, "WET LAB", "Water Supply", mWs, admin());
        assertEquals(Arrays.asList("2026", "2025"), tahunKartu(mWs),
                "Water Supply memang punya dua tahun");
    }

    @Test
    void menghapusSatuTahunTidakMelenyapkanItemSelamaMasihAdaTahunLain() {
        /* Water Supply kehilangan folder 2025; 2026 harus tetap berdiri. */
        BlimsQmsPtFolderController c = controller();
        when(this.svc.children("QMS_PTFOLDER", 11L)).thenReturn(Collections.emptyList());

        ConcurrentModel m = new ConcurrentModel();
        c.uji(null, null, "WET LAB", "Water Supply", m, admin());
        assertEquals(Arrays.asList("2026"), tahunKartu(m));
    }

    /** 27-10: item baku yang belum punya folder tahun tetap tampil sebagai kartu. */
    @Test
    @SuppressWarnings("unchecked")
    void itemBakuTanpaFolderTetapTampil() {
        BlimsQmsPtFolderController c = controller();
        /* tidak ada folder Water Supply sama sekali */
        when(this.svc.children("QMS_PTFOLDER", 10L)).thenReturn(Arrays.asList(
                item(110L, 10L, "2026", "WET LAB", "Water Pollutant", 1),
                item(112L, 10L, "2026", "WET LAB", "Air Emission", 3)));
        when(this.svc.children("QMS_PTFOLDER", 11L)).thenReturn(Collections.emptyList());

        ConcurrentModel m = new ConcurrentModel();
        c.uji(null, null, "WET LAB", null, m, admin());
        List<String> nama = new ArrayList<String>();
        for (Map<String, Object> s : (List<Map<String, Object>>) m.asMap().get("subCards")) {
            nama.add(String.valueOf(s.get("nama")));
        }
        assertEquals(Arrays.asList("Water Pollutant", "Water Supply", "Air Emission"), nama);

        /* dibuka: belum ada tahun, tapi tombol Tambah tahun membawa item itu */
        ConcurrentModel mWs = new ConcurrentModel();
        c.uji(null, null, "WET LAB", "Water Supply", mWs, admin());
        assertEquals(Boolean.TRUE, mWs.asMap().get("modeTahun"));
        assertTrue(tahunKartu(mWs).isEmpty());
        assertEquals("Water Supply", mWs.asMap().get("fSub"));

        this.tersimpan.clear();
        c.tambahTahun("UP", "2026", "WET LAB", "Water Supply", admin(), new RedirectAttributesModelMap());
        assertEquals(Arrays.asList("WET LAB 2026 / Water Supply"), itemBaru());
        assertEquals(Integer.valueOf(2), this.tersimpan.get(0).getOrderNo());
    }

    /** Kategori tanpa item sama sekali tetap memakai folder tahunnya sendiri. */
    @Test
    void kategoriTanpaItemTidakIkutTersaring() {
        BlimsQmsPtFolderController c = controller();
        when(this.svc.children("QMS_PTFOLDER", 10L)).thenReturn(Collections.emptyList());
        when(this.svc.children("QMS_PTFOLDER", 11L)).thenReturn(Collections.emptyList());

        ConcurrentModel m = new ConcurrentModel();
        c.uji(null, null, "WET LAB", null, m, admin());
        assertEquals(Boolean.TRUE, m.asMap().get("modeTahun"));
        assertEquals(Arrays.asList("2026", "2025"), tahunKartu(m),
                "tanpa item terpilih, daftar tahun tetap milik kategori");
    }

    // ---------------------------------------------------------- membuat tahun

    @Test
    void tahunBaruHanyaDibuatUntukKategoriYangSedangDibuka() {
        BlimsQmsPtFolderController c = controller();
        c.tambahTahun("UP", "2027", "WET LAB", null, admin(), new RedirectAttributesModelMap());

        assertEquals(Arrays.asList("WET LAB 2027"), akarBaru(),
                "GAS LAB dan ENVIRONMENT CONTROL tidak boleh ikut dibuatkan tahun 2027");
        assertEquals(Arrays.asList(
                "WET LAB 2027 / Water Pollutant",
                "WET LAB 2027 / Water Supply",
                "WET LAB 2027 / Air Emission"), itemBaru());
    }

    @Test
    void tahunBaruDariDalamItemHanyaMembuatItemItu() {
        BlimsQmsPtFolderController c = controller();
        c.tambahTahun("UP", "2027", "WET LAB", "Water Pollutant",
                admin(), new RedirectAttributesModelMap());

        assertEquals(Arrays.asList("WET LAB 2027"), akarBaru());
        assertEquals(Arrays.asList("WET LAB 2027 / Water Pollutant"), itemBaru(),
                "hanya item yang sedang dibuka yang dibuatkan folder");
    }

    /**
     * Kasus persis yang dibutuhkan: akar WET LAB 2025 SUDAH ada tetapi belum
     * punya Water Pollutant. Yang benar adalah melengkapi item itu, bukan
     * menolak dengan "tahun sudah ada".
     */
    @Test
    void tahunYangSudahAdaDiKategoriTetapBisaDilengkapiUntukItemYangBelumPunya() {
        BlimsQmsPtFolderController c = controller();
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        c.tambahTahun("UP", "2025", "WET LAB", "Water Pollutant", admin(), ra);

        assertNull(ra.getFlashAttributes().get("err"),
                "tidak boleh ditolak: Water Pollutant memang belum punya tahun 2025");
        assertEquals(Collections.emptyList(), akarBaru(), "akar WET LAB 2025 sudah ada");
        assertEquals(Arrays.asList("WET LAB 2025 / Water Pollutant"), itemBaru());
    }

    @Test
    void tahunYangSudahDipunyaiItemItuDitolak() {
        BlimsQmsPtFolderController c = controller();
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        c.tambahTahun("UP", "2026", "WET LAB", "Water Pollutant", admin(), ra);

        assertNotNull(ra.getFlashAttributes().get("err"));
        assertTrue(this.tersimpan.isEmpty(), "tidak boleh membuat folder ganda");
    }

    @Test
    void tahunYangSudahAdaDiKategoriDitolakSaatTanpaItem() {
        BlimsQmsPtFolderController c = controller();
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        c.tambahTahun("UP", "2026", "WET LAB", null, admin(), ra);

        assertNotNull(ra.getFlashAttributes().get("err"));
        assertTrue(this.tersimpan.isEmpty());
    }

    // ------------------------------------------------------------------ render

    /**
     * Halaman ikut dirender, bukan cuma model.
     *
     * <p>Ekspresi Thymeleaf yang salah tidak memunculkan galat yang jelas -
     * halamannya menggantung dengan ERR_INCOMPLETE_CHUNKED_ENCODING. Form
     * "Tahun baru" memakai ternary bertingkat, jadi justru rawan.
     */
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
    void formTahunBaruMembawaKategoriDanItemYangSedangDibuka() {
        BlimsQmsPtFolderController c = controller();

        ConcurrentModel mItem = new ConcurrentModel();
        String html = render(c.uji(null, null, "WET LAB", "Water Pollutant", mItem, admin()),
                mItem);
        assertTrue(html.contains("name=\"sub\" value=\"Water Pollutant\""),
                "item yang sedang dibuka harus ikut terkirim supaya cakupannya sempit");
        assertFalse(html.contains(">2025<"),
                "tahun yang tidak dimiliki Water Pollutant tidak boleh dirender");
    }

    /**
     * Judulnya "Tambah tahun" saja - sama di seluruh tingkat.
     *
     * <p>Yang membedakan tingkat cuma baris KONTEKS di bawahnya. Semua kalimat
     * penjelas yang sempat ada di sini sudah dibuang, dan uji ini menjaganya
     * tetap begitu: teks formulir ini sudah tiga kali berubah, jadi sisa kalimat
     * lama gampang tertinggal tanpa ada yang menyadari.
     */
    @Test
    void judulFormulirSamaDiSeluruhTingkat() {
        BlimsQmsPtFolderController c = controller();

        ConcurrentModel mItem = new ConcurrentModel();
        String hItem = render(c.uji(null, null, "WET LAB", "Water Pollutant", mItem, admin()),
                mItem);
        assertTrue(hItem.contains("Tambah tahun"), "judul tingkat item");
        assertTrue(hItem.contains("Water Pollutant · WET LAB"), "konteks item dan kategorinya");

        ConcurrentModel mKat = new ConcurrentModel();
        when(this.svc.children("QMS_PTFOLDER", 10L)).thenReturn(Collections.emptyList());
        when(this.svc.children("QMS_PTFOLDER", 11L)).thenReturn(Collections.emptyList());
        String hKat = render(c.uji(null, null, "WET LAB", null, mKat, admin()), mKat);
        assertTrue(hKat.contains("Tambah tahun"), "tingkat kategori memakai judul yang sama");
        assertTrue(hKat.contains("WET LAB"), "konteks kategorinya tetap ditampilkan");

        /* Kalimat yang sudah dibuang tidak boleh tersisa di mana pun. */
        for (String usang : new String[]{"keikutsertaan", "Tahun baru untuk",
                                         "subfolder bakunya ikut terbentuk",
                                         "Item lain tidak ikut dibuatkan",
                                         "ikut dibuatkan. Kategori lain tidak"}) {
            assertFalse(hItem.contains(usang), "kalimat usang tersisa: " + usang);
            assertFalse(hKat.contains(usang), "kalimat usang tersisa: " + usang);
        }
    }

    /**
     * Tombol Buat terkunci sampai tahunnya diisi.
     *
     * <p>Tiga lapis, dan uji ini menjaga dua yang ada di halaman. Lapis ketiga
     * (penolakan di {@code tambahTahun}) sudah dikunci uji lain, jadi kolom yang
     * dikosongkan lewat devtools pun tetap tidak menembus.
     */
    @Test
    void tombolBuatTerkunciSampaiTahunDiisi() {
        BlimsQmsPtFolderController c = controller();
        ConcurrentModel m = new ConcurrentModel();
        String html = render(c.uji(null, null, "WET LAB", "Water Pollutant", m, admin()), m);

        assertTrue(html.contains("name=\"year\""), "kolom tahun ada");
        assertTrue(html.matches("(?s).*name=\"year\"[^>]*\\brequired\\b.*"),
                "kolom tahun wajib diisi");
        assertTrue(html.matches("(?s).*<button[^>]*type=\"submit\"[^>]*\\bdisabled\\b.*"),
                "tombol berangkat dari keadaan terkunci, bukan dibuka lalu dikunci skrip");
        assertTrue(html.contains("function pfYear"), "pembuka kunci terpasang");
        assertTrue(html.contains("placeholder=\"mis. "),
                "placeholder berawalan 'mis.' supaya tidak terbaca sebagai nilai terisi");
    }

    /** Seeder memakai buatTahun(jenis, tahun) -- perilakunya tidak boleh berubah. */
    @Test
    void seederTetapMembuatSeluruhKategoriSekaligus() {
        BlimsQmsPtFolderController c = controller();
        c.buatTahun("UP", 2027);

        assertEquals(Arrays.asList("WET LAB 2027", "GAS LAB 2027",
                "ENVIRONMENT CONTROL 2027"), akarBaru());
        assertEquals(7, itemBaru().size(), "3 WET LAB + 3 GAS LAB + 1 ENVIRONMENT CONTROL");
    }
}
