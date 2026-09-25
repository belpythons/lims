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
 * Halaman Manpower &amp; Schedule - revisi #47, #48, #49, #50.
 *
 * <p>Modul ini sebelumnya tidak punya satu pun uji, jadi setiap perubahan
 * tampilannya tidak punya jaring pengaman. Nama uji di bawah mengikuti
 * penomoran prompt revisi supaya bisa ditelusuri satu-satu.
 */
class BlimsMpsManpowerTest {

    private static final Long ORANG = Long.valueOf(7101L);

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem p = BlimsMasterItem.builder()
                .id(ORANG).module("MPS_PERSON").code("126053").name("Agus S.")
                .c1("SUPERVISOR, SHIFT A LABORATORY").c2("PTB").c3("Shift A")
                .c4("Shift A").c5("LAB & ENVIRONMENT CO").c6("RONGGO AHMAD")
                .status("Active").orderNo(Integer.valueOf(1)).build();
        BlimsMasterItem ev = BlimsMasterItem.builder()
                .id(Long.valueOf(7201L)).module("MPS_EVENT").name("Kalibrasi GC")
                .c1("Kalibrasi").c2("2026-08-14").c3("08:00").c4("12:00")
                .c5("Gas Lab").c6("Agus S.").description("rutin")
                .status("Planned").num1(Double.valueOf(1)).build();
        /* satu tanggal merah supaya kelas abu-abunya benar-benar terpicu */
        BlimsMasterItem libur = BlimsMasterItem.builder()
                .id(Long.valueOf(7301L)).module("MPS_REF").c1("HOLIDAY")
                .name("2026-08-17").description("Hari Kemerdekaan RI")
                .status("Active").build();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters("MPS_PERSON")).thenReturn(Collections.singletonList(p));
        when(svc.masters("MPS_EVENT")).thenReturn(Collections.singletonList(ev));
        when(svc.masters("MPS_REF")).thenReturn(Collections.singletonList(libur));
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        return svc;
    }

    private static String render(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMpsController(svcContoh())
                .manpower(m, auth, "2026-08", Integer.valueOf(2026), null, null);
        assertEquals("blims/mps-manpower", view);
        return QmsRenderUji.render(view, m);
    }

    /* ---------------- A. TATA LETAK ---------------- */

    @Test
    void a1_ketigaTombolModalSatuDeret() {
        String html = render(QmsRenderUji.admin());
        int a = html.indexOf("class=\"mps-formact\"", html.indexOf("id=\"pnBg\""));
        assertTrue(a > 0, "baris aksi modal personel harus ada");
        String baris = html.substring(a, html.indexOf("</div>", a));
        for (String teks : new String[]{"Simpan", "Batal", "Hapus Personel Ini"}) {
            assertTrue(baris.contains(teks), "tombol " + teks + " harus satu deret");
        }
        assertFalse(html.contains("id=\"pnDelete\""),
                "wadah terpisah yang dulu memaksa tombol hapus turun sudah tidak ada");
    }

    @Test
    void a1_hapusTidakTerhalangValidasiDanTetapKonfirmasi() {
        /* Tanpa formnovalidate, menghapus personel terhalang required pada
           Nama Personel -- tidak masuk akal untuk aksi hapus. */
        String html = render(QmsRenderUji.admin());
        int a = html.indexOf("id=\"pnDelBtn\"");
        assertTrue(a > 0, "tombol hapus harus ada");
        String tombol = html.substring(a, html.indexOf('>', a));
        assertTrue(tombol.contains("formnovalidate"), "hapus tidak boleh terhalang validasi");
        assertTrue(html.contains("Hapus personel ini? Seluruh roster miliknya ikut terhapus."),
                "dialog konfirmasi wajib dipertahankan");
    }

    @Test
    void a1_ketigaTombolModalAgendaSatuDeret() {
        /* Modal Agenda punya cacat yang sama dengan modal Personel: tombol hapus
           berada di wadah terpisah DI LUAR form, sehingga tidak bisa sebaris. */
        String html = render(QmsRenderUji.admin());
        int a = html.indexOf("class=\"mps-formact\"", html.indexOf("id=\"evBg\""));
        assertTrue(a > 0, "baris aksi modal agenda harus ada");
        String baris = html.substring(a, html.indexOf("</div>", a));
        for (String teks : new String[]{"Simpan", "Batal", "Hapus Agenda Ini"}) {
            assertTrue(baris.contains(teks), "tombol " + teks + " harus satu deret");
        }
        assertFalse(html.contains("id=\"evDelete\""), "wadah terpisah sudah tidak ada");
        int b = html.indexOf("id=\"evDelBtn\"");
        assertTrue(b > 0 && html.substring(b, html.indexOf('>', b)).contains("formnovalidate"),
                "hapus agenda tidak boleh terhalang validasi Judul/Tanggal/Durasi");
        assertTrue(html.contains("Hapus agenda ini? Tindakan ini tidak dapat dibatalkan."),
                "dialog konfirmasi wajib dipertahankan");
    }

    @Test
    void a2_agendaTampilLebihDuluDenganSwitch() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("class=\"mps-switch\""), "switch Agenda | Manpower");
        assertTrue(html.contains("data-pane=\"paneAgenda\""), "pilihan Agenda");
        assertTrue(html.contains("data-pane=\"paneManpower\""), "pilihan Manpower");
        /* urutan DOM sengaja tidak diubah; yang menentukan urutan tampil adalah
           flex order, dan itulah yang diperiksa */
        assertTrue(html.contains("#paneAgenda { order:1; }"), "Agenda tampil lebih dulu");
        assertTrue(html.contains("#paneManpower { order:2; }"), "Manpower sesudahnya");
        assertTrue(html.indexOf("data-pane=\"paneAgenda\"") < html.indexOf("data-pane=\"paneManpower\""),
                "tombol Agenda berada di kiri");
    }

    @Test
    void a2_gantiBulanTidakMemantulKembaliKeAgenda() {
        /* Tautan panah bulan/tahun harus membawa panel yang sedang dibuka.
           Tanpa itu, menekan panah saat di Manpower memuat ulang halaman tanpa
           parameter pane dan layarnya memantul balik ke Agenda. */
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMpsController(svcContoh())
                .manpower(m, QmsRenderUji.admin(), "2026-10", Integer.valueOf(2026),
                        null, "manpower");
        String html = QmsRenderUji.render(view, m);
        assertEquals("manpower", m.asMap().get("pane"));
        assertTrue(html.contains("pane=manpower"),
                "tautan ganti bulan harus membawa panel yang sedang dibuka");
    }

    /* ---------------- B. ISI KOLOM ---------------- */

    @Test
    void b3_kalimatAbuAbuDiBawahJudulKartuHilang() {
        String html = render(QmsRenderUji.admin());
        assertFalse(html.contains("Klik satu sel, atau klik-tahan-geser"),
                "kalimat abu-abu di bawah Roster Bulanan sudah dihapus");
        assertFalse(html.contains("Tanggal pelaksanaan, durasi, dan status registrasi personel"),
                "kalimat abu-abu di bawah Agenda Kegiatan sudah dihapus");
        assertTrue(html.contains("<h3>Roster Bulanan</h3>"), "judulnya tetap");
        assertTrue(html.contains("<h3>Agenda Kegiatan</h3>"), "judulnya tetap");
    }

    @Test
    void b4_isianPersonelTetapManual() {
        /* Penarikan LDAP dicabut: pekerja mitra tidak terdaftar di sana, jadi
           nama, jabatan, dan nomor pekerja diisi manual seperti sebelumnya. */
        String html = render(QmsRenderUji.admin());
        assertFalse(html.contains("pnLdapQ"), "kotak cari LDAP sudah tidak ada");
        assertFalse(html.contains("/mps/ldap/cari"), "rute pencarian LDAP sudah tidak ada");
        assertTrue(html.contains("name=\"name\""), "isian nama tetap ada");
        assertTrue(html.contains("name=\"employeeNo\""), "isian nomor pekerja tetap ada");
        assertTrue(html.contains("name=\"position\""), "isian jabatan tetap ada");
    }

    @Test
    void b5_selTabelHanyaMenampilkanNama() {
        String html = render(QmsRenderUji.admin());
        int a = html.indexOf("class=\"mps-person\"");
        assertTrue(a > 0, "sel nama harus ada");
        String sel = html.substring(a, html.indexOf("<button", a));
        assertTrue(sel.contains("Agus S."), "nama tampil");
        assertFalse(sel.contains("SUPERVISOR, SHIFT A LABORATORY"),
                "jabatan tidak lagi ditampilkan di sel");
        /* tapi datanya TIDAK hilang -- masih terbawa ke tombol ubah */
        assertTrue(html.contains("data-position=\"SUPERVISOR, SHIFT A LABORATORY\""),
                "jabatan tetap tersimpan dan terbawa");
    }

    @Test
    void b7_limaKelompokTersediaDanBisaDiisiLangsung() {
        String html = render(QmsRenderUji.admin());
        for (String k : new String[]{"Daily", "Shift A", "Shift B", "Shift C", "Shift D"}) {
            assertTrue(html.contains(">" + k + "</option>"), "kelompok " + k);
        }
        assertTrue(html.contains("class=\"mps-act mps-addsection\""),
                "tiap kelompok punya tombol tambah personel");
    }

    @Test
    void b8_inisialPunyaHint() {
        String html = render(QmsRenderUji.admin());
        int a = html.indexOf("<th class=\"mps-gcounter");
        assertTrue(a > 0, "kolom penghitung harus ada");
        assertTrue(html.substring(a, html.indexOf("</th>", a)).contains("title="),
                "inisial harus punya hint saat kursor diarahkan ke sana");
    }

    @Test
    void b9_sabtuMingguDanTanggalMerahAbuAbu() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("mps-gweekend"), "kelas abu-abu dipakai");
        assertTrue(html.contains("Hari Kemerdekaan RI"),
                "nama hari liburnya tampil sebagai hint");
    }

    @Test
    void b10_tanggalMerahDikelolaAdminBukanDikunciDiProgram() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("Tanggal Merah Nasional"), "layar pengelolanya ada");
        assertTrue(html.contains("/mps/holiday/save"), "rute tambah");
        assertTrue(html.contains("/mps/holiday/7301/delete"), "rute hapus per baris");
        assertTrue(html.contains("Hapus tanggal merah ini?"), "hapus wajib konfirmasi");
    }

    /* ---------------- C. STATUS ---------------- */

    @Test
    void c11_statusAssignedDanNotAssigned() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("<th style=\"width:150px\">Status</th>"), "judul kolom Status");
        assertFalse(html.contains("Status Registrasi"), "label lama tidak boleh tersisa");
        assertTrue(html.contains("Not Assigned"), "nilai Not Assigned");
        assertFalse(html.contains("Belum Diregistrasi"), "istilah lama tidak boleh tersisa");
    }

    @Test
    void c12_kategoriDanWaktuTidakDirenderTetapiDatanyaTetapAda() {
        String html = render(QmsRenderUji.admin());
        assertFalse(html.contains("<th>Kategori</th>"), "kolom Kategori tidak dirender");
        assertFalse(html.contains("<th>Waktu</th>"), "kolom Waktu tidak dirender");
        /* yang diminta hanya menghilangkan TAMPILANnya */
        assertTrue(html.contains("data-category=\"Kalibrasi\""), "kategori tetap tersimpan");
        assertTrue(html.contains("data-start=\"08:00\""), "jam mulai tetap tersimpan");
    }

    /* ---------------- KETENTUAN ---------------- */

    @Test
    void ketentuan_aksiBerupaIkonDanFilterDropdown() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains(">edit</span>"), "ikon ubah");
        assertTrue(html.contains(">delete</span>"), "ikon hapus");
        assertFalse(html.contains(">Ubah</button>"), "tombol teks sudah jadi ikon");
        assertFalse(html.contains(">Hapus</button>"), "tombol teks sudah jadi ikon");
        assertTrue(html.contains("Hapus agenda ini? Tindakan ini tidak dapat dibatalkan."),
                "hapus agenda tetap konfirmasi");
        QmsRenderUji.filterSemuanyaDropdown(html, 6);
        assertTrue(QmsRenderUji.barisFilter(html).contains("data-fixed=\"Assigned|Not Assigned\""),
                "kolom Status memakai daftar tetap");
    }

    @Test
    void ketentuan_pembacaTidakBisaInput() {
        String html = render(QmsRenderUji.pembaca());
        assertFalse(html.contains("id=\"pnBg\""), "modal personel tidak boleh muncul");
        assertFalse(html.contains("Tanggal Merah Nasional"), "pengelola libur hanya admin");
        assertFalse(html.contains("class=\"mps-act mps-addsection\""),
                "tombol tambah per kelompok hanya admin");
        /* tetap bisa MELIHAT */
        assertTrue(html.contains("<h3>Agenda Kegiatan</h3>"), "tabel tetap tampil");
        assertTrue(html.contains("class=\"mu-dd\""), "filter tetap tersedia untuk pembaca");
    }
}
