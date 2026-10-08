package com.badak.laboratory.blims;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.badak.laboratory.service.BarcodeService;
import com.badak.laboratory.service.ai.LabAssistantService;
import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ConcurrentModel;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

/**
 * Dashboard monitoring gudang (permintaan CAA 1 Okt 2026): Damage Rate,
 * Inventory Value, WARNING stok, dan surel yang tidak diulang.
 *
 * <p>Satu bahan: diterima 3, keluar 1, rusak 1 -> stok 1 dari minimum 5, batch-nya
 * kedaluwarsa 60 hari lagi dan berharga 1.000 per unit.
 */
class BlimsInvGudangControllerTest {

    private BlimsService svc;
    private BlimsInvMail mail;
    private BlimsInvGudangController gudang;
    private List<BlimsMasterItem> penerima;
    private List<BlimsMasterItem> terkirim;
    private List<BlimsMasterItem> disimpan;
    private BlimsMasterItem itemUji;
    private BlimsInvController invUji;

    @BeforeEach
    void siapkan() {
        this.svc = mock(BlimsService.class);
        this.mail = mock(BlimsInvMail.class);
        String hari = LocalDate.now().toString();

        BlimsMasterItem item = BlimsMasterItem.builder().id(Long.valueOf(1L)).module(BlimsInvController.M_ITEM)
                .code("A1").name("Asam Sulfat").c1("Bahan Kimia").c2("Botol").num1(Double.valueOf(5d))
                .status("Active").build();
        BlimsMasterItem batch = BlimsMasterItem.builder().id(Long.valueOf(11L)).module(BlimsInvController.M_BATCH)
                .parentId(Long.valueOf(1L)).code("LOT-1").c2(LocalDate.now().plusDays(60).toString())
                .c9("1000").num1(Double.valueOf(3d)).status("Active").build();
        BlimsMasterItem masuk = trx(21L, "Masuk", 3d, hari, "11", null, null);
        BlimsMasterItem keluar = trx(22L, "Keluar", 1d, hari, "11", null, null);
        BlimsMasterItem rusak = trx(23L, "Rusak", 1d, hari, "11", "Receiving", "Pengemasan kurang kuat");
        this.itemUji = item;
        when(svc.master(Long.valueOf(1L))).thenReturn(item);
        List<BlimsMasterItem> semuaTrx = Arrays.asList(masuk, keluar, rusak);

        this.penerima = new ArrayList<>();
        this.terkirim = new ArrayList<>();
        this.disimpan = new ArrayList<>();
        when(svc.masters(anyString())).thenReturn(Collections.emptyList());
        when(svc.masters(BlimsInvController.M_ITEM)).thenReturn(Collections.singletonList(item));
        when(svc.masters(BlimsInvController.M_TRX)).thenReturn(semuaTrx);
        when(svc.masters(BlimsInvGudangController.M_PENERIMA)).thenAnswer(i -> this.penerima);
        when(svc.masters(BlimsInvGudangController.M_WARNSENT)).thenAnswer(i -> this.terkirim);
        when(svc.children(anyString(), any())).thenReturn(Collections.emptyList());
        when(svc.children(BlimsInvController.M_TRX, Long.valueOf(1L))).thenReturn(semuaTrx);
        when(svc.children(BlimsInvController.M_BATCH, Long.valueOf(1L))).thenReturn(Collections.singletonList(batch));
        when(svc.save(any(BlimsMasterItem.class))).thenAnswer(i -> {
            BlimsMasterItem m = i.getArgument(0);
            this.disimpan.add(m);
            return m;
        });

        BlimsInvController inv = new BlimsInvController(svc, mock(BarcodeService.class),
                mock(LabAssistantService.class), mock(BlimsRfidService.class));
        this.invUji = inv;
        this.gudang = new BlimsInvGudangController(inv, svc, mail, mock(BlimsRfidService.class));
    }

    private static BlimsMasterItem trx(long id, String jenis, double jml, String tgl, String batch,
                                       String lokasi, String sebab) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module(BlimsInvController.M_TRX)
                .parentId(Long.valueOf(1L)).c1(jenis).c2(tgl).c3(batch).c6(lokasi).c7(sebab)
                .num1(Double.valueOf(jml)).status("Active").build();
    }

    private ConcurrentModel dashboard() {
        ConcurrentModel m = new ConcurrentModel();
        Principal p = () -> "tester";
        String view = this.gudang.dashboard("semua", m, QmsRenderUji.admin(), p);
        assertEquals("blims/inv-dashboard", view);
        return m;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> peta(Object o) {
        return (Map<String, Object>) o;
    }

    @Test
    void damageRateMengikutiRumusReferensi() {
        /* ditangani = masuk 3 + keluar 1 + rusak 1 = 5; rusak 1 -> 20,00% */
        Map<String, Object> d = peta(dashboard().asMap().get("damage"));
        assertEquals("5", d.get("ditangani"));
        assertEquals("1", d.get("rusak"));
        assertEquals("20.00", d.get("pct"));
        assertEquals("bad", d.get("statusKelas"), "jauh di atas target 0,2%");
    }

    @Test
    void damageRateMencatatLokasiDanPenyebab() {
        Map<String, Object> d = peta(dashboard().asMap().get("damage"));
        String lokasi = String.valueOf(d.get("lokasi"));
        assertTrue(lokasi.contains("Receiving"), "lokasi kerusakan tercatat");
        assertTrue(String.valueOf(d.get("sebab")).contains("Pengemasan kurang kuat"), "penyebab tercatat");
    }

    @Test
    void inventoryValueDariSisaBatchKaliHarga() {
        /* sisa batch = 3 - 1 (keluar) - 1 (rusak) = 1; 1 x Rp 1.000 */
        Map<String, Object> n = peta(dashboard().asMap().get("nilai"));
        assertEquals(1000d, ((Number) n.get("totalNum")).doubleValue(), 0.001);
        assertTrue(String.valueOf(n.get("total")).startsWith("Rp "), "dinyatakan dalam Rupiah");
        assertTrue(String.valueOf(n.get("kategori")).contains("Bahan Kimia"), "komposisi per kategori");
    }

    @Test
    void warningMemuatDiBawahMinimumDanKedaluwarsaEmpatBulan() {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> w = (List<Map<String, Object>>) dashboard().asMap().get("warnings");
        assertEquals(1, w.size());
        String kondisi = String.valueOf(w.get(0).get("kondisi"));
        assertTrue(kondisi.contains("Di bawah minimum"), kondisi);
        assertTrue(kondisi.contains("Kedaluwarsa"), kondisi);
        assertEquals("Waiting", peta(w.get(0).get("tindak")).get("status"), "progres awal Waiting");
    }

    @Test
    void shrinkTanpaOpnameDinyatakanBelumAdaData() {
        Map<String, Object> s = peta(dashboard().asMap().get("shrink"));
        assertEquals(Boolean.FALSE, s.get("ada"));
        assertEquals("Belum ada stock opname", s.get("statusTeks"));
    }

    private void atur(String kodePosisi) {
        this.penerima.add(BlimsMasterItem.builder().id(Long.valueOf(500L)).module(BlimsInvGudangController.M_PENERIMA)
                .code(kodePosisi).name("Budi").c2("budi").c3("budi@badaklng.com").status("Active").build());
    }

    @Test
    void surelWarningDikirimLaluTidakDiulang() {
        atur("CHEMIST");
        when(mail.kirimWarning(anyString(), anyMap(), anyList())).thenReturn("TERKIRIM");

        String hasil = this.gudang.cekWarningDanKirim("uji");
        assertTrue(hasil.contains("Surel WARNING"), hasil);
        verify(mail, times(1)).kirimWarning(eq("Chemist"), anyMap(), anyList());
        /* dua kondisi (MIN dan KDL) tercatat sebagai sudah dikirim */
        long dicatat = this.disimpan.stream()
                .filter(m -> BlimsInvGudangController.M_WARNSENT.equals(m.getModule())).count();
        assertEquals(2L, dicatat);

        /* pemeriksaan berikutnya: kondisi yang sama sudah tercatat -> tidak ada surel lagi */
        this.terkirim.addAll(this.disimpan);
        reset(mail);
        assertEquals("", this.gudang.cekWarningDanKirim("uji"));
        verify(mail, never()).kirimWarning(anyString(), anyMap(), anyList());
    }

    @Test
    void tanpaPenerimaSurelTidakDikirimDanTidakDitandaiTerkirim() {
        String hasil = this.gudang.cekWarningDanKirim("uji");
        assertTrue(hasil.contains("penerima surel belum diatur"), hasil);
        verify(mail, never()).kirimWarning(anyString(), anyMap(), anyList());
        assertTrue(this.disimpan.stream().noneMatch(m -> BlimsInvGudangController.M_WARNSENT.equals(m.getModule())),
                "belum terkirim -> belum ditandai, supaya terkirim begitu penerima diatur");
    }

    @Test
    void kegagalanSurelTidakMenandaiTerkirim() {
        atur("CHEMIST");
        when(mail.kirimWarning(anyString(), anyMap(), anyList())).thenReturn("GAGAL: relay tidak terjangkau");
        this.gudang.cekWarningDanKirim("uji");
        assertTrue(this.disimpan.stream().noneMatch(m -> BlimsInvGudangController.M_WARNSENT.equals(m.getModule())),
                "gagal kirim -> akan dicoba lagi pada pemeriksaan berikutnya");
    }

    private BlimsMasterItem unit(long id, String epc) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module(BlimsInvController.M_BATCH)
                .parentId(Long.valueOf(1L)).code("LOT-" + id).c7(epc).num1(Double.valueOf(1d)).status("Active").build();
    }

    @Test
    void stockOutWizardMencatatKeluarPerPekerjaDanMengirimSurelKeChemistDanAnalystDaily() {
        when(svc.masters(BlimsInvController.M_BATCH)).thenReturn(Collections.singletonList(unit(12L, "EPC-OUT-1")));
        atur("CHEMIST");
        atur("ANALYST_DAILY");
        when(mail.kirimCheckout(anyString(), anyMap(), anyMap())).thenReturn("TERKIRIM");
        /* Stock Out ikut memicu pemeriksaan WARNING (fixture: bahan di bawah minimum) */
        when(mail.kirimWarning(anyString(), anyMap(), anyList())).thenReturn("TERKIRIM");
        Principal p = () -> "kiosk";

        String view = this.gudang.stockOutProses("132934", "Abi", "EPC-OUT-1", "", p, QmsRenderUji.admin(),
                new RedirectAttributesModelMap());
        assertEquals("redirect:/inv/stock-out", view);
        long keluar = this.disimpan.stream().filter(m -> BlimsInvController.M_TRX.equals(m.getModule())
                && "Keluar".equals(m.getC1()) && String.valueOf(m.getC6()).contains("Abi (132934)"))
                .distinct().count();   /* objek yang sama disimpan dua kali (trxUnit lalu penanda pekerja) */
        assertEquals(1L, keluar, "satu transaksi Keluar atas nama pekerja");
        verify(mail).kirimCheckout(eq("Chemist"), anyMap(), anyMap());
        verify(mail).kirimCheckout(eq("Analyst Daily"), anyMap(), anyMap());
        verify(mail, never()).kirimCheckout(eq("Day Supervisor"), anyMap(), anyMap());
    }

    @Test
    void stockOutWizardMenolakChipYangSudahTidakDiRakTanpaSurel() {
        BlimsMasterItem sudahKeluar = unit(13L, "EPC-OUT-2");
        List<BlimsMasterItem> trx = new ArrayList<>(this.svc.children(BlimsInvController.M_TRX, Long.valueOf(1L)));
        trx.add(trx(31L, "Keluar", 1d, LocalDate.now().toString(), "13", null, null));
        when(svc.children(BlimsInvController.M_TRX, Long.valueOf(1L))).thenReturn(trx);
        when(svc.masters(BlimsInvController.M_BATCH)).thenReturn(Collections.singletonList(sudahKeluar));
        atur("CHEMIST");
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        this.gudang.stockOutProses("132934", "Abi", "EPC-OUT-2", "", () -> "kiosk", QmsRenderUji.admin(), ra);
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err")).contains("tidak diproses"), "ditolak");
        verify(mail, never()).kirimCheckout(anyString(), anyMap(), anyMap());
    }

    @Test
    void stockOutTanpaNomorPekerjaDitolak() {
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        this.gudang.stockOutProses("", "", "EPC-X", "", () -> "kiosk", QmsRenderUji.admin(), ra);
        assertEquals("Nomor pekerja wajib diisi.", ra.getFlashAttributes().get("err"));
    }

    private BlimsMasterItem tindak(String status, String pnk, String pr, String tutup) {
        return BlimsMasterItem.builder().id(Long.valueOf(700L)).module(BlimsInvGudangController.M_TINDAK)
                .parentId(Long.valueOf(1L)).code("A1").c1(status).c2(pnk).c3(pr).c4("Chemist")
                .c5("2026-10-01 09:00").c6(tutup).status("Active").build();
    }

    @Test
    void trackingPnkMemuatBahanWarningYangBelumDitindaklanjuti() {
        BlimsInvTrackingController tr = new BlimsInvTrackingController(this.invUji, this.gudang, this.svc);
        List<Map<String, Object>> pnk = tr.barisTracking(false);
        assertEquals(1, pnk.size());
        assertEquals("Waiting", pnk.get(0).get("status"));
        assertEquals(Boolean.TRUE, pnk.get(0).get("menunggu"));
        assertTrue(tr.barisTracking(true).isEmpty(), "belum ada PNK disubmit -> antrean PR kosong");
    }

    @Test
    void trackingPrMemuatYangPnkSudahDisubmitDanMenungguPr() {
        when(svc.masters(BlimsInvGudangController.M_TINDAK))
                .thenReturn(Collections.singletonList(tindak("Submit PNK Done", "PNK-1", "", "")));
        BlimsInvTrackingController tr = new BlimsInvTrackingController(this.invUji, this.gudang, this.svc);
        List<Map<String, Object>> pr = tr.barisTracking(true);
        assertEquals(1, pr.size());
        assertEquals("PNK-1", pr.get(0).get("pnk"));
        assertEquals(Boolean.TRUE, pr.get(0).get("menunggu"), "PR belum disubmit");
        List<Map<String, Object>> pnk = tr.barisTracking(false);
        assertEquals(1, pnk.size());
        assertEquals(Boolean.FALSE, pnk.get(0).get("menunggu"), "PNK sudah disubmit");
    }

    @Test
    void riwayatPnkPrDipertahankanDanSiklusBaruDimulaiBilaBahanBermasalahLagi() {
        /* siklus lama ditutup (stok pernah pulih), kini bahan muncul lagi di WARNING */
        BlimsMasterItem lama = tindak("Submit PR Done", "PNK-1", "PR-9", "Selesai");
        when(svc.masters(BlimsInvGudangController.M_TINDAK)).thenReturn(Collections.singletonList(lama));
        this.gudang.cekWarningDanKirim("uji");
        assertEquals("Waiting", lama.getC1(), "siklus baru mulai dari Waiting");
        assertEquals("", lama.getC6(), "tidak lagi ditandai Selesai");
        assertEquals("", lama.getC3(), "nomor PR siklus lama dikosongkan di rekaman aktif");
        verify(svc, never()).deleteMaster(Long.valueOf(700L));   /* riwayat tidak dihapus */
    }

    @Test
    void alasanReturnSesuaiPermintaan() {
        assertEquals(Arrays.asList("Item Expired", "Incorrect item", "Item is broken/damaged",
                "Missing items/parts", "Change of mind", "Finish"), BlimsInvGudangController.ALASAN_RETURN);
        assertEquals(Arrays.asList("Waiting", "Submit PNK Done", "Submit PR Done"), BlimsInvGudangController.STATUS_TINDAK);
        assertEquals(Arrays.asList("Chemist", "Daily Analyst"), BlimsInvGudangController.PENGAJU);
    }

    @Test
    void rusakMengurangiStokSepertiKeluar() {
        /* masuk 3, keluar 1, rusak 1 -> stok 1 (bukan 2): jenis Rusak ikut mengurangi stok */
        ConcurrentModel m = dashboard();
        @SuppressWarnings("unchecked")
        Map<String, Object> k = (Map<String, Object>) m.asMap().get("k");
        assertEquals(1, ((Number) k.get("dibawah")).intValue(), "stok 1 < minimum 5");
        assertNotNull(new HashMap<String, Object>(k));
    }

    private BlimsMasterItem lot(long id, double jml) {
        return BlimsMasterItem.builder().id(Long.valueOf(id)).module(BlimsInvController.M_BATCH)
                .parentId(Long.valueOf(1L)).code("LOT-" + id).c2("2027-01-01").c7("")
                .num1(Double.valueOf(jml)).status("Active").build();
    }

    @Test
    void stockOutTanpaChipMemotongStokMenurutJumlah() {
        /* fixture: bahan A1 punya trx Masuk 3, Keluar 1, Rusak 1 pada batch 11 (sisa 1); tambah lot tanpa chip 10 */
        BlimsMasterItem tanpaChip = lot(40L, 10d);
        BlimsMasterItem lama = BlimsMasterItem.builder().id(Long.valueOf(11L)).module(BlimsInvController.M_BATCH)
                .parentId(Long.valueOf(1L)).code("LOT-1").c2("2026-12-01").c7("").num1(Double.valueOf(3d)).status("Active").build();
        when(svc.children(BlimsInvController.M_BATCH, Long.valueOf(1L))).thenReturn(Arrays.asList(lama, tanpaChip));
        List<BlimsMasterItem> trx = new ArrayList<>(this.svc.children(BlimsInvController.M_TRX, Long.valueOf(1L)));
        trx.add(trx(41L, "Masuk", 10d, LocalDate.now().toString(), "40", null, null));
        when(svc.children(BlimsInvController.M_TRX, Long.valueOf(1L))).thenReturn(trx);
        when(mail.kirimWarning(anyString(), anyMap(), anyList())).thenReturn("TERKIRIM");
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        this.gudang.stockOutProses("132934", "Abi", "", "A1|4", () -> "kiosk", QmsRenderUji.admin(), ra);
        double keluar = this.disimpan.stream().filter(m -> BlimsInvController.M_TRX.equals(m.getModule())
                && "Keluar".equals(m.getC1())).distinct().mapToDouble(m -> m.getNum1()).sum();
        assertEquals(4d, keluar, 0.0001, "empat unit dikeluarkan tanpa memindai chip");
        assertTrue(String.valueOf(ra.getFlashAttributes().get("msg")).contains("Stock Out selesai"));
    }

    @Test
    void stockOutTanpaChipMelebihiStokDitolak() {
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        this.gudang.stockOutProses("132934", "Abi", "", "A1|999", () -> "kiosk", QmsRenderUji.admin(), ra);
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err")).contains("yang ada di rak"));
        assertTrue(this.disimpan.stream().noneMatch(m -> "Keluar".equals(m.getC1())), "tidak ada yang tercatat");
    }

    @Test
    void kodeBahanTakDikenalDilaporkan() {
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();
        this.gudang.stockOutProses("132934", "Abi", "", "TIDAKADA|1", () -> "kiosk", QmsRenderUji.admin(), ra);
        assertTrue(String.valueOf(ra.getFlashAttributes().get("err")).contains("kode bahan tidak ditemukan"));
    }
}
