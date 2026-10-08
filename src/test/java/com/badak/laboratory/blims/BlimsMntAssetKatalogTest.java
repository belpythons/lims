package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ConcurrentModel;

/**
 * Register Alat - revisi #51 tahap 1 (katalog bergambar, filter, paginasi).
 *
 * <p>Modul Maintenance sebelumnya tidak punya satu pun uji, jadi setiap
 * perubahan tampilannya tidak punya jaring pengaman.
 */
class BlimsMntAssetKatalogTest {

    private static final Long ALAT = Long.valueOf(8101L);
    private static final Long FOTO = Long.valueOf(8201L);

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem a = BlimsMasterItem.builder()
                .id(ALAT).module("MNT_ASSET").code("GC-01")
                .name("Gas Chromatograph Agilent 7890B")
                .c1("Agilent 7890B").c2("SN-2019-0042").c3("Gas Laboratory")
                .c4("Ronggo").c5("Aktif").c6("2019-05-14")
                .description("Alat utama analisa komposisi gas").build();
        /* alat kedua TANPA foto: kartunya harus tetap tampil dengan ikon pengganti */
        BlimsMasterItem b = BlimsMasterItem.builder()
                .id(Long.valueOf(8102L)).module("MNT_ASSET").code("SPEC-02")
                .name("SPEKTROFOTOMETER UV-VIS DENGAN NAMA YANG SANGAT PANJANG")
                .c1("Shimadzu UV-1900").c3("Wet Laboratory").c5("Rusak").build();

        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("MNT_ASSET")).thenReturn(Arrays.asList(a, b));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        /* modul ini membaca lewat masters() lalu disaring parentId, bukan children() */
        when(svc.masters("MNT_FILE")).thenReturn(Collections.singletonList(
                BlimsMasterItem.builder().id(FOTO).module("MNT_FILE").parentId(ALAT)
                        .code("ASSET").c2("FOTO").name("gc-01.jpg")
                        .c1("simpan/gc-01.jpg").c4("2026-09-26 08:00").build()));
        return svc;
    }

    private static String render(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMntController(svcContoh())
                .assetList(null, null, null, null, m, auth);
        assertEquals("blims/mnt-asset", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void katalogBergambarMenggantikanTabel() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("class=\"ast-grid\""), "katalog berupa grid kartu");
        assertTrue(html.contains("class=\"ast-card\""), "tiap alat satu kartu");
        assertFalse(html.contains("<table>"), "tabel lama sudah tidak dipakai");
    }

    @Test
    void kartuMenampilkanFotoAtauIkonPengganti() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("/mnt/file/" + FOTO), "foto alat ditampilkan dari berkasnya");
        /* alat tanpa foto TIDAK boleh hilang dari katalog */
        assertTrue(html.contains("SPEKTROFOTOMETER UV-VIS DENGAN NAMA YANG SANGAT PANJANG"),
                "alat tanpa foto tetap tampil");
        assertTrue(html.contains("Belum ada foto"), "ikon pengganti untuk alat tanpa foto");
    }

    @Test
    void namaAlatTidakDipotong() {
        String html = render(QmsRenderUji.admin());
        int a = html.indexOf(".ast-nama {");
        assertTrue(a > 0, "aturan nama alat harus ada");
        String aturan = html.substring(a, html.indexOf('}', a));
        assertTrue(aturan.contains("white-space:normal"), "nama panjang membungkus, bukan dipotong");
        assertFalse(aturan.contains("text-overflow"), "nama alat tidak boleh dipotong");
    }

    @Test
    void tombolNewEquipmentRegisterHanyaSatu() {
        String html = render(QmsRenderUji.admin());
        int pertama = html.indexOf("New Equipment Register");
        assertTrue(pertama > 0, "tombol pendaftaran alat");
        assertEquals(-1, html.indexOf("New Equipment Register", pertama + 1),
                "tombol kembar harus sudah dihapus: hanya satu");
        assertFalse(html.contains("> Formulir Alat</button>"), "label lama Formulir Alat sudah diganti");
        assertTrue(html.indexOf("id=\"formAset\"") > pertama, "tombol berada di kartu formulir, sebelum isian formulirnya");
    }

    @Test
    void paginasiTersedia() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("id=\"astPager\""), "kendali paginasi");
        assertTrue(html.contains("data-arah=\"1\""), "tombol halaman berikutnya");
        assertTrue(html.contains("data-arah=\"-1\""), "tombol halaman sebelumnya");
        assertTrue(html.contains("PER_HALAMAN"), "jumlah kartu per halaman dibatasi");
    }

    @Test
    void statusMemakaiEmpatPilihanYangDiminta() {
        String html = render(QmsRenderUji.admin());
        for (String s : new String[]{"Active", "Under Maintenance", "Out of Service", "Retired"}) {
            assertTrue(html.contains(">" + s + "</option>"), "pilihan status " + s);
        }
        /* data lama berbahasa Indonesia dipetakan saat dibaca, tanpa migrasi */
        assertEquals("Active", BlimsMntController.statusAsetTampil("Aktif"));
        assertEquals("Out of Service", BlimsMntController.statusAsetTampil("Rusak"));
        assertEquals("Under Maintenance", BlimsMntController.statusAsetTampil("Dalam Perbaikan"));
        assertEquals("Retired", BlimsMntController.statusAsetTampil("Non-aktif"));
    }

    @Test
    void seluruhAksiBerupaIkonBertooltip() {
        String html = render(QmsRenderUji.admin());
        for (String ikon : new String[]{"visibility", "edit", "upload", "delete"}) {
            assertTrue(html.contains(">" + ikon + "</span>"), "ikon " + ikon);
        }
        for (String teks : new String[]{">Detail</a>", ">Ubah</a>", ">Hapus</button>"}) {
            assertFalse(html.contains(teks), "aksi teks \"" + teks + "\" harus sudah jadi ikon");
        }
        assertTrue(html.contains("onsubmit=\"return confirm("), "hapus wajib konfirmasi");
        for (String judul : new String[]{"Lihat foto alat", "Ubah data alat", "Hapus alat ini"}) {
            assertTrue(html.contains("title=\"" + judul + "\""), "tooltip \"" + judul + "\"");
        }
    }

    @Test
    void pembacaTidakBisaInput() {
        String html = render(QmsRenderUji.pembaca());
        assertFalse(html.contains("New Equipment Register"), "tombol daftar hanya admin");
        assertFalse(html.contains("/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("type=\"file\""), "pembaca tidak boleh mengunggah foto");
        /* tetap bisa melihat katalognya */
        assertTrue(html.contains("class=\"ast-card\""), "katalog tetap tampil untuk pembaca");
        assertTrue(html.contains("GC-01"), "isi katalog tetap terbaca");
    }

    @Test
    void ikonMataMenampilkanFotoBukanPindahKeDetail() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("onclick=\"astLihat(this)\""), "ikon mata memicu pratinjau foto");
        assertTrue(html.contains("id=\"astLb\""), "jendela pratinjau ada");
        assertTrue(html.contains("Buka detail alat"), "dari pratinjau tetap bisa ke detail");
        assertFalse(html.contains("title=\"Lihat detail alat\""), "ikon mata tidak lagi sekadar tautan ke detail");
    }
}
