package com.badak.laboratory.blims;

import java.security.Principal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Dashboard monitoring gudang Laboratory Inventory dan alur turunannya
 * (permintaan CAA 1 Okt 2026).
 *
 * <ul>
 *   <li>Dashboard: KPI satu deret, WARNING stok, Damage Rate, Shrinkage Rate,
 *       Inventory Value.</li>
 *   <li>Stok Minimum &amp; Kedaluwarsa: daftar peringatan + progres tindak lanjut
 *       (Waiting / Submit PNK Done / Submit PR Done) oleh Chemist / Daily Analyst.</li>
 *   <li>Barang Rusak, Stock Opname: sumber data Damage Rate dan Shrinkage Rate.</li>
 *   <li>Return: Start - nomor pekerja - pindai - tinjau - alasan - Finish, lalu surel
 *       ke Chemist dan Analyst Daily.</li>
 *   <li>Surel otomatis WARNING ke Chemist, Analyst Daily, dan Day Supervisor.</li>
 * </ul>
 *
 * <p>Seluruhnya di berkas BARU supaya tidak berbenturan dengan perubahan lain di
 * {@link BlimsInvController}; yang dipinjam dari sana (stok, batch, unit chip)
 * hanyalah helper tingkat-paket.
 *
 * <p>Modul data (blims_master_item):
 * INV_PENERIMA (penerima surel per posisi), INV_WARNSENT (kondisi yang sudah
 * dikirim), INV_TINDAK / INV_TINDAKLOG (progres PNK/PR per bahan), INV_OPNAME /
 * INV_OPNAMELN (sesi dan baris stock opname), INV_RETURN (catatan Return).
 */
@Controller
public class BlimsInvGudangController {

    static final String M_PENERIMA = "INV_PENERIMA";
    static final String M_WARNSENT = "INV_WARNSENT";
    static final String M_TINDAK = "INV_TINDAK";
    static final String M_TINDAKLOG = "INV_TINDAKLOG";
    static final String M_OPNAME = "INV_OPNAME";
    static final String M_OPNAMELN = "INV_OPNAMELN";
    static final String M_RETURN = "INV_RETURN";
    static final String M_CHECKOUT = "INV_CHECKOUT";

    /** bahan yang kedaluwarsa dalam rentang ini (H-4 bulan) masuk WARNING */
    static final int WARN_HARI = 120;
    static final double TARGET_DAMAGE = 0.2d;
    static final double TARGET_SHRINK = 0.3d;

    static final String[][] POSISI = {
            {"CHEMIST", "Chemist"},
            {"ANALYST_DAILY", "Analyst Daily"},
            {"DAY_SUPERVISOR", "Day Supervisor"}};
    /** posisi yang menerima surel Return */
    static final String[] POSISI_RETURN = {"CHEMIST", "ANALYST_DAILY"};

    static final List<String> LOKASI_RUSAK = Arrays.asList("Receiving", "Penyimpanan", "Picking", "Packing");
    static final List<String> SEBAB_RUSAK = Arrays.asList("Penanganan (forklift / manual)",
            "Pengemasan kurang kuat", "Salah penempatan", "Tumpah / bocor", "Lainnya");
    static final List<String> SEBAB_OPNAME = Arrays.asList("Pencurian / hilang", "Kerusakan tidak tercatat",
            "Kesalahan administrasi", "Lainnya");
    static final List<String> ALASAN_RETURN = Arrays.asList("Item Expired", "Incorrect item",
            "Item is broken/damaged", "Missing items/parts", "Change of mind", "Finish");
    static final List<String> STATUS_TINDAK = Arrays.asList("Waiting", "Submit PNK Done", "Submit PR Done");
    static final List<String> PENGAJU = Arrays.asList("Chemist", "Daily Analyst");
    static final String[][] PERIODE = {
            {"bulan", "Bulan ini"}, {"30", "30 hari terakhir"}, {"tahun", "Tahun ini"}, {"semua", "Semua waktu"}};

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final BlimsInvController inv;
    private final BlimsService svc;
    private final BlimsInvMail mail;
    private final BlimsRfidService rfidSvc;

    @Autowired(required = false)
    private BlimsLdapDirektori direktori;

    /** pegawai-hcm-12okt: data pegawai HCM di DWH, sumber ketiga nomor pekerja */
    @Autowired(required = false)
    private BlimsEpnkService dwh;

    /** kurs USD per 1 USD dalam Rupiah; 0 = nilai persediaan hanya ditampilkan dalam Rupiah */
    @Value("${blims.inv.kurs-usd:0}")
    private double kursUsd;

    public BlimsInvGudangController(BlimsInvController inv, BlimsService svc, BlimsInvMail mail,
                                    BlimsRfidService rfidSvc) {
        this.inv = inv;
        this.svc = svc;
        this.mail = mail;
        this.rfidSvc = rfidSvc;
    }

    /* ==================================================================
       util
       ================================================================== */

    private static String nz(String s) {
        return BlimsInvController.nz(s);
    }

    private static String fmt(double d) {
        return BlimsInvController.fmt(d);
    }

    private static String persen(double v) {
        return String.format(Locale.US, "%.2f", v);
    }

    private static String rupiah(double v) {
        NumberFormat f = NumberFormat.getInstance(new Locale("id", "ID"));
        f.setMaximumFractionDigits(0);
        return "Rp " + f.format(Math.round(v));
    }

    private static String potong(String s, int max) {
        return s == null ? "" : (s.length() <= max ? s : s.substring(0, max - 3) + "...");
    }

    private static boolean dalamPeriode(String tanggal, String periode) {
        String t = nz(tanggal);
        if (t.length() < 10) return false;
        LocalDate hari = LocalDate.now();
        String dari;
        if ("bulan".equals(periode)) dari = hari.withDayOfMonth(1).format(ISO);
        else if ("30".equals(periode)) dari = hari.minusDays(29).format(ISO);
        else if ("tahun".equals(periode)) dari = hari.withDayOfYear(1).format(ISO);
        else return true;
        return t.substring(0, 10).compareTo(dari) >= 0;
    }

    private static String periodeValid(String p) {
        for (String[] x : PERIODE) if (x[0].equals(p)) return p;
        return "tahun";
    }

    /** status terhadap target: ok / warn / bad / none */
    private static String[] statusTarget(double pct, double target, boolean adaData, boolean kerusakan) {
        if (!adaData) return new String[]{"none", "Belum ada data"};
        if (pct <= target) return new String[]{"ok", "Sesuai target"};
        if (pct <= target * 2d) {
            return new String[]{"warn", kerusakan ? "Sedikit melebihi target - training & SOP diperlukan"
                    : "Sedikit melebihi target - perlu pemeriksaan administrasi"};
        }
        return new String[]{"bad", kerusakan ? "Tinggi, perlu investigasi & SOP yang lebih ketat"
                : "Tinggi, perlu investigasi & SOP yang lebih ketat"};
    }

    private static List<Map<String, Object>> urutkanHitungan(Map<String, Double> m, double total) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map.Entry<String, Double> e : m.entrySet()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("nama", e.getKey());
            r.put("n", fmt(e.getValue()));
            r.put("pct", total > 0d ? Math.round(e.getValue() * 100d / total) : 0L);
            out.add(r);
        }
        return out;
    }

    private static void tambah(Map<String, Double> m, String k, double v) {
        Double lama = m.get(k);
        m.put(k, (lama == null ? 0d : lama) + v);
    }

    /* ==================================================================
       DASHBOARD
       ================================================================== */

    @GetMapping({"/inv", "/inv/"})
    public String dashboard(@RequestParam(required = false) String periode,
                            Model model, Authentication auth, Principal p) {
        inv.dashboard(model, auth, p);               /* mengisi k, stock in/out hari ini, dst. */
        String per = periodeValid(periode);
        model.addAttribute("periode", per);
        model.addAttribute("periodeList", PERIODE);

        List<Map<String, Object>> warnings = hitungWarning();
        int segera = 0;
        for (Map<String, Object> w : warnings) if (Boolean.TRUE.equals(w.get("adaKdl"))) segera++;
        @SuppressWarnings("unchecked")
        Map<String, Object> k = (Map<String, Object>) model.asMap().get("k");
        if (k != null) k.put("segera", segera);       /* kini <= 4 bulan, bukan <= 90 hari */
        model.addAttribute("warnings", warnings);
        model.addAttribute("damage", hitungDamage(per));
        model.addAttribute("shrink", hitungShrink());
        model.addAttribute("nilai", hitungNilai());
        model.addAttribute("penerimaList", penerimaView());
        model.addAttribute("posisiList", POSISI);
        return "blims/inv-dashboard";
    }

    /* ---------------- WARNING ---------------- */

    Map<Long, BlimsMasterItem> tindakMap() {
        Map<Long, BlimsMasterItem> m = new HashMap<>();
        for (BlimsMasterItem t : svc.masters(M_TINDAK)) if (t.getParentId() != null) m.put(t.getParentId(), t);
        return m;
    }

    static Map<String, Object> progres(BlimsMasterItem t) {
        Map<String, Object> m = new LinkedHashMap<>();
        String st = t == null || nz(t.getC1()).isEmpty() ? "Waiting" : nz(t.getC1());
        m.put("status", st);
        m.put("kelas", "Submit PR Done".equals(st) ? "pr" : ("Submit PNK Done".equals(st) ? "pnk" : "wait"));
        m.put("pnk", t == null ? "" : nz(t.getC2()));
        m.put("pr", t == null ? "" : nz(t.getC3()));
        m.put("oleh", t == null ? "" : nz(t.getC4()));
        m.put("waktu", t == null ? "" : nz(t.getC5()));
        m.put("ket", t == null ? "" : nz(t.getDescription()));
        m.put("selesai", t != null && "Selesai".equals(nz(t.getC6())));
        return m;
    }

    /** bahan yang habis / di bawah minimum / kedaluwarsa dalam 4 bulan, paling mendesak di atas */
    List<Map<String, Object>> hitungWarning() {
        Map<Long, BlimsMasterItem> tindak = tindakMap();
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsMasterItem it : inv.items()) {
            Map<String, Object> r = inv.ringkas(it);
            Map<?, ?> tempo = (Map<?, ?>) r.get("tempo");
            Object sisaObj = tempo.get("sisa");
            long sisa = sisaObj instanceof Number ? ((Number) sisaObj).longValue() : Long.MAX_VALUE;
            boolean habis = Boolean.TRUE.equals(r.get("habis"));
            boolean min = !habis && Boolean.TRUE.equals(r.get("dibawahMin"));
            boolean kdl = sisaObj != null && sisa <= WARN_HARI;
            boolean lewat = sisaObj != null && sisa < 0;
            if (!habis && !min && !kdl) continue;

            List<Map<String, String>> kond = new ArrayList<>();
            Set<String> kunci = new HashSet<>();
            if (habis) { kond.add(chip("Habis", "habis")); kunci.add("HABIS"); }
            if (min) { kond.add(chip("Di bawah minimum", "min")); kunci.add("MIN"); }
            if (kdl) {
                kond.add(chip(lewat ? "Kedaluwarsa " + (-sisa) + " hari" : "Kedaluwarsa " + sisa + " hari lagi",
                        lewat ? "habis" : "kdl"));
                kunci.add("KDL");
            }
            StringBuilder teks = new StringBuilder();
            for (Map<String, String> c : kond) teks.append(teks.length() == 0 ? "" : " - ").append(c.get("teks"));

            Map<String, Object> w = new LinkedHashMap<>(r);
            w.put("kondisiList", kond);
            w.put("kondisi", teks.toString());
            w.put("kunci", kunci);
            w.put("adaKdl", kdl);
            w.put("kedaluwarsa", sisaObj == null ? "-" : nz(String.valueOf(tempo.get("tanggal"))));
            w.put("urut", habis ? 0 : (lewat ? 1 : (min ? 2 : 3)));
            BlimsMasterItem tt = tindak.get(it.getId());
            if (tt != null && "Selesai".equals(nz(tt.getC6()))) tt = null;   /* siklus lama sudah ditutup */
            w.put("tindak", progres(tt));
            out.add(w);
        }
        out.sort(Comparator.comparingInt((Map<String, Object> x) -> (Integer) x.get("urut")));
        return out;
    }

    private static Map<String, String> chip(String teks, String kelas) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("teks", teks);
        m.put("kelas", kelas);
        return m;
    }

    /* ---------------- Damage Rate ---------------- */

    private Map<String, Object> hitungDamage(String periode) {
        double ditangani = 0d, rusak = 0d;
        Map<String, Double> lok = new LinkedHashMap<>();
        Map<String, Double> sebab = new LinkedHashMap<>();
        for (String l : LOKASI_RUSAK) lok.put(l, 0d);
        for (BlimsMasterItem t : svc.masters(BlimsInvController.M_TRX)) {
            if (!dalamPeriode(t.getC2(), periode)) continue;
            String j = nz(t.getC1());
            double q = t.getNum1() == null ? 0d : Math.abs(t.getNum1());
            if ("Masuk".equalsIgnoreCase(j) || "Keluar".equalsIgnoreCase(j) || "Rusak".equalsIgnoreCase(j)) ditangani += q;
            if ("Rusak".equalsIgnoreCase(j)) {
                rusak += q;
                tambah(lok, nz(t.getC6()).isEmpty() ? "Tidak dicatat" : nz(t.getC6()), q);
                tambah(sebab, nz(t.getC7()).isEmpty() ? "Tidak dicatat" : nz(t.getC7()), q);
            }
        }
        if (lok.containsKey("Tidak dicatat") && lok.get("Tidak dicatat") == 0d) lok.remove("Tidak dicatat");
        double pct = ditangani > 0d ? rusak * 100d / ditangani : 0d;
        String[] st = statusTarget(pct, TARGET_DAMAGE, ditangani > 0d, true);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("ditangani", fmt(ditangani));
        m.put("rusak", fmt(rusak));
        m.put("pct", persen(pct));
        m.put("target", "≤ " + persen(TARGET_DAMAGE).replaceAll("0$", "") + "%");
        m.put("statusKelas", st[0]);
        m.put("statusTeks", st[1]);
        m.put("lokasi", urutkanHitungan(lok, rusak));
        List<Map<String, Object>> sb = urutkanHitungan(sebab, rusak);
        sb.sort(Comparator.comparingLong((Map<String, Object> x) -> -((Number) x.get("pct")).longValue()));
        m.put("sebab", sb);
        m.put("adaData", ditangani > 0d);
        return m;
    }

    /* ---------------- Shrinkage Rate ---------------- */

    private BlimsMasterItem opnameTerakhir() {
        BlimsMasterItem akhir = null;
        for (BlimsMasterItem s : svc.masters(M_OPNAME)) {
            if (akhir == null || s.getId() > akhir.getId()) akhir = s;
        }
        return akhir;
    }

    private Map<String, Object> hitungShrink() {
        Map<String, Object> m = new LinkedHashMap<>();
        BlimsMasterItem s = opnameTerakhir();
        m.put("ada", s != null);
        if (s == null) {
            m.put("statusKelas", "none");
            m.put("statusTeks", "Belum ada stock opname");
            m.put("target", "≤ " + persen(TARGET_SHRINK).replaceAll("0$", "") + "%");
            return m;
        }
        double sistem = s.getNum1() == null ? 0d : s.getNum1();
        double fisik = s.getNum2() == null ? 0d : s.getNum2();
        double selisih = Math.max(0d, sistem - fisik);
        double pct = sistem > 0d ? selisih * 100d / sistem : 0d;
        String[] st = statusTarget(pct, TARGET_SHRINK, sistem > 0d, false);
        Map<String, Double> sebab = new LinkedHashMap<>();
        for (BlimsMasterItem ln : svc.children(M_OPNAMELN, s.getId())) {
            double a = ln.getNum1() == null ? 0d : ln.getNum1();
            double b = ln.getNum2() == null ? 0d : ln.getNum2();
            if (a - b > 0d) tambah(sebab, nz(ln.getC3()).isEmpty() ? "Tidak dicatat" : nz(ln.getC3()), a - b);
        }
        m.put("kode", nz(s.getCode()));
        m.put("tanggal", nz(s.getC1()));
        m.put("petugas", nz(s.getC3()));
        m.put("sistem", fmt(sistem));
        m.put("fisik", fmt(fisik));
        m.put("selisih", fmt(selisih));
        m.put("pct", persen(pct));
        m.put("target", "≤ " + persen(TARGET_SHRINK).replaceAll("0$", "") + "%");
        m.put("statusKelas", st[0]);
        m.put("statusTeks", st[1]);
        m.put("sebab", urutkanHitungan(sebab, selisih));
        return m;
    }

    /* ---------------- Inventory Value ---------------- */

    private Map<String, Object> hitungNilai() {
        double total = 0d;
        int tanpaHarga = 0;
        Map<String, Double> perKat = new LinkedHashMap<>();
        List<Map<String, Object>> perItem = new ArrayList<>();
        for (BlimsMasterItem it : inv.items()) {
            double nilai = 0d;
            for (BlimsMasterItem b : inv.batches(it.getId())) {
                if (BlimsInvController.unitHabis(b)) continue;
                double sisa = inv.sisaBatch(b);
                if (sisa <= 0d) continue;
                Double h = BlimsInvController.angka(b.getC9());
                if (h == null || h <= 0d) { tanpaHarga++; continue; }
                nilai += sisa * h;
            }
            if (nilai <= 0d) continue;
            total += nilai;
            tambah(perKat, nz(it.getC1()).isEmpty() ? "Tanpa kategori" : nz(it.getC1()), nilai);
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("kode", nz(it.getCode()));
            r.put("nama", nz(it.getName()));
            r.put("nilai", nilai);
            perItem.add(r);
        }
        final double jumlah = total;
        List<Map.Entry<String, Double>> kat = new ArrayList<>(perKat.entrySet());
        kat.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        List<Map<String, Object>> katOut = new ArrayList<>();
        for (Map.Entry<String, Double> e : kat) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("nama", e.getKey());
            r.put("nilai", rupiah(e.getValue()));
            double pc = jumlah > 0d ? e.getValue() * 100d / jumlah : 0d;
            r.put("pct", String.format(Locale.US, "%.1f", pc));
            r.put("lebar", Math.max(2, (int) Math.round(pc)));
            katOut.add(r);
        }
        perItem.sort((a, b) -> Double.compare((Double) b.get("nilai"), (Double) a.get("nilai")));
        List<Map<String, Object>> top = new ArrayList<>();
        for (int i = 0; i < perItem.size() && i < 5; i++) {
            Map<String, Object> r = new LinkedHashMap<>(perItem.get(i));
            r.put("nilaiTeks", rupiah((Double) r.get("nilai")));
            top.add(r);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", rupiah(total));
        m.put("totalNum", total);
        m.put("usd", kursUsd > 0d && total > 0d
                ? "≈ US$ " + NumberFormat.getInstance(Locale.US).format(Math.round(total / kursUsd)) : "");
        m.put("kategori", katOut);
        m.put("top", top);
        m.put("tanpaHarga", tanpaHarga);
        return m;
    }

    /* ==================================================================
       penerima surel & pengiriman WARNING
       ================================================================== */

    private Map<String, BlimsMasterItem> penerimaMap() {
        Map<String, BlimsMasterItem> m = new LinkedHashMap<>();
        for (BlimsMasterItem p : svc.masters(M_PENERIMA)) m.put(nz(p.getCode()), p);
        return m;
    }

    private List<Map<String, String>> penerimaView() {
        Map<String, BlimsMasterItem> pm = penerimaMap();
        List<Map<String, String>> out = new ArrayList<>();
        for (String[] ps : POSISI) {
            BlimsMasterItem p = pm.get(ps[0]);
            Map<String, String> r = new LinkedHashMap<>();
            r.put("kode", ps[0]);
            r.put("label", ps[1]);
            r.put("nama", p == null ? "" : nz(p.getName()));
            r.put("uid", p == null ? "" : nz(p.getC2()));
            r.put("email", p == null ? "" : nz(p.getC3()));
            out.add(r);
        }
        return out;
    }

    /** data penerima untuk dikirimi; alamat surel diambil ulang dari LDAP bila bisa */
    private Map<String, String> penerimaKirim(BlimsMasterItem p) {
        Map<String, String> r = new LinkedHashMap<>();
        r.put("nama", nz(p.getName()));
        r.put("email", nz(p.getC3()));
        if (direktori != null && !nz(p.getC2()).isEmpty()) {
            try {
                Map<String, String> org = direktori.cariUid(nz(p.getC2()));
                if (org != null && !nz(org.get("email")).isEmpty()) r.put("email", org.get("email"));
            } catch (RuntimeException ignored) { /* pakai alamat tersimpan */ }
        }
        return r;
    }

    @PostMapping({"/inv/penerima/save"})
    public String penerimaSave(@RequestParam Map<String, String> form, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv";
        if (!inv.canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        Map<String, BlimsMasterItem> ada = penerimaMap();
        List<String> ringkas = new ArrayList<>();
        for (String[] ps : POSISI) {
            String uid = nz(form.get("uid_" + ps[0]));
            BlimsMasterItem lama = ada.get(ps[0]);
            if (uid.isEmpty()) {
                if (lama != null) svc.deleteMaster(lama.getId());
                continue;
            }
            if (lama != null && uid.equals(nz(lama.getC2()))) { ringkas.add(ps[1] + ": " + nz(lama.getName())); continue; }
            Map<String, String> org = direktori == null ? null : direktori.cariUid(uid);
            if (org == null) {
                ra.addFlashAttribute("err", "Pegawai '" + uid + "' untuk posisi " + ps[1]
                        + " tidak ditemukan di LDAP (atau LDAP tidak terjangkau). Pilih dari hasil pencarian.");
                return back;
            }
            BlimsMasterItem r = lama != null ? lama : BlimsMasterItem.builder().module(M_PENERIMA)
                    .code(ps[0]).status("Active").build();
            r.setName(potong(nz(org.get("nama")), 200));
            r.setC1(ps[1]);
            r.setC2(nz(org.get("uid")));
            r.setC3(nz(org.get("email")));
            r.setC4(nz(org.get("nik")));
            svc.save(r);
            ringkas.add(ps[1] + ": " + nz(org.get("nama")));
        }
        ra.addFlashAttribute("msg", ringkas.isEmpty() ? "Penerima surel dikosongkan."
                : "Penerima surel tersimpan. " + String.join(" - ", ringkas));
        return back;
    }

    @PostMapping({"/inv/warning/cek"})
    public String warningCek(Authentication auth, RedirectAttributes ra) {
        if (!inv.canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/inv"; }
        String hasil = cekWarningDanKirim("manual");
        ra.addFlashAttribute("msg", hasil.isEmpty() ? "Tidak ada peringatan baru untuk dikirim." : hasil);
        return "redirect:/inv";
    }

    /**
     * Mengirim surel untuk kondisi WARNING yang BARU muncul. Kondisi yang sudah
     * pernah dikirim dicatat di INV_WARNSENT dan tidak diulang; begitu kondisinya
     * pulih catatannya dihapus, jadi bila muncul lagi dikirim lagi. Progres
     * PNK/PR bahan yang sudah tidak bermasalah ikut direset.
     *
     * @return ringkasan; kosong bila tidak ada yang dikirim
     */
    public synchronized String cekWarningDanKirim(String sumber) {
        List<Map<String, Object>> warnings = hitungWarning();
        Set<String> sekarang = new HashSet<>();
        Set<Long> itemBermasalah = new HashSet<>();
        for (Map<String, Object> w : warnings) {
            Long id = (Long) w.get("id");
            itemBermasalah.add(id);
            @SuppressWarnings("unchecked") Set<String> kunci = (Set<String>) w.get("kunci");
            for (String k : kunci) sekarang.add(id + "|" + k);
        }
        Set<String> terkirim = new HashSet<>();
        for (BlimsMasterItem s : svc.masters(M_WARNSENT)) {
            if (sekarang.contains(nz(s.getCode()))) terkirim.add(nz(s.getCode()));
            else svc.deleteMaster(s.getId());                     /* kondisi sudah pulih */
        }
        /* tracking-item-01okt: riwayat PNK/PR TIDAK dihapus (dipakai halaman Tracking Item). Bahan yang stoknya
           pulih -> siklus ditandai Selesai; bila muncul lagi di WARNING -> siklus baru dimulai dari Waiting. */
        String hariIni = LocalDate.now().format(ISO);
        for (BlimsMasterItem t : svc.masters(M_TINDAK)) {
            if (t.getParentId() == null) continue;
            boolean masalah = itemBermasalah.contains(t.getParentId());
            boolean tutup = "Selesai".equals(nz(t.getC6()));
            if (!masalah && !tutup) {
                t.setC6("Selesai");
                t.setC7(hariIni);
                svc.save(t);
                catatLog(t, "Siklus selesai (stok pulih)", "sistem");
            } else if (masalah && tutup) {
                t.setC1("Waiting"); t.setC2(""); t.setC3(""); t.setC4(""); t.setC6(""); t.setC7("");
                t.setC5(LocalDateTime.now().format(STAMP));
                svc.save(t);
                catatLog(t, "Siklus baru (stok bermasalah lagi)", "sistem");
            }
        }

        List<Map<String, Object>> baru = new ArrayList<>();
        List<String> kunciBaru = new ArrayList<>();
        for (Map<String, Object> w : warnings) {
            Long id = (Long) w.get("id");
            @SuppressWarnings("unchecked") Set<String> kunci = (Set<String>) w.get("kunci");
            boolean adaBaru = false;
            for (String k : kunci) {
                if (!terkirim.contains(id + "|" + k)) { adaBaru = true; kunciBaru.add(id + "|" + k); }
            }
            if (adaBaru) baru.add(w);
        }
        if (baru.isEmpty()) return "";

        Map<String, BlimsMasterItem> pm = penerimaMap();
        if (pm.isEmpty()) {
            return baru.size() + " peringatan baru, tetapi penerima surel belum diatur (Dashboard > Atur Penerima Surel).";
        }
        List<String> status = new ArrayList<>();
        boolean adaTerkirim = false;
        for (String[] ps : POSISI) {
            BlimsMasterItem p = pm.get(ps[0]);
            if (p == null) continue;
            String st = mail.kirimWarning(ps[1], penerimaKirim(p), baru);
            status.add(ps[1] + ": " + st);
            if (st.startsWith("TERKIRIM")) adaTerkirim = true;
        }
        if (adaTerkirim) {
            String tgl = LocalDate.now().format(ISO);
            for (String k : kunciBaru) {
                svc.save(BlimsMasterItem.builder().module(M_WARNSENT).code(k).c1(tgl).c2(nz(sumber))
                        .status("Active").build());
            }
        }
        return "Surel WARNING (" + baru.size() + " bahan): " + String.join(" - ", status);
    }

    /* ==================================================================
       STOK MINIMUM & KEDALUWARSA + tindak lanjut PNK / PR
       ================================================================== */

    @GetMapping({"/inv/low-stock"})
    public String lowStock(Model model, Authentication auth) {
        inv.shell(model, auth, "lowstock");
        List<Map<String, Object>> rows = hitungWarning();
        int habis = 0, min = 0, kdl = 0;
        for (Map<String, Object> w : rows) {
            @SuppressWarnings("unchecked") Set<String> k = (Set<String>) w.get("kunci");
            if (k.contains("HABIS")) habis++;
            if (k.contains("MIN")) min++;
            if (k.contains("KDL")) kdl++;
        }
        model.addAttribute("rows", rows);
        model.addAttribute("nHabis", habis);
        model.addAttribute("nMin", min);
        model.addAttribute("nKdl", kdl);
        model.addAttribute("warnHari", WARN_HARI);
        return "blims/inv-low-stock";
    }

    @GetMapping({"/inv/low-stock/{itemId}"})
    public String lowStockDetail(@PathVariable Long itemId, Model model, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem it = svc.master(itemId);
        if (it == null || !BlimsInvController.M_ITEM.equals(it.getModule())) return "redirect:/inv/low-stock";
        inv.shell(model, auth, "lowstock");
        Map<String, Object> r = inv.ringkas(it);
        BlimsMasterItem t = tindakMap().get(itemId);
        Map<String, Object> pr = progres(t);
        List<Map<String, Object>> log = new ArrayList<>();
        if (t != null) {
            List<BlimsMasterItem> l = new ArrayList<>(svc.children(M_TINDAKLOG, t.getId()));
            l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getId()).reversed());
            for (BlimsMasterItem x : l) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("status", nz(x.getName()));
                m.put("pnk", nz(x.getC1()));
                m.put("pr", nz(x.getC2()));
                m.put("oleh", nz(x.getC3()));
                m.put("waktu", nz(x.getC4()));
                m.put("user", nz(x.getC5()));
                m.put("ket", nz(x.getDescription()));
                log.add(m);
            }
        }
        Map<String, Object> w = null;
        for (Map<String, Object> x : hitungWarning()) if (itemId.equals(x.get("id"))) { w = x; break; }
        model.addAttribute("it", r);
        model.addAttribute("w", w);
        model.addAttribute("pr", pr);
        model.addAttribute("log", log);
        model.addAttribute("statusList", STATUS_TINDAK);
        model.addAttribute("pengajuList", PENGAJU);
        return "blims/inv-low-stock-detail";
    }

    @PostMapping({"/inv/low-stock/{itemId}/save"})
    public String lowStockSave(@PathVariable Long itemId,
                               @RequestParam String status,
                               @RequestParam(required = false) String pnk,
                               @RequestParam(required = false) String pr,
                               @RequestParam(required = false) String oleh,
                               @RequestParam(required = false) String ket,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/low-stock/" + itemId;
        if (!inv.canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        BlimsMasterItem it = svc.master(itemId);
        if (it == null || !BlimsInvController.M_ITEM.equals(it.getModule())) return "redirect:/inv/low-stock";
        if (!STATUS_TINDAK.contains(nz(status))) { ra.addFlashAttribute("err", "Status progres tidak dikenal."); return back; }
        boolean pnkDone = "Submit PNK Done".equals(status) || "Submit PR Done".equals(status);
        boolean prDone = "Submit PR Done".equals(status);
        if (!"Waiting".equals(status) && !PENGAJU.contains(nz(oleh))) {
            ra.addFlashAttribute("err", "Pilih siapa yang melakukan submit (Chemist / Daily Analyst).");
            return back;
        }
        if (pnkDone && nz(pnk).isEmpty()) { ra.addFlashAttribute("err", "Nomor PNK wajib diisi bila PNK sudah disubmit."); return back; }
        if (prDone && nz(pr).isEmpty()) { ra.addFlashAttribute("err", "Nomor PR wajib diisi bila PR sudah disubmit."); return back; }
        String user = p != null ? p.getName() : "";
        String waktu = LocalDateTime.now().format(STAMP);
        BlimsMasterItem t = tindakMap().get(itemId);
        if (t == null) {
            t = BlimsMasterItem.builder().module(M_TINDAK).parentId(itemId).code(nz(it.getCode()))
                    .status("Active").build();
        }
        t.setC6("");                       /* siklus aktif lagi bila sebelumnya ditutup */
        t.setC7("");
        t.setC1(status);
        t.setC2(pnkDone ? potong(nz(pnk), 120) : "");
        t.setC3(prDone ? potong(nz(pr), 120) : "");
        t.setC4("Waiting".equals(status) ? "" : nz(oleh));
        t.setC5(waktu);
        t.setDescription(potong(nz(ket), 1000));
        t = svc.save(t);
        svc.save(BlimsMasterItem.builder().module(M_TINDAKLOG).parentId(t.getId()).name(status)
                .c1(nz(t.getC2())).c2(nz(t.getC3())).c3(nz(t.getC4())).c4(waktu).c5(user)
                .description(potong(nz(ket), 1000)).status("Active").build());
        ra.addFlashAttribute("msg", "Progres " + nz(it.getCode()) + " diperbarui: " + status
                + (prDone ? " (PR " + nz(pr) + ")" : (pnkDone ? " (PNK " + nz(pnk) + ")" : "")) + ".");
        return back;
    }

    private void catatLog(BlimsMasterItem t, String status, String user) {
        svc.save(BlimsMasterItem.builder().module(M_TINDAKLOG).parentId(t.getId()).name(status)
                .c1(nz(t.getC2())).c2(nz(t.getC3())).c3(nz(t.getC4()))
                .c4(LocalDateTime.now().format(STAMP)).c5(user).status("Active").build());
    }

    /* ==================================================================
       pemotongan stok (barang rusak, selisih opname)
       ================================================================== */

    /** total sisa batch yang masih aktif */
    private double tersedia(List<BlimsMasterItem> lots) {
        double s = 0d;
        for (BlimsMasterItem b : lots) {
            if (BlimsInvController.unitHabis(b)) continue;
            double sisa = inv.sisaBatch(b);
            if (sisa > 0d) s += sisa;
        }
        return s;
    }

    /**
     * Mengurangi stok sebesar {@code jumlah} dari batch (FEFO): tiap pemotongan
     * menjadi satu transaksi pada batchnya; batch yang kosong ditandai Habis dan
     * chip-nya dilepas supaya bisa dipakai ulang.
     *
     * @param jenis  "Rusak" atau "Penyesuaian" (jumlah dicatat negatif)
     * @param c6     lokasi kerusakan / penanda opname
     * @param c7     penyebab
     */
    private double potongStok(BlimsMasterItem it, List<BlimsMasterItem> lots, double jumlah, String jenis,
                              String oleh, String tanggal, String c6, String c7, String keperluan, String ket) {
        double sisaPotong = jumlah;
        boolean negatif = "Penyesuaian".equals(jenis);
        for (BlimsMasterItem b : lots) {
            if (sisaPotong <= 0d) break;
            if (BlimsInvController.unitHabis(b)) continue;
            double sisa = inv.sisaBatch(b);
            if (sisa <= 0d) continue;
            double ambil = Math.min(sisa, sisaPotong);
            svc.save(BlimsMasterItem.builder()
                    .module(BlimsInvController.M_TRX).parentId(it.getId())
                    .c1(jenis).c2(tanggal).c3(String.valueOf(b.getId()))
                    .c4(nz(oleh)).c5(nz(keperluan)).c6(nz(c6)).c7(nz(c7))
                    .num1(negatif ? -ambil : ambil)
                    .description(potong((nz(ket) + (nz(b.getC7()).isEmpty() ? "" : " [EPC " + nz(b.getC7()) + "]")).trim(), 900))
                    .status("Active").build());
            sisaPotong -= ambil;
            if (sisa - ambil <= 0d) {
                b.setStatus("Habis");
                svc.save(b);
                if (!nz(b.getC7()).isEmpty()) {
                    try { rfidSvc.lepasTagUnit(b.getC7(), oleh); } catch (RuntimeException ignored) { /* chip sudah lepas */ }
                }
            }
        }
        return jumlah - Math.max(0d, sisaPotong);
    }

    /* ==================================================================
       BARANG RUSAK
       ================================================================== */

    @GetMapping({"/inv/rusak"})
    public String rusakView(@RequestParam(required = false) String kode, Model model, Authentication auth) {
        inv.shell(model, auth, "rusak");
        model.addAttribute("kodePrefill", nz(kode));
        model.addAttribute("itemList", inv.items());
        model.addAttribute("lokasiList", LOKASI_RUSAK);
        model.addAttribute("sebabList", SEBAB_RUSAK);
        model.addAttribute("hariIni", LocalDate.now().format(ISO));
        List<Map<String, Object>> rows = new ArrayList<>();
        List<BlimsMasterItem> semua = new ArrayList<>(svc.masters(BlimsInvController.M_TRX));
        semua.sort(Comparator.comparing((BlimsMasterItem x) -> x.getId()).reversed());
        for (BlimsMasterItem t : semua) {
            if (!"Rusak".equalsIgnoreCase(nz(t.getC1()))) continue;
            if (rows.size() >= 30) break;
            Map<String, Object> r = new LinkedHashMap<>();
            BlimsMasterItem it = t.getParentId() == null ? null : svc.master(t.getParentId());
            r.put("kode", it == null ? "-" : nz(it.getCode()));
            r.put("nama", it == null ? "(bahan terhapus)" : nz(it.getName()));
            r.put("itemId", t.getParentId());
            r.put("tanggal", nz(t.getC2()));
            r.put("jumlah", fmt(t.getNum1() == null ? 0d : Math.abs(t.getNum1())));
            r.put("lokasi", nz(t.getC6()));
            r.put("sebab", nz(t.getC7()));
            r.put("oleh", nz(t.getC4()));
            r.put("ket", nz(t.getDescription()));
            rows.add(r);
        }
        model.addAttribute("rows", rows);
        return "blims/inv-rusak";
    }

    @PostMapping({"/inv/rusak/save"})
    public String rusakSave(@RequestParam(required = false) String kode,
                            @RequestParam(required = false) String epc,
                            @RequestParam(required = false) String jumlah,
                            @RequestParam(required = false) String lokasi,
                            @RequestParam(required = false) String sebab,
                            @RequestParam(required = false) String tanggal,
                            @RequestParam(required = false) String ket,
                            Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/rusak";
        if (!inv.canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        if (!LOKASI_RUSAK.contains(nz(lokasi))) { ra.addFlashAttribute("err", "Pilih lokasi kerusakan."); return back; }
        if (!SEBAB_RUSAK.contains(nz(sebab))) { ra.addFlashAttribute("err", "Pilih penyebab kerusakan."); return back; }
        String tgl = nz(tanggal).isEmpty() ? LocalDate.now().format(ISO) : nz(tanggal);
        if (BlimsInvController.tgl(tgl) == null) { ra.addFlashAttribute("err", "Format tanggal tidak dikenali."); return back; }
        String oleh = p != null ? p.getName() : "";

        BlimsMasterItem it;
        List<BlimsMasterItem> lots;
        double jml;
        if (!nz(epc).isEmpty()) {
            BlimsMasterItem u = inv.unitByEpc(epc.trim().toUpperCase(Locale.ROOT));
            if (u == null || BlimsInvController.unitHabis(u)) {
                ra.addFlashAttribute("err", "Chip " + epc.trim() + " tidak ditemukan sebagai unit aktif.");
                return back;
            }
            it = svc.master(u.getParentId());
            lots = new ArrayList<>();
            lots.add(u);
            jml = Math.min(1d, inv.sisaBatch(u));
            if (jml <= 0d) {
                ra.addFlashAttribute("err", "Unit itu sedang tidak di rak (berstatus Keluar). Kembalikan dulu lewat menu Return.");
                return back;
            }
        } else {
            it = inv.cariByKode(kode);
            if (it == null) { ra.addFlashAttribute("err", "Bahan dengan kode \"" + nz(kode) + "\" tidak ditemukan."); return back; }
            Double j = BlimsInvController.angka(jumlah);
            if (j == null || j <= 0d) { ra.addFlashAttribute("err", "Jumlah rusak harus lebih dari 0."); return back; }
            jml = j;
            lots = inv.batches(it.getId());
            double ada = tersedia(lots);
            if (jml > ada) {
                ra.addFlashAttribute("err", "Jumlah rusak (" + fmt(jml) + ") melebihi stok di rak yang tercatat ("
                        + fmt(ada) + " " + nz(it.getC2()) + ").");
                return back;
            }
        }
        double terpotong = potongStok(it, lots, jml, "Rusak", oleh, tgl, lokasi, sebab,
                "Barang rusak - " + lokasi, ket);
        ra.addFlashAttribute("msg", fmt(terpotong) + " " + nz(it.getC2()) + " " + nz(it.getCode())
                + " dicatat rusak (" + lokasi + ", " + sebab + "). Stok sekarang "
                + fmt(inv.stok(it.getId())) + " " + nz(it.getC2()) + ".");
        cekWarningDanKirim("rusak");
        return back;
    }

    /* ==================================================================
       STOCK OPNAME
       ================================================================== */

    @GetMapping({"/inv/opname"})
    public String opnameView(Model model, Authentication auth) {
        inv.shell(model, auth, "opname");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem it : inv.items()) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", it.getId());
            r.put("kode", nz(it.getCode()));
            r.put("nama", nz(it.getName()));
            r.put("kategori", nz(it.getC1()));
            r.put("satuan", nz(it.getC2()));
            r.put("sistem", fmt(inv.stok(it.getId())));
            rows.add(r);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("sebabList", SEBAB_OPNAME);
        List<BlimsMasterItem> sesi = new ArrayList<>(svc.masters(M_OPNAME));
        sesi.sort(Comparator.comparing((BlimsMasterItem x) -> x.getId()).reversed());
        List<Map<String, Object>> riwayat = new ArrayList<>();
        for (BlimsMasterItem s : sesi) {
            if (riwayat.size() >= 15) break;
            double a = s.getNum1() == null ? 0d : s.getNum1();
            double b = s.getNum2() == null ? 0d : s.getNum2();
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("kode", nz(s.getCode()));
            r.put("tanggal", nz(s.getC1()) + " " + nz(s.getC2()));
            r.put("petugas", nz(s.getC3()));
            r.put("sistem", fmt(a));
            r.put("fisik", fmt(b));
            r.put("selisih", fmt(Math.max(0d, a - b)));
            r.put("pct", persen(a > 0d ? Math.max(0d, a - b) * 100d / a : 0d));
            r.put("ket", nz(s.getDescription()));
            riwayat.add(r);
        }
        model.addAttribute("riwayat", riwayat);
        return "blims/inv-opname";
    }

    @PostMapping({"/inv/opname/save"})
    public String opnameSave(@RequestParam(required = false) List<Long> itemId,
                             @RequestParam(required = false) List<String> fisik,
                             @RequestParam(required = false) List<String> sebab,
                             @RequestParam(required = false) String catatan,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/opname";
        if (!inv.canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        if (itemId == null || fisik == null || itemId.size() != fisik.size()) {
            ra.addFlashAttribute("err", "Data opname tidak lengkap.");
            return back;
        }
        String oleh = p != null ? p.getName() : "";
        /* validasi semuanya dulu: tidak ada yang tersimpan setengah-setengah */
        List<Object[]> hitung = new ArrayList<>();   /* {item, sistem, fisik, sebab} */
        for (int i = 0; i < itemId.size(); i++) {
            String f = nz(fisik.get(i));
            if (f.isEmpty()) continue;                       /* tidak dihitung kali ini */
            Double fis = BlimsInvController.angka(f);
            if (fis == null || fis < 0d) {
                ra.addFlashAttribute("err", "Stok fisik harus berupa angka tidak negatif (baris " + (i + 1) + ").");
                return back;
            }
            BlimsMasterItem it = svc.master(itemId.get(i));
            if (it == null || !BlimsInvController.M_ITEM.equals(it.getModule())) continue;
            String sb = sebab != null && i < sebab.size() ? nz(sebab.get(i)) : "";
            hitung.add(new Object[]{it, inv.stok(it.getId()), fis, sb});
        }
        if (hitung.isEmpty()) {
            ra.addFlashAttribute("err", "Isi stok fisik minimal satu bahan.");
            return back;
        }
        LocalDateTime now = LocalDateTime.now();
        String tgl = now.format(ISO);
        String kode = "OPN-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmm"));
        double totSistem = 0d, totFisik = 0d;
        for (Object[] h : hitung) { totSistem += (Double) h[1]; totFisik += (Double) h[2]; }
        BlimsMasterItem sesi = svc.save(BlimsMasterItem.builder().module(M_OPNAME).code(kode)
                .c1(tgl).c2(now.format(DateTimeFormatter.ofPattern("HH:mm"))).c3(oleh)
                .num1(totSistem).num2(totFisik).description(potong(nz(catatan), 900)).status("Selesai").build());
        int disesuaikan = 0;
        for (Object[] h : hitung) {
            BlimsMasterItem it = (BlimsMasterItem) h[0];
            double sistem = (Double) h[1], fis = (Double) h[2];
            String sb = (String) h[3];
            svc.save(BlimsMasterItem.builder().module(M_OPNAMELN).parentId(sesi.getId()).code(nz(it.getCode()))
                    .name(potong(nz(it.getName()), 200)).c1(String.valueOf(it.getId())).c2(nz(it.getC2())).c3(sb)
                    .num1(sistem).num2(fis).status("Active").build());
            double selisih = sistem - fis;                   /* > 0: hilang / tidak tercatat */
            if (Math.abs(selisih) < 0.0000001d) continue;
            disesuaikan++;
            if (selisih > 0d) {
                potongStok(it, inv.batches(it.getId()), selisih, "Penyesuaian", oleh, tgl,
                        "OPNAME", sb, "Stock Opname " + kode, "Selisih opname (stok fisik lebih sedikit)");
            } else {
                /* stok fisik lebih banyak: tambahkan ke batch terbaru (atau tanpa batch) */
                List<BlimsMasterItem> bs = inv.batches(it.getId());
                BlimsMasterItem tujuan = null;
                for (BlimsMasterItem b : bs) if (!BlimsInvController.unitHabis(b)) tujuan = b;
                svc.save(BlimsMasterItem.builder().module(BlimsInvController.M_TRX).parentId(it.getId())
                        .c1("Penyesuaian").c2(tgl).c3(tujuan == null ? "" : String.valueOf(tujuan.getId()))
                        .c4(oleh).c5("Stock Opname " + kode).c6("OPNAME").c7(sb)
                        .num1(-selisih).description("Selisih opname (stok fisik lebih banyak)")
                        .status("Active").build());
            }
        }
        double pct = totSistem > 0d ? Math.max(0d, totSistem - totFisik) * 100d / totSistem : 0d;
        ra.addFlashAttribute("msg", "Opname " + kode + " tersimpan: " + hitung.size() + " bahan dihitung, "
                + disesuaikan + " disesuaikan. Shrinkage " + persen(pct) + "% (target ≤ "
                + persen(TARGET_SHRINK) + "%).");
        cekWarningDanKirim("opname");
        return back;
    }

    /* ==================================================================
       RETURN
       ================================================================== */

    @GetMapping({"/inv/return"})
    public String returnView(Model model, Authentication auth) {
        inv.shell(model, auth, "return");
        model.addAttribute("alasanList", ALASAN_RETURN);
        List<BlimsMasterItem> semua = new ArrayList<>(svc.masters(M_RETURN));
        semua.sort(Comparator.comparing((BlimsMasterItem x) -> x.getId()).reversed());
        List<Map<String, Object>> riwayat = new ArrayList<>();
        for (BlimsMasterItem r : semua) {
            if (riwayat.size() >= 15) break;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nomor", nz(r.getCode()));
            m.put("waktu", nz(r.getC1()) + " " + nz(r.getC2()));
            m.put("nik", nz(r.getC3()));
            m.put("pekerja", nz(r.getName()));
            m.put("alasan", nz(r.getC5()));
            m.put("jumlah", fmt(r.getNum1() == null ? 0d : r.getNum1()));
            m.put("surel", nz(r.getC7()));
            riwayat.add(m);
        }
        model.addAttribute("riwayat", riwayat);
        return "blims/inv-return";
    }

    /** nama pekerja dari nomor pekerja: data Manpower dulu, lalu LDAP (badgeUser) */
    @GetMapping({"/inv/return/pekerja"})
    @ResponseBody
    public Map<String, Object> pekerja(@RequestParam String no) {
        Map<String, Object> r = new LinkedHashMap<>();
        String n = nz(no);
        r.put("no", n);
        r.put("ok", false);
        if (n.isEmpty()) return r;
        for (BlimsMasterItem pr : svc.masters("MPS_PERSON")) {
            if (n.equalsIgnoreCase(nz(pr.getCode()))) {
                r.put("ok", true);
                r.put("nama", nz(pr.getName()));
                r.put("posisi", nz(pr.getC1()));
                r.put("sumber", "Manpower");
                return r;
            }
        }
        if (direktori != null && n.length() >= 2) {
            try {
                for (Map<String, String> o : direktori.cari(n, 10)) {
                    if (n.equalsIgnoreCase(nz(o.get("nik")))) {
                        r.put("ok", true);
                        r.put("nama", nz(o.get("nama")));
                        r.put("posisi", "");
                        r.put("sumber", "LDAP");
                        return r;
                    }
                }
            } catch (RuntimeException ignored) { /* LDAP tidak terjangkau */ }
        }
        /* pegawai-hcm-12okt: LDAP hanya memuat badge sebagian pegawai -> data HCM */
        Map<String, String> hcm = dwh == null ? null : dwh.pegawai(n);
        if (hcm != null) {
            r.put("ok", true);
            r.put("nama", nz(hcm.get("nama")));
            r.put("posisi", nz(hcm.get("jabatan")));
            r.put("sumber", "HCM");
        }
        return r;
    }

    @PostMapping({"/inv/return/proses"})
    public String returnProses(@RequestParam(required = false) String nomor,
                               @RequestParam(required = false) String nama,
                               @RequestParam(required = false) String epcs,
                               @RequestParam(required = false) String alasan,
                               @RequestParam(required = false) String items,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/return";
        if (!inv.canWrite(auth)) { ra.addFlashAttribute("err", "Akun ini tidak memiliki izin mencatat stok."); return back; }
        if (nz(nomor).isEmpty()) { ra.addFlashAttribute("err", "Nomor pekerja wajib diisi."); return back; }
        if (!ALASAN_RETURN.contains(nz(alasan))) { ra.addFlashAttribute("err", "Pilih alasan Return."); return back; }
        List<String> daftar = new ArrayList<>();
        for (String e : inv.daftarEpc(epcs)) if (!daftar.contains(e)) daftar.add(e);
        List<String> tolak = new ArrayList<>();
        List<Object[]> bahan = barisBahan(items, tolak);
        if (daftar.isEmpty() && bahan.isEmpty() && tolak.isEmpty()) {
            ra.addFlashAttribute("err", "Belum ada barang yang dipindai.");
            return back;
        }

        String akun = p != null ? p.getName() : "";
        String pekerja = nz(nama).isEmpty() ? nz(nomor) : nz(nama);
        String pembawa = pekerja + " (" + nz(nomor) + ")";
        String tgl = LocalDate.now().format(ISO);
        List<String> ok = new ArrayList<>(), nama2 = new ArrayList<>();
        /* tanpa chip: kode bahan + jumlah yang sedang keluar */
        for (Object[] b : bahan) {
            BlimsMasterItem it = (BlimsMasterItem) b[0];
            double qty = (Double) b[1];
            double keluar = inv.sedangKeluar(it.getId());
            if (qty > keluar) {
                tolak.add(nz(it.getCode()) + " (di-return " + fmt(qty) + ", yang sedang diambil " + fmt(keluar) + ")");
                continue;
            }
            String ket = "Return oleh " + pembawa + " - " + alasan;
            boolean ubahStok = !("Finish".equals(alasan) || "Item Expired".equals(alasan));
            kembalikanFefo(it, qty, akun, ket, ubahStok, "Item is broken/damaged".equals(alasan));
            ok.add(nz(it.getCode()) + " x" + fmt(qty));
            nama2.add(nz(it.getCode()) + " - " + nz(it.getName()) + " (" + fmt(qty) + " " + nz(it.getC2()) + ")");
        }
        for (String e : daftar) {
            BlimsMasterItem u = inv.unitByEpc(e);
            if (u == null) { tolak.add(e + " (chip tidak terdaftar)"); continue; }
            String st = inv.statusUnit(u);
            if (!"Keluar".equals(st)) { tolak.add(e + " (status " + st + ", bukan barang yang sedang diambil)"); continue; }
            BlimsMasterItem it = svc.master(u.getParentId());
            String label = it == null ? e : nz(it.getCode()) + " - " + nz(it.getName());
            String ket = "Return oleh " + pembawa + " - " + alasan;
            switch (alasan) {
                case "Finish":
                    /* barang habis dipakai: stok sudah berkurang saat diambil; unit ditutup */
                    inv.trxUnit(u, "Penyesuaian", 0d, akun, "Return: Finish", ket);
                    tutupUnit(u, akun);
                    break;
                case "Item Expired":
                    inv.trxUnit(u, "Pembuangan", 0d, akun, "Return: Item Expired", ket);
                    tutupUnit(u, akun);
                    break;
                case "Item is broken/damaged":
                    /* diterima kembali lalu dicatat rusak, supaya terhitung di Damage Rate */
                    inv.trxUnit(u, "Penyesuaian", 1d, akun, "Return: diterima kembali", ket);
                    svc.save(BlimsMasterItem.builder().module(BlimsInvController.M_TRX).parentId(u.getParentId())
                            .c1("Rusak").c2(tgl).c3(String.valueOf(u.getId())).c4(akun)
                            .c5("Return: Item is broken/damaged").c6("Receiving").c7("Lainnya").num1(1d)
                            .description(potong(ket + " [EPC " + nz(u.getC7()) + "]", 900)).status("Active").build());
                    tutupUnit(u, akun);
                    break;
                default:   /* Incorrect item, Missing items/parts, Change of mind: kembali ke rak */
                    inv.trxUnit(u, "Penyesuaian", 1d, akun, "Return: kembali ke rak", ket);
                    break;
            }
            ok.add(e);
            nama2.add(label);
        }
        LocalDateTime now = LocalDateTime.now();
        String nomorReturn = "RT-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        List<String> statusSurel = new ArrayList<>();
        if (!ok.isEmpty()) {
            Map<String, Object> ret = new LinkedHashMap<>();
            ret.put("nomor", nomorReturn);
            ret.put("pekerja", pekerja);
            ret.put("nik", nz(nomor));
            ret.put("alasan", alasan);
            ret.put("waktu", now.format(STAMP));
            ret.put("jumlah", ok.size() + " barang");
            ret.put("daftar", nama2);
            Map<String, BlimsMasterItem> pm = penerimaMap();
            for (String kodePosisi : POSISI_RETURN) {
                BlimsMasterItem pen = pm.get(kodePosisi);
                String label = kodePosisi.equals("CHEMIST") ? "Chemist" : "Analyst Daily";
                if (pen == null) { statusSurel.add(label + ": penerima belum diatur"); continue; }
                statusSurel.add(label + ": " + mail.kirimReturn(label, penerimaKirim(pen), ret));
            }
        }
        svc.save(BlimsMasterItem.builder().module(M_RETURN).status("Selesai").code(nomorReturn)
                .name(potong(pekerja, 200)).c1(now.format(ISO)).c2(now.format(DateTimeFormatter.ofPattern("HH:mm:ss")))
                .c3(nz(nomor)).c4(nz(nama)).c5(alasan).c6(akun).c7(potong(String.join("; ", statusSurel), 400))
                .num1((double) ok.size()).num2((double) tolak.size())
                .description(potong("OK: " + String.join(",", ok)
                        + (tolak.isEmpty() ? "" : " | DITOLAK: " + String.join("; ", tolak)), 3900)).build());
        if (!ok.isEmpty()) {
            ra.addFlashAttribute("msg", "Return selesai: " + ok.size() + " barang (" + alasan + ") oleh " + pembawa
                    + ". Surel - " + (statusSurel.isEmpty() ? "tidak ada" : String.join(" | ", statusSurel)));
            cekWarningDanKirim("return");
        }
        if (!tolak.isEmpty()) {
            ra.addFlashAttribute("err", tolak.size() + " barang tidak diproses: " + String.join("; ", tolak));
        }
        return back;
    }

    /* ==================================================================
       STOCK OUT (wizard: Start - nomor pekerja - scan & review - Finish)
       ================================================================== */

    @GetMapping({"/inv/stock-out"})
    public String stockOutView(Model model, Authentication auth) {
        inv.shell(model, auth, "stockout");
        List<Map<String, Object>> hariIni = inv.rekapHariIni("Keluar");
        List<BlimsMasterItem> semua = new ArrayList<>(svc.masters(M_CHECKOUT));
        semua.sort(Comparator.comparing((BlimsMasterItem x) -> x.getId()).reversed());
        waktuCheckOut(hariIni, semua);
        model.addAttribute("hariIniRows", hariIni);
        List<Map<String, Object>> riwayat = new ArrayList<>();
        for (BlimsMasterItem r : semua) {
            if (riwayat.size() >= 15) break;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("nomor", nz(r.getCode()));
            m.put("waktu", nz(r.getC1()) + " " + nz(r.getC2()));
            m.put("nik", nz(r.getC3()));
            m.put("pekerja", nz(r.getName()));
            m.put("jumlah", fmt(r.getNum1() == null ? 0d : r.getNum1()));
            m.put("surel", nz(r.getC7()));
            riwayat.add(m);
        }
        model.addAttribute("riwayat", riwayat);
        return "blims/inv-stock-out";
    }

    /**
     * waktu-co-12okt: transaksi INV_TRX hanya menyimpan TANGGAL, jadi jam &amp; nomor check out
     * diambil dari catatan INV_CHECKOUT hari ini yang daftar OK-nya memuat chip baris itu
     * (atau "KODE xJumlah" untuk bahan tanpa chip). Yang terbaru menang.
     */
    private void waktuCheckOut(List<Map<String, Object>> rows, List<BlimsMasterItem> checkoutTerbaruDulu) {
        String hariIni = LocalDate.now().format(ISO);
        for (Map<String, Object> r : rows) {
            Object daftar = r.get("epcList");
            List<String> kunci = new ArrayList<>();
            if (daftar instanceof java.util.Collection) for (Object o : (java.util.Collection<?>) daftar) kunci.add(nz(String.valueOf(o)));
            String kode = nz(String.valueOf(r.get("kode")));
            for (BlimsMasterItem co : checkoutTerbaruDulu) {
                if (!hariIni.equals(nz(co.getC1()))) continue;
                String isi = nz(co.getDescription());
                int p = isi.indexOf("OK:");
                if (p < 0) continue;
                String okTeks = isi.substring(p + 3).split("[|]")[0];
                boolean cocok = false;
                for (String bagian : okTeks.split(",")) {
                    String t = bagian.trim();
                    if (t.isEmpty()) continue;
                    if (kunci.contains(t) || t.startsWith(kode + " x")) { cocok = true; break; }
                }
                if (cocok) {
                    r.put("waktuCo", nz(co.getC1()) + " " + nz(co.getC2()));
                    r.put("nomorCo", nz(co.getCode()));
                    break;
                }
            }
        }
    }

    @PostMapping({"/inv/stock-out/proses"})
    public String stockOutProses(@RequestParam(required = false) String nomor,
                                 @RequestParam(required = false) String nama,
                                 @RequestParam(required = false) String epcs,
                                 @RequestParam(required = false) String items,
                                 Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/inv/stock-out";
        if (!inv.canWrite(auth)) { ra.addFlashAttribute("err", "Akun ini tidak memiliki izin mencatat stok."); return back; }
        if (nz(nomor).isEmpty()) { ra.addFlashAttribute("err", "Nomor pekerja wajib diisi."); return back; }
        List<String> daftar = new ArrayList<>();
        for (String e : inv.daftarEpc(epcs)) if (!daftar.contains(e)) daftar.add(e);
        List<String> tolak = new ArrayList<>();
        List<Object[]> bahan = barisBahan(items, tolak);
        if (daftar.isEmpty() && bahan.isEmpty() && tolak.isEmpty()) {
            ra.addFlashAttribute("err", "Belum ada barang yang dipindai.");
            return back;
        }

        String akun = p != null ? p.getName() : "";
        String pekerja = nz(nama).isEmpty() ? nz(nomor) : nz(nama);
        String pembawa = pekerja + " (" + nz(nomor) + ")";
        List<String> ok = new ArrayList<>(), nama2 = new ArrayList<>();
        /* tanpa chip: kode bahan + jumlah, diambil menurut FEFO */
        for (Object[] b : bahan) {
            BlimsMasterItem it = (BlimsMasterItem) b[0];
            double qty = (Double) b[1];
            double ada = inv.tersediaRak(it.getId());
            if (qty > ada) {
                tolak.add(nz(it.getCode()) + " (diminta " + fmt(qty) + ", yang ada di rak " + fmt(ada) + ")");
                continue;
            }
            keluarkanFefo(it, qty, akun, pembawa);
            ok.add(nz(it.getCode()) + " x" + fmt(qty));
            nama2.add(nz(it.getCode()) + " - " + nz(it.getName()) + " (" + fmt(qty) + " " + nz(it.getC2()) + ")");
        }
        for (String e : daftar) {
            BlimsMasterItem u = inv.unitByEpc(e);
            if (u == null) { tolak.add(e + " (chip tidak terdaftar)"); continue; }
            String st = inv.statusUnit(u);
            if (!"Di Rak".equals(st)) { tolak.add(e + " (status " + st + ", bukan barang yang ada di rak)"); continue; }
            BlimsMasterItem it = svc.master(u.getParentId());
            BlimsMasterItem t = inv.trxUnit(u, "Keluar", 1d, akun, "Stock Out oleh " + pembawa, "");
            if (t != null) { t.setC6(pembawa); svc.save(t); }
            ok.add(e);
            nama2.add(it == null ? e : nz(it.getCode()) + " - " + nz(it.getName()));
        }
        LocalDateTime now = LocalDateTime.now();
        String nomorCo = "CO-" + now.format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        List<String> statusSurel = new ArrayList<>();
        if (!ok.isEmpty()) {
            Map<String, Object> co = new LinkedHashMap<>();
            co.put("nomor", nomorCo);
            co.put("pekerja", pekerja);
            co.put("nik", nz(nomor));
            co.put("waktu", now.format(STAMP));
            co.put("jumlah", ok.size() + " barang");
            co.put("daftar", nama2);
            Map<String, BlimsMasterItem> pm = penerimaMap();
            for (String kodePosisi : POSISI_RETURN) {
                BlimsMasterItem pen = pm.get(kodePosisi);
                String label = kodePosisi.equals("CHEMIST") ? "Chemist" : "Analyst Daily";
                if (pen == null) { statusSurel.add(label + ": penerima belum diatur"); continue; }
                statusSurel.add(label + ": " + mail.kirimCheckout(label, penerimaKirim(pen), co));
            }
        }
        svc.save(BlimsMasterItem.builder().module(M_CHECKOUT).status("Selesai").code(nomorCo)
                .name(potong(pekerja, 200)).c1(now.format(ISO)).c2(now.format(DateTimeFormatter.ofPattern("HH:mm:ss")))
                .c3(nz(nomor)).c4(nz(nama)).c6(akun).c7(potong(String.join("; ", statusSurel), 400))
                .num1((double) ok.size()).num2((double) tolak.size())
                .description(potong("OK: " + String.join(",", ok)
                        + (tolak.isEmpty() ? "" : " | DITOLAK: " + String.join("; ", tolak)), 3900)).build());
        if (!ok.isEmpty()) {
            ra.addFlashAttribute("msg", "Stock Out selesai: " + ok.size() + " barang diambil oleh " + pembawa
                    + ". Surel - " + (statusSurel.isEmpty() ? "tidak ada" : String.join(" | ", statusSurel)));
            cekWarningDanKirim("stock-out");
        }
        if (!tolak.isEmpty()) {
            ra.addFlashAttribute("err", tolak.size() + " barang tidak diproses: " + String.join("; ", tolak));
        }
        return back;
    }

    /* ==================================================================
       TANPA CHIP: bahan dipilih lewat Kode / Barcode + jumlah (rfid-opsional-08okt)
       ================================================================== */

    /** baris "KODE|jumlah" -> [bahan, jumlah]; baris tak sah dilaporkan lewat {@code masalah} */
    private List<Object[]> barisBahan(String teks, List<String> masalah) {
        List<Object[]> out = new ArrayList<>();
        java.util.Set<String> lihat = new java.util.HashSet<>();
        for (String baris : nz(teks).split("\\r?\\n")) {
            if (baris.trim().isEmpty()) continue;
            String[] p = baris.split("\\|", 2);
            String kode = p[0].trim();
            Double qty = p.length > 1 ? BlimsInvController.angka(p[1]) : Double.valueOf(1d);
            BlimsMasterItem it = inv.cariByKode(kode);
            if (it == null) { masalah.add(kode + " (kode bahan tidak ditemukan)"); continue; }
            if (qty == null || qty <= 0d) { masalah.add(kode + " (jumlah harus lebih dari 0)"); continue; }
            if (!lihat.add(kode.toUpperCase(Locale.ROOT))) continue;       /* kode yang sama dipindai dua kali */
            out.add(new Object[]{it, qty});
        }
        return out;
    }

    /** mengeluarkan {@code qty} dari batch menurut FEFO; tiap pengambilan jadi satu transaksi Keluar */
    private void keluarkanFefo(BlimsMasterItem it, double qty, String akun, String pembawa) {
        double sisaMinta = qty;
        for (BlimsMasterItem b : inv.batches(it.getId())) {
            if (sisaMinta <= 0d) break;
            if (BlimsInvController.unitHabis(b)) continue;
            double sisa = inv.sisaBatch(b);
            if (sisa <= 0d) continue;
            double ambil = Math.min(sisa, sisaMinta);
            BlimsMasterItem t = inv.trxUnit(b, "Keluar", ambil, akun, "Stock Out oleh " + pembawa, "");
            if (t != null) { t.setC6(pembawa); svc.save(t); }
            sisaMinta -= ambil;
        }
    }

    /**
     * Mengembalikan {@code qty} ke rak dari batch yang sedang keluar (FEFO).
     *
     * @param rusak true: yang kembali langsung dicatat rusak (terhitung di Damage Rate)
     * @param ubahStok false: stok sudah berkurang saat diambil, jadi tidak ada yang dikembalikan
     *                 (alasan Finish / Item Expired) - hanya diperiksa bahwa jumlahnya memang sedang keluar
     */
    private void kembalikanFefo(BlimsMasterItem it, double qty, String akun, String ket,
                                boolean ubahStok, boolean rusak) {
        double sisaMinta = qty;
        String tgl = LocalDate.now().format(ISO);
        for (BlimsMasterItem b : inv.batches(it.getId())) {
            if (sisaMinta <= 0d) break;
            if (BlimsInvController.unitHabis(b)) continue;
            double diterima = b.getNum1() == null ? 0d : b.getNum1();
            double out = diterima - inv.sisaBatch(b);
            if (out <= 0d) continue;
            double ambil = Math.min(out, sisaMinta);
            if (ubahStok) {
                inv.trxUnit(b, "Penyesuaian", ambil, akun, "Return: kembali ke rak", ket);
                if (rusak) {
                    svc.save(BlimsMasterItem.builder().module(BlimsInvController.M_TRX).parentId(it.getId())
                            .c1("Rusak").c2(tgl).c3(String.valueOf(b.getId())).c4(akun)
                            .c5("Return: Item is broken/damaged").c6("Receiving").c7("Lainnya").num1(ambil)
                            .description(potong(ket, 900)).status("Active").build());
                }
            }
            sisaMinta -= ambil;
        }
    }

    private void tutupUnit(BlimsMasterItem u, String oleh) {
        u.setStatus("Habis");
        svc.save(u);
        if (!nz(u.getC7()).isEmpty()) {
            try { rfidSvc.lepasTagUnit(u.getC7(), oleh); } catch (RuntimeException ignored) { /* chip sudah lepas */ }
        }
    }
}
