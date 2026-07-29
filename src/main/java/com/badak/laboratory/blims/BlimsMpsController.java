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

    public BlimsMpsController(BlimsService svc) {
        this.svc = svc;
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
    static final List<String> EVENT_CAT = List.of(
            "Meeting", "Training", "Audit", "Sampling", "Maintenance",
            "Kalibrasi", "Kunjungan", "Lainnya");
    static final List<String> EVENT_STATUS = List.of("Planned", "Ongoing", "Completed", "Cancelled");
    static final List<String> PERSON_STATUS = List.of("Active", "Inactive");
    static final List<String> TRAIN_STATUS = List.of("Planned", "Completed", "Cancelled");
    /** grup nilai referensi yang boleh dikelola dari halaman Manpower */
    static final List<String> REF_GROUP = List.of("COMPANY", "POSITION", "UNIT", "CREW", "WORKTIME", "STATUS");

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
    public String schedule(Model model, Authentication auth,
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
        model.addAttribute("dow", List.of("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min"));
        return "blims/mps-schedule";
    }

    /**
     * Training modul ini menyimpan pelaksanaannya (jadwal, peserta, sertifikat).
     * Rencana kebutuhan training tahunan (TNA) tetap di QMS supaya tidak ada
     * dua daftar yang berbeda.
     *   MPS_TRAINING : name=judul, c1=penyelenggara, c2=tgl mulai, c3=tgl selesai,
     *                  c4=lokasi, c5=peserta, c6=no. sertifikat, description=catatan,
     *                  status=Planned/Completed/Cancelled
     */
    @GetMapping({"/blims/mps/training"})
    public String training(Model model, Authentication auth) {
        common(model, "mps-training");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("trainStatus", TRAIN_STATUS);
        model.addAttribute("todayIso", LocalDate.now().toString());

        LocalDate today = LocalDate.now();
        List<Map<String, Object>> upcoming = new ArrayList<>();
        List<Map<String, Object>> history = new ArrayList<>();
        int cert = 0;

        for (BlimsMasterItem t : this.svc.masters("MPS_TRAINING")) {
            LocalDate start = parse(t.getC2());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("title", nz(t.getName()));
            m.put("organizer", blank(t.getC1()));
            m.put("startIso", nz(t.getC2()));
            m.put("endIso", nz(t.getC3()));
            m.put("dateLabel", start == null ? "—" : start.format(DateTimeFormatter.ofPattern("dd MMM yyyy", ID)));
            m.put("location", blank(t.getC4()));
            m.put("people", blank(t.getC5()));
            m.put("cert", blank(t.getC6()));
            m.put("certRaw", nz(t.getC6()));
            m.put("note", blank(t.getDescription()));
            m.put("noteRaw", nz(t.getDescription()));
            m.put("organizerRaw", nz(t.getC1()));
            m.put("locationRaw", nz(t.getC4()));
            m.put("peopleRaw", nz(t.getC5()));
            m.put("status", nz(t.getStatus()));
            if (!nz(t.getC6()).isEmpty()) cert++;

            boolean done = "Completed".equalsIgnoreCase(nz(t.getStatus()))
                    || (start != null && start.isBefore(today) && !"Cancelled".equalsIgnoreCase(nz(t.getStatus())));
            if (done) history.add(m); else upcoming.add(m);
        }
        upcoming.sort((a, b) -> String.valueOf(a.get("startIso")).compareTo(String.valueOf(b.get("startIso"))));
        history.sort((a, b) -> String.valueOf(b.get("startIso")).compareTo(String.valueOf(a.get("startIso"))));

        model.addAttribute("upcoming", upcoming);
        model.addAttribute("history", history);
        Map<String, Object> ts = new LinkedHashMap<>();
        ts.put("planned", upcoming.size());
        ts.put("done", history.size());
        ts.put("cert", cert);
        model.addAttribute("ts", ts);
        return "blims/mps-training";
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

    /* ---------------- training ---------------- */

    @PostMapping({"/blims/mps/training/save"})
    public String saveTraining(@RequestParam(required = false) Long id,
                               @RequestParam String title,
                               @RequestParam(required = false) String organizer,
                               @RequestParam(required = false) String start,
                               @RequestParam(required = false) String end,
                               @RequestParam(required = false) String location,
                               @RequestParam(required = false) String people,
                               @RequestParam(required = false) String cert,
                               @RequestParam(required = false) String note,
                               @RequestParam(required = false) String status,
                               Authentication auth, RedirectAttributes ra) {
        String back = "/blims/mps/training";
        if (!canWrite(auth)) return deny(ra, back);
        if (nz(title).trim().isEmpty()) {
            ra.addFlashAttribute("err", "Judul training wajib diisi.");
            return "redirect:" + back;
        }
        if (parse(start) == null) {
            ra.addFlashAttribute("err", "Tanggal mulai wajib diisi dan harus berupa tanggal yang benar.");
            return "redirect:" + back;
        }
        LocalDate e1 = parse(start), e2 = parse(end);
        if (e2 != null && e2.isBefore(e1)) {
            ra.addFlashAttribute("err", "Tanggal selesai tidak boleh sebelum tanggal mulai.");
            return "redirect:" + back;
        }
        BlimsMasterItem t;
        boolean isNew = id == null;
        if (isNew) {
            t = BlimsMasterItem.builder().module("MPS_TRAINING").build();
        } else {
            t = this.svc.master(id);
            if (t == null || !"MPS_TRAINING".equals(t.getModule())) return "redirect:" + back;
        }
        t.setName(nz(title).trim());
        t.setC1(nz(organizer).trim());
        t.setC2(nz(start).trim());
        t.setC3(nz(end).trim());
        t.setC4(nz(location).trim());
        t.setC5(nz(people).trim());
        t.setC6(nz(cert).trim());
        t.setDescription(nz(note).trim());
        t.setStatus(nz(status).trim().isEmpty() ? "Planned" : status.trim());
        this.svc.save(t);
        ra.addFlashAttribute("msg", isNew ? "Training \"" + t.getName() + "\" ditambahkan."
                                          : "Training \"" + t.getName() + "\" diperbarui.");
        return "redirect:" + back;
    }

    @PostMapping({"/blims/mps/training/{id}/delete"})
    public String deleteTraining(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "/blims/mps/training";
        if (!canWrite(auth)) return deny(ra, back);
        BlimsMasterItem t = this.svc.master(id);
        if (t == null || !"MPS_TRAINING".equals(t.getModule())) return "redirect:" + back;
        String nm = nz(t.getName());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Training \"" + nm + "\" dihapus.");
        return "redirect:" + back;
    }

    /* ---------------- nilai referensi (isi dropdown) ---------------- */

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
