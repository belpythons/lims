package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * Notifikasi Quality Management System.
 *
 * Semua peringatan DIHITUNG dari data yang benar-benar tersimpan — tidak ada
 * tabel baru, tidak ada notifikasi dibuat-buat. Sumbernya persis modul yang
 * dipakai halaman aslinya, sehingga isi lonceng selalu cocok dengan halamannya:
 *
 *   Dokumen            QMS_DOC.status, QMS_INDUK.status
 *   Audit akan datang  QMS_AUDIT.c2 / QMS_EXTAUDIT.c2 (status Planned)
 *   Temuan overdue     QMS_FINDING.c5 / QMS_EXTFINDING.c5 (c4 != Closed)
 *   CAPA overdue       QMS_CAPA.c4 (status != Closed)
 *   Training           QMS_TRAINING.c3 (rencana pelaksanaan)
 *   Otorisasi          QMS_AUTH.c6 (tanggal tinjau, status Aktif)
 *   Kompetensi         QMS_COMPASSESS.c6 (tanggal tinjau)
 *   Vendor             QMS_VENDOR.c5 (periode evaluasi terakhir)
 *   Uji profisiensi    QMS_PT.c5 (periode, status Planned/Ongoing)
 *
 * Ambang waktu: sudah lewat = "Overdue" (merah), jatuh tempo <= HORIZON hari
 * ke depan = "Segera" (kuning). Yang masih jauh tidak ditampilkan.
 */
@Controller
public class BlimsQmsNotifController {

    /** berapa hari ke depan yang dianggap "segera". */
    private static final int SOON_DAYS = 30;
    private static final int SOON_LONG = 90;      // kompetensi/otorisasi ditinjau lebih awal

    private static final DateTimeFormatter D_OUT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID"));
    private static final String[] D_IN = {"yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd"};

    private final BlimsService svc;

    public BlimsQmsNotifController(BlimsService svc) {
        this.svc = svc;
    }

    /* ---------------- util ---------------- */

    private List<BlimsMasterItem> all(String module) {
        try {
            List<BlimsMasterItem> l = this.svc.masters(module);
            return l == null ? new ArrayList<>() : new ArrayList<>(l);
        } catch (Exception e) { return new ArrayList<>(); }
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }

    private static boolean isAny(String v, String... opts) {
        String x = nz(v);
        for (String o : opts) if (o.equalsIgnoreCase(x)) return true;
        return false;
    }

    private static LocalDate date(String s) {
        String v = nz(s);
        if (v.isEmpty()) return null;
        if (v.length() > 10) v = v.substring(0, 10);
        for (String p : D_IN) {
            try { return LocalDate.parse(v, DateTimeFormatter.ofPattern(p)); } catch (Exception ignored) { }
        }
        return null;
    }

    private static Map<String, Object> n(String group, String icon, String title,
                                        String meta, LocalDate when, LocalDate today,
                                        String href) {
        boolean overdue = when != null && when.isBefore(today);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("group", group);
        m.put("icon", icon);
        m.put("title", nz(title).isEmpty() ? "(tanpa judul)" : title.trim());
        m.put("meta", nz(meta));
        m.put("date", when == null ? "" : when.format(D_OUT));
        m.put("badge", overdue ? "Terlambat" : (when == null ? "Perlu tindakan" : "Segera"));
        m.put("tone", overdue ? "bad" : "warn");
        m.put("href", href);
        m.put("sort", when == null ? "9999-99-99" : when.toString());
        return m;
    }

    /* ---------------- inti: susun daftar notifikasi ---------------- */

    List<Map<String, Object>> build() {
        LocalDate today = LocalDate.now();
        LocalDate soon = today.plusDays(SOON_DAYS);
        LocalDate soonLong = today.plusDays(SOON_LONG);
        List<Map<String, Object>> out = new ArrayList<>();

        /* 1. Dokumen: kedaluwarsa / sedang ditinjau */
        for (BlimsMasterItem d : all("QMS_DOC")) {
            if (isAny(d.getStatus(), "Expired", "Obsolete"))
                out.add(n("Dokumen", "description", d.getName(),
                        nz(d.getCode()) + " · berstatus " + nz(d.getStatus()), null, today,
                        "/blims/qms/p/akta-sk"));
            else if (isAny(d.getStatus(), "Under Review"))
                out.add(n("Dokumen", "description", d.getName(),
                        nz(d.getCode()) + " · menunggu peninjauan", null, today,
                        "/blims/qms/p/akta-sk"));
        }
        for (BlimsMasterItem d : all("QMS_INDUK")) {
            if (isAny(d.getStatus(), "Kadaluarsa", "Ditarik"))
                out.add(n("Dokumen", "description", d.getName(),
                        nz(d.getCode()) + " · berstatus " + nz(d.getStatus()), null, today,
                        "/blims/qms/p/induk-dokumen"));
            else if (isAny(d.getStatus(), "Dalam Peninjauan"))
                out.add(n("Dokumen", "description", d.getName(),
                        nz(d.getCode()) + " · menunggu peninjauan", null, today,
                        "/blims/qms/p/induk-dokumen"));
        }

        /* 2. Audit akan datang / terlewat tetapi masih Planned */
        audits(out, today, soon, "QMS_AUDIT", "Audit Internal", "/blims/qms/p/internal-audit");
        audits(out, today, soon, "QMS_EXTAUDIT", "Audit Eksternal", "/blims/qms/p/external-audit");

        /* 3. Temuan audit belum ditutup */
        findings(out, today, soon, "QMS_FINDING", "/blims/qms/p/internal-audit");
        findings(out, today, soon, "QMS_EXTFINDING", "/blims/qms/p/external-audit");

        /* 4. CAPA */
        for (BlimsMasterItem c : all("QMS_CAPA")) {
            if (isAny(c.getStatus(), "Closed")) continue;
            LocalDate t = date(c.getC4());
            if (t == null || t.isAfter(soon)) continue;
            String pic = nz(c.getC3());
            out.add(n("CAPA", "build_circle", c.getName(),
                    nz(c.getCode()) + (pic.isEmpty() ? "" : " · PIC: " + pic), t, today,
                    "/blims/qms/p/capa"));
        }

        /* 5. Training yang direncanakan (hanya bila tanggalnya memang tanggal) */
        for (BlimsMasterItem t : all("QMS_TRAINING")) {
            if (isAny(t.getStatus(), "Completed", "Cancelled")) continue;
            LocalDate d = date(t.getC3());
            if (d == null || d.isBefore(today) || d.isAfter(soon)) continue;
            out.add(n("Training", "school", t.getName(),
                    nz(t.getC1()) + (nz(t.getC5()).isEmpty() ? "" : " · " + nz(t.getC5())), d, today,
                    "/blims/qms/p/training-record"));
        }

        /* 6. Otorisasi personil menjelang tanggal tinjau */
        for (BlimsMasterItem a : all("QMS_AUTH")) {
            if (!isAny(a.getStatus(), "Aktif")) continue;
            LocalDate d = date(a.getC6());
            if (d == null || d.isAfter(soonLong)) continue;
            String lingkup = nz(a.getC2());
            out.add(n("Otorisasi", "verified_user", a.getName(),
                    lingkup.isEmpty() ? "Perlu ditinjau" : lingkup, d, today,
                    "/blims/qms/p/authorization"));
        }

        /* 7. Kompetensi menjelang tanggal tinjau */
        for (BlimsMasterItem a : all("QMS_COMPASSESS")) {
            LocalDate d = date(a.getC6());
            if (d == null || d.isAfter(soonLong)) continue;
            out.add(n("Kompetensi", "workspace_premium", nz(a.getC2()),
                    "Penilaian kompetensi perlu ditinjau", d, today,
                    "/blims/qms/p/competency-matrix"));
        }

        /* 8. Vendor belum dievaluasi tahun berjalan */
        String year = String.valueOf(today.getYear());
        for (BlimsMasterItem v : all("QMS_VENDOR")) {
            if (!isAny(v.getStatus(), "Aktif")) continue;
            if (nz(v.getC5()).contains(year)) continue;
            String last = nz(v.getC5());
            out.add(n("Vendor", "inventory_2", v.getName(),
                    last.isEmpty() ? "Belum pernah dievaluasi"
                                   : "Evaluasi terakhir: " + last, null, today,
                    "/blims/qms/p/vendor-evaluation"));
        }

        /* 9. Uji profisiensi akan datang */
        for (BlimsMasterItem p : all("QMS_PT")) {
            if (!isAny(p.getStatus(), "Planned", "Ongoing")) continue;
            LocalDate d = date(p.getC5());
            if (d == null || d.isAfter(soonLong)) continue;
            out.add(n("Uji Profisiensi", "science", p.getName(),
                    nz(p.getCode()) + (nz(p.getC3()).isEmpty() ? "" : " · " + nz(p.getC3())), d, today,
                    isAny(p.getC2(), "Uji Banding")
                            ? "/blims/qms/p/uji-banding" : "/blims/qms/p/uji-profisiensi"));
        }

        /* terlambat dulu, lalu jatuh tempo terdekat */
        out.sort((x, y) -> {
            int a = "bad".equals(x.get("tone")) ? 0 : 1;
            int b = "bad".equals(y.get("tone")) ? 0 : 1;
            if (a != b) return a - b;
            return String.valueOf(x.get("sort")).compareTo(String.valueOf(y.get("sort")));
        });
        return out;
    }

    private void audits(List<Map<String, Object>> out, LocalDate today, LocalDate soon,
                        String module, String label, String href) {
        for (BlimsMasterItem a : all(module)) {
            if (!isAny(a.getStatus(), "Planned")) continue;
            LocalDate d = date(a.getC2());
            if (d == null || d.isAfter(soon)) continue;
            out.add(n(label, "fact_check", a.getName(),
                    nz(a.getCode()) + (nz(a.getC3()).isEmpty() ? "" : " · " + nz(a.getC3())), d, today, href));
        }
    }

    private void findings(List<Map<String, Object>> out, LocalDate today, LocalDate soon,
                          String module, String href) {
        for (BlimsMasterItem f : all(module)) {
            if (isAny(f.getC4(), "Closed")) continue;
            LocalDate t = date(f.getC5());
            if (t == null || t.isAfter(soon)) continue;
            out.add(n("Temuan Audit", "report_problem", f.getName(),
                    nz(f.getCode()) + (nz(f.getC1()).isEmpty() ? "" : " · " + nz(f.getC1())), t, today, href));
        }
    }

    /* ---------------- endpoint ---------------- */

    /** dipakai lonceng pada header — hanya angka + 8 teratas. */
    @GetMapping({"/blims/qms/api/notifications"})
    @ResponseBody
    public Map<String, Object> api() {
        List<Map<String, Object>> items = build();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("count", items.size());
        res.put("overdue", items.stream().filter(m -> "bad".equals(m.get("tone"))).count());
        res.put("items", items.size() > 8 ? items.subList(0, 8) : items);
        return res;
    }

    /** halaman penuh, dikelompokkan per jenis. */
    @GetMapping({"/blims/qms/notifications"})
    public String page(Model model) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "");
        List<Map<String, Object>> items = build();
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> m : items) {
            grouped.computeIfAbsent(String.valueOf(m.get("group")), k -> new ArrayList<>()).add(m);
        }
        long overdue = items.stream().filter(m -> "bad".equals(m.get("tone"))).count();
        model.addAttribute("groups", grouped);
        model.addAttribute("total", items.size());
        model.addAttribute("overdue", overdue);
        return "blims/qms-notif";
    }
}
