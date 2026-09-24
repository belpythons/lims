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
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Halaman TAHUN Customer Satisfaction harus benar-benar bisa dirender.
 *
 * <p>Uji ini ada karena celah yang nyata: {@code BlimsQmsFeedbackControllerTest}
 * merender daftar tahun ({@code qms-cr-years}) dan berhenti di situ, sehingga
 * {@code qms-feedback} tidak pernah tersentuh uji mana pun. Akibatnya satu
 * karakter "&lt;" yang ditulis mentah pada kalimat "tanpa butir &lt;=2" lolos ke
 * produksi dan membuat SELURUH halaman gagal diurai Thymeleaf -- halaman tidak
 * bisa dibuka sama sekali, sementara seluruh uji tetap hijau.
 *
 * <p>Karena itu yang dijaga pertama-tama bukan isinya, melainkan bahwa
 * templatenya terurai. Sesudah itu baru diperiksa bahwa bagian-bagian yang
 * diminta revisi #29 memang berada di satu halaman yang sama.
 */
class BlimsQmsCsatHalamanTahunTest {

    private static String halamanTahun() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem sv = BlimsMasterItem.builder()
                .id(Long.valueOf(2L)).module("QMS_SURVEY").code("CS-2026")
                .name("Customer Satisfaction Survey 2026").c1("2026")
                .num1(4.46).num2(59.0).status("Draft").orderNo(Integer.valueOf(202601)).build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_SURVEY")).thenReturn(Arrays.asList(sv));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.save(any(BlimsMasterItem.class))).thenAnswer(inv -> inv.getArgument(0));

        /* csHasData bernilai benar HANYA bila QMS_CSPARAM terisi, dan seluruh
           kartu ringkasan maupun ketiga grafik berada di balik penjaga itu.
           Tujuh parameter di bawah ini persis daftar yang diminta revisi #29. */
        String[][] p = {
            {"P1", "Keluhan dan Ketidaksesuaian (Complain & Unconformity)", "4.30"},
            {"P2", "Kesesuaian Layanan (Service Conformity)", "4.50"},
            {"P3", "Kompetensi & Sikap Personel (Personnel Competence & Attitude)", "4.60"},
            {"P4", "Keandalan Peralatan (Equipment Reliability)", "4.20"},
            {"P5", "Kualitas Hasil Uji (Validity & Accuracy of Results)", "4.55"},
            {"P6", "Komunikasi dan Responsif (Communication & Responsive)", "4.40"},
            {"P7", "Ketidakberpihakan dan Kerahasiaan (Impartiality and Confidentiality)", "4.70"}};
        List<BlimsMasterItem> param = new ArrayList<BlimsMasterItem>();
        int urut = 1;
        for (String[] row : p) {
            int kur = row[1].indexOf(" (");
            param.add(BlimsMasterItem.builder()
                    .id(Long.valueOf(100 + urut)).module("QMS_CSPARAM")
                    .parentId(Long.valueOf(2L)).code(row[0]).name(row[1])
                    .c1(row[1].substring(0, kur))
                    .c2(row[1].substring(kur + 2, row[1].length() - 1))
                    .num1(Double.valueOf(row[2]))
                    .orderNo(Integer.valueOf(urut)).status("Active").build());
            urut++;
        }
        when(svc.children("QMS_CSPARAM", 2L)).thenReturn(param);

        ConcurrentModel model = new ConcurrentModel();
        BlimsQmsFeedbackController c =
                new BlimsQmsFeedbackController(svc, new BlimsQmsCsat(svc));
        String view = c.yearDetail(2026, 1, model,
                new UsernamePasswordAuthenticationToken("admin", "x",
                        Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN"))),
                new RedirectAttributesModelMap());
        assertEquals("blims/qms-feedback", view, "harus merender halaman tahun");

        ClassLoaderTemplateResolver res = new ClassLoaderTemplateResolver();
        res.setPrefix("templates/");
        res.setSuffix(".html");
        res.setCharacterEncoding("UTF-8");
        SpringTemplateEngine eng = new SpringTemplateEngine();
        eng.setTemplateResolver(res);
        MockServletContext sc = new MockServletContext();
        WebContext ctx = new WebContext(new MockHttpServletRequest(sc),
                new MockHttpServletResponse(), sc, Locale.US, model.asMap());
        return eng.process(view, ctx);
    }

    @Test
    void halamanTahunTeruraiTanpaGalat() {
        /* Kalau ada karakter "<" mentah lagi di dalam teks, baris ini melempar
           TemplateInputException dan ujinya merah -- bukan diam-diam lolos. */
        String html = halamanTahun();
        assertTrue(html.length() > 1000, "halaman harus benar-benar terender");
        assertTrue(html.contains("Survey Kepuasan Pelanggan"),
                "kartu utama yang sudah disetujui reviewer harus ada");
    }

    @Test
    void wadahTabelTidakDibatasiTinggiTetap() {
        /* .xl-tablewrap memakai overflow:visible, jadi max-height hanya memesan
           ruang TATA LETAK sementara isinya tetap digambar penuh. Tabel yang
           lebih tinggi dari batas itu meluber dan MENIMPA bagian di bawahnya --
           persis yang terjadi pada tabel 59 responden di halaman ini.

           Diperiksa lewat regex, bukan pencarian teks biasa, supaya angka
           berapa pun ketahuan -- bukan cuma 360px yang kebetulan dicabut. */
        String html = halamanTahun();
        assertFalse(java.util.regex.Pattern
                        .compile("xl-tablewrap[^>]*max-height:\\s*\\d")
                        .matcher(html).find(),
                "wadah tabel di halaman ini tidak boleh dibatasi tinggi tetap");
    }

    @Test
    void satuHalamanMemuatSeluruhBagianYangDiminta() {
        String html = halamanTahun();

        /* panel Form + panel Laporan -- bagian yang sudah benar dan wajib tetap */
        assertTrue(html.contains("Link Google Form"), "panel Form harus tetap ada");
        assertTrue(html.contains("Simpan Link"), "tombol Simpan Link harus tetap ada");
        assertTrue(html.contains("Laporan"), "panel Laporan harus tetap ada");

        /* tiga grafik hasil analisa, di halaman yang sama */
        assertTrue(html.contains("Satisfactory Level from all Parameters"),
                "grafik parameter (GAMBAR 2)");
        assertTrue(html.contains("Trend of Satisfactory Level"),
                "grafik tren tahunan (GAMBAR 3)");
        assertTrue(html.contains("Feedback from Customer"),
                "grafik positif vs korektif (GAMBAR 4)");

        /* kartu ringkasan Total Nilai + Kategori */
        assertTrue(html.contains("Kategori Mutu"), "kartu Kategori harus ada");
        assertTrue(html.contains("responden"), "hitungan responden harus tampil");

        /* satu halaman: tidak ada tab maupun tombol ke halaman analitik terpisah */
        for (String tab : new String[]{"Kuesioner &amp; Import", "Dashboard Analitik",
                                       "Detail &amp; Visualisasi", "Detail & Visualisasi"}) {
            assertFalse(html.contains(tab), "tab/tombol \"" + tab + "\" tidak boleh ada lagi");
        }
    }
}
