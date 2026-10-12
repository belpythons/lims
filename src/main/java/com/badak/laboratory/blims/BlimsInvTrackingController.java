package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Menu Laboratory Inventory: Tracking Item (PNK, PR), Location, dan Access
 * (rancangan navbar CAA, 1 Okt 2026).
 *
 * <ul>
 *   <li><b>Tracking Item &gt; PNK / PR</b>: pelacakan progres pengajuan PNK dan PR per bahan
 *       dari rekaman tindak lanjut di Minimum &amp; Expired. Riwayat dipertahankan walau stok
 *       sudah pulih (siklusnya ditandai Selesai).</li>
 *   <li><b>Location</b>: isi tiap rak beserta keterisiannya terhadap Maksimum Capacity, bahan
 *       yang belum ditempatkan, dan barang yang sedang diambil beserta pengambilnya.</li>
 *   <li><b>Access</b>: hak akses modul menurut peran. Versi awal, hanya-baca.</li>
 * </ul>
 *
 * <p>Berkas baru, memakai helper dari {@link BlimsInvController} dan
 * {@link BlimsInvGudangController}.
 */
@Controller
public class BlimsInvTrackingController {

    private final BlimsInvController inv;
    private final BlimsInvGudangController gudang;
    private final BlimsService svc;
    /** PO PNK dari ePNK (lewat DWH ClickHouse), hanya-baca; null di uji unit lama */
    private final BlimsEpnkService epnk;

    public BlimsInvTrackingController(BlimsInvController inv, BlimsInvGudangController gudang, BlimsService svc) {
        this(inv, gudang, svc, null);
    }

    @Autowired
    public BlimsInvTrackingController(BlimsInvController inv, BlimsInvGudangController gudang, BlimsService svc,
                                      BlimsEpnkService epnk) {
        this.inv = inv;
        this.gudang = gudang;
        this.svc = svc;
        this.epnk = epnk;
    }

    private static String nz(String s) {
        return BlimsInvController.nz(s);
    }

    /* ==================================================================
       TRACKING ITEM
       ================================================================== */

    /**
     * Satu baris per bahan yang punya (atau sedang butuh) tindak lanjut.
     *
     * @param pr true: hanya yang PNK-nya sudah disubmit (antrean PR); false: semua (antrean PNK)
     */
    List<Map<String, Object>> barisTracking(boolean pr) {
        Map<Long, Map<String, Object>> warning = new HashMap<>();
        for (Map<String, Object> w : gudang.hitungWarning()) warning.put((Long) w.get("id"), w);
        List<Map<String, Object>> out = new ArrayList<>();
        Set<Long> adaTindak = new java.util.HashSet<>();
        for (BlimsMasterItem t : svc.masters(BlimsInvGudangController.M_TINDAK)) {
            if (t.getParentId() == null) continue;
            BlimsMasterItem it = svc.master(t.getParentId());
            if (it == null || !BlimsInvController.M_ITEM.equals(it.getModule())) continue;
            adaTindak.add(t.getParentId());
            Map<String, Object> p = BlimsInvGudangController.progres(t);
            String status = String.valueOf(p.get("status"));
            if (pr && "Waiting".equals(status)) continue;
            Map<String, Object> w = warning.get(t.getParentId());
            boolean selesai = Boolean.TRUE.equals(p.get("selesai"));
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", it.getId());
            r.put("kode", nz(it.getCode()));
            r.put("nama", nz(it.getName()));
            r.put("kategori", nz(it.getC1()));
            r.put("kondisi", selesai ? "Stok sudah pulih" : (w == null ? "-" : String.valueOf(w.get("kondisi"))));
            r.put("selesai", selesai);
            r.put("status", status);
            r.put("kelas", p.get("kelas"));
            r.put("pnk", p.get("pnk"));
            r.put("pr", p.get("pr"));
            r.put("oleh", p.get("oleh"));
            r.put("waktu", p.get("waktu"));
            r.put("menunggu", pr ? !"Submit PR Done".equals(status) : "Waiting".equals(status));
            out.add(r);
        }
        if (!pr) {
            /* bahan yang sedang WARNING tetapi belum pernah ditindaklanjuti = menunggu PNK */
            for (Map.Entry<Long, Map<String, Object>> e : warning.entrySet()) {
                if (adaTindak.contains(e.getKey())) continue;
                Map<String, Object> w = e.getValue();
                Map<String, Object> r = new LinkedHashMap<>();
                r.put("id", w.get("id"));
                r.put("kode", w.get("kode"));
                r.put("nama", w.get("nama"));
                r.put("kategori", w.get("kategori"));
                r.put("kondisi", w.get("kondisi"));
                r.put("selesai", false);
                r.put("status", "Waiting");
                r.put("kelas", "wait");
                r.put("pnk", "");
                r.put("pr", "");
                r.put("oleh", "");
                r.put("waktu", "");
                r.put("menunggu", true);
                out.add(r);
            }
        }
        /* yang masih menunggu di atas, siklus selesai paling bawah */
        out.sort(Comparator
                .comparingInt((Map<String, Object> x) -> Boolean.TRUE.equals(x.get("selesai")) ? 2
                        : (Boolean.TRUE.equals(x.get("menunggu")) ? 0 : 1))
                .thenComparing(x -> String.valueOf(x.get("kode"))));
        return out;
    }

    private String tracking(boolean pr, Model model, Authentication auth) {
        inv.shell(model, auth, pr ? "trackpr" : "trackpnk");
        List<Map<String, Object>> rows = barisTracking(pr);
        int menunggu = 0, selesaiProses = 0;
        for (Map<String, Object> r : rows) {
            if (Boolean.TRUE.equals(r.get("selesai"))) continue;
            if (Boolean.TRUE.equals(r.get("menunggu"))) menunggu++;
            else selesaiProses++;
        }
        /* epnk-12okt: PO PNK yang sudah terbit di ePNK, dicocokkan per bahan (hanya-baca) */
        if (!pr && epnk != null) {
            List<Map<String, Object>> po = epnk.baris();
            for (Map<String, Object> r : rows) {
                List<Map<String, Object>> cocok = epnk.cocokkan(String.valueOf(r.get("nama")),
                        String.valueOf(r.get("pnk")), po);
                r.put("epnkTotal", cocok.size());
                r.put("epnk", cocok.size() > 4 ? new ArrayList<>(cocok.subList(0, 4)) : cocok);
            }
            model.addAttribute("epnkStatus", epnk.status());
            model.addAttribute("epnkLab", poBahanLab(po, 150));
        }
        model.addAttribute("pr", pr);
        model.addAttribute("rows", rows);
        model.addAttribute("nMenunggu", menunggu);
        model.addAttribute("nSelesai", selesaiProses);
        return "blims/inv-tracking";
    }

    @GetMapping({"/inv/tracking/pnk"})
    public String trackingPnk(Model model, Authentication auth) {
        return tracking(false, model, auth);
    }

    /** baris PO PNK yang deskripsinya memuat nama salah satu bahan di master inventory */
    private List<Map<String, Object>> poBahanLab(List<Map<String, Object>> po, int batas) {
        List<Map<String, Object>> out = new ArrayList<>();
        List<BlimsMasterItem> bahan = inv.items();
        for (Map<String, Object> r : po) {
            String des = String.valueOf(r.get("_n"));
            for (BlimsMasterItem it : bahan) {
                String nama = BlimsEpnkService.normal(it.getName());
                if (nama.length() >= 6 && des.contains(nama)) {
                    Map<String, Object> m = BlimsEpnkService.tampil(r);
                    m.put("bahanId", it.getId());
                    m.put("bahanKode", nz(it.getCode()));
                    m.put("bahanNama", nz(it.getName()));
                    out.add(m);
                    break;
                }
            }
            if (out.size() >= batas) break;
        }
        return out;
    }

    /** pencarian PO PNK ePNK (hanya-baca) untuk panel di Tracking PNK */
    @GetMapping({"/inv/tracking/pnk/epnk"})
    @ResponseBody
    public Map<String, Object> cariEpnk(@RequestParam(required = false) String q) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (epnk == null) { m.put("rows", new ArrayList<>()); return m; }
        List<Map<String, Object>> rows = nz(q).isEmpty() ? poBahanLab(epnk.baris(), 150) : epnk.cari(q, 150);
        m.put("rows", rows);
        m.put("status", epnk.status());
        return m;
    }

    @GetMapping({"/inv/tracking/pr"})
    public String trackingPr(Model model, Authentication auth) {
        return tracking(true, model, auth);
    }

    /* ==================================================================
       LOCATION
       ================================================================== */

    @GetMapping({"/inv/location"})
    public String location(Model model, Authentication auth) {
        inv.shell(model, auth, "location");
        List<BlimsMasterItem> raks = new ArrayList<>(svc.masters(BlimsInvController.M_RAK));
        raks.sort(Comparator.comparing((BlimsMasterItem r) -> nz(r.getCode())));
        List<BlimsMasterItem> items = inv.items();

        Map<String, List<Map<String, Object>>> perRak = new LinkedHashMap<>();
        List<Map<String, Object>> tanpaRak = new ArrayList<>();
        List<Map<String, Object>> diambil = new ArrayList<>();
        for (BlimsMasterItem r : raks) perRak.put(String.valueOf(r.getId()), new ArrayList<Map<String, Object>>());

        for (BlimsMasterItem it : items) {
            double stok = inv.stok(it.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", it.getId());
            m.put("kode", nz(it.getCode()));
            m.put("nama", nz(it.getName()));
            m.put("satuan", nz(it.getC2()));
            m.put("stok", BlimsInvController.fmt(stok));
            m.put("stokNum", stok);
            m.put("posisi", (nz(it.getC8()).isEmpty() ? "" : "Shelf " + nz(it.getC8()))
                    + (nz(it.getC9()).isEmpty() ? "" : " / Posisi " + nz(it.getC9())));
            String rakId = nz(it.getC7());
            String kunci = null;
            for (BlimsMasterItem r : raks) {
                if (String.valueOf(r.getId()).equals(rakId) || nz(r.getCode()).equalsIgnoreCase(rakId)) {
                    kunci = String.valueOf(r.getId());
                    break;
                }
            }
            if (kunci != null) perRak.get(kunci).add(m); else tanpaRak.add(m);

            /* barang yang sedang diambil: unit aktif berstatus Keluar */
            for (BlimsMasterItem b : inv.batches(it.getId())) {
                if (BlimsInvController.unitHabis(b)) continue;
                if (inv.sisaBatch(b) > 0d) continue;
                BlimsMasterItem t = inv.trxTerakhirUnit(b);
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("itemId", it.getId());
                d.put("kode", nz(it.getCode()));
                d.put("nama", nz(it.getName()));
                d.put("lot", nz(b.getCode()));
                d.put("epc", nz(b.getC7()));
                d.put("pembawa", t == null ? "" : (nz(t.getC6()).isEmpty() ? nz(t.getC4()) : nz(t.getC6())));
                d.put("tanggal", t == null ? "" : nz(t.getC2()));
                diambil.add(d);
            }
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem r : raks) {
            List<Map<String, Object>> isi = perRak.get(String.valueOf(r.getId()));
            double terisi = 0d;
            for (Map<String, Object> m : isi) terisi += Math.max(0d, (Double) m.get("stokNum"));
            double kap = r.getNum1() == null ? 0d : r.getNum1();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("kode", nz(r.getCode()));
            m.put("nama", nz(r.getName()));
            m.put("ruangan", nz(r.getC1()));
            m.put("terisi", BlimsInvController.fmt(terisi));
            m.put("kapasitas", kap > 0d ? BlimsInvController.fmt(kap) : "");
            m.put("pct", kap > 0d ? (int) Math.round(terisi * 100d / kap) : -1);
            m.put("penuh", kap > 0d && terisi > kap);
            m.put("terisiNum", terisi);
            m.put("kapNum", kap);
            m.put("isi", isi);
            rows.add(m);
        }
        diambil.sort(Comparator.comparing((Map<String, Object> x) -> String.valueOf(x.get("tanggal"))).reversed());

        /* location-dashboard-12okt: ringkasan kapasitas & arus barang untuk tampilan monitoring gudang */
        double totKap = 0d, totIsi = 0d;
        int rakPenuh = 0, rakTanpaKap = 0;
        for (Map<String, Object> m : rows) {
            int pct = (Integer) m.get("pct");
            if (pct < 0) { rakTanpaKap++; continue; }
            totKap += (Double) m.get("kapNum");
            totIsi += (Double) m.get("terisiNum");
            if (pct >= 90) rakPenuh++;
        }
        java.time.LocalDate kini = java.time.LocalDate.now();
        String hari = kini.toString();
        String bulan = kini.toString().substring(0, 7);
        String bulanLalu = kini.minusMonths(1).toString().substring(0, 7);
        double[] masuk = new double[3], keluar = new double[3];   /* [hari ini, bulan ini, bulan lalu] */
        for (BlimsMasterItem t : svc.masters(BlimsInvController.M_TRX)) {
            String tgl = nz(t.getC2());
            String jenis = nz(t.getC1());
            double q = t.getNum1() == null ? 0d : Math.abs(t.getNum1());
            double[] arah = "Masuk".equalsIgnoreCase(jenis) ? masuk : ("Keluar".equalsIgnoreCase(jenis) ? keluar : null);
            if (arah == null || tgl.length() < 7) continue;
            if (tgl.startsWith(hari)) arah[0] += q;
            if (tgl.startsWith(bulan)) arah[1] += q;
            if (tgl.startsWith(bulanLalu)) arah[2] += q;
        }
        Map<String, Object> ring = new LinkedHashMap<>();
        ring.put("jumlahRak", rows.size());
        ring.put("kapasitas", BlimsInvController.fmt(totKap));
        ring.put("terisi", BlimsInvController.fmt(totIsi));
        ring.put("tersedia", BlimsInvController.fmt(Math.max(0d, totKap - totIsi)));
        ring.put("pct", totKap > 0d ? (int) Math.round(totIsi * 100d / totKap) : -1);
        ring.put("pctTersedia", totKap > 0d ? (int) Math.round(Math.max(0d, totKap - totIsi) * 100d / totKap) : -1);
        ring.put("rakPenuh", rakPenuh);
        ring.put("rakTanpaKap", rakTanpaKap);
        ring.put("bahan", items.size());
        ring.put("tanpaRak", tanpaRak.size());
        ring.put("diambil", diambil.size());
        String[] kunciArus = {"hari", "bulan", "lalu"};
        for (int i = 0; i < 3; i++) {
            ring.put("masuk_" + kunciArus[i], BlimsInvController.fmt(masuk[i]));
            ring.put("keluar_" + kunciArus[i], BlimsInvController.fmt(keluar[i]));
        }
        model.addAttribute("ring", ring);
        model.addAttribute("rows", rows);
        model.addAttribute("tanpaRak", tanpaRak);
        model.addAttribute("diambil", diambil);
        return "blims/inv-location";
    }

    /* ==================================================================
       ACCESS
       ================================================================== */

    /** kemampuan modul dan peran yang mendapatkannya */
    static final String[][] KEMAMPUAN = {
            {"Melihat Dashboard, Master, Stock, Tracking, Location", "S", "S", "S", "S", "S"},
            {"Stock In, Stock Out, Return", "S", "S", "S", "S", "-"},
            {"Barang Rusak dan Stock Opname", "S", "S", "S", "S", "-"},
            {"Tindak lanjut PNK / PR", "S", "S", "S", "S", "-"},
            {"Master Bahan & Peralatan, Partner, Rak (ubah / hapus)", "S", "S", "S", "S", "-"},
            {"Atur Penerima Surel WARNING", "S", "S", "S", "S", "-"},
    };
    static final String[] PERAN = {"ADMIN", "MANAGER", "SUPERVISOR", "REVIEWER", "Lainnya"};

    @GetMapping({"/inv/access"})
    public String access(Model model, Authentication auth) {
        inv.shell(model, auth, "access");
        List<String> peranAnda = new ArrayList<>();
        if (auth != null) {
            for (GrantedAuthority a : auth.getAuthorities()) peranAnda.add(a.getAuthority().replace("ROLE_", ""));
        }
        model.addAttribute("peran", PERAN);
        model.addAttribute("kemampuan", KEMAMPUAN);
        model.addAttribute("peranAnda", peranAnda);
        model.addAttribute("namaAnda", auth == null ? "-" : auth.getName());
        model.addAttribute("bisaUbah", inv.canWrite(auth));
        return "blims/inv-access";
    }
}
