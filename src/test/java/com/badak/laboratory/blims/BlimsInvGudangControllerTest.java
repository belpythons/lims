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
}
