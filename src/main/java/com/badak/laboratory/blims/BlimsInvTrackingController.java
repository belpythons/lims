package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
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

    /** PNK Request ePNK (view ELLPRD), hanya-baca; null di uji unit */
    @Autowired(required = false)
    private BlimsEpnkRequestService pnr;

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
    public String trackingPnk(@RequestParam Map<String, String> q, Model model, Authentication auth) {
        String view = tracking(false, model, auth);
        /* pnk-request-12okt: daftar PNK Request seperti layar ePNK (pa010list.do), tanpa Create */
        if (pnr != null) {
            Map<String, String> f = formPnr(q);
            List<Map<String, Object>> rows = saringPnr(f);
            double item = 0d, pajak = 0d, total = 0d;
            for (Map<String, Object> r : rows) {
                item += (Double) r.get("item"); pajak += (Double) r.get("tax"); total += (Double) r.get("total");
            }
            model.addAttribute("pnrForm", f);
            model.addAttribute("pnrRows", rows);
            model.addAttribute("pnrSum", new double[]{item, pajak, total});
            model.addAttribute("pnrStatus", pnr.status());
            model.addAttribute("pnrTab", q.containsKey("pnk") || q.containsKey("dari") || !q.containsKey("tab")
                    ? "request" : nz(q.get("tab")));
        }
        return view;
    }

    /* ==================================================================
       PNK REQUEST (ePNK) - hanya baca
       ================================================================== */

    static final java.time.format.DateTimeFormatter TGL_EPNK =
            java.time.format.DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH);
    static final java.time.format.DateTimeFormatter TGL_FORM = java.time.format.DateTimeFormatter.ISO_LOCAL_DATE;

    /** isian form pencarian + nilai bawaan seperti ePNK (rentang 18 bulan terakhir, urut PNK No turun) */
    Map<String, String> formPnr(Map<String, String> q) {
        Map<String, String> f = new LinkedHashMap<>();
        java.time.LocalDate kini = java.time.LocalDate.now();
        for (String k : new String[]{"pnk", "nama", "emp", "tujuan", "status"}) f.put(k, nz(q.get(k)));
        f.put("dari", nz(q.get("dari")).isEmpty() ? kini.minusMonths(18).format(TGL_FORM) : nz(q.get("dari")));
        f.put("sampai", nz(q.get("sampai")).isEmpty() ? kini.plusDays(1).format(TGL_FORM) : nz(q.get("sampai")));
        f.put("urut", nz(q.get("urut")).isEmpty() ? "pnk" : nz(q.get("urut")));
        f.put("arah", "asc".equals(nz(q.get("arah"))) ? "asc" : "desc");
        return f;
    }

    private static String teks(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }

    private static double angka(Object o) {
        return o instanceof Number ? ((Number) o).doubleValue() : 0d;
    }

    /** baris view ELLPRD -> baris tampilan (kolom seperti ePNK + detail) */
    static Map<String, Object> barisPnr(Map<String, Object> v) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", teks(v.get("PNR_ID")));
        m.put("no", teks(v.get("PNR_REF")));
        m.put("nama", teks(v.get("EMP_NAME")));
        m.put("emp", teks(v.get("EMP_ID")));
        m.put("requester", teks(v.get("EMP_NAME")) + " (" + teks(v.get("EMP_ID")) + ")");
        m.put("jabatan", teks(v.get("POSITION_TITLE")));
        m.put("dept", teks(v.get("ORG_DESC")));
        m.put("tujuan", teks(v.get("DESCRIPTION")));
        String kode = teks(v.get("STATUS"));
        String st = teks(v.get("STATUS_DESC"));
        m.put("statusKode", kode);
        m.put("status", st);
        m.put("statusTeks", "T".equals(kode) && !teks(v.get("CURRENT_APPROVER_NAME")).isEmpty()
                ? st + " (" + teks(v.get("CURRENT_APPROVER_NAME")) + ")" : st);
        m.put("approver", teks(v.get("CURRENT_APPROVER_NAME")));
        m.put("cc", teks(v.get("COST_CENTER")));
        m.put("ccJenis", teks(v.get("COST_CENTER_TYPE_DESC")));
        Object dibuat = v.get("CREATE_DATE");
        java.time.LocalDateTime d = dibuat instanceof java.time.LocalDateTime ? (java.time.LocalDateTime) dibuat : null;
        m.put("tglIso", d == null ? "" : d.toLocalDate().format(TGL_FORM));
        m.put("tgl", d == null ? "" : d.format(TGL_EPNK));
        m.put("waktu", d == null ? "" : d.toString().replace('T', ' ').substring(0, 16));
        m.put("item", angka(v.get("ITEM_AMOUNT")));
        m.put("tax", angka(v.get("TAX_AMOUNT")));
        m.put("total", angka(v.get("TOTAL_AMOUNT")));
        m.put("submit", waktuOleh(v.get("SUBMIT_DATE"), v.get("SUBMIT_BY_NAME")));
        m.put("batal", waktuOleh(v.get("CANCEL_DATE"), v.get("CANCEL_BY_NAME")));
        m.put("tolak", teks(v.get("DECLINE_REMARKS")));
        m.put("wo", teks(v.get("WO")));
        m.put("woStatus", teks(v.get("WO_WORK_ORDER_STATUS")));
        m.put("telepon", teks(v.get("PHONE")));
        return m;
    }

    private static String waktuOleh(Object w, Object oleh) {
        if (!(w instanceof java.time.LocalDateTime)) return "";
        String s = w.toString().replace('T', ' ');
        return s.substring(0, Math.min(16, s.length())) + (teks(oleh).isEmpty() ? "" : " - " + teks(oleh));
    }

    List<Map<String, Object>> saringPnr(Map<String, String> f) {
        List<Map<String, Object>> out = new ArrayList<>();
        String pnk = f.get("pnk").toLowerCase(Locale.ROOT), nama = f.get("nama").toLowerCase(Locale.ROOT);
        String emp = f.get("emp"), tujuan = f.get("tujuan").toLowerCase(Locale.ROOT), status = f.get("status");
        String dari = f.get("dari"), sampai = f.get("sampai");
        for (Map<String, Object> v : pnr.semua()) {
            Map<String, Object> m = barisPnr(v);
            String tgl = String.valueOf(m.get("tglIso"));
            if (!pnk.isEmpty() && !String.valueOf(m.get("no")).toLowerCase(Locale.ROOT).contains(pnk)) continue;
            if (!nama.isEmpty() && !String.valueOf(m.get("nama")).toLowerCase(Locale.ROOT).contains(nama)) continue;
            if (!emp.isEmpty() && !String.valueOf(m.get("emp")).contains(emp)) continue;
            if (!tujuan.isEmpty() && !String.valueOf(m.get("tujuan")).toLowerCase(Locale.ROOT).contains(tujuan)) continue;
            if (!status.isEmpty() && !status.equals(m.get("statusKode"))) continue;
            if (!dari.isEmpty() && tgl.compareTo(dari) < 0) continue;
            if (!sampai.isEmpty() && tgl.compareTo(sampai) > 0) continue;
            out.add(m);
        }
        Comparator<Map<String, Object>> c;
        switch (f.get("urut")) {
            case "tgl": c = Comparator.comparing((Map<String, Object> x) -> String.valueOf(x.get("waktu"))); break;
            case "nama": c = Comparator.comparing((Map<String, Object> x) -> String.valueOf(x.get("nama"))); break;
            case "total": c = Comparator.comparingDouble((Map<String, Object> x) -> (Double) x.get("total")); break;
            case "status": c = Comparator.comparing((Map<String, Object> x) -> String.valueOf(x.get("status"))); break;
            default: c = Comparator.comparing((Map<String, Object> x) -> String.valueOf(x.get("no")));
        }
        out.sort("asc".equals(f.get("arah")) ? c : c.reversed());
        return out;
    }

    /** unduh hasil pencarian PNK Request (CSV, hanya-baca) - setara tombol DOWNLOAD di ePNK */
    @GetMapping({"/inv/tracking/pnk/request.csv"})
    public void unduhPnr(@RequestParam Map<String, String> q, javax.servlet.http.HttpServletResponse res)
            throws java.io.IOException {
        res.setContentType("text/csv; charset=UTF-8");
        res.setHeader("Content-Disposition", "attachment; filename=\"pnk-request-lab-"
                + java.time.LocalDate.now() + ".csv\"");
        java.io.PrintWriter w = res.getWriter();
        w.write('﻿');                                   /* BOM supaya Excel membaca UTF-8 */
        w.println("PNK No;Requester;Jabatan;Dept/Section;Tujuan Pembelian;Status;Cost Center;Create Date;Item;Tax;Total");
        if (pnr != null) {
            for (Map<String, Object> m : saringPnr(formPnr(q))) {
                w.println(String.join(";", csv(m.get("no")), csv(m.get("requester")), csv(m.get("jabatan")),
                        csv(m.get("dept")), csv(m.get("tujuan")), csv(m.get("statusTeks")), csv(m.get("cc")),
                        csv(m.get("tglIso")), csv(BlimsInvController.fmt((Double) m.get("item"))),
                        csv(BlimsInvController.fmt((Double) m.get("tax"))), csv(BlimsInvController.fmt((Double) m.get("total")))));
            }
        }
        w.flush();
    }

    private static String csv(Object o) {
        String s = o == null ? "" : String.valueOf(o);
        if (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@")) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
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
