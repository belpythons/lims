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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/**
 * Tombol "Hapus" pada halaman folder Uji Profisiensi.
 *
 * <p>Yang dijaga di sini bukan "tombolnya ada", melainkan CAKUPAN hapusnya:
 * hanya dokumen checklist dan data peserta milik folder itu sendiri. Satu tabel
 * {@code blims_master_item} dipakai bersama 16+ modul, jadi kesalahan cakupan
 * tidak akan terlihat sebagai galat -- ia diam-diam membuang data modul lain.
 */
class BlimsQmsPtFolderHapusTest {

    /* id yang dipakai berulang: folder yang dihapus, dan tetangganya yang
       TIDAK boleh ikut terhapus. */
    private static final long UP_DAUN = 110L;      // WET LAB 2026 / Water Pollutant
    private static final long UP_INDUK = 10L;      // WET LAB 2026
    private static final long UP_TETANGGA = 120L;  // WET LAB 2026 / Water Supply
    private static final long UB_DAUN = 101L;      // ILM 2026 / ILM 138 PKT

    private BlimsService svc;

    private static BlimsMasterItem folder(long id, Long parent, String jenis,
                                          String tahun, String kategori, String nama) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module("QMS_PTFOLDER")
                .parentId(parent).c1(jenis).c2(tahun).c3(kategori).name(nama)
                .status("Active").build();
    }

    private static BlimsMasterItem anak(long id, long parent, String modul) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module(modul)
                .parentId(Long.valueOf(parent)).name("berkas-" + id + ".pdf")
                .c6("Y").status("Active").build();
    }

    private BlimsQmsPtFolderController controller() {
        svc = mock(BlimsService.class);

        BlimsMasterItem induk = folder(UP_INDUK, null, "UP", "2026", "WET LAB", "WET LAB 2026");
        /* orderNo diisi karena namaPaket() Uji Profisiensi memakai urutan untuk
           mengambil nama baku dari STRUKTUR -- itulah yang membuat Ganti Nama
           tidak bocor ke daftar depan. */
        BlimsMasterItem daun = folder(UP_DAUN, Long.valueOf(UP_INDUK), "UP", "2026",
                "WET LAB", "Water Pollutant");
        daun.setOrderNo(Integer.valueOf(1));
        BlimsMasterItem tetangga = folder(UP_TETANGGA, Long.valueOf(UP_INDUK), "UP", "2026",
                "WET LAB", "Water Supply");
        tetangga.setOrderNo(Integer.valueOf(2));
        BlimsMasterItem ubInduk = folder(1L, null, "UB", "2026", "ILM", "ILM 2026");
        BlimsMasterItem ubDaun = folder(UB_DAUN, Long.valueOf(1L), "UB", "2026",
                "ILM", "ILM 138 PKT");

        when(svc.master(UP_INDUK)).thenReturn(induk);
        when(svc.master(UP_DAUN)).thenReturn(daun);
        when(svc.master(UP_TETANGGA)).thenReturn(tetangga);
        when(svc.master(1L)).thenReturn(ubInduk);
        when(svc.master(UB_DAUN)).thenReturn(ubDaun);

        when(svc.masters("QMS_PTFOLDER"))
                .thenReturn(Arrays.asList(induk, daun, tetangga, ubInduk, ubDaun));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.children("QMS_PTFOLDER", UP_INDUK)).thenReturn(Arrays.asList(daun, tetangga));
        when(svc.children("QMS_PTFOLDER", 1L)).thenReturn(Arrays.asList(ubDaun));

        /* isi folder yang akan dihapus */
        when(svc.children("QMS_PTDOC", UP_DAUN)).thenReturn(Arrays.asList(
                anak(901L, UP_DAUN, "QMS_PTDOC"), anak(902L, UP_DAUN, "QMS_PTDOC")));
        when(svc.children("QMS_PTPESERTA", UP_DAUN)).thenReturn(Arrays.asList(
                anak(911L, UP_DAUN, "QMS_PTPESERTA")));
        /* isi folder TETANGGA -- tidak boleh ikut terhapus */
        when(svc.children("QMS_PTDOC", UP_TETANGGA)).thenReturn(Arrays.asList(
                anak(903L, UP_TETANGGA, "QMS_PTDOC")));
        when(svc.children("QMS_PTPESERTA", UP_TETANGGA)).thenReturn(Arrays.asList(
                anak(912L, UP_TETANGGA, "QMS_PTPESERTA")));

        return new BlimsQmsPtFolderController(svc);
    }

    private static UsernamePasswordAuthenticationToken admin() {
        return new UsernamePasswordAuthenticationToken("admin", "x",
                Arrays.asList(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private static UsernamePasswordAuthenticationToken pembaca() {
        return new UsernamePasswordAuthenticationToken("analis", "x",
                Arrays.asList(new SimpleGrantedAuthority("ROLE_USER")));
    }

    private static RedirectAttributes ra() {
        return new RedirectAttributesModelMap();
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

    @Test
    void hapusHanyaIsiFolderItuSendiri() {
        BlimsQmsPtFolderController c = controller();
        String view = c.hapusFolder(Long.valueOf(UP_DAUN), admin(), ra());

        /* yang memang miliknya: dua dokumen, satu peserta, lalu foldernya */
        verify(svc).deleteMaster(901L);
        verify(svc).deleteMaster(902L);
        verify(svc).deleteMaster(911L);
        verify(svc).deleteMaster(UP_DAUN);

        /* tetangga, induk, dan folder Uji Banding tidak boleh tersentuh */
        verify(svc, never()).deleteMaster(903L);
        verify(svc, never()).deleteMaster(912L);
        verify(svc, never()).deleteMaster(UP_TETANGGA);
        verify(svc, never()).deleteMaster(UP_INDUK);
        verify(svc, never()).deleteMaster(UB_DAUN);
        /* tepat empat penghapusan, tidak lebih */
        verify(svc, times(4)).deleteMaster(anyLong());

        assertEquals("redirect:/qms/pt/f/" + UP_INDUK, view,
                "kembali ke folder tahun di atasnya, tempat folder itu terdaftar");
    }

    @Test
    void ujiBandingTidakBisaDihapus() {
        BlimsQmsPtFolderController c = controller();
        String view = c.hapusFolder(Long.valueOf(UB_DAUN), admin(), ra());
        verify(svc, never()).deleteMaster(anyLong());
        assertEquals("redirect:/qms/pt/f/" + UB_DAUN, view);
    }

    @Test
    void folderYangMasihMemuatFolderLainDitolak() {
        BlimsQmsPtFolderController c = controller();
        String view = c.hapusFolder(Long.valueOf(UP_INDUK), admin(), ra());
        verify(svc, never()).deleteMaster(anyLong());
        assertEquals("redirect:/qms/pt/f/" + UP_INDUK, view);
    }

    @Test
    void tanpaIzinTulisTidakMenghapusApaPun() {
        BlimsQmsPtFolderController c = controller();
        String view = c.hapusFolder(Long.valueOf(UP_DAUN), pembaca(), ra());
        verify(svc, never()).deleteMaster(anyLong());
        assertEquals("redirect:/qms/pt/f/" + UP_DAUN, view);
    }

    @Test
    void idModulLainTidakPernahDihapus() {
        /* blims_master_item dipakai bersama 16+ modul: id yang sama bisa milik
           modul lain. Alamat ini tidak boleh menyentuhnya. */
        BlimsQmsPtFolderController c = controller();
        when(svc.master(555L)).thenReturn(BlimsMasterItem.builder()
                .id(Long.valueOf(555L)).module("QMS_KUM").name("Kaji Ulang 2026").build());
        String view = c.hapusFolder(Long.valueOf(555L), admin(), ra());
        verify(svc, never()).deleteMaster(anyLong());
        assertEquals("redirect:/qms/p/uji-profisiensi", view);
    }

    @Test
    @SuppressWarnings("unchecked")
    void gantiNamaTidakBocorKeDaftarDepan() {
        /* Penjaga regresi untuk perbaikan revisi #19 yang sudah ada: mengganti
           nama sebuah folder Uji Profisiensi hanya mengubah nama di halaman
           folder itu, tidak boleh mengubah daftar folder di halaman depan --
           daftar itu memakai nama baku dari STRUKTUR, bukan nama yang disimpan. */
        BlimsQmsPtFolderController c = controller();
        c.rename(Long.valueOf(UP_DAUN), "Nama Karangan Sendiri", admin(), ra());

        ConcurrentModel m = new ConcurrentModel();
        c.uji(null, null, "WET LAB", null, m, admin());
        List<Map<String, Object>> subCards =
                (List<Map<String, Object>>) m.asMap().get("subCards");
        List<String> nama = new ArrayList<String>();
        for (Map<String, Object> s : subCards) {
            nama.add(String.valueOf(s.get("nama")));
        }
        assertTrue(nama.contains("Water Pollutant"),
                "daftar depan tetap memakai nama baku");
        assertFalse(nama.contains("Nama Karangan Sendiri"),
                "nama hasil Ganti Nama tidak boleh bocor ke daftar folder depan");
    }

    @Test
    void tombolHapusHanyaTampilDiFolderDaunUjiProfisiensi() {
        BlimsQmsPtFolderController c = controller();

        /* UP daun -> tombol Hapus ada, beserta rute dan konfirmasinya */
        ConcurrentModel mUp = new ConcurrentModel();
        String html = render(c.folder(Long.valueOf(UP_DAUN), mUp, admin()), mUp);
        assertTrue(html.contains("/qms/pt/f/" + UP_DAUN + "/delete"), "rute hapus terpasang");
        assertTrue(html.contains("pdHapus(this)"), "konfirmasi dipasang di form");
        assertTrue(html.contains("Ganti Nama"), "tombol lama tetap ada");

        /* UP induk (masih punya folder di dalamnya) -> tidak ada tombol Hapus */
        ConcurrentModel mInduk = new ConcurrentModel();
        String htmlInduk = render(c.folder(Long.valueOf(UP_INDUK), mInduk, admin()), mInduk);
        assertFalse(htmlInduk.contains("/delete"),
                "folder tahun tidak boleh bisa dihapus dari sini");

        /* Uji Banding -> tampilannya tidak berubah sama sekali */
        ConcurrentModel mUb = new ConcurrentModel();
        String htmlUb = render(c.folder(Long.valueOf(UB_DAUN), mUb, admin()), mUb);
        assertFalse(htmlUb.contains("/delete"), "Uji Banding tidak boleh dapat tombol Hapus");
        assertTrue(htmlUb.contains("Ganti Nama"), "Ganti Nama Uji Banding tetap seperti semula");

        /* tanpa izin tulis -> tidak ada tombol sama sekali */
        ConcurrentModel mBaca = new ConcurrentModel();
        String htmlBaca = render(c.folder(Long.valueOf(UP_DAUN), mBaca, pembaca()), mBaca);
        assertFalse(htmlBaca.contains("/delete"));
        assertFalse(htmlBaca.contains("Ganti Nama"));
    }

    /**
     * Tombolnya harus mengatakan apa yang sebenarnya dihapus: SATU TAHUN.
     *
     * <p>Selama labelnya cuma "Hapus", tidak ada apa pun di layar yang
     * membedakan "menghapus tahun ini" dari "menghapus itemnya" - dan itulah
     * yang membuat hilangnya Water Pollutant 24 Sep 2026 terbaca sebagai
     * kategorinya yang terhapus.
     */
    @Test
    void tombolHapusMenyebutTahunYangAkanHilang() {
        BlimsQmsPtFolderController c = controller();
        ConcurrentModel m = new ConcurrentModel();
        String html = render(c.folder(Long.valueOf(UP_DAUN), m, admin()), m);

        assertTrue(html.contains("Hapus Uji Profisiensi 2026"),
                "label menyebut jenis uji beserta tahunnya");
        assertTrue(html.contains("data-tahun=\"2026\""),
                "tahun dikirim ke konfirmasi lewat data-*, bukan th:onsubmit");
        assertTrue(html.contains("data-nama=\"Water Pollutant\""),
                "nama item ikut dikirim supaya konfirmasi menyebutnya");

        /* sasarannya folder DAUN (item + tahun), bukan folder tahun induknya */
        assertTrue(html.contains("/qms/pt/f/" + UP_DAUN + "/delete"));
        assertFalse(html.contains("/qms/pt/f/" + UP_INDUK + "/delete"),
                "folder induk tidak boleh pernah jadi sasaran tombol ini");
    }
}
