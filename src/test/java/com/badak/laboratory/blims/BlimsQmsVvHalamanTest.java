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
 * Halaman Verifikasi &amp; Validasi Metode (#32) dan Estimasi Ketidakpastian (#33).
 *
 * <p>Satu template {@code qms-vv} melayani KEDUA halaman; yang membedakan hanya
 * slot berkas ("vv" / "kp") dan label kartunya. Jadi pemeriksaan di sini
 * berlaku untuk dua revisi sekaligus.
 */
class BlimsQmsVvHalamanTest {

    /** Dua parameter: satu sudah ada report, satu belum. */
    private static BlimsService svcContoh(String slot) {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem p1 = BlimsMasterItem.builder()
                .id(Long.valueOf(301L)).module("QMS_PARAMREG")
                .c1("Gas Laboratory").c2("Natural Gas")
                .name("Komposisi Hidrokarbon C1-C6+").c3("% mol").c4("ASTM D1945")
                .description("Rutin").status("Active").orderNo(Integer.valueOf(1)).build();
        BlimsMasterItem p2 = BlimsMasterItem.builder()
                .id(Long.valueOf(302L)).module("QMS_PARAMREG")
                .c1("Environmental Control").c2("Air Limbah")
                .name("Merkuri Terlarut").c3("mg/L").c4("SNI 6989.78:2011")
                .description("-").status("Active").orderNo(Integer.valueOf(2)).build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("QMS_PARAMREG")).thenReturn(Arrays.asList(p1, p2));
        when(svc.masters("QMS_PARAMREGFILE")).thenReturn(Collections.singletonList(
                BlimsMasterItem.builder().id(Long.valueOf(9101L)).module("QMS_PARAMREGFILE")
                        .parentId(Long.valueOf(301L)).code(slot)
                        .name("laporan-verifikasi-d1945.pdf").c1("simpan/lap.pdf")
                        .c6("Y").status("Active").build()));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        return svc;
    }

    private static String renderVv(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsVvController(svcContoh("vv")).indexVv(m, auth);
        assertEquals("blims/qms-vv", view);
        return QmsRenderUji.render(view, m);
    }

    private static String renderKp(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsQmsVvController(svcContoh("kp")).indexKp(m, auth);
        assertEquals("blims/qms-vv", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void enamKolomTabelSesuaiPermintaan() {
        String html = renderVv(QmsRenderUji.admin());
        for (String kolom : new String[]{"Bidang Pengujian", "Bahan Uji", "Nama Parameter",
                "Satuan", "Metode", "Tahun Verifikasi", "Tanggal Berlaku", "LOQ", "Status"}) {
            assertTrue(html.contains("<th>" + kolom + "</th>"), "kolom " + kolom);
        }
        assertTrue(html.contains("Report Verifikasi / Validasi"), "kolom Report (#32)");
        assertTrue(renderKp(QmsRenderUji.admin()).contains("Report Ketidakpastian"),
                "kolom Report (#33)");
    }

    @Test
    void bidangBahanParameterTetapIsianBebas() {
        /* Permintaannya eksplisit: ketiga kolom ini DIISI BEBAS, bukan dipilih.
           Yang jadi dropdown hanya filternya, bukan formulir tambahnya. */
        String html = renderVv(QmsRenderUji.admin());
        for (String nama : new String[]{"bidang", "bahan", "nama"}) {
            assertTrue(html.contains("name=\"" + nama + "\""), "isian " + nama + " ada");
            assertFalse(html.contains("<select name=\"" + nama + "\""),
                    "isian " + nama + " tidak boleh berupa pilihan tertutup");
        }
    }

    @Test
    void enamKolomMemakaiFilterDropdown() {
        String html = renderVv(QmsRenderUji.admin());
        QmsRenderUji.filterSemuanyaDropdown(html, 10);
        assertTrue(QmsRenderUji.barisFilter(html).contains("data-fixed=\"Sudah ada|Belum ada\""),
                "kolom Report disaring menurut keadaan berkasnya");
    }

    @Test
    void kolomReportDisaringMenurutKeadaanBukanNamaBerkas() {
        /* Nama berkas berbeda di tiap baris. Kalau filternya membaca teks sel,
           pilihannya jadi daftar nama file dan tidak ada gunanya. */
        String html = renderVv(QmsRenderUji.admin());
        assertTrue(html.contains("data-val=\"Sudah ada\""), "baris berberkas ditandai");
        assertTrue(html.contains("data-val=\"Belum ada\""), "baris tanpa berkas ditandai");
    }

    @Test
    void seluruhAksiBerupaIkon() {
        QmsRenderUji.aksiBerupaIkon(renderVv(QmsRenderUji.admin()),
                "visibility", "download", "edit", "delete", "upload_file");
    }

    @Test
    void tiapIkonAksiPunyaTooltip() {
        /* Ikon tanpa teks hanya bisa dipahami lewat tooltipnya. */
        String html = renderVv(QmsRenderUji.admin());
        for (String judul : new String[]{"Preview berkas", "Unduh berkas",
                "Ubah entri ini", "Hapus entri ini", "Unggah berkas dokumen ini"}) {
            assertTrue(html.contains("title=\"" + judul + "\""), "tooltip \"" + judul + "\"");
        }
    }

    @Test
    void barisFilterBeradaDiBawahHeaderKolom() {
        /* Konvensi B: filternya di BAWAH baris judul kolom, bukan panel terpisah. */
        String html = renderVv(QmsRenderUji.admin());
        int header = html.indexOf("<th>Bidang Pengujian</th>");
        int filter = html.indexOf("<tr class=\"flt\">");
        assertTrue(header > 0 && filter > header,
                "baris filter harus berada sesudah baris judul kolom");
    }

    @Test
    void kolomAksiSamaDenganAcuanMetodeUji() {
        /* Bentuk kolom Aksi mengikuti qms-metode-tabel (TKI/gas): kelima ikon
           berkumpul di kolom Aksi dengan urutan dan tooltip yang sama persis. */
        String html = renderVv(QmsRenderUji.admin());
        int a = html.indexOf("<td class=\"aksi\">");
        assertTrue(a > 0, "kolom Aksi harus ada");
        String sel = html.substring(a, html.indexOf("</td>", a));

        java.util.List<String> ikon = new java.util.ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("material-icons\">(\\w+)<").matcher(sel);
        while (m.find()) {
            ikon.add(m.group(1));
        }
        assertEquals(Arrays.asList("visibility", "download", "edit", "delete", "upload_file"),
                ikon, "urutan ikon harus sama dengan acuan metode uji");
        /* revisi33b-26sep: baris unggah terpisah (.qd-fileform) tidak dipakai
           lagi di halaman ini - unggah ikut satu deret ikon, pemilih berkasnya
           disembunyikan dan dipicu dari ikon upload_file. */
        assertTrue(sel.contains("style=\"display:none\""),
                "unggah harus ikut satu deret ikon dengan pemilih berkas tersembunyi");
        assertFalse(sel.contains("qd-fileform"),
                "baris unggah terpisah harus sudah hilang dari sel aksi");
    }

    @Test
    void formUnggahTetapSatuBarisRingkas() {
        /* Revisi #33 butir 3 tetap terpenuhi: yang satu baris adalah FORM
           unggahnya -- pemilih berkas dan tombolnya sebaris, tidak bertumpuk. */
        String html = renderKp(QmsRenderUji.admin());
        assertTrue(html.contains(".qd-fileform { display: flex;"),
                "form unggah menata pemilih berkas dan tombolnya menyamping");
        assertFalse(html.contains("class=\"vv-fileform\""),
                "wadah unggah lama sudah tidak dipakai");
    }

    @Test
    void tigaKartuRingkasanDihitungDariData() {
        String html = renderVv(QmsRenderUji.admin());
        /* label aslinya title-case; huruf kapital di layar datang dari
           text-transform:uppercase, bukan dari teks di HTML */
        assertTrue(html.contains("TOTAL PARAMETER UJI"), "kartu total");
        assertTrue(html.contains("Sudah Ada Verifikasi/Validasi"), "kartu sudah ada");
        assertTrue(html.contains("Belum Ada Verifikasi/Validasi"), "kartu belum ada");
        /* 2 parameter, 1 berberkas -> 2 / 1 / 1 */
        assertTrue(html.contains(">2</b>"), "total 2 parameter");
        assertTrue(html.contains(">1</b>"), "1 sudah ada dan 1 belum ada");

        String kp = renderKp(QmsRenderUji.admin());
        assertTrue(kp.contains("Sudah Ada Ketidakpastian"), "label kartu #33");
        assertTrue(kp.contains("Belum Ada Ketidakpastian"), "label kartu #33");
    }

    @Test
    void nonAdminTidakBisaInput() {
        String html = renderVv(QmsRenderUji.pembaca());
        assertFalse(html.contains("/delete"), "tombol hapus tidak boleh muncul");
        assertFalse(html.contains("openEditModal(this)"), "tombol edit tidak boleh muncul");
        assertFalse(html.contains("class=\"vv-add\""), "form tambah tidak boleh muncul");
        assertTrue(html.contains("class=\"mu-dd\""), "filter tetap tersedia untuk pembaca");
        assertTrue(html.contains("<th>Bahan Uji</th>"), "tabel tetap tampil untuk pembaca");
    }
}
