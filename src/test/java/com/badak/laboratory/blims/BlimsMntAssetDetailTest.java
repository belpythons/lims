package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.ui.ConcurrentModel;

/**
 * Detail alat - revisi #51 tahap 2 &amp; 3.
 *
 * <p>Tahap 2: Model, Asset Number, dan slot Manual Book tersendiri.
 * Tahap 3: kolom PM dan Kalibrasi diselaraskan dengan yang diminta, dan
 * Damage History tampil dari data Berita Acara yang sudah tertaut ke alat.
 */
class BlimsMntAssetDetailTest {

    private static final Long ALAT = Long.valueOf(9101L);

    private static BlimsService svcContoh() {
        BlimsService svc = mock(BlimsService.class);
        BlimsMasterItem a = BlimsMasterItem.builder()
                .id(ALAT).module("MNT_ASSET").code("GC-01").name("Gas Chromatograph")
                .c1("Agilent").c2("SN-0042").c3("Gas Laboratory").c4("Ronggo")
                .c5("Aktif").c6("2019-05-14").c7("7890B").c8("AST-000123").build();
        BlimsMasterItem pm = BlimsMasterItem.builder()
                .id(Long.valueOf(9201L)).module("MNT_PM").parentId(ALAT)
                .code("WO-77").name("Ganti septum dan liner")
                .c1("Bulanan").c2("2026-11-01").c3("2026-10-02").c4("Budi")
                .c5("Selesai").c6("Baik")
                .c7("2026-10-03").c8("Preventive").c9("PT Servis Alat|Ronggo").build();
        BlimsMasterItem cal = BlimsMasterItem.builder()
                .id(Long.valueOf(9301L)).module("MNT_CAL").parentId(ALAT)
                .code("SERT-2026-11").name("PT Kalibrasi Nusantara")
                .c1("2026-03-02").c2("2027-03-02").c3("Tidak Laik Pakai")
                .c6("Selesai").build();
        BlimsMasterItem dmg = BlimsMasterItem.builder()
                .id(Long.valueOf(9401L)).module("MNT_DAMAGE").parentId(ALAT)
                .code("BA-09").name("Detektor tidak menyala")
                .c1("2026-08-11").c3("Selesai").c4("Ardi")
                .c5("Penggantian modul detektor").build();

        when(svc.master(ALAT)).thenReturn(a);
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        /* modul ini membaca lewat masters() lalu disaring parentId, bukan children() */
        when(svc.masters("MNT_PM")).thenReturn(Collections.singletonList(pm));
        when(svc.masters("MNT_CAL")).thenReturn(Collections.singletonList(cal));
        when(svc.masters("MNT_DAMAGE")).thenReturn(Collections.singletonList(dmg));
        when(svc.masters("MNT_FILE")).thenReturn(Arrays.asList(
                BlimsMasterItem.builder().id(Long.valueOf(9501L)).module("MNT_FILE")
                        .parentId(ALAT).code("ASSET").c2("MANUAL")
                        .name("manual-gc-7890b.pdf").c4("2026-09-26 09:00").build(),
                BlimsMasterItem.builder().id(Long.valueOf(9502L)).module("MNT_FILE")
                        .parentId(ALAT).code("ASSET").c2("FOTO")
                        .name("gc-01.jpg").c4("2026-09-26 09:05").build()));
        return svc;
    }

    private static String render(Authentication auth) {
        ConcurrentModel m = new ConcurrentModel();
        String view = new BlimsMntController(svcContoh()).assetDetail(ALAT, m, auth);
        assertEquals("blims/mnt-asset-detail", view);
        return QmsRenderUji.render(view, m);
    }

    /* ---------------- Tahap 2 ---------------- */

    @Test
    void modelDanAssetNumberTerpisahDariManufacturer() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("7890B"), "Model tampil");
        assertTrue(html.contains("AST-000123"), "Asset Number tampil");
        assertTrue(html.contains("Agilent"), "Manufacturer tetap tampil");
    }

    @Test
    void manualBookPunyaSlotSendiri() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("Manual Book"), "slot Manual Book ada");
        assertTrue(html.contains("manual-gc-7890b.pdf"), "berkas manual tampil");
        assertTrue(html.contains("value=\"MANUAL\""), "unggahnya ditandai MANUAL");
        /* foto TIDAK boleh ikut muncul sebagai manual book */
        int a = html.indexOf("Manual Book");
        assertFalse(html.substring(a, html.indexOf("Berkas Alat", a)).contains("gc-01.jpg"),
                "foto tidak boleh tercampur ke slot manual book");
    }

    /* ---------------- Tahap 3 ---------------- */

    @Test
    void kolomPmSesuaiYangDiminta() {
        String html = render(QmsRenderUji.admin());
        for (String k : new String[]{"Start Date", "End Date", "Type", "Company",
                "Technician", "PIC", "Result"}) {
            assertTrue(html.contains("<th>" + k + "</th>"), "kolom " + k);
        }
        assertTrue(html.contains("2026-10-03"), "End Date tampil");
        assertTrue(html.contains("Preventive"), "Type tampil");
        assertTrue(html.contains("PT Servis Alat"), "Company tampil");
    }

    @Test
    void endDatePmTidakMenimpaPenandaSelesai() {
        /* "selesai" sudah dipakai sebagai boolean oleh template dan dasbor PM
           (di-cast ke Boolean). Memakai kunci itu untuk End Date akan
           menghilangkan tanggalnya, atau menjatuhkan halaman PM. */
        BlimsService svc = svcContoh();
        ConcurrentModel m = new ConcurrentModel();
        new BlimsMntController(svc).assetDetail(ALAT, m, QmsRenderUji.admin());
        @SuppressWarnings("unchecked")
        java.util.List<Map<String, Object>> pms =
                (java.util.List<Map<String, Object>>) m.asMap().get("pms");
        assertEquals("2026-10-03", pms.get(0).get("endDate"), "End Date dipegang kunci sendiri");
        assertTrue(pms.get(0).get("selesai") instanceof Boolean,
                "kunci \"selesai\" harus tetap boolean");
    }

    @Test
    void perusahaanDanPicDipisahDariSatuKolom() {
        assertArrayEquals(new String[]{"PT Servis Alat", "Ronggo"},
                BlimsMntController.pisahPerusahaanPic("PT Servis Alat|Ronggo"));
        assertArrayEquals(new String[]{"PT A", ""},
                BlimsMntController.pisahPerusahaanPic("PT A"));
    }

    @Test
    void hasilKalibrasiTampilSebagaiPassFail() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("<th>Result</th>"), "kolom Result");
        assertTrue(html.contains(">FAIL<"), "Tidak Laik Pakai -> FAIL");
        /* nilai aslinya TIDAK hilang -- tetap terbaca lewat tooltip, dan halaman
           /mnt/calibration memakainya apa adanya */
        assertTrue(html.contains("title=\"Tidak Laik Pakai\""), "nilai asli tetap terbaca");
        assertEquals("PASS", BlimsMntController.hasilPassFail("Laik Pakai"));
        assertEquals("PASS", BlimsMntController.hasilPassFail("Laik dengan Catatan"));
        assertEquals("FAIL", BlimsMntController.hasilPassFail("Tidak Laik Pakai"));
    }

    @Test
    void damageHistoryTerisiOtomatisDariBeritaAcara() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("Detektor tidak menyala"), "rincian peristiwa");
        assertTrue(html.contains("Penggantian modul detektor"), "tindakannya");
        assertTrue(html.contains("2026-08-11"), "tanggal kejadiannya");
    }

    @Test
    void adminBisaMenambahJenisPekerjaanPm() {
        String html = render(QmsRenderUji.admin());
        assertTrue(html.contains("/mnt/pmtype/save"), "rute tambah Type");
        for (String t : new String[]{"Preventive", "Corrective", "Emergency", "Major Maintenance"}) {
            assertTrue(html.contains(">" + t + "</option>"), "pilihan Type " + t);
        }
        assertFalse(render(QmsRenderUji.pembaca()).contains("/mnt/pmtype/save"),
                "hanya admin yang boleh menambah Type");
    }

    @Test
    void ubahDataAlatDiHalamanIniTanpaPindahKeRegister() throws Exception {
        java.nio.file.Path f = java.nio.file.Paths.get("src/main/resources/templates/blims/mnt-asset-detail.html");
        String html = new String(java.nio.file.Files.readAllBytes(f), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(html.contains("onclick=\"ubahAlat(true)\""), "tombol Ubah membuka formulir di halaman ini");
        assertTrue(html.contains("id=\"ubahAlat\""), "formulir ubah ada di halaman detail");
        assertFalse(html.contains("@{/mnt/asset(edit=${a.id})}"), "tidak lagi menuju halaman Register");
        assertTrue(html.contains("th:value=\"'/mnt/asset/' + ${aset.id}\""), "setelah simpan kembali ke halaman detail ini");
    }

    @Test
    void barisKalibrasiPunyaIkonEditYangMemakaiFormulirSama() throws Exception {
        java.nio.file.Path f = java.nio.file.Paths.get("src/main/resources/templates/blims/mnt-asset-detail.html");
        String html = new String(java.nio.file.Files.readAllBytes(f), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(html.contains("title=\"Ubah rekaman kalibrasi ini\""), "ikon edit di baris kalibrasi");
        assertTrue(html.contains("onclick=\"calUbah(this)\""), "ikon edit mengisi formulir");
        assertTrue(html.contains("name=\"id\" id=\"calId\""), "formulir membawa id rekaman yang diubah");
        assertTrue(html.contains("onclick=\"calBaru(this)\""), "Catat Kalibrasi mengosongkan sisa mode ubah");
    }

    @Test
    void barisPmDanKerusakanPunyaIkonEditYangMemakaiFormulirSama() throws Exception {
        java.nio.file.Path f = java.nio.file.Paths.get("src/main/resources/templates/blims/mnt-asset-detail.html");
        String html = new String(java.nio.file.Files.readAllBytes(f), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(html.contains("title=\"Ubah jadwal PM ini\"") && html.contains("onclick=\"pmUbah(this)\""), "ikon edit PM");
        assertTrue(html.contains("title=\"Ubah catatan kerusakan ini\"") && html.contains("onclick=\"dmgUbah(this)\""), "ikon edit kerusakan");
        assertTrue(html.contains("id=\"pmForm\"") && html.contains("id=\"dmgForm\""), "formulir punya id");
        assertTrue(html.contains("onclick=\"pmBaru(this)\"") && html.contains("onclick=\"dmgBaru(this)\""),
                "tombol tambah mengosongkan sisa mode ubah");
    }

    @Test
    void katalogAlatTigaKolomLimaBarisPerHalaman() throws Exception {
        java.nio.file.Path f = java.nio.file.Paths.get("src/main/resources/templates/blims/mnt-asset.html");
        String html = new String(java.nio.file.Files.readAllBytes(f), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(html.contains("grid-template-columns:repeat(3,minmax(0,1fr))"), "3 kolom");
        assertTrue(html.contains("var PER_HALAMAN = 15;"), "15 kartu = 3 x 5 per halaman");
    }
}
