package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;

/**
 * Module "Manpower & Schedule" — TERPISAH dari Laboratory Data.
 *
 * Tahap 1: route + layout + sidebar + kerangka 4 halaman.
 * Data personel sengaja BELUM diisi (keputusan client: struktur dulu,
 * data dimasukkan lewat UI/import yang aman). Semua halaman menampilkan
 * empty state selama data kosong.
 *
 * Penyimpanan memakai tabel generik blims_master_item yang SUDAH ada
 * (tanpa perubahan skema database):
 *   MPS_PERSON : name=nama, code=employeeNo, c1=posisi, c2=perusahaan,
 *                c3=crew, c4=workTime, c5=unit/area, c6=supervisor, status=Active/Inactive
 *   MPS_SCHED  : parentId=id personel, code=tanggal ISO, c1=kode roster (P/S/M/O/L/B/C/T/A/V/E/SJ)
 *   MPS_EVENT  : name=judul, c1=kategori, c2=tanggal ISO, c3=jam mulai, c4=jam selesai,
 *                c5=lokasi, c6=personel, description=catatan, status
 *   MPS_REF    : daftar nilai (crew, work time, dst) -> c1=grup, name=nilai
 */
@Controller
public class BlimsMpsController {

    private final BlimsService svc;
    /** data karyawan Oracle HR — sumber identitas personel (bukan LDAP) */
    private final BlimsHrService hr;

    public BlimsMpsController(BlimsService svc, BlimsHrService hr) {
        this.svc = svc;
        this.hr = hr;
    }

    /* ---------- pemetaan kode roster -> label yang dipahami user ----------
       Legend B/C/L/T/A/V/E/SJ diambil dari spreadsheet manning.
       P/S/M/O dikonfirmasi client: Pagi/Siang/Malam/Off.
       Kode mentah TIDAK pernah ditampilkan langsung ke user. */
    private static final Map<String, String[]> CODE = new LinkedHashMap<>();
    static {
        CODE.put("P",  new String[]{"Morning",       "mps-b-morning", "duty"});
        CODE.put("S",  new String[]{"Evening",       "mps-b-evening", "duty"});
        CODE.put("M",  new String[]{"Night",         "mps-b-night",   "duty"});
        CODE.put("O",  new String[]{"Off",           "mps-b-off",     "off"});
        CODE.put("L",  new String[]{"Leave",         "mps-b-leave",   "leave"});
        CODE.put("B",  new String[]{"Business Trip", "mps-b-trip",    "trip"});
        CODE.put("C",  new String[]{"Medical",       "mps-b-med",     "medical"});
        CODE.put("T",  new String[]{"Training",      "mps-b-train",   "training"});
        CODE.put("A",  new String[]{"Dispen",        "mps-b-off",     "other"});
        CODE.put("V",  new String[]{"Overtime",      "mps-b-morning", "duty"});
        CODE.put("E",  new String[]{"Emergency",     "mps-b-med",     "other"});
        CODE.put("SJ", new String[]{"SJ Hari Libur", "mps-b-off",     "other"});
    }

    private static final Locale ID = new Locale("id", "ID");

    /* ---------- pilihan yang dipakai form input ---------- */
    static final List<String> EVENT_CAT = Arrays.asList(
            "Meeting", "Training", "Audit", "Sampling", "Maintenance",
            "Kalibrasi", "Kunjungan", "Lainnya");
    static final List<String> EVENT_STATUS = Arrays.asList("Planned", "Ongoing", "Completed", "Cancelled");
    static final List<String> PERSON_STATUS = Arrays.asList("Active", "Inactive");
    /** jenis ketidakhadiran yang bisa dicatat beserta penggantinya */
    static final List<String> ABSEN_JENIS = Arrays.asList("Cuti", "Dinas", "Medical", "Training", "Lainnya");

    /** kategori informasi umum di kalender */
    static final List<String> INFO_KATEGORI = Arrays.asList(
            "Pengumuman", "Hari Libur", "Audit", "Kalibrasi", "Rapat", "Kunjungan", "Lainnya");

    /**
     * Informasi umum boleh DIISI siapa saja yang login (itu yang diminta client),
     * tetapi hanya PEMBUATNYA atau ADMIN/MANAGER yang boleh mengubah/menghapus,
     * supaya tulisan orang lain tidak bisa dihapus sembarangan.
     */
    private boolean bolehUbahInfo(BlimsMasterItem info, java.security.Principal p, Authentication auth) {
        if (info == null) return false;
        String pemilik = nz(info.getC4()).trim();
        String saya = p == null ? "" : nz(p.getName()).trim();
        if (!saya.isEmpty() && saya.equalsIgnoreCase(pemilik)) return true;
        return auth != null && auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_MANAGER"));
    }
    static final List<String> TRAIN_STATUS = Arrays.asList("Planned", "Completed", "Cancelled");
    /** grup nilai referensi yang boleh dikelola dari halaman Manpower */
    static final List<String> REF_GROUP = Arrays.asList("COMPANY", "POSITION", "UNIT", "CREW", "WORKTIME", "STATUS");

    /** Hak tulis mengikuti pola module lain; peran laboratorium ikut disertakan. */
    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_SUPERVISOR")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    /** daftar kode roster untuk dropdown: {kode, label} */
    static List<String[]> rosterOptions() {
        List<String[]> out = new ArrayList<>();
        for (Map.Entry<String, String[]> e : CODE.entrySet()) {
            out.add(new String[]{e.getKey(), e.getValue()[0]});
        }
        return out;
    }

    private static String[] decode(String code) {
        if (code == null) return new String[]{"—", "mps-b-off", "unknown"};
        String[] v = CODE.get(code.trim().toUpperCase(Locale.ROOT));
        // kode yang tidak dikenal tidak ditebak — ditampilkan apa adanya sebagai "tidak dikenal"
        return v != null ? v : new String[]{"Kode: " + code.trim(), "mps-b-off", "unknown"};
    }

    private List<BlimsMasterItem> people() {
        return this.svc.masters("MPS_PERSON");
    }

    /** nilai filter diambil dari data/konfigurasi, bukan hardcode di frontend */
    private List<String> refOf(String group, java.util.function.Function<BlimsMasterItem, String> field) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        for (BlimsMasterItem r : this.svc.masters("MPS_REF")) {
            if (group.equalsIgnoreCase(r.getC1()) && r.getName() != null && !r.getName().isEmpty()) {
                out.add(r.getName());
            }
        }
        for (BlimsMasterItem p : people()) {
            String v = field.apply(p);
            if (v != null && !v.trim().isEmpty()) out.add(v.trim());
        }
        return new ArrayList<>(out);
    }

    private void common(Model model, String active) {
        model.addAttribute("active", active);
    }

    @GetMapping({"/blims/mps"})
    public String dashboard(Model model, Authentication auth) {
        common(model, "mps-dashboard");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("eventCat", EVENT_CAT);
        model.addAttribute("eventStatus", EVENT_STATUS);
        model.addAttribute("todayIso", LocalDate.now().toString());

        LocalDate today = LocalDate.now();
        model.addAttribute("todayLabel",
                today.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", new Locale("id", "ID"))));

        List<BlimsMasterItem> ppl = people();
        String iso = today.toString();

        List<Map<String, Object>> onDuty = new ArrayList<>();
        List<Map<String, Object>> unavailable = new ArrayList<>();
        int off = 0, leave = 0, trip = 0, medical = 0, training = 0;

        for (BlimsMasterItem p : ppl) {
            if ("Inactive".equalsIgnoreCase(p.getStatus())) continue;
            String code = null;
            for (BlimsMasterItem s : this.svc.children("MPS_SCHED", p.getId())) {
                if (iso.equals(s.getCode())) { code = s.getC1(); break; }
            }
            String[] d = decode(code);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", p.getId());
            row.put("name", p.getName());
            row.put("initials", initials(p.getName()));
            row.put("position", nz(p.getC1()));
            row.put("crew", nz(p.getC3()));
            row.put("unit", nz(p.getC5()));
            row.put("supervisor", nz(p.getC6()));
            row.put("shiftLabel", d[0]);
            row.put("shiftClass", d[1]);
            row.put("status", nz(p.getStatus()));
            row.put("note", "");

            switch (d[2]) {
                case "duty":     onDuty.add(row); break;
                case "off":      off++; unavailable.add(row); break;
                case "leave":    leave++; unavailable.add(row); break;
                case "trip":     trip++; unavailable.add(row); break;
                case "medical":  medical++; unavailable.add(row); break;
                case "training": training++; unavailable.add(row); break;
                default: /* tanpa roster hari ini: tidak dihitung sebagai tersedia */ break;
            }
        }

        int total = ppl.size();
        int noRoster = Math.max(0, total - onDuty.size() - unavailable.size());

        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("total", total);
        kpi.put("available", onDuty.size());
        kpi.put("unavailable", unavailable.size());
        kpi.put("onDuty", onDuty.size());
        kpi.put("off", off);
        kpi.put("leave", leave);
        kpi.put("trip", trip);
        kpi.put("medical", medical);
        kpi.put("training", training);
        kpi.put("noRoster", noRoster);

        /* proporsi untuk bar ketersediaan — 0 bila belum ada personel,
           sehingga bar tampil sebagai rel kosong, bukan angka mengambang. */
        Map<String, Object> pct = new LinkedHashMap<>();
        pct.put("onDuty",   percent(onDuty.size(), total));
        pct.put("off",      percent(off, total));
        pct.put("leave",    percent(leave, total));
        pct.put("trip",     percent(trip, total));
        pct.put("medical",  percent(medical, total));
        pct.put("training", percent(training, total));
        pct.put("noRoster", percent(noRoster, total));
        model.addAttribute("pct", pct);

        List<Map<String, Object>> events = upcomingEvents(today);
        kpi.put("nextEvent", events.isEmpty() ? "Belum ada agenda" : events.get(0).get("title"));
        kpi.put("nextEventWhen", events.isEmpty()
                ? "Tambahkan lewat menu Schedule" : events.get(0).get("dateLabel"));

        /* ================= ketidakhadiran & pengganti =================
           Dua sumber digabung supaya tidak ada yang terlewat:
             1. catatan MPS_GANTI yang rentang tanggalnya mencakup hari ini,
             2. kode roster hari ini yang berarti tidak hadir (cuti/dinas/
                medical/training/lainnya) tetapi BELUM punya catatan pengganti.
           Yang kedua inilah yang biasanya jadi masalah di lapangan: orangnya
           tidak ada, dan tidak ada yang tahu siapa yang menggantikan. */
        Map<Long, BlimsMasterItem> perId = new LinkedHashMap<>();
        for (BlimsMasterItem p : ppl) perId.put(p.getId(), p);

        List<Map<String, Object>> absenHariIni = new ArrayList<>();
        List<Map<String, Object>> absenMendatang = new ArrayList<>();
        java.util.Set<Long> sudahDicatat = new LinkedHashSet<>();
        int adaPengganti = 0, tanpaPengganti = 0;

        for (BlimsMasterItem g : this.svc.masters("MPS_GANTI")) {
            LocalDate m = parse(nz(g.getC3()));
            LocalDate sd = parse(nz(g.getC4()));
            if (m == null) continue;
            if (sd == null) sd = m;
            boolean berlangsung = !today.isBefore(m) && !today.isAfter(sd);
            boolean nanti = m.isAfter(today) && !m.isAfter(today.plusDays(30L));
            if (!berlangsung && !nanti) continue;

            BlimsMasterItem orang = g.getParentId() == null ? null : perId.get(g.getParentId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", g.getId());
            row.put("personId", g.getParentId());
            row.put("nama", orang != null ? nz(orang.getName()) : "(personel terhapus)");
            row.put("initials", initials(orang != null ? orang.getName() : "?"));
            row.put("jabatan", orang != null ? blank(orang.getC1()) : "\u2014");
            row.put("crew", orang != null ? nz(orang.getC3()) : "");
            row.put("jenis", blank(g.getC2()));
            row.put("mulai", nz(g.getC3()));
            row.put("selesai", nz(g.getC4()));
            row.put("catatan", nz(g.getDescription()));
            row.put("dicatatOleh", nz(g.getC6()));

            /* pengganti: yang tercatat, atau usulan dari atasan (POS_REPORT_TO) */
            BlimsMasterItem peng = null;
            try {
                if (!nz(g.getC1()).isEmpty()) peng = perId.get(Long.valueOf(nz(g.getC1())));
            } catch (NumberFormatException ignored) { }
            String namaPeng = peng != null ? nz(peng.getName()) : nz(g.getC5());
            row.put("pengganti", namaPeng);
            row.put("penggantiJabatan", peng != null ? blank(peng.getC1()) : "\u2014");
            boolean punya = !namaPeng.isEmpty();
            row.put("adaPengganti", punya);
            row.put("usulan", punya ? "" : (orang != null ? nz(orang.getC6()) : ""));
            row.put("lama", java.time.temporal.ChronoUnit.DAYS.between(m, sd) + 1);

            if (berlangsung) {
                if (g.getParentId() != null) sudahDicatat.add(g.getParentId());
                if (punya) adaPengganti++; else tanpaPengganti++;
                absenHariIni.add(row);
            } else {
                row.put("mulaiDalam", java.time.temporal.ChronoUnit.DAYS.between(today, m));
                absenMendatang.add(row);
            }
        }

        /* roster hari ini menandai tidak hadir, tapi belum ada catatan penggantinya */
        for (Map<String, Object> u : unavailable) {
            Long pid = (Long) u.get("id");
            if (pid == null || sudahDicatat.contains(pid)) continue;
            BlimsMasterItem p = perId.get(pid);
            String label = String.valueOf(u.get("shiftLabel"));
            if ("Off".equalsIgnoreCase(label)) continue;   /* Off bukan ketidakhadiran yang perlu pengganti */
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", null);
            row.put("personId", pid);
            row.put("nama", u.get("name"));
            row.put("initials", u.get("initials"));
            row.put("jabatan", p != null ? blank(p.getC1()) : "\u2014");
            row.put("crew", p != null ? nz(p.getC3()) : "");
            row.put("jenis", label);
            row.put("mulai", iso);
            row.put("selesai", iso);
            row.put("catatan", "Dari kode roster hari ini, belum ada catatan pengganti.");
            row.put("dicatatOleh", "");
            row.put("pengganti", "");
            row.put("penggantiJabatan", "\u2014");
            row.put("adaPengganti", false);
            row.put("usulan", p != null ? nz(p.getC6()) : "");
            row.put("lama", 1L);
            tanpaPengganti++;
            absenHariIni.add(row);
        }

        absenHariIni.sort((a, b) -> Boolean.compare(
                Boolean.TRUE.equals(a.get("adaPengganti")), Boolean.TRUE.equals(b.get("adaPengganti"))));
        absenMendatang.sort((a, b) -> String.valueOf(a.get("mulai")).compareTo(String.valueOf(b.get("mulai"))));

        kpi.put("absenHariIni", absenHariIni.size());
        kpi.put("adaPengganti", adaPengganti);
        kpi.put("tanpaPengganti", tanpaPengganti);
        kpi.put("absenMendatang", absenMendatang.size());

        model.addAttribute("absenHariIni", absenHariIni);
        model.addAttribute("absenMendatang", absenMendatang);
        model.addAttribute("absenJenis", ABSEN_JENIS);
        model.addAttribute("semuaPersonel", ppl);

        /* ---------- ketersediaan per crew/shift ---------- */
        Map<String, int[]> perCrew = new java.util.TreeMap<>();
        for (BlimsMasterItem p : ppl) {
            if ("Inactive".equalsIgnoreCase(p.getStatus())) continue;
            String crew = nz(p.getC3()).isEmpty() ? "(belum diatur)" : nz(p.getC3());
            String kode = null;
            for (BlimsMasterItem sc : this.svc.children("MPS_SCHED", p.getId())) {
                if (iso.equals(sc.getCode())) { kode = sc.getC1(); break; }
            }
            String kel = decode(kode)[2];
            int[] c = perCrew.computeIfAbsent(crew, k -> new int[3]);
            c[0]++;                                    /* total */
            if ("duty".equals(kel)) c[1]++;            /* bertugas */
            else if (!"unknown".equals(kel)) c[2]++;   /* tidak tersedia */
        }
        List<Map<String, Object>> crewRows = new ArrayList<>();
        for (Map.Entry<String, int[]> e : perCrew.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("crew", e.getKey());
            m.put("total", e.getValue()[0]);
            m.put("bertugas", e.getValue()[1]);
            m.put("tidakTersedia", e.getValue()[2]);
            m.put("tanpaRoster", e.getValue()[0] - e.getValue()[1] - e.getValue()[2]);
            crewRows.add(m);
        }
        model.addAttribute("crewRows", crewRows);

        model.addAttribute("kpi", kpi);
        model.addAttribute("onDuty", onDuty);
        model.addAttribute("unavailable", unavailable);
        model.addAttribute("events", events);
        return "blims/mps-dashboard";
    }

    private List<Map<String, Object>> upcomingEvents(LocalDate from) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsMasterItem e : this.svc.masters("MPS_EVENT")) {
            LocalDate d = parse(e.getC2());
            if (d == null || d.isBefore(from)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("title", nz(e.getName()));
            m.put("category", nz(e.getC1()));
            m.put("dateIso", nz(e.getC2()));
            m.put("start", nz(e.getC3()));
            m.put("end", nz(e.getC4()));
            m.put("locationRaw", nz(e.getC5()));
            m.put("peopleRaw", nz(e.getC6()));
            m.put("noteRaw", nz(e.getDescription()));
            m.put("dateLabel", d.format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
            String t1 = nz(e.getC3()), t2 = nz(e.getC4());
            m.put("timeLabel", t1.isEmpty() && t2.isEmpty() ? "—" : (t1 + (t2.isEmpty() ? "" : " - " + t2)));
            m.put("location", blank(e.getC5()));
            m.put("people", blank(e.getC6()));
            m.put("status", nz(e.getStatus()));
            m.put("note", blank(e.getDescription()));
            m.put("sort", d);
            out.add(m);
        }
        out.sort((a, b) -> ((LocalDate) a.get("sort")).compareTo((LocalDate) b.get("sort")));
        return out.size() > 8 ? new ArrayList<>(out.subList(0, 8)) : out;
    }

    private static int percent(int part, int whole) {
        return whole <= 0 ? 0 : (int) Math.round(part * 100.0 / whole);
    }

    /** inisial untuk avatar; maksimal 2 huruf, tanpa menebak apa pun dari nama. */
    private static String initials(String name) {
        String n = nz(name).trim();
        if (n.isEmpty()) return "?";
        String[] parts = n.split("\\s+");
        String a = parts[0].substring(0, 1);
        String b = parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "";
        return (a + b).toUpperCase(Locale.ROOT);
    }

    private static LocalDate parse(String s) {
        try { return (s == null || s.isEmpty()) ? null : LocalDate.parse(s.trim()); }
        catch (Exception e) { return null; }
    }
    private static String nz(String s) { return s == null ? "" : s; }
    private static String blank(String s) { return (s == null || s.trim().isEmpty()) ? "—" : s; }

    @GetMapping({"/blims/mps/manpower"})
    public String manpower(Model model, Authentication auth) {
        common(model, "mps-manpower");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("personStatus", PERSON_STATUS);
        model.addAttribute("refGroups", REF_GROUP);
        model.addAttribute("refs", this.svc.masters("MPS_REF"));
        LocalDate today = LocalDate.now();
        String iso = today.toString();

        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem p : people()) {
            String code = null;
            for (BlimsMasterItem s : this.svc.children("MPS_SCHED", p.getId())) {
                if (iso.equals(s.getCode())) { code = s.getC1(); break; }
            }
            String[] d = decode(code);
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("name", nz(p.getName()));
            m.put("initials", initials(p.getName()));
            m.put("employeeNo", blank(p.getCode()));
            m.put("position", blank(p.getC1()));
            m.put("company", blank(p.getC2()));
            m.put("unit", blank(p.getC5()));
            m.put("crew", blank(p.getC3()));
            m.put("workTime", blank(p.getC4()));
            m.put("status", blank(p.getStatus()));
            m.put("supervisor", blank(p.getC6()));
            m.put("shiftLabel", d[0]);
            m.put("shiftClass", d[1]);
            /* nilai mentah untuk form ubah — blank() mengganti kosong dengan "—",
               yang tidak boleh ikut tersimpan kembali ke database. */
            m.put("rEmployeeNo", nz(p.getCode()));
            m.put("rPosition", nz(p.getC1()));
            m.put("rCompany", nz(p.getC2()));
            m.put("rCrew", nz(p.getC3()));
            m.put("rWorkTime", nz(p.getC4()));
            m.put("rUnit", nz(p.getC5()));
            m.put("rSupervisor", nz(p.getC6()));
            m.put("rStatus", nz(p.getStatus()));
            rows.add(m);
        }
        model.addAttribute("people", rows);
        model.addAttribute("refCompany",  refOf("COMPANY",  BlimsMasterItem::getC2));
        model.addAttribute("refPosition", refOf("POSITION", BlimsMasterItem::getC1));
        model.addAttribute("refUnit",     refOf("UNIT",     BlimsMasterItem::getC5));
        model.addAttribute("refCrew",     refOf("CREW",     BlimsMasterItem::getC3));
        model.addAttribute("refWorkTime", refOf("WORKTIME", BlimsMasterItem::getC4));
        model.addAttribute("refStatus",   refOf("STATUS",   BlimsMasterItem::getStatus));
        return "blims/mps-manpower";
    }

    /**
     * Kalender jadwal. Tiga tampilan (monthly/weekly/daily) memakai satu route
     * dengan parameter, sehingga tab benar-benar berpindah — bukan tautan mati.
     * Isi tiap tanggal dibaca dari roster MPS_SCHED; selama roster kosong,
     * kerangka kalendernya tetap tampil supaya bentuknya jelas.
     */
    @GetMapping({"/blims/mps/schedule"})
    public String schedule(Model model, Authentication auth, java.security.Principal principal,
                           @RequestParam(required = false) String view,
                           @RequestParam(required = false) String date) {
        common(model, "mps-schedule");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("rosterOptions", rosterOptions());
        model.addAttribute("eventCat", EVENT_CAT);
        model.addAttribute("eventStatus", EVENT_STATUS);
        List<Map<String, Object>> pick = new ArrayList<>();
        for (BlimsMasterItem p : people()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("name", nz(p.getName()));
            pick.add(m);
        }
        model.addAttribute("pickPeople", pick);

        String v = (view == null || view.isEmpty()) ? "month" : view.toLowerCase(Locale.ROOT);
        if (!v.equals("month") && !v.equals("week") && !v.equals("day")) v = "month";
        LocalDate today = LocalDate.now();
        LocalDate anchor = parse(date);
        if (anchor == null) anchor = today;

        /* roster per tanggal: tanggal ISO -> daftar {nama, label, kelas} */
        Map<String, List<Map<String, Object>>> byDate = new LinkedHashMap<>();
        for (BlimsMasterItem p : people()) {
            if ("Inactive".equalsIgnoreCase(p.getStatus())) continue;
            for (BlimsMasterItem s : this.svc.children("MPS_SCHED", p.getId())) {
                String iso = nz(s.getCode()).trim();
                if (iso.isEmpty()) continue;
                String[] d = decode(s.getC1());
                Map<String, Object> e = new LinkedHashMap<>();
                e.put("kind", "roster");
                e.put("name", nz(p.getName()));
                e.put("label", d[0]);
                e.put("cls", d[1]);
                byDate.computeIfAbsent(iso, k -> new ArrayList<>()).add(e);
            }
        }
        /* agenda (MPS_EVENT) ikut tampil di tanggalnya, dan dapat diubah dari kalender */
        List<Map<String, Object>> agenda = new ArrayList<>();
        for (BlimsMasterItem ev : this.svc.masters("MPS_EVENT")) {
            String iso = nz(ev.getC2()).trim();
            if (iso.isEmpty()) continue;
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("kind", "event");
            e.put("id", ev.getId());
            e.put("name", nz(ev.getName()));
            e.put("label", nz(ev.getC1()).isEmpty() ? "Agenda" : ev.getC1());
            e.put("cls", "mps-b-leave");
            e.put("category", nz(ev.getC1()));
            e.put("dateIso", iso);
            e.put("start", nz(ev.getC3()));
            e.put("end", nz(ev.getC4()));
            e.put("location", nz(ev.getC5()));
            e.put("people", nz(ev.getC6()));
            e.put("note", nz(ev.getDescription()));
            e.put("status", nz(ev.getStatus()));
            byDate.computeIfAbsent(iso, k -> new ArrayList<>()).add(e);
            agenda.add(e);
        }

        /* ---------- informasi umum (MPS_INFO) ----------
           Berbeda dari agenda: tidak melekat ke personel, dan boleh diisi siapa
           saja yang login. Info berdurasi lebih dari sehari ditempelkan ke SETIAP
           tanggal dalam rentangnya supaya terlihat di kalender, dengan batas 120
           hari sebagai pengaman kalau ada rentang yang salah isi. */
        List<Map<String, Object>> infoList = new ArrayList<>();
        for (BlimsMasterItem in : this.svc.masters("MPS_INFO")) {
            LocalDate m = parse(nz(in.getC1()));
            if (m == null) continue;
            LocalDate sd = parse(nz(in.getC2()));
            if (sd == null || sd.isBefore(m)) sd = m;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", in.getId());
            row.put("judul", nz(in.getName()));
            row.put("kategori", nz(in.getC3()).isEmpty() ? "Pengumuman" : nz(in.getC3()));
            row.put("mulai", nz(in.getC1()));
            row.put("selesai", sd.toString());
            row.put("isi", nz(in.getDescription()));
            row.put("oleh", nz(in.getC4()));
            row.put("waktu", nz(in.getC5()));
            row.put("bolehUbah", bolehUbahInfo(in, principal, auth));
            long lama = java.time.temporal.ChronoUnit.DAYS.between(m, sd) + 1;
            row.put("lama", lama);
            row.put("berlangsung", !today.isBefore(m) && !today.isAfter(sd));
            row.put("lewat", sd.isBefore(today));
            infoList.add(row);

            LocalDate d = m;
            int pengaman = 0;
            while (!d.isAfter(sd) && pengaman++ < 120) {
                Map<String, Object> e = new LinkedHashMap<>();
                e.put("kind", "info");
                e.put("id", in.getId());
                e.put("name", nz(in.getName()));
                e.put("label", String.valueOf(row.get("kategori")));
                /* kelas sendiri supaya tidak tertukar dengan Business Trip di legenda */
                e.put("cls", "mps-b-info");
                e.put("note", nz(in.getDescription()));
                e.put("oleh", nz(in.getC4()));
                byDate.computeIfAbsent(d.toString(), k -> new ArrayList<>()).add(e);
                d = d.plusDays(1L);
            }
        }
        /* yang sedang berlangsung dulu, lalu yang paling dekat */
        infoList.sort((a, b) -> {
            int ba = Boolean.TRUE.equals(a.get("berlangsung")) ? 0 : (Boolean.TRUE.equals(a.get("lewat")) ? 2 : 1);
            int bb = Boolean.TRUE.equals(b.get("berlangsung")) ? 0 : (Boolean.TRUE.equals(b.get("lewat")) ? 2 : 1);
            if (ba != bb) return Integer.compare(ba, bb);
            return String.valueOf(a.get("mulai")).compareTo(String.valueOf(b.get("mulai")));
        });
        model.addAttribute("infoList", infoList);
        model.addAttribute("infoKategori", INFO_KATEGORI);

        LocalDate from, to;
        String title;
        LocalDate prev, next;
        if (v.equals("day")) {
            from = anchor; to = anchor;
            title = anchor.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", ID));
            prev = anchor.minusDays(1); next = anchor.plusDays(1);
        } else if (v.equals("week")) {
            from = anchor.minusDays((anchor.getDayOfWeek().getValue() + 6) % 7);   /* Senin */
            to = from.plusDays(6);
            title = from.format(DateTimeFormatter.ofPattern("dd MMM", ID)) + " – "
                  + to.format(DateTimeFormatter.ofPattern("dd MMM yyyy", ID));
            prev = from.minusWeeks(1); next = from.plusWeeks(1);
        } else {
            LocalDate first = anchor.withDayOfMonth(1);
            from = first.minusDays((first.getDayOfWeek().getValue() + 6) % 7);     /* mulai Senin */
            LocalDate last = anchor.withDayOfMonth(anchor.lengthOfMonth());
            to = last.plusDays((7 - last.getDayOfWeek().getValue()) % 7);
            title = anchor.format(DateTimeFormatter.ofPattern("MMMM yyyy", ID));
            prev = first.minusMonths(1); next = first.plusMonths(1);
        }

        List<Map<String, Object>> cells = new ArrayList<>();
        int month = anchor.getMonthValue();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("iso", d.toString());
            c.put("day", d.getDayOfMonth());
            c.put("dowLabel", d.format(DateTimeFormatter.ofPattern("EEE", ID)));
            c.put("inMonth", v.equals("month") ? d.getMonthValue() == month : true);
            c.put("today", d.equals(today));
            c.put("items", byDate.getOrDefault(d.toString(), new ArrayList<>()));
            cells.add(c);
        }

        /* agenda yang jatuh pada periode yang sedang ditampilkan — supaya bisa
           diubah/dihapus lewat daftar, tidak hanya lewat badge kecil di kalender */
        List<Map<String, Object>> agendaRange = new ArrayList<>();
        for (Map<String, Object> e : agenda) {
            LocalDate d = parse(String.valueOf(e.get("dateIso")));
            if (d == null || d.isBefore(from) || d.isAfter(to)) continue;
            Map<String, Object> m = new LinkedHashMap<>(e);
            m.put("dateLabel", d.format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", ID)));
            String t1 = String.valueOf(e.get("start")), t2 = String.valueOf(e.get("end"));
            m.put("timeLabel", t1.isEmpty() && t2.isEmpty() ? "—" : (t1 + (t2.isEmpty() ? "" : " - " + t2)));
            agendaRange.add(m);
        }
        agendaRange.sort((a, c) -> String.valueOf(a.get("dateIso")).compareTo(String.valueOf(c.get("dateIso"))));
        model.addAttribute("agendaRange", agendaRange);

        model.addAttribute("view", v);
        /* tanggal acuan tampilan — dipakai form hapus/simpan agar setelah aksi
           pengguna kembali ke periode yang sedang dilihat, bukan lompat ke
           tanggal pertama grid (yang bisa jatuh di bulan sebelumnya). */
        model.addAttribute("anchorIso", anchor.toString());
        model.addAttribute("calTitle", title);
        model.addAttribute("cells", cells);
        model.addAttribute("prevDate", prev.toString());
        model.addAttribute("nextDate", next.toString());
        model.addAttribute("todayIso", today.toString());
        model.addAttribute("hasRoster", !byDate.isEmpty());
        model.addAttribute("dow", Arrays.asList("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"));
        return "blims/mps-schedule";
    }

    /**
     * Section Training DIHAPUS dari module ini atas permintaan client
     * (30 Juli 2026). Rute ini dibiarkan hidup sebagai PENGALIHAN saja supaya
     * tautan atau bookmark lama tidak berujung 404.
     *
     * Data lamanya (blims_master_item module "MPS_TRAINING") TIDAK dihapus --
     * hanya tidak ada lagi halaman yang menampilkannya. Kalau ternyata masih
     * dibutuhkan, halaman + template-nya bisa dipulihkan dari riwayat git.
     *
     * Catatan: kode roster "T" (Training) pada Schedule beserta hitungannya di
     * dashboard TETAP ADA -- itu status ketersediaan orang pada hari tertentu,
     * bukan bagian dari section ini.
     */
    @GetMapping({"/blims/mps/training"})
    public String training() {
        return "redirect:/blims/mps";
    }

    /* ================================================================
       ENTRI DATA. Semua form memakai POST + redirect, dengan pengecekan
       izin di server (bukan sekadar menyembunyikan tombol di layar).
       ================================================================ */

    private String deny(RedirectAttributes ra, String back) {
        ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah data module ini.");
        return "redirect:" + back;
    }

    /* ---------------- personel ---------------- */

    /**
     * Tarik personel laboratorium dari Oracle HR ke MPS_PERSON.
     *
     * Pembagian kepemilikan kolom — ini yang menjaga supaya penyetelan manual
     * tidak hilang setiap kali sinkron:
     *
     *   dari HR (selalu disegarkan) : name, code/NIK, c1 posisi, c5 section,
     *                                 c6 atasan (hasil POS_REPORT_TO)
     *   dikelola lokal (JANGAN diubah): c2 company, c3 crew/shift,
     *                                 c4 work time, status
     *
     * Pencocokan memakai NIK. Orang yang ada di MPS tetapi tidak ada di HR
     * TIDAK dihapus — hanya dihitung dan dilaporkan, karena bisa jadi personel
     * kontrak/pihak ketiga yang memang tidak ada di HR.
     */
    @PostMapping({"/blims/mps/person/sync-hr"})
    public String syncHr(Authentication auth, RedirectAttributes ra) {
        String back = "/blims/mps/manpower";
        if (!canWrite(auth)) return deny(ra, back);

        Map<String, Object> diag = this.hr.diagnosa();
        if (!Boolean.TRUE.equals(diag.get("tersambung"))) {
            ra.addFlashAttribute("err", "Oracle HR tidak bisa dihubungi, jadi tidak ada yang diubah. "
                    + "Cek Administration > Data Karyawan (HR). Pesan: " + diag.get("pesan"));
            return "redirect:" + back;
        }

        List<Map<String, String>> hrRows = this.hr.personilSection(BlimsHrService.SECTION_LAB);
        if (hrRows.isEmpty()) {
            ra.addFlashAttribute("err", "HR tersambung tetapi tidak ada personel di section "
                    + BlimsHrService.SECTION_LAB_NAMA + ", jadi tidak ada yang diubah.");
            return "redirect:" + back;
        }

        /* indeks personel MPS berdasarkan NIK */
        Map<String, BlimsMasterItem> perNik = new LinkedHashMap<>();
        /* indeks cadangan: nama -> baris yang NIK-nya KOSONG. Dipakai supaya baris
           yang kehilangan NIK tidak berubah jadi duplikat saat sinkron. */
        Map<String, BlimsMasterItem> perNama = new LinkedHashMap<>();
        for (BlimsMasterItem p : people()) {
            String k = nz(p.getCode()).trim().toUpperCase(Locale.ROOT);
            if (!k.isEmpty()) {
                perNik.put(k, p);
            } else {
                String n = nz(p.getName()).trim().toUpperCase(Locale.ROOT);
                if (!n.isEmpty()) perNama.putIfAbsent(n, p);
            }
        }

        int baru = 0, diperbarui = 0, samaSaja = 0, dipulihkan = 0;
        for (Map<String, String> h : hrRows) {
            String nik = nz(h.get("nik")).trim();
            if (nik.isEmpty()) continue;
            String nama = nz(h.get("nama")).trim();
            String posisi = nz(h.get("jabatan")).trim();
            String section = nz(h.get("section")).trim();
            String atasan = nz(h.get("atasanNama")).trim();

            BlimsMasterItem p = perNik.get(nik.toUpperCase(Locale.ROOT));
            boolean diangkat = false;
            if (p == null) {
                /* belum cocok lewat NIK: coba nama persis di antara baris tanpa NIK,
                   supaya baris yang NIK-nya terhapus dipulihkan, bukan diduplikasi. */
                BlimsMasterItem tanpaNik = perNama.get(nama.toUpperCase(Locale.ROOT));
                if (tanpaNik != null) {
                    p = tanpaNik;
                    p.setCode(nik);
                    perNik.put(nik.toUpperCase(Locale.ROOT), p);
                    perNama.remove(nama.toUpperCase(Locale.ROOT));
                    diangkat = true;
                }
            }
            if (p == null) {
                p = BlimsMasterItem.builder().module("MPS_PERSON")
                        .orderNo(people().size() + 1).status("Active").build();
                p.setCode(nik);
                p.setName(nama);
                p.setC1(posisi);
                p.setC5(section);
                p.setC6(atasan);
                this.svc.save(p);
                baru++;
            } else {
                boolean ubah = diangkat
                        || !nama.equals(nz(p.getName()).trim())
                        || !posisi.equals(nz(p.getC1()).trim())
                        || !section.equals(nz(p.getC5()).trim())
                        || !atasan.equals(nz(p.getC6()).trim());
                if (ubah) {
                    p.setName(nama);
                    p.setC1(posisi);
                    p.setC5(section);
                    p.setC6(atasan);
                    /* c2 company, c3 crew, c4 work time, dan status SENGAJA tidak disentuh */
                    this.svc.save(p);
                    if (diangkat) dipulihkan++; else diperbarui++;
                } else {
                    samaSaja++;
                }
            }
        }

        /* personel MPS yang tidak ada di HR — tidak dihapus, hanya dilaporkan */
        java.util.Set<String> nikHr = new java.util.LinkedHashSet<>();
        for (Map<String, String> h : hrRows) nikHr.add(nz(h.get("nik")).trim().toUpperCase(Locale.ROOT));
        int diluarHr = 0;
        for (BlimsMasterItem p : people()) {
            String k = nz(p.getCode()).trim().toUpperCase(Locale.ROOT);
            if (k.isEmpty() || !nikHr.contains(k)) diluarHr++;
        }

        StringBuilder pesan = new StringBuilder();
        pesan.append("Sinkron dari Oracle HR section ").append(BlimsHrService.SECTION_LAB_NAMA)
             .append(" selesai: ").append(baru).append(" personel baru, ")
             .append(diperbarui).append(" diperbarui, ")
             .append(samaSaja).append(" sudah sama.");
        if (dipulihkan > 0) {
            pesan.append(" ").append(dipulihkan)
                 .append(" baris yang NIK-nya kosong dipulihkan dan disambungkan kembali ke HR")
                 .append(" (bukan dibuat duplikat).");
        }
        if (diluarHr > 0) {
            pesan.append(" ").append(diluarHr)
                 .append(" personel di MPS tidak ada di HR — dibiarkan, tidak ada yang dihapus.");
        }
        pesan.append(" Shift/crew, work time, company, dan status tidak diubah.");
        ra.addFlashAttribute("msg", pesan.toString());
        return "redirect:" + back;
    }

    @PostMapping({"/blims/mps/person/save"})
    public String savePerson(@RequestParam(required = false) Long id,
                             @RequestParam String name,
                             @RequestParam(required = false) String employeeNo,
                             @RequestParam(required = false) String position,
                             @RequestParam(required = false) String company,
                             @RequestParam(required = false) String unit,
                             @RequestParam(required = false) String crew,
                             @RequestParam(required = false) String workTime,
                             @RequestParam(required = false) String supervisor,
                             @RequestParam(required = false) String status,
                             Authentication auth, RedirectAttributes ra) {
        String back = "/blims/mps/manpower";
        if (!canWrite(auth)) return deny(ra, back);
        if (nz(name).trim().isEmpty()) {
            ra.addFlashAttribute("err", "Nama personel wajib diisi.");
            return "redirect:" + back;
        }
        /* employee number tidak boleh dobel — dicek ke data yang sudah ada */
        String eno = nz(employeeNo).trim();
        if (!eno.isEmpty()) {
            for (BlimsMasterItem p : people()) {
                if (eno.equalsIgnoreCase(nz(p.getCode()).trim())
                        && (id == null || !p.getId().equals(id))) {
                    ra.addFlashAttribute("err", "Employee No. " + eno + " sudah dipakai oleh " + p.getName() + ".");
                    return "redirect:" + back;
                }
            }
        }
        BlimsMasterItem p;
        boolean isNew = id == null;
        if (isNew) {
            p = BlimsMasterItem.builder().module("MPS_PERSON").orderNo(people().size() + 1).build();
        } else {
            p = this.svc.master(id);
            if (p == null || !"MPS_PERSON".equals(p.getModule())) return "redirect:" + back;
        }
        p.setName(nz(name).trim());
        p.setCode(eno);
        p.setC1(nz(position).trim());
        p.setC2(nz(company).trim());
        p.setC3(nz(crew).trim());
        p.setC4(nz(workTime).trim());
        p.setC5(nz(unit).trim());
        p.setC6(nz(supervisor).trim());
        p.setStatus(nz(status).trim().isEmpty() ? "Active" : status.trim());
        this.svc.save(p);
        ra.addFlashAttribute("msg", isNew ? "Personel " + p.getName() + " ditambahkan."
                                          : "Data " + p.getName() + " diperbarui.");
        return "redirect:" + back;
    }

    @PostMapping({"/blims/mps/person/{id}/delete"})
    public String deletePerson(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "/blims/mps/manpower";
        if (!canWrite(auth)) return deny(ra, back);
        BlimsMasterItem p = this.svc.master(id);
        if (p == null || !"MPS_PERSON".equals(p.getModule())) return "redirect:" + back;
        /* roster milik personel ikut dihapus supaya tidak ada baris yatim */
        for (BlimsMasterItem s : new ArrayList<>(this.svc.children("MPS_SCHED", id))) {
            this.svc.deleteMaster(s.getId());
        }
        String nm = nz(p.getName());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Personel " + nm + " beserta rosternya dihapus.");
        return "redirect:" + back;
    }

    /* ---------------- agenda / event ---------------- */

    @PostMapping({"/blims/mps/event/save"})
    public String saveEvent(@RequestParam(required = false) Long id,
                            @RequestParam String title,
                            @RequestParam(required = false) String category,
                            @RequestParam(required = false) String date,
                            @RequestParam(required = false) String start,
                            @RequestParam(required = false) String end,
                            @RequestParam(required = false) String location,
                            @RequestParam(required = false) String people,
                            @RequestParam(required = false) String note,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) String back,
                            Authentication auth, RedirectAttributes ra) {
        String to = nz(back).isEmpty() ? "/blims/mps" : back;
        if (!canWrite(auth)) return deny(ra, to);
        if (nz(title).trim().isEmpty()) {
            ra.addFlashAttribute("err", "Judul agenda wajib diisi.");
            return "redirect:" + to;
        }
        if (parse(date) == null) {
            ra.addFlashAttribute("err", "Tanggal agenda wajib diisi dan harus berupa tanggal yang benar.");
            return "redirect:" + to;
        }
        String t1 = nz(start).trim(), t2 = nz(end).trim();
        if (!t1.isEmpty() && !t2.isEmpty() && t2.compareTo(t1) < 0) {
            ra.addFlashAttribute("err", "Jam selesai tidak boleh lebih awal dari jam mulai.");
            return "redirect:" + to;
        }
        BlimsMasterItem e;
        boolean isNew = id == null;
        if (isNew) {
            e = BlimsMasterItem.builder().module("MPS_EVENT").build();
        } else {
            e = this.svc.master(id);
            if (e == null || !"MPS_EVENT".equals(e.getModule())) return "redirect:" + to;
        }
        e.setName(nz(title).trim());
        e.setC1(nz(category).trim());
        e.setC2(nz(date).trim());
        e.setC3(t1);
        e.setC4(t2);
        e.setC5(nz(location).trim());
        e.setC6(nz(people).trim());
        e.setDescription(nz(note).trim());
        e.setStatus(nz(status).trim().isEmpty() ? "Planned" : status.trim());
        this.svc.save(e);
        ra.addFlashAttribute("msg", isNew ? "Agenda \"" + e.getName() + "\" ditambahkan."
                                          : "Agenda \"" + e.getName() + "\" diperbarui.");
        return "redirect:" + to;
    }

    @PostMapping({"/blims/mps/event/{id}/delete"})
    public String deleteEvent(@PathVariable Long id,
                              @RequestParam(required = false) String back,
                              Authentication auth, RedirectAttributes ra) {
        String to = nz(back).isEmpty() ? "/blims/mps" : back;
        if (!canWrite(auth)) return deny(ra, to);
        BlimsMasterItem e = this.svc.master(id);
        if (e == null || !"MPS_EVENT".equals(e.getModule())) return "redirect:" + to;
        String nm = nz(e.getName());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Agenda \"" + nm + "\" dihapus.");
        return "redirect:" + to;
    }

    /* ---------------- roster ---------------- */

    /**
     * Mengisi roster satu personel untuk satu tanggal atau satu rentang tanggal.
     * Kode kosong berarti menghapus roster pada tanggal tersebut, sehingga
     * pengguna bisa membatalkan tanpa perlu menu terpisah.
     */
    @PostMapping({"/blims/mps/roster/save"})
    public String saveRoster(@RequestParam Long personId,
                             @RequestParam String date,
                             @RequestParam(required = false) String dateTo,
                             @RequestParam(required = false) String code,
                             @RequestParam(required = false) String view,
                             Authentication auth, RedirectAttributes ra) {
        String to = "/blims/mps/schedule?view=" + (nz(view).isEmpty() ? "month" : view) + "&date=" + nz(date);
        if (!canWrite(auth)) return deny(ra, to);

        BlimsMasterItem person = this.svc.master(personId);
        if (person == null || !"MPS_PERSON".equals(person.getModule())) {
            ra.addFlashAttribute("err", "Personel tidak ditemukan.");
            return "redirect:" + to;
        }
        LocalDate from = parse(date);
        if (from == null) {
            ra.addFlashAttribute("err", "Tanggal mulai wajib diisi.");
            return "redirect:" + to;
        }
        LocalDate until = parse(dateTo);
        if (until == null) until = from;
        if (until.isBefore(from)) {
            ra.addFlashAttribute("err", "Tanggal akhir tidak boleh sebelum tanggal mulai.");
            return "redirect:" + to;
        }
        if (from.plusDays(365).isBefore(until)) {
            ra.addFlashAttribute("err", "Rentang tanggal maksimal satu tahun.");
            return "redirect:" + to;
        }
        String c = nz(code).trim().toUpperCase(Locale.ROOT);
        if (!c.isEmpty() && !CODE.containsKey(c)) {
            ra.addFlashAttribute("err", "Kode jadwal tidak dikenal.");
            return "redirect:" + to;
        }

        int set = 0, cleared = 0;
        for (LocalDate d = from; !d.isAfter(until); d = d.plusDays(1)) {
            String iso = d.toString();
            BlimsMasterItem found = null;
            for (BlimsMasterItem s : this.svc.children("MPS_SCHED", personId)) {
                if (iso.equals(nz(s.getCode()).trim())) { found = s; break; }
            }
            if (c.isEmpty()) {
                if (found != null) { this.svc.deleteMaster(found.getId()); cleared++; }
                continue;
            }
            if (found == null) {
                found = BlimsMasterItem.builder().module("MPS_SCHED").parentId(personId).code(iso).build();
            }
            found.setC1(c);
            this.svc.save(found);
            set++;
        }
        ra.addFlashAttribute("msg", c.isEmpty()
                ? cleared + " hari roster " + person.getName() + " dikosongkan."
                : set + " hari roster " + person.getName() + " diisi " + CODE.get(c)[0] + ".");
        return "redirect:" + to;
    }

    /* Endpoint tulis untuk Training sudah dihapus bersama section-nya. */

    /* ---------------- nilai referensi (isi dropdown) ---------------- */

    /* ---------------- informasi umum di kalender ---------------- */

    /**
     * Tambah/ubah informasi umum. SENGAJA hanya butuh login, bukan canWrite:
     * client meminta "bebas siapa aja bisa isi". Pengubahan dibatasi ke pembuatnya
     * atau ADMIN/MANAGER lewat {@link #bolehUbahInfo}.
     */
    @PostMapping({"/blims/mps/info/save"})
    public String saveInfo(@RequestParam(required = false) Long id,
                           @RequestParam String judul,
                           @RequestParam(required = false) String kategori,
                           @RequestParam String mulai,
                           @RequestParam(required = false) String selesai,
                           @RequestParam(required = false) String isi,
                           Authentication auth, java.security.Principal principal,
                           RedirectAttributes ra) {
        String back = "/blims/mps/schedule";
        if (auth == null) return deny(ra, back);
        if (nz(judul).trim().isEmpty()) {
            ra.addFlashAttribute("err", "Judul informasi wajib diisi.");
            return "redirect:" + back;
        }
        LocalDate m = parse(nz(mulai));
        if (m == null) {
            ra.addFlashAttribute("err", "Tanggal mulai wajib diisi dan harus berupa tanggal yang benar.");
            return "redirect:" + back;
        }
        LocalDate sd = parse(nz(selesai));
        if (sd != null && sd.isBefore(m)) {
            ra.addFlashAttribute("err", "Tanggal selesai tidak boleh sebelum tanggal mulai.");
            return "redirect:" + back;
        }
        BlimsMasterItem in;
        boolean isNew = id == null;
        if (isNew) {
            in = BlimsMasterItem.builder().module("MPS_INFO").build();
            in.setC4(principal != null ? principal.getName() : "");
            in.setC5(java.time.LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        } else {
            in = this.svc.master(id);
            if (in == null || !"MPS_INFO".equals(in.getModule())) return "redirect:" + back;
            if (!bolehUbahInfo(in, principal, auth)) {
                ra.addFlashAttribute("err", "Informasi ini dibuat " + blank(in.getC4())
                        + ", jadi hanya dia atau Manager/Admin yang boleh mengubahnya.");
                return "redirect:" + back;
            }
        }
        in.setName(nz(judul).trim());
        in.setC1(nz(mulai).trim());
        in.setC2(sd == null ? nz(mulai).trim() : nz(selesai).trim());
        in.setC3(nz(kategori).trim().isEmpty() ? "Pengumuman" : nz(kategori).trim());
        in.setDescription(nz(isi).trim());
        in.setStatus("Active");
        this.svc.save(in);
        ra.addFlashAttribute("msg", "Informasi \"" + in.getName() + "\" "
                + (isNew ? "ditambahkan ke kalender." : "diperbarui."));
        return "redirect:" + back;
    }

    @PostMapping({"/blims/mps/info/{id}/delete"})
    public String deleteInfo(@PathVariable Long id, Authentication auth,
                             java.security.Principal principal, RedirectAttributes ra) {
        String back = "/blims/mps/schedule";
        if (auth == null) return deny(ra, back);
        BlimsMasterItem in = this.svc.master(id);
        if (in == null || !"MPS_INFO".equals(in.getModule())) return "redirect:" + back;
        if (!bolehUbahInfo(in, principal, auth)) {
            ra.addFlashAttribute("err", "Informasi ini dibuat " + blank(in.getC4())
                    + ", jadi hanya dia atau Manager/Admin yang boleh menghapusnya.");
            return "redirect:" + back;
        }
        String nm = nz(in.getName());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Informasi \"" + nm + "\" dihapus.");
        return "redirect:" + back;
    }

    /* ---------------- ketidakhadiran & pengganti ---------------- */

    /**
     * Catat ketidakhadiran seseorang beserta penggantinya.
     *
     * Penggantinya boleh dibiarkan kosong — dashboard akan menampilkannya sebagai
     * "belum ada pengganti" beserta USULAN atasannya (dari POS_REPORT_TO di Oracle
     * HR). Usulan itu tidak pernah disimpan otomatis: menentukan pengganti adalah
     * keputusan orang, bukan sistem.
     */
    @PostMapping({"/blims/mps/ganti/save"})
    public String saveGanti(@RequestParam(required = false) Long id,
                            @RequestParam Long personId,
                            @RequestParam(required = false) Long penggantiId,
                            @RequestParam(required = false) String jenis,
                            @RequestParam String mulai,
                            @RequestParam(required = false) String selesai,
                            @RequestParam(required = false) String catatan,
                            Authentication auth, java.security.Principal principal,
                            RedirectAttributes ra) {
        String back = "/blims/mps";
        if (!canWrite(auth)) return deny(ra, back);

        BlimsMasterItem orang = this.svc.master(personId);
        if (orang == null || !"MPS_PERSON".equals(orang.getModule())) {
            ra.addFlashAttribute("err", "Personel tidak ditemukan.");
            return "redirect:" + back;
        }
        LocalDate m = parse(nz(mulai));
        if (m == null) {
            ra.addFlashAttribute("err", "Tanggal mulai wajib diisi dan harus berupa tanggal yang benar.");
            return "redirect:" + back;
        }
        LocalDate sd = parse(nz(selesai));
        if (sd != null && sd.isBefore(m)) {
            ra.addFlashAttribute("err", "Tanggal selesai tidak boleh sebelum tanggal mulai.");
            return "redirect:" + back;
        }
        BlimsMasterItem peng = null;
        if (penggantiId != null) {
            peng = this.svc.master(penggantiId);
            if (peng == null || !"MPS_PERSON".equals(peng.getModule())) {
                ra.addFlashAttribute("err", "Personel pengganti tidak ditemukan.");
                return "redirect:" + back;
            }
            if (peng.getId().equals(orang.getId())) {
                ra.addFlashAttribute("err", "Pengganti tidak boleh orang yang sama.");
                return "redirect:" + back;
            }
        }

        BlimsMasterItem g;
        boolean isNew = id == null;
        if (isNew) {
            g = BlimsMasterItem.builder().module("MPS_GANTI").build();
        } else {
            g = this.svc.master(id);
            if (g == null || !"MPS_GANTI".equals(g.getModule())) return "redirect:" + back;
        }
        String jn = nz(jenis).trim().isEmpty() ? "Cuti" : nz(jenis).trim();
        g.setParentId(orang.getId());
        g.setName(jn + " \u2014 " + nz(orang.getName()));
        g.setC1(peng == null ? "" : String.valueOf(peng.getId()));
        g.setC2(jn);
        g.setC3(nz(mulai).trim());
        g.setC4(sd == null ? nz(mulai).trim() : nz(selesai).trim());
        g.setC5(peng == null ? "" : nz(peng.getName()));
        g.setC6(principal != null ? principal.getName() : "");
        g.setDescription(nz(catatan).trim());
        g.setStatus("Active");
        this.svc.save(g);

        ra.addFlashAttribute("msg", (isNew ? "Ketidakhadiran " : "Catatan ")
                + nz(orang.getName()) + " (" + jn + ") "
                + (isNew ? "dicatat" : "diperbarui") + "."
                + (peng == null ? " Pengganti belum ditentukan." : " Pengganti: " + nz(peng.getName()) + "."));
        return "redirect:" + back;
    }

    @PostMapping({"/blims/mps/ganti/{id}/delete"})
    public String deleteGanti(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "/blims/mps";
        if (!canWrite(auth)) return deny(ra, back);
        BlimsMasterItem g = this.svc.master(id);
        if (g == null || !"MPS_GANTI".equals(g.getModule())) return "redirect:" + back;
        String nm = nz(g.getName());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Catatan \"" + nm + "\" dihapus.");
        return "redirect:" + back;
    }

    @PostMapping({"/blims/mps/ref/save"})
    public String saveRef(@RequestParam String group,
                          @RequestParam String value,
                          Authentication auth, RedirectAttributes ra) {
        String back = "/blims/mps/manpower";
        if (!canWrite(auth)) return deny(ra, back);
        String g = nz(group).trim().toUpperCase(Locale.ROOT);
        String v = nz(value).trim();
        if (!REF_GROUP.contains(g) || v.isEmpty()) {
            ra.addFlashAttribute("err", "Grup dan nilai referensi wajib diisi dengan benar.");
            return "redirect:" + back;
        }
        for (BlimsMasterItem r : this.svc.masters("MPS_REF")) {
            if (g.equalsIgnoreCase(nz(r.getC1())) && v.equalsIgnoreCase(nz(r.getName()))) {
                ra.addFlashAttribute("err", "Nilai \"" + v + "\" sudah ada pada grup " + g + ".");
                return "redirect:" + back;
            }
        }
        this.svc.save(BlimsMasterItem.builder().module("MPS_REF").c1(g).name(v).status("Active").build());
        ra.addFlashAttribute("msg", "Nilai \"" + v + "\" ditambahkan ke grup " + g + ".");
        return "redirect:" + back;
    }

    @PostMapping({"/blims/mps/ref/{id}/delete"})
    public String deleteRef(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "/blims/mps/manpower";
        if (!canWrite(auth)) return deny(ra, back);
        BlimsMasterItem r = this.svc.master(id);
        if (r == null || !"MPS_REF".equals(r.getModule())) return "redirect:" + back;
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Nilai referensi dihapus.");
        return "redirect:" + back;
    }
}
