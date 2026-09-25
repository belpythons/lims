package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ConcurrentModel;

/**
 * Halaman Job Description - revisi #43.
 *
 * <p>Tabel unggah dokumen mengikuti susunan versi revisi, ditambah kolom
 * Jabatan; dokumen bisa diunggah, dipreview, dan diunduh.
 */
class BlimsQmsJobDescHalamanTest {

    private static String render(Authentication auth) {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem a = BlimsMasterItem.builder()
                .id(Long.valueOf(701L)).module("QMS_JOBDESC")
                .code("JD-01").name("Analis Laboratorium Gas")
                .c1("Gas Laboratory").c2("Supervisor Lab").c3("D3 Kimia")
                .c6("14/02/2026").c7("Uraian Jabatan Analis Laboratorium Gas")
                .c8("02").c9("01").description("Ditinjau tahunan").status("Berlaku")
                .orderNo(Integer.valueOf(1)).build();
        /* entri kedua tanpa c7/c8/c9: data lama yang belum punya kolom baru */
        BlimsMasterItem b = BlimsMasterItem.builder()
                .id(Long.valueOf(702L)).module("QMS_JOBDESC")
                .code("JD-02").name("PENYELIA PENGENDALIAN MUTU LABORATORIUM LINGKUNGAN")
                .c1("Environmental Control").c6("03/03/2025")
                .description("-").status("Ditarik")
                .orderNo(Integer.valueOf(2)).build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_JOBDESC")).thenReturn(Arrays.asList(a, b));
        /* revisi43-25sep: pemilik dokumen. Nama sengaja dibuat-buat - ketentuan
           revisi ini melarang memakai data pekerja asli untuk uji coba. */
        when(svc.masters("QMS_JDPERSON")).thenReturn(Collections.singletonList(
                BlimsMasterItem.builder().id(Long.valueOf(9101L)).module("QMS_JDPERSON")
                        .parentId(Long.valueOf(701L)).name("Dummy Analis Satu")
                        .c1("5501").status("Active").build()));
        when(svc.masters("MPS_PERSON")).thenReturn(Arrays.asList(
                BlimsMasterItem.builder().id(Long.valueOf(5501L)).module("MPS_PERSON")
                        .code("DM-01").name("Dummy Analis Satu").status("Active").build(),
                BlimsMasterItem.builder().id(Long.valueOf(5502L)).module("MPS_PERSON")
                        .code("DM-02").name("Dummy Analis Dua").status("Active").build()));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        /* dokumen aktif: tanpa ini ikon preview/unduh tidak dirender sama sekali */
        when(svc.children("QMS_JDVER", Long.valueOf(701L))).thenReturn(
                Collections.singletonList(BlimsMasterItem.builder()
                        .id(Long.valueOf(8101L)).module("QMS_JDVER")
                        .parentId(Long.valueOf(701L)).code("1")
                        .name("jd-01.pdf").c1("simpan/jd-01.pdf").c6("Y")
                        .status("Active").build()));

        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsJobDescController(svc).list(null, null, m, auth);
        assertEquals("blims/qms-jobdesc", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void kolomJabatanAdaBersamaSusunanVersiRevisi() {
        String html = render(QmsRenderUji.admin());
        /* revisi43-teks-25sep: sebagian <th> kini membawa kelas lebar (c-no,
           c-pendek, c-status, c-aksi), jadi yang diperiksa keberadaan KOLOMNYA -
           bukan bentuk markupnya. Mencocokkan "<th>X</th>" persis membuat uji
           ini gagal oleh penambahan kelas, bukan oleh kolom yang hilang. */
        for (String kolom : new String[]{"No. Dokumen", "Jabatan", "Judul Dokumen",
                "Revisi", "No. Terbit", "Tgl Terbit", "Keterangan", "Status"}) {
            assertTrue(html.matches("(?s).*<th[^>]*>" + java.util.regex.Pattern.quote(kolom)
                    + "</th>.*"), "kolom " + kolom);
        }
    }

    @Test
    void judulDokumenTidakPernahKosongUntukDataLama() {
        /* JD-02 belum punya c7; kolom Judul Dokumen jatuh balik ke nama jabatan
           supaya barisnya tidak tampil setengah kosong. */
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("Uraian Jabatan Analis Laboratorium Gas"), "judul terisi");
        assertTrue(html.contains("PENYELIA PENGENDALIAN MUTU LABORATORIUM LINGKUNGAN"),
                "data lama tetap tampil");
    }

    @Test
    void statusHanyaActiveAtauWithdrawn() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains(">Active</span>"), "status lama Berlaku -> Active");
        assertTrue(html.contains(">Withdrawn</span>"), "status lama Ditarik -> Withdrawn");
        assertFalse(html.contains(">Berlaku</span>"), "istilah lama tidak boleh tersisa");
    }

    @Test
    void sembilanKolomMemakaiFilterDropdown() {
        String html = render(QmsRenderUji.admin());
        /* 9, bukan 8: kolom Nama Pekerja ikut berfilter sejak revisi43-25sep. */
        QmsRenderUji.filterSemuanyaDropdown(html, 9);
        assertTrue(QmsRenderUji.barisFilter(html).contains("data-fixed=\"Active|Withdrawn\""),
                "kolom Status memakai daftar tetap");
    }

    @Test
    void dokumenBisaDiunggahDipreviewDanDiunduh() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("/qms/jobdesc/701/doc"), "rute unggah tersedia di baris");
        assertTrue(html.contains("type=\"file\""), "pemilih berkas tersedia");
        assertTrue(html.contains("download=true"), "tautan unduh tersedia");
    }

    @Test
    void seluruhAksiBerupaIkon() {
        QmsRenderUji.aksiBerupaIkon(render(QmsRenderUji.admin()),
                "visibility", "download", "edit", "delete", "upload_file");
    }

    @Test
    void nonAdminTidakBisaInput() {
        String html = render(QmsRenderUji.pembaca());
        assertFalse(html.contains("/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("openEditModal(this)"), "tombol edit tidak boleh muncul");
        assertFalse(html.contains("class=\"qd-add\""), "form tambah tidak boleh muncul");
        assertFalse(html.contains("type=\"file\""), "pembaca tidak boleh mengunggah");
        assertTrue(html.contains("class=\"mu-dd\""), "filter tetap tersedia untuk pembaca");
        assertTrue(html.contains("<th>Jabatan</th>"), "tabel tetap tampil untuk pembaca");
    }

    @Test
    void hapusMemeriksaModulnya() {
        /* blims_master_item dipakai bersama 16+ modul: tanpa pemeriksaan modul,
           rute ini bisa menghapus record modul lain yang kebetulan ber-id sama. */
        BlimsService svc = mock(BlimsService.class);
        when(svc.master(Long.valueOf(999L))).thenReturn(BlimsMasterItem.builder()
                .id(Long.valueOf(999L)).module("INV_ITEM").name("Bahan kimia").build());
        org.springframework.web.servlet.mvc.support.RedirectAttributes ra =
                new org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap();
        String view = new BlimsQmsJobDescController(svc)
                .deleteJd(Long.valueOf(999L), QmsRenderUji.admin(), ra);
        assertEquals("redirect:/qms/p/job-description", view);
        verify(svc, never()).deleteMaster(any());
    }

    /* ============ revisi43-25sep: kolom Nama Pekerja ============ */

    @Test
    void kolomNamaPekerjaTampilDanTerisiDariDataPersonil() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("Nama Pekerja"), "kepala kolom Nama Pekerja");
        assertTrue(html.contains("Dummy Analis Satu"), "nama pemilik dokumen terisi");
        /* JD kedua belum punya pemilik - selnya harus "-" seperti kolom lain,
           bukan kosong melompong yang membuat barisnya terlihat rusak. */
        assertTrue(html.contains("JD-02"), "baris tanpa pemilik tetap tampil");
    }

    @Test
    void pilihanPekerjaDiambilDariRosterPersonil() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("name=\"personId\""),
                "pekerja dipilih dari roster, bukan diketik ulang");
        assertTrue(html.contains("Dummy Analis Dua"),
                "seluruh personil jadi pilihan, bukan hanya yang sudah punya JD");
    }

    @Test
    void tanpaRosterPersonilKolomJadiIsianTeksBiasa() {
        /* Permintaannya eksplisit: "jika belum tersedia, kolom berupa isian teks
           biasa" - jadi halaman tetap bisa dipakai di instance yang modul
           Manpower & Schedule-nya belum terisi. */
        BlimsService svc = mock(BlimsService.class);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_JOBDESC")).thenReturn(Collections.singletonList(
                BlimsMasterItem.builder().id(Long.valueOf(701L)).module("QMS_JOBDESC")
                        .code("JD-01").name("Analis").status("Active")
                        .orderNo(Integer.valueOf(1)).build()));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());

        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsJobDescController(svc).list(null, null, m,
                QmsRenderUji.admin());
        String html = QmsRenderUji.render(view, m);
        assertTrue(html.contains("name=\"pekerja\""), "jatuh ke isian teks biasa");
        assertFalse(html.contains("name=\"personId\""),
                "dropdown kosong tidak ditampilkan");
    }

    /* ============ revisi43-teks-25sep: tidak ada teks terpotong ============ */

    @Test
    void tidakAdaTulisanYangDipotongDiHalamanIni() {
        String html = render(QmsRenderUji.admin());

        /* Sel tabel memang sudah membungkus sejak tabel-utuh-24sep. Yang dulu
           memotong adalah TOMBOL FILTER: .mu-ddbtn .v pada komponen bersama
           memakai text-overflow:ellipsis, dan itulah asal "General Affa...".
           Penimpaannya berlingkup halaman ini lewat kelas .jd-utuh. */
        assertTrue(html.contains("jd-utuh"), "penanda lingkup halaman terpasang");
        assertTrue(html.contains(".jd-utuh .mu-ddbtn .v"), "tombol filter ikut dibungkus");
        assertTrue(html.contains("text-overflow:clip"), "pemotongan titik-titik dibatalkan");

        /* colgroup persentase dibuang: dengan table-layout:auto ia memaksa
           pembagian yang tidak melihat isi, sehingga kolom teks panjang
           terperas justru pada baris dengan jabatan terpanjang. */
        assertFalse(html.contains("<colgroup>"),
                "lebar tidak lagi dipatok persentase mati");
        for (String pendek : new String[]{"c-no", "c-pendek", "c-status", "c-aksi"}) {
            assertTrue(html.contains(pendek), "kolom pendek dipatok: " + pendek);
        }
    }

    @Test
    void namaBerkasDitampilkanPenuh() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("jd-01.pdf"), "nama berkas tampil, bukan hanya ikon");
        assertTrue(html.contains("jd-berkas"), "kelas pembungkus nama berkas terpasang");
    }

    @Test
    void tetapRapiSaatDiperkecilDanSaatDicetak() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("@media (max-width:1200px)"), "aturan layar kecil");
        assertTrue(html.contains("@media print"), "aturan cetak");
        assertTrue(html.contains("page-break-inside:avoid"),
                "baris tidak terbelah antar halaman cetak");
        /* Pembungkus tabel TIDAK boleh diberi overflow: itu memotong menu
           dropdown filter - bug yang baru diperbaiki 25 Sep pagi. */
        assertFalse(html.matches("(?s).*xl-tablewrap[^>]*overflow.*"),
                "wadah tabel tidak boleh jadi konteks gulir");
    }
}
