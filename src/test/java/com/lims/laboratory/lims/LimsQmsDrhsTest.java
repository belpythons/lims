package com.lims.laboratory.lims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

/**
 * Daftar Riwayat Hidup Singkat (DRHS) - revisi #42.
 *
 * <p>DRHS bisa disunting dan diekspor, tombol "Update from HRIS" tersedia, dan
 * pekerja hanya melihat DRHS-nya sendiri kecuali admin memberinya akses.
 */
class LimsQmsDrhsTest {

    private static final Long ORANG = Long.valueOf(4100L);
    private static final Long DR = Long.valueOf(4200L);

    private static Authentication user(String nama, String peran) {
        return new UsernamePasswordAuthenticationToken(nama, "x",
                Arrays.asList(new SimpleGrantedAuthority(peran)));
    }

    private static LimsMasterItem orang() {
        return LimsMasterItem.builder()
                .id(ORANG).module("MPS_PERSON").code("BL-2210")
                .name("Siti Rahmawati").c1("Analis Laboratorium Gas")
                .c2("LIMS").c5("Gas Laboratory").c6("Supervisor Lab")
                .status("Active").build();
    }

    private static LimsMasterItem drhs() {
        return LimsMasterItem.builder()
                .id(DR).module("QMS_DRHS").parentId(ORANG)
                .code("BL-2210").name("Siti Rahmawati")
                .c1("Laboratory, 14 Februari 1990").c2("Perempuan")
                .c3("Jl. Cempaka No. 12, Laboratory").c4("siti@example.test")
                .c5("Analis Laboratorium Gas").c6("Gas Laboratory")
                .c7("01/03/2014").c8("siti.rahmawati")
                .description("Kromatografi gas, spektrofotometri")
                .status("Active").build();
    }

    private static LimsService svcContoh(List<LimsMasterItem> akses) {
        LimsService svc = mock(LimsService.class);
        LimsMasterItem p = orang();
        LimsMasterItem d = drhs();
        when(svc.master(ORANG)).thenReturn(p);
        when(svc.master(DR)).thenReturn(d);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("MPS_PERSON")).thenReturn(Collections.singletonList(p));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.children("QMS_DRHS", ORANG)).thenReturn(Collections.singletonList(d));
        when(svc.children("QMS_DRHSITEM", DR)).thenReturn(Arrays.asList(
                butir(5001L, "Pendidikan", "S1 Teknik Kimia", "2008", "2012",
                        "Institut Teknologi Sepuluh Nopember", "IPK 3,52"),
                butir(5002L, "Pekerjaan", "Analis Laboratorium Gas", "2014", "sekarang",
                        "LIMS", "-"),
                butir(5003L, "Pelatihan",
                        "PELATIHAN PEMAHAMAN DAN PENERAPAN ISO/IEC 17025:2017", "2023", "2023",
                        "Komite Akreditasi Nasional", "Bersertifikat")));
        when(svc.children("QMS_DRHSAKSES", DR)).thenReturn(akses);
        when(svc.save(any(LimsMasterItem.class))).thenAnswer(i -> i.getArgument(0));
        return svc;
    }

    private static LimsMasterItem butir(long id, String bagian, String uraian,
                                         String mulai, String selesai,
                                         String institusi, String ket) {
        return LimsMasterItem.builder().id(Long.valueOf(id)).module("QMS_DRHSITEM")
                .parentId(DR).c1(bagian).name(uraian).c2(mulai).c3(selesai)
                .c4(institusi).c5(ket).status("Active").build();
    }

    private static LimsQmsDrhsController ctl(LimsService svc) {
        return new LimsQmsDrhsController(svc, new HrisPersonelClientBuntu(false, ""));
    }

    private static String render(LimsService svc, Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        RedirectAttributes ra = new RedirectAttributesModelMap();
        String view = ctl(svc).lihat(ORANG, m, auth, ra);
        assertEquals("lims/qms-drhs", view);
        return QmsRenderUji.render(view, m);
    }

    @Test
    void drhsTampilLengkapDanBisaDisunting() {
        String html = render(svcContoh(new ArrayList<>()), user("admin", "ROLE_ADMIN"));
        assertTrue(html.contains("Daftar Riwayat Hidup Singkat"), "judul DRHS");
        assertTrue(html.contains("Laboratory, 14 Februari 1990"), "data pribadi tampil");
        assertTrue(html.contains("S1 Teknik Kimia"), "riwayat pendidikan tampil");
        assertTrue(html.contains("PELATIHAN PEMAHAMAN DAN PENERAPAN ISO/IEC 17025:2017"),
                "judul pelatihan panjang tampil utuh");
        for (String bagian : new String[]{"Pendidikan", "Pekerjaan", "Pelatihan", "Keahlian"}) {
            assertTrue(html.contains("Riwayat " + bagian), "bagian " + bagian);
        }
        assertTrue(html.contains("name=\"uraian\""), "formulir tambah riwayat tersedia");
        assertTrue(html.contains("/save\""), "formulir simpan data pribadi tersedia");
    }

    @Test
    void tombolUpdateFromHrisDanExportPdfTersedia() {
        String html = render(svcContoh(new ArrayList<>()), user("admin", "ROLE_ADMIN"));
        assertTrue(html.contains("Update from HRIS"), "tombol tarik HRIS");
        assertTrue(html.contains("Export DRHS ke PDF"), "tombol export PDF");
        assertTrue(html.contains("/qms/drhs/" + ORANG + "/pdf"),
                "tombol export menuju berkas PDF, bukan halaman cetak");
        assertTrue(html.contains("/qms/drhs/" + ORANG + "/print"),
                "tampilan cetak tetap tersedia");
    }

    /* ============ revisi42-25sep: berkas PDF HRA03 ============ */

    @Test
    void exportMenghasilkanBerkasPdfYangSahDanBernamaJelas() {
        LimsService svc = svcContoh(new ArrayList<>());
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        Object hasil = ctl(svc).pdf(ORANG, user("admin", "ROLE_ADMIN"), ra);

        assertTrue(hasil instanceof org.springframework.http.ResponseEntity,
                "export mengembalikan berkas, bukan halaman");
        @SuppressWarnings("unchecked")
        org.springframework.http.ResponseEntity<byte[]> r =
                (org.springframework.http.ResponseEntity<byte[]>) hasil;
        assertEquals(200, r.getStatusCodeValue());
        assertEquals(org.springframework.http.MediaType.APPLICATION_PDF,
                r.getHeaders().getContentType());

        byte[] isi = r.getBody();
        assertNotNull(isi);
        /* %PDF- adalah tanda tangan berkas PDF. Tanpa pemeriksaan ini, halaman
           galat setebal berapa pun tetap lolos sebagai "ada isinya". */
        assertEquals("%PDF-", new String(isi, 0, 5, java.nio.charset.StandardCharsets.ISO_8859_1));
        assertTrue(isi.length > 1500, "lembar berisi, bukan dokumen kosong");

        String disposisi = r.getHeaders().getFirst(
                org.springframework.http.HttpHeaders.CONTENT_DISPOSITION);
        assertNotNull(disposisi);
        assertTrue(disposisi.startsWith("attachment;"), "diunduh, bukan dibuka di tab");
        assertTrue(disposisi.contains("DRHS-"), "nama berkas mengandung penanda DRHS");
        assertTrue(disposisi.contains(".pdf"));
    }

    @Test
    void namaBerkasMembuangKarakterYangMerusakHeader() {
        /* Nama orang bisa memuat koma, titik, bahkan garis miring. Dibiarkan
           masuk ke Content-Disposition, sebagian peramban memotong namanya -
           atau menafsirkannya sebagai jalur berkas. */
        LimsMasterItem p = LimsMasterItem.builder().id(ORANG).module("MPS_PERSON")
                .code("BL/2210").name("Budi, S.T. / Analis").status("Active").build();
        String nama = LimsQmsDrhsController.namaBerkas(p, null);
        assertTrue(nama.endsWith(".pdf"));
        assertTrue(nama.matches("[A-Za-z0-9.\\-]+\\.pdf"),
                "hanya huruf, angka, titik, dan hubung: " + nama);
        assertFalse(nama.contains("--"), "tidak ada hubung berganda: " + nama);
    }

    @Test
    void pekerjaLainTidakBisaMengunduhPdfOrangLain() {
        /* Berkas PDF memuat SELURUH isi DRHS sekaligus, jadi rute ini tidak boleh
           jadi pintu belakang yang lebih longgar daripada halamannya. */
        LimsService svc = svcContoh(new ArrayList<>());
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        Object hasil = ctl(svc).pdf(ORANG, user("orang.lain", "ROLE_USER"), ra);
        assertEquals("redirect:/qms/p/biodata", hasil);
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err")).contains("izin"));
    }

    @Test
    void jejakHrisDanJejakPembaruanTidakSalingMenimpa() {
        /* c9 menampung keduanya. Sebelum revisi42-25sep kolom itu ditulis utuh
           oleh masing-masing, jadi menyimpan DRHS akan menghapus catatan "terakhir
           ditarik dari HRIS" dan sebaliknya. */
        LimsMasterItem d = LimsMasterItem.builder().module("QMS_DRHS").build();
        d.setC9("hris=2026-09-01 08:00");
        LimsService svc = svcContoh(new ArrayList<>());
        when(svc.children("QMS_DRHS", ORANG)).thenReturn(Collections.singletonList(d));

        ctl(svc).simpan(ORANG, "BL-2210", "Budi", null, null, null, null, null, null,
                null, "budi", "ringkasan", user("admin", "ROLE_ADMIN"),
                new RedirectAttributesModelMap());

        assertEquals("2026-09-01 08:00", LimsQmsDrhsController.waktuHris(d),
                "jejak HRIS bertahan setelah DRHS disimpan");
        assertFalse(LimsQmsDrhsController.waktuPembaruan(d).isEmpty(),
                "jejak pembaruan ikut tercatat");
        assertEquals("admin", LimsQmsDrhsController.pelakuPembaruan(d));
    }

    @Test
    void jejakHrisBentukLamaTetapTerbaca() {
        /* Baris produksi yang dibuat sebelum revisi42-25sep berisi "HRIS|<waktu>"
           begitu saja; tanpa penanganan khusus jejaknya hilang dari layar. */
        LimsMasterItem d = LimsMasterItem.builder().module("QMS_DRHS").build();
        d.setC9("HRIS|2026-08-20 14:30");
        assertEquals("2026-08-20 14:30", LimsQmsDrhsController.waktuHris(d));
        assertEquals("", LimsQmsDrhsController.waktuPembaruan(d));
    }

    @Test
    void keadaanHrisDijelaskanSaatBelumTersambung() {
        /* Tanpa keterangan ini, tombol yang tidak melakukan apa-apa mudah dikira
           berhasil menarik data. */
        String html = render(svcContoh(new ArrayList<>()), user("admin", "ROLE_ADMIN"));
        assertTrue(html.contains("Sambungan HRIS belum tersedia"),
                "keadaan sambungan HRIS dinyatakan terang-terangan");
    }

    @Test
    void tarikHrisTidakMenimpaSuntinganManual() {
        LimsService svc = svcContoh(new ArrayList<>());
        RedirectAttributes ra = new RedirectAttributesModelMap();
        ctl(svc).tarikHris(ORANG, user("admin", "ROLE_ADMIN"), ra);
        /* HRIS masih buntu: tidak ada yang disimpan, dan pesannya menjelaskan */
        verify(svc, never()).save(any(LimsMasterItem.class));
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err"))
                .contains("HRIS"), "pesan menjelaskan keadaan HRIS");
    }

    @Test
    void pemilikBisaMembukaDanMenyuntingDrhsnyaSendiri() {
        LimsService svc = svcContoh(new ArrayList<>());
        String html = render(svc, user("siti.rahmawati", "ROLE_USER"));
        assertTrue(html.contains("Siti Rahmawati"), "pemilik bisa membuka DRHS-nya");
        assertTrue(html.contains("name=\"uraian\""), "pemilik boleh memperbarui datanya");
        /* tetapi bukan admin: ia tidak boleh mengatur hak akses atau memindahkan
           kepemilikan DRHS */
        assertFalse(html.contains("Hak Akses DRHS"), "pengaturan akses hanya untuk admin");
        assertFalse(html.contains("name=\"username\""), "pemilik tidak boleh memindah kepemilikan");
    }

    @Test
    void pekerjaLainDitolakMembukaDrhsOrangLain() {
        LimsService svc = svcContoh(new ArrayList<>());
        ConcurrentModel m = new ConcurrentModel();
        RedirectAttributes ra = new RedirectAttributesModelMap();
        String view = ctl(svc).lihat(ORANG, m, user("budi.santoso", "ROLE_USER"), ra);
        assertEquals("redirect:/qms/p/biodata", view, "ditolak, bukan ditampilkan");
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err"))
                .contains("hanya dapat melihat DRHS milik Anda sendiri"),
                "alasan penolakan dijelaskan");
    }

    @Test
    void adminBisaMemberiAksesKePekerjaLain() {
        LimsMasterItem izin = LimsMasterItem.builder()
                .id(Long.valueOf(5501L)).module("QMS_DRHSAKSES").parentId(DR)
                .c1("budi.santoso").name("Supervisor unit").status("Active").build();
        LimsService svc = svcContoh(new ArrayList<>(Collections.singletonList(izin)));
        /* setelah diberi akses, pekerja lain boleh membukanya */
        ConcurrentModel m = new ConcurrentModel();
        RedirectAttributes ra = new RedirectAttributesModelMap();
        assertEquals("lims/qms-drhs",
                ctl(svc).lihat(ORANG, m, user("budi.santoso", "ROLE_USER"), ra));
    }

    @Test
    void hanyaAdminYangBolehMengaturAkses() {
        LimsService svc = svcContoh(new ArrayList<>());
        RedirectAttributes ra = new RedirectAttributesModelMap();
        ctl(svc).beriAkses(ORANG, "budi.santoso", "coba-coba",
                user("siti.rahmawati", "ROLE_USER"), ra);
        /* ditolak sebelum menyentuh basis data sama sekali */
        verify(svc, never()).save(any(LimsMasterItem.class));
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err"))
                .contains("Administrator"), "penolakan dijelaskan");
    }

    @Test
    void adminMengaturHakAksesDrhs() {
        /* Dulu bernama adminMelihatSeluruhDrhs, padahal yang diperiksa cuma panel
           Hak Akses pada halaman SATU orang - daftar seluruh DRHS baru ada sejak
           revisi42-25sep dan diuji terpisah di bawah. Namanya diluruskan supaya
           tidak lagi terbaca seolah acceptance criteria itu sudah terpenuhi. */
        LimsService svc = svcContoh(new ArrayList<>());
        String html = render(svc, user("admin", "ROLE_ADMIN"));
        assertTrue(html.contains("Hak Akses DRHS"), "admin mengatur hak akses");
        assertTrue(html.contains("name=\"username\""), "admin memasang pemilik DRHS");
    }

    /* ============ revisi42-25sep: kumpulan seluruh DRHS ============ */

    @Test
    void adminMelihatDaftarSeluruhDrhsDalamSatuTempat() {
        LimsService svc = svcContoh(new ArrayList<>());
        ConcurrentModel m = new ConcurrentModel();
        RedirectAttributes ra = new RedirectAttributesModelMap();
        String view = ctl(svc).semua(m, user("admin", "ROLE_ADMIN"), ra);
        assertEquals("lims/qms-drhs-semua", view);

        String html = QmsRenderUji.render(view, m);
        assertTrue(html.contains("Seluruh Personel"), "judul kumpulan DRHS");
        assertTrue(html.contains("BL-2210"), "personel beserta DRHS-nya ikut terdaftar");
        assertTrue(html.contains("Sudah diisi"), "keadaan pengisian terbaca");
        assertTrue(html.contains("/qms/drhs/" + ORANG), "tautan ke DRHS masing-masing");
    }

    /**
     * Penolakan terjadi di CONTROLLER, bukan dengan menyembunyikan tombol.
     *
     * <p>Halaman ini merangkum data pribadi seluruh personel sekaligus, jadi
     * mengetik alamatnya langsung harus ditolak - termasuk oleh peran yang boleh
     * menulis di modul QMS lain (MANAGER, REVIEWER) tetapi bukan Administrator.
     */
    @Test
    void selainAdminDitolakMembukaDaftarSeluruhDrhs() {
        for (String peran : new String[]{"ROLE_MANAGER", "ROLE_REVIEWER", "ROLE_USER"}) {
            LimsService svc = svcContoh(new ArrayList<>());
            ConcurrentModel m = new ConcurrentModel();
            RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
            String view = ctl(svc).semua(m, user("orang.lain", peran), ra);
            assertEquals("redirect:/qms/p/biodata", view, peran + " harus ditolak");
            assertNull(m.asMap().get("rows"),
                    peran + " tidak boleh menerima satu baris pun");
            assertTrue(String.valueOf(ra.getFlashAttributes().get("err"))
                    .contains("Administrator"), "penolakannya dijelaskan");
        }
    }

    @Test
    void menyimpanDrhsMencatatWaktuPembaruannya() {
        /* Tanpa jejak ini daftar admin tidak bisa membedakan DRHS yang baru
           diisi dari yang sudah lama tidak disentuh. */
        LimsService svc = svcContoh(new ArrayList<>());
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        ctl(svc).simpan(ORANG, "BL-2210", "Budi Santoso", null, null, null, null,
                null, null, null, "budi", "ringkasan", user("admin", "ROLE_ADMIN"), ra);

        org.mockito.ArgumentCaptor<LimsMasterItem> tangkap =
                org.mockito.ArgumentCaptor.forClass(LimsMasterItem.class);
        verify(svc, atLeastOnce()).save(tangkap.capture());
        LimsMasterItem d = null;
        for (LimsMasterItem x : tangkap.getAllValues()) {
            if ("QMS_DRHS".equals(x.getModule())) {
                d = x;
            }
        }
        assertNotNull(d, "DRHS tersimpan");
        assertFalse(LimsQmsDrhsController.waktuPembaruan(d).isEmpty(),
                "waktu pembaruan tercatat");
        assertEquals("admin", LimsQmsDrhsController.pelakuPembaruan(d),
                "pelaku pembaruan tercatat");
    }

    @Test
    void halamanCetakBisaDirender() {
        /* Halaman cetak adalah jalur export PDF-nya; kalau ia gagal dirender,
           tombolnya hanya menghasilkan halaman kosong. */
        LimsService svc = svcContoh(new ArrayList<>());
        ConcurrentModel m = new ConcurrentModel();
        RedirectAttributes ra = new RedirectAttributesModelMap();
        String view = ctl(svc).cetak(ORANG, m, user("admin", "ROLE_ADMIN"), ra);
        assertEquals("lims/qms-drhs-print", view);
        String html = QmsRenderUji.render(view, m);
        assertTrue(html.contains("DAFTAR RIWAYAT HIDUP SINGKAT"), "judul lembar cetak");
        assertTrue(html.contains("S1 Teknik Kimia"), "riwayat ikut tercetak");
        assertTrue(html.contains("window.print()"), "tombol cetak/simpan PDF");
    }

    @Test
    void butirRiwayatMilikDrhsLainTidakBisaDihapus() {
        /* lims_master_item dipakai bersama 16+ modul; tanpa pemeriksaan induk,
           sebuah id acak bisa menghapus baris DRHS orang lain. */
        LimsService svc = svcContoh(new ArrayList<>());
        when(svc.master(Long.valueOf(7777L))).thenReturn(LimsMasterItem.builder()
                .id(Long.valueOf(7777L)).module("QMS_DRHSITEM")
                .parentId(Long.valueOf(8888L)).name("Milik orang lain").build());
        RedirectAttributes ra = new RedirectAttributesModelMap();
        ctl(svc).hapusButir(ORANG, Long.valueOf(7777L), user("admin", "ROLE_ADMIN"), ra);
        verify(svc, never()).deleteMaster(Long.valueOf(7777L));
    }
}
