package com.badak.laboratory.blims;

import java.security.Principal;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Module "Quality Management System" — TERPISAH dari Laboratory Data,
 * Manpower & Schedule, dan module lain.
 *
 * Tahap 1: module selection + route + layout + horizontal category navigation + dashboard.
 * Kategori/submenu didefinisikan SATU KALI di sini (MENU) lalu dipakai oleh
 * navigasi, halaman stub, dan global search — supaya tidak ada duplikasi.
 *
 * Data QMS belum ada di sistem, jadi dashboard menampilkan empty state.
 * Tidak ada data dokumen/audit/training yang dibuat-buat.
 *
 * Penyimpanan memakai tabel generik blims_master_item yang SUDAH ada
 * (tanpa perubahan skema): QMS_DOC, QMS_AUDIT, QMS_FINDING,
 * QMS_FEEDBACK, QMS_ACTIVITY, QMS_VENDOR, QMS_PT, dst.
 * Personel TIDAK diduplikasi — Biodata membaca MPS_PERSON milik Manpower & Schedule.
 */
@Controller
public class BlimsQmsController {

    private final BlimsService svc;
    private final org.springframework.beans.factory.ObjectProvider<BlimsQmsDashboardTabs> tabs;

    /* BlimsQmsDashboardTabs disuntik lewat ObjectProvider, bukan langsung:
       kelas itu menyuntik BlimsMntController yang (lewat rantai bean lain)
       bisa kembali ke controller ini, dan ObjectProvider memutus lingkaran
       ketergantungan pada saat pembuatan bean. */
    public BlimsQmsController(BlimsService svc,
                              org.springframework.beans.factory.ObjectProvider<BlimsQmsDashboardTabs> tabs) {
        this.svc = svc;
        this.tabs = tabs;
    }

    /* ---------- struktur navigasi: satu sumber untuk nav + stub + search ---------- */
    public static final class Cat {
        public final String slug, name;
        public final List<String[]> items = new ArrayList<>();   // {slug, nama, tahap}
        Cat(String slug, String name) { this.slug = slug; this.name = name; }
        public String getSlug() { return slug; }
        public String getName() { return name; }
        public List<String[]> getItems() { return items; }
    }

    private static final List<Cat> MENU = new ArrayList<>();
    private static final Map<String, String[]> INDEX = new LinkedHashMap<>();  // slug -> {nama, kategori, tahap}
    static {
        Cat a = new Cat("governance", "Governance & Management System");
        a.items.add(new String[]{"akta-sk", "Akta & SK", "2"});
        a.items.add(new String[]{"induk-dokumen", "Induk Dokumen", "2"});
        a.items.add(new String[]{"jadwal-kegiatan", "Jadwal Kegiatan", "2"});
        a.items.add(new String[]{"monthly-report", "Monthly Report", "2"});
        a.items.add(new String[]{"kaji-ulang", "Kaji Ulang Manajemen", "2"});
        a.items.add(new String[]{"kaji-ulang-dokumen", "Kaji Ulang Dokumen", "2"});
        a.items.add(new String[]{"uji-banding", "Uji Banding (Interlaboratory Comparison)", "7"});
        a.items.add(new String[]{"uji-profisiensi", "Uji Profisiensi (Proficiency Testing)", "7"});
        a.items.add(new String[]{"sertifikat-pt", "Sertifikat Uji Profisiensi", "7"});

        Cat b = new Cat("qa", "Quality Assurance");
        b.items.add(new String[]{"internal-audit", "Internal Audit", "3"});
        b.items.add(new String[]{"external-audit", "External Audit", "3"});
        /* Survey Kepuasan Pelanggan menyatu di halaman Customer Related
           (kartu Form & Laporan) — bukan submenu terpisah lagi. */
        b.items.add(new String[]{"customer-feedback", "Customer Related", "3"});

        Cat g = new Cat("method", "Method & Standard");
        g.items.add(new String[]{"metode-uji", "Metode Uji (Test Method)", "8"});
        g.items.add(new String[]{"standar-acuan", "Standar Acuan (Reference Standard)", "8"});
        g.items.add(new String[]{"validasi-metode", "Validasi & Verifikasi Metode", "8"});
        g.items.add(new String[]{"ketidakpastian", "Estimasi Ketidakpastian", "8"});
        g.items.add(new String[]{"standar-eksternal", "Daftar Standar Eksternal", "8"});

        Cat c = new Cat("personnel", "Personnel & Competency");
        c.items.add(new String[]{"biodata", "Biodata Personil Laboratorium", "4"});
        c.items.add(new String[]{"job-description", "Job Description", "4"});
        c.items.add(new String[]{"training-record", "Training Record", "4"});
        c.items.add(new String[]{"competency-matrix", "Competency Matrix", "4"});
        c.items.add(new String[]{"authorization", "Authorization Record", "4"});
        /* Dipindah dari kategori Maintenance 23 Sep 2026: penjadwalan orang adalah
           urusan personel, bukan urusan alat. Slug-nya tetap /mps/manpower supaya
           tautan lama dan bookmark tidak mati. */
        c.items.add(new String[]{"/mps/manpower", "Manpower & Schedule", "4"});

        Cat d = new Cat("form-record", "Form & Record");
        d.items.add(new String[]{"forms", "Forms", "5"});
        d.items.add(new String[]{"records", "Records", "5"});
        d.items.add(new String[]{"templates", "Templates", "5"});

        Cat e = new Cat("external-lab", "External Laboratory & Vendor");
        e.items.add(new String[]{"subkontrak", "Laboratorium Subkontrak", "6"});
        e.items.add(new String[]{"vendor-evaluation", "Vendor Evaluation", "6"});

        /* Nama kategori berubah 23 Sep 2026 setelah Manpower pindah ke Personnel.
           Slug "maintenance-manpower" SENGAJA dipertahankan: ia dipakai /qms/c/{cat}
           dan tersimpan di bookmark; mengganti slug hanya untuk kerapian berarti
           mematikan tautan yang sudah beredar. */
        Cat h = new Cat("maintenance-manpower", "Maintenance & Calibration");
        h.items.add(new String[]{"/mnt/asset", "Register Alat (Equipment)", "7"});
        h.items.add(new String[]{"/mnt/calibration", "Kalibrasi (Calibration)", "7"});
        h.items.add(new String[]{"/mnt/pm", "Preventive Maintenance", "7"});
        h.items.add(new String[]{"/mnt/damage", "Kerusakan Alat", "7"});

        MENU.add(a); MENU.add(b); MENU.add(g); MENU.add(c); MENU.add(d); MENU.add(e); MENU.add(h);
        for (Cat cat : MENU) {
            for (String[] it : cat.items) {
                INDEX.put(it[0], new String[]{it[1], cat.name, it[2], cat.slug});
                if (it[0].startsWith("/")) {
                    INDEX.put(it[0].substring(1), new String[]{it[1], cat.name, it[2], cat.slug});
                }
            }
        }
    }

    /** dipakai controller lain dalam module ini (mis. Training Record). */
    public static List<Cat> menu() { return MENU; }

    private void shell(Model model, String activeCat) {
        model.addAttribute("menu", MENU);
        model.addAttribute("activeCat", activeCat == null ? "" : activeCat);
    }

    /**
     * Dashboard QMS. Lima tab dipilih di SERVER lewat {@code ?tab=} sehingga
     * hanya tab aktif yang dihitung - membuka tab Alat tidak ikut membaca
     * belasan module dokumen yang tidak ditampilkan. Tab bawaan
     * ({@code ringkas}) adalah dashboard lama yang tetap dipertahankan:
     * isinya audit, temuan, feedback, PT, dan vendor yang tidak tercakup
     * keempat tab baru.
     */
    @GetMapping({"/qms"})
    public String dashboard(@RequestParam(required = false) String tab,
                            @RequestParam(required = false) String f,
                            Model model, Principal p) {
        shell(model, "");
        model.addAttribute("displayName", p != null ? p.getName() : "Pengguna");
        LocalDate today = LocalDate.now();
        model.addAttribute("todayLabel",
                today.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", new Locale("id", "ID"))));

        String t = nz(tab).isEmpty() ? "ringkas" : nz(tab);
        model.addAttribute("tab", t);
        model.addAttribute("today", today);

        if (!"ringkas".equals(t)) {
            BlimsQmsDashboardTabs dt = this.tabs.getObject();
            if ("dokumen".equals(t)) {
                dt.dokumen(model, today, nz(f));
            } else if ("alat".equals(t)) {
                dt.alat(model);
            } else if ("personel".equals(t)) {
                dt.personel(model, today);
            } else if ("pelanggan".equals(t)) {
                dt.pelanggan(model);
            }
            return "blims/qms-dashboard";
        }

        /* Semua angka DAN semua daftar di bawah dihitung dari data nyata yang
           tersimpan di blims_master_item. Tidak ada data yang dibuat-buat:
           bila sebuah modul belum diisi, bagiannya menampilkan empty state. */
        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("docActive",     countStatus("QMS_DOC", "Active") + countStatus("QMS_INDUK", "Berlaku"));
        kpi.put("docExpiring",   countStatus("QMS_DOC", "Expired", "Under Review", "Obsolete")
                               + countStatus("QMS_INDUK", "Kadaluarsa", "Dalam Peninjauan"));
        kpi.put("auditUpcoming", countStatus("QMS_AUDIT", "Planned", "In Progress")
                               + countStatus("QMS_EXTAUDIT", "Planned", "In Progress"));
        kpi.put("findingOpen",   openFindings("QMS_FINDING").size() + openFindings("QMS_EXTFINDING").size());
        kpi.put("feedback",      all("QMS_FEEDBACK").size());
        kpi.put("vendorDue",     vendorDue(today).size());
        kpi.put("ptUpcoming",    countStatus("QMS_PT", "Planned", "Ongoing"));
        model.addAttribute("kpi", kpi);

        model.addAttribute("activities", upcomingActivities(today));
        model.addAttribute("documents",  recentDocuments());
        model.addAttribute("findings",   openFindingRows());
        model.addAttribute("feedbacks",  latestFeedback());
        model.addAttribute("alerts",     competencyAlerts(today));
        model.addAttribute("pts",        ptStatus());
        return "blims/qms-dashboard";
    }

    /* Beberapa pembantu di bawah sengaja package-private, bukan private:
       BlimsQmsDashboardTabs memakainya ulang (date() sudah menangani keempat
       format tanggal tersimpan, row() sudah menghasilkan bentuk yang dirender
       .qms-li). Menyalinnya ke kelas lain berarti dua salinan yang bisa
       berbeda diam-diam. */
    /* =====================================================================
       Bagian dashboard — semuanya membaca modul yang sama dengan halaman
       aslinya, sehingga angka pada kartu selalu sama dengan isi halaman.
       ===================================================================== */

    private static final int LIMIT = 6;
    private static final DateTimeFormatter D_OUT =
            DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID"));
    /** format tanggal yang mungkin tersimpan (input HTML date = ISO, entri manual = lokal). */
    private static final String[] D_IN = {"yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd"};

    List<BlimsMasterItem> all(String module) {
        try {
            List<BlimsMasterItem> l = this.svc.masters(module);
            return l == null ? new ArrayList<>() : new ArrayList<>(l);
        } catch (Exception e) { return new ArrayList<>(); }
    }

    static String nz(String s) { return s == null ? "" : s.trim(); }

    static boolean isAny(String v, String... opts) {
        String x = nz(v);
        for (String o : opts) if (o.equalsIgnoreCase(x)) return true;
        return false;
    }

    static LocalDate date(String s) {
        String v = nz(s);
        if (v.isEmpty()) return null;
        if (v.length() > 10) v = v.substring(0, 10);
        for (String p : D_IN) {
            try { return LocalDate.parse(v, DateTimeFormatter.ofPattern(p)); } catch (Exception ignored) { }
        }
        return null;
    }

    private int countStatus(String module, String... statuses) {
        int n = 0;
        for (BlimsMasterItem m : all(module)) if (isAny(m.getStatus(), statuses)) n++;
        return n;
    }

    /** baris kartu dashboard: judul, keterangan, badge, warna badge, tanggal, tautan. */
    static Map<String, Object> row(String title, String meta, String badge,
                                           String tone, LocalDate when, String href) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("title", nz(title).isEmpty() ? "(tanpa judul)" : title.trim());
        r.put("meta",  nz(meta));
        r.put("badge", nz(badge));
        r.put("tone",  tone);                       // ok | warn | bad | mute
        r.put("date",  when == null ? "" : when.format(D_OUT));
        r.put("href",  href);
        return r;
    }

    /** urutkan berdasarkan tanggal; yang tidak punya tanggal ditaruh paling belakang. */
    private static void sortByDate(List<Object[]> buf, boolean asc) {
        buf.sort((x, y) -> {
            LocalDate a = (LocalDate) x[0], b = (LocalDate) y[0];
            if (a == null && b == null) return 0;
            if (a == null) return 1;
            if (b == null) return -1;
            return asc ? a.compareTo(b) : b.compareTo(a);
        });
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> take(List<Object[]> buf, boolean asc) {
        sortByDate(buf, asc);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] o : buf) {
            if (out.size() >= LIMIT) break;
            out.add((Map<String, Object>) o[1]);
        }
        return out;
    }

    /* --- Upcoming Activities: butir kegiatan pada Jadwal Kegiatan --- */
    private List<Map<String, Object>> upcomingActivities(LocalDate today) {
        List<Object[]> buf = new ArrayList<>();
        for (BlimsMasterItem a : all("QMS_JADWALITEM")) {
            if (isAny(a.getC5(), "Completed", "Cancelled")) continue;
            LocalDate d = date(a.getC2());
            if (d == null || d.isBefore(today)) continue;
            String pic = nz(a.getC1());
            buf.add(new Object[]{d, row(a.getName(), pic.isEmpty() ? "" : "PIC: " + pic,
                    nz(a.getC5()), isAny(a.getC5(), "Delayed") ? "bad" : "ok",
                    d, "/qms/p/jadwal-kegiatan")});
        }
        return take(buf, true);
    }

    /* --- Recent Documents: gabungan Akta & SK + Induk Dokumen, terbaru di atas --- */
    private List<Map<String, Object>> recentDocuments() {
        List<Object[]> buf = new ArrayList<>();
        collectDocs(buf, "QMS_DOC", "/qms/p/akta-sk");
        collectDocs(buf, "QMS_INDUK", "/qms/p/induk-dokumen");
        // dokumen tidak selalu punya tanggal; urutkan dari yang terakhir dibuat
        buf.sort((x, y) -> Long.compare((Long) x[2], (Long) y[2]) * -1);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object[] o : buf) {
            if (out.size() >= LIMIT) break;
            @SuppressWarnings("unchecked") Map<String, Object> m = (Map<String, Object>) o[1];
            out.add(m);
        }
        return out;
    }

    private void collectDocs(List<Object[]> buf, String module, String href) {
        for (BlimsMasterItem d : all(module)) {
            String jenis = nz(d.getC1());
            String meta = nz(d.getCode());
            if (!jenis.isEmpty()) meta = meta.isEmpty() ? jenis : meta + " · " + jenis;
            String st = nz(d.getStatus());
            String tone = isAny(st, "Active", "Berlaku") ? "ok"
                    : isAny(st, "Expired", "Kadaluarsa", "Obsolete", "Ditarik") ? "bad" : "mute";
            buf.add(new Object[]{null, row(d.getName(), meta, st, tone, null, href),
                    d.getId() == null ? 0L : d.getId()});
        }
    }

    /* --- Open Audit Findings: temuan internal + eksternal yang belum ditutup ---
       "Memenuhi" ikut dianggap selesai sejak alur F menambah kosakata itu; lihat
       BlimsQmsAuditController.temuanSelesai untuk alasannya. */
    private List<BlimsMasterItem> openFindings(String module) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : all(module)) {
            if (!BlimsQmsAuditController.temuanSelesai(f.getC4())) {
                out.add(f);
            }
        }
        return out;
    }

    private List<Map<String, Object>> openFindingRows() {
        List<Object[]> buf = new ArrayList<>();
        addFindings(buf, "QMS_FINDING", "/qms/p/internal-audit");
        addFindings(buf, "QMS_EXTFINDING", "/qms/p/external-audit");
        return take(buf, true);
    }

    private void addFindings(List<Object[]> buf, String module, String href) {
        LocalDate today = LocalDate.now();
        for (BlimsMasterItem f : openFindings(module)) {
            LocalDate target = date(f.getC5());
            String meta = nz(f.getCode());
            String kelas = nz(f.getC1());
            if (!kelas.isEmpty()) meta = meta.isEmpty() ? kelas : meta + " · " + kelas;
            boolean overdue = target != null && target.isBefore(today);
            buf.add(new Object[]{target, row(f.getName(), meta,
                    overdue ? "Overdue" : nz(f.getC4()),
                    overdue ? "bad" : "warn", target, href)});
        }
    }

    /* --- Latest Customer Feedback --- */
    private List<Map<String, Object>> latestFeedback() {
        List<Object[]> buf = new ArrayList<>();
        for (BlimsMasterItem f : all("QMS_FEEDBACK")) {
            LocalDate d = date(f.getC1());
            String meta = nz(f.getC3());
            String jenis = nz(f.getC2());
            if (!jenis.isEmpty()) meta = meta.isEmpty() ? jenis : meta + " · " + jenis;
            String st = nz(f.getStatus());
            buf.add(new Object[]{d, row(f.getName(), meta, st,
                    isAny(st, "Selesai") ? "ok" : isAny(st, "Baru") ? "warn" : "mute",
                    d, "/qms/p/customer-feedback")});
        }
        return take(buf, false);
    }

    /* --- Competency and Training Alerts ---
       Peringatan diambil dari tanggal tinjau yang benar-benar tersimpan:
       penilaian kompetensi (QMS_COMPASSESS.c6) dan otorisasi (QMS_AUTH.c6).
       Ditampilkan bila sudah lewat atau jatuh tempo dalam 90 hari. */
    List<Map<String, Object>> competencyAlerts(LocalDate today) {
        LocalDate horizon = today.plusDays(90);
        List<Object[]> buf = new ArrayList<>();
        for (BlimsMasterItem a : all("QMS_COMPASSESS")) {
            LocalDate d = date(a.getC6());
            if (d == null || d.isAfter(horizon)) continue;
            boolean over = d.isBefore(today);
            buf.add(new Object[]{d, row(nz(a.getC2()), "Penilaian kompetensi perlu ditinjau",
                    over ? "Lewat jatuh tempo" : "Segera ditinjau",
                    over ? "bad" : "warn", d, "/qms/p/competency-matrix")});
        }
        for (BlimsMasterItem a : all("QMS_AUTH")) {
            if (!isAny(a.getStatus(), "Aktif")) continue;
            LocalDate d = date(a.getC6());
            if (d == null || d.isAfter(horizon)) continue;
            boolean over = d.isBefore(today);
            String lingkup = nz(a.getC2());
            buf.add(new Object[]{d, row(a.getName(),
                    lingkup.isEmpty() ? "Otorisasi perlu ditinjau" : "Otorisasi: " + lingkup,
                    over ? "Lewat jatuh tempo" : "Segera ditinjau",
                    over ? "bad" : "warn", d, "/qms/p/authorization")});
        }
        return take(buf, true);
    }

    /* --- Proficiency Testing Status --- */
    private List<Map<String, Object>> ptStatus() {
        List<Object[]> buf = new ArrayList<>();
        for (BlimsMasterItem p : all("QMS_PT")) {
            LocalDate d = date(p.getC5());
            String meta = nz(p.getCode());
            String peny = nz(p.getC3());
            if (!peny.isEmpty()) meta = meta.isEmpty() ? peny : meta + " · " + peny;
            String st = nz(p.getStatus());
            buf.add(new Object[]{d == null ? null : d,
                    row(p.getName(), meta, st,
                        isAny(st, "Evaluated", "Completed") ? "ok" : "warn",
                        d, isAny(p.getC2(), "Uji Banding")
                            ? "/qms/p/uji-banding" : "/qms/p/uji-profisiensi")});
        }
        return take(buf, false);
    }

    /* --- Vendor yang perlu dievaluasi: aktif tetapi belum dievaluasi tahun ini --- */
    private List<BlimsMasterItem> vendorDue(LocalDate today) {
        String year = String.valueOf(today.getYear());
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem v : all("QMS_VENDOR")) {
            if (!isAny(v.getStatus(), "Aktif")) continue;
            if (!nz(v.getC5()).contains(year)) out.add(v);
        }
        return out;
    }

    /** Halaman kategori: menampilkan daftar submenu di dalamnya. */
    @GetMapping({"/qms/c/{cat}"})
    public String category(@PathVariable String cat, Model model) {
        Cat found = null;
        for (Cat c : MENU) if (c.slug.equals(cat)) found = c;
        if (found == null) return "redirect:/qms";
        shell(model, cat);
        model.addAttribute("cat", found);
        return "blims/qms-category";
    }

    /** Halaman submenu. Tahap 1: kerangka + keterangan tahap pengerjaannya. */
    @GetMapping({"/qms/p/{slug}"})
    public String page(@PathVariable String slug, Model model) {
        // Routing kompatibilitas: redirect ke route langsung modul Maintenance & Manpower
        if ("register-alat".equals(slug) || "mnt/asset".equals(slug)) return "redirect:/mnt/asset";
        if ("kalibrasi".equals(slug) || "mnt/calibration".equals(slug)) return "redirect:/mnt/calibration";
        if ("preventive-maintenance".equals(slug) || "mnt/pm".equals(slug)) return "redirect:/mnt/pm";
        if ("kerusakan-alat".equals(slug) || "mnt/damage".equals(slug)) return "redirect:/mnt/damage";
        if ("manpower".equals(slug) || "mps/manpower".equals(slug)) return "redirect:/mps/manpower";
        if ("schedule".equals(slug) || "mps/schedule".equals(slug)) return "redirect:/mps/manpower";
        if ("manpower-schedule".equals(slug)) return "redirect:/mps/manpower";

        // Catatan: /p/training-record dan /p/akta-sk punya controller sendiri (path persis).
        // Spring memilih path persis di atas pola {slug}, jadi tidak perlu penanganan khusus.
        String[] meta = INDEX.get(slug);
        if (meta == null) return "redirect:/qms";
        shell(model, meta[3]);
        model.addAttribute("pageTitle", meta[0]);
        model.addAttribute("pageCat", meta[1]);
        model.addAttribute("pageStage", meta[2]);
        return "blims/qms-page";
    }

    /** Global search: Tahap 1 mencari nama halaman/menu; sumber data menyusul per tahap. */
    @GetMapping({"/qms/search"})
    public String search(@RequestParam(name = "q", required = false) String q, Model model) {
        shell(model, "");
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        List<Map<String, String>> hits = new ArrayList<>();
        if (!needle.isEmpty()) {
            for (Map.Entry<String, String[]> e : INDEX.entrySet()) {
                if (e.getValue()[0].toLowerCase(Locale.ROOT).contains(needle)
                        || e.getValue()[1].toLowerCase(Locale.ROOT).contains(needle)) {
                    Map<String, String> m = new LinkedHashMap<>();
                    m.put("slug", e.getKey());
                    m.put("name", e.getValue()[0]);
                    m.put("cat", e.getValue()[1]);
                    hits.add(m);
                }
            }
        }
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("hits", hits);
        return "blims/qms-search";
    }
}
