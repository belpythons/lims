package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

/**
 * Training Record - revisi #44.
 *
 * <p>Berisi training yang sudah diikuti DAN yang akan datang, datanya bisa
 * disunting di LIMS, sertifikat bisa ditambahkan dari LIMS pada baris mana pun
 * (termasuk yang ditarik dari HRIS), dan tersedia tombol "Update from HRIS".
 */
class BlimsQmsTrainingRecordTest {

    private static final Long SELESAI = Long.valueOf(6101L);
    private static final Long AKAN = Long.valueOf(6102L);

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem sudah = BlimsMasterItem.builder()
                .id(SELESAI).module("QMS_TRAINING").code("22100").c1("Siti Rahmawati")
                .c5("Laboratory").c6("Gas Laboratory").description("Analis")
                .c4("1").name("PELATIHAN PEMAHAMAN DAN PENERAPAN ISO/IEC 17025:2017")
                .c2("QMS-01").c3("Q1 2026").c7("14/02/2026").c8("Komite Akreditasi Nasional")
                .status("Planned").build();
        /* status lama dari import Excel: "Planned" walau tanggal pelaksanaannya
           sudah terisi -- halaman harus membacanya sebagai sudah Selesai */
        BlimsMasterItem akan = BlimsMasterItem.builder()
                .id(AKAN).module("QMS_TRAINING").code("22155").c1("Budi Santoso")
                .c5("Environment Control").c6("Environment Control").description("Teknisi")
                .c4("2").name("Pelatihan Pengambilan Contoh Udara Ambien")
                .c2("EC-04").c3("Q3 2026")
                .status("Planned").build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_TRAINING")).thenReturn(Arrays.asList(sudah, akan));
        when(svc.master(SELESAI)).thenReturn(sudah);
        when(svc.master(AKAN)).thenReturn(akan);
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.children("QMS_TRAINCERT", SELESAI)).thenReturn(Collections.singletonList(
                BlimsMasterItem.builder().id(Long.valueOf(6501L)).module("QMS_TRAINCERT")
                        .parentId(SELESAI).name("sertifikat-17025.pdf")
                        .c1("simpan/sert.pdf").c2("KAN/2026/118").c3("admin")
                        .c4("2026-02-20 10:00").status("Active").build()));
        when(svc.save(any(BlimsMasterItem.class))).thenAnswer(i -> i.getArgument(0));
        return svc;
    }

    private static BlimsQmsTrainingController ctl(BlimsService svc) {
        return new BlimsQmsTrainingController(svc, new HrisPersonelClientBuntu(false, ""));
    }

    private static String render(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = ctl(svcContoh()).list(m, auth);
        assertEquals("blims/qms-training-record", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void membedakanYangSudahDiikutiDanYangAkanDatang() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains(">Selesai</span>"), "training yang sudah diikuti");
        assertTrue(html.contains(">Akan Datang</span>"), "training yang akan datang");
        assertTrue(html.contains("Sudah Diikuti"), "kartu ringkasan sudah diikuti");
        assertTrue(html.contains(">Akan Datang</div>"), "kartu ringkasan akan datang");
        assertFalse(html.contains(">Planned</span>"), "istilah lama tidak boleh tersisa");
    }

    @Test
    void tanggalPelaksanaanTerisiDibacaSebagaiSelesai() {
        /* Data lama dari import Excel berstatus "Planned" walau tanggalnya sudah
           terisi. Tanggal terisi adalah bukti yang lebih kuat daripada status
           yang lupa diubah. */
        assertEquals("Selesai",
                BlimsQmsTrainingController.statusTampil("Planned", "14/02/2026"));
        assertEquals("Akan Datang",
                BlimsQmsTrainingController.statusTampil("Planned", ""));
        assertEquals("Selesai",
                BlimsQmsTrainingController.statusTampil("Completed", ""));
    }

    @Test
    void sertifikatBisaDilihatDiunduhDanDitambahkan() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("sertifikat-17025.pdf"), "sertifikat yang sudah ada tampil");
        assertTrue(html.contains("/qms/docs/file/6501"), "tautan preview sertifikat");
        assertTrue(html.contains("download=true"), "tautan unduh sertifikat");
        assertTrue(html.contains("/qms/training/6102/cert"),
                "sertifikat bisa ditambahkan pada baris yang belum punya");
        assertTrue(html.contains("type=\"file\""), "pemilih berkas tersedia");
    }

    @Test
    void tombolUpdateFromHrisTersedia() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("Update from HRIS"), "tombol tarik HRIS");
        assertTrue(html.contains("/qms/p/training-record/hris"), "rute tarik HRIS");
        assertTrue(html.contains("Sambungan HRIS belum tersedia"),
                "keadaan sambungan dinyatakan terang-terangan");
    }

    @Test
    void tarikHrisTidakMenggandakanBarisYangSudahAda() {
        BlimsService svc = svcContoh();
        RedirectAttributes ra = new RedirectAttributesModelMap();
        ctl(svc).tarikHris(QmsRenderUji.admin(), ra);
        /* HRIS masih buntu: tidak ada yang disimpan, dan pesannya menjelaskan */
        verify(svc, never()).save(any(BlimsMasterItem.class));
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err")).contains("HRIS"),
                "pesan menjelaskan keadaan HRIS");
    }

    @Test
    void dataBisaDisuntingDiLims() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("trEdit(this)"), "tombol ubah per baris");
        assertTrue(html.contains("/qms/training/save"), "rute simpan tersedia");
        assertTrue(html.contains("name=\"pelaksanaan\""), "tanggal pelaksanaan bisa diisi");
        assertTrue(html.contains("name=\"penyelenggara\""), "penyelenggara bisa diisi");
    }

    @Test
    void sembilanKolomMemakaiFilterDropdown() {
        String html = render(QmsRenderUji.admin());
        QmsRenderUji.filterSemuanyaDropdown(html, 9);
        String flt = QmsRenderUji.barisFilter(html);
        assertTrue(flt.contains("data-fixed=\"Selesai|Akan Datang\""), "filter status");
        assertTrue(flt.contains("data-fixed=\"Sudah ada|Belum ada\""), "filter sertifikat");
    }

    @Test
    void nonAdminTidakBisaInput() {
        String html = render(QmsRenderUji.pembaca());
        assertFalse(html.contains("trEdit(this)"), "tombol ubah tidak boleh muncul");
        assertFalse(html.contains("type=\"file\""), "pembaca tidak boleh mengunggah apa pun");
        assertFalse(html.contains("Update from HRIS"), "tombol tarik HRIS hanya untuk admin");
        assertFalse(html.contains("Import Training Record"), "import hanya untuk admin");
        /* tetap bisa melihat dan mengunduh */
        assertTrue(html.contains("sertifikat-17025.pdf"), "pembaca tetap melihat sertifikatnya");
        assertTrue(html.contains("download=true"), "pembaca tetap bisa mengunduh");
        assertTrue(html.contains("class=\"mu-dd\""), "filter tetap tersedia untuk pembaca");
    }

    @Test
    void sertifikatMilikBarisLainTidakBisaDihapus() {
        BlimsService svc = svcContoh();
        when(svc.master(Long.valueOf(8888L))).thenReturn(BlimsMasterItem.builder()
                .id(Long.valueOf(8888L)).module("QMS_TRAINCERT")
                .parentId(Long.valueOf(7777L)).name("milik-baris-lain.pdf").build());
        RedirectAttributes ra = new RedirectAttributesModelMap();
        ctl(svc).hapusSertifikat(SELESAI, Long.valueOf(8888L), QmsRenderUji.admin(), ra);
        verify(svc, never()).deleteMaster(Long.valueOf(8888L));
    }

    @Test
    void hapusTrainingMemeriksaModulnya() {
        BlimsService svc = svcContoh();
        when(svc.master(Long.valueOf(9999L))).thenReturn(BlimsMasterItem.builder()
                .id(Long.valueOf(9999L)).module("INV_ITEM").name("Bahan kimia").build());
        RedirectAttributes ra = new RedirectAttributesModelMap();
        ctl(svc).hapus(Long.valueOf(9999L), QmsRenderUji.admin(), ra);
        verify(svc, never()).deleteMaster(Long.valueOf(9999L));
    }
}
