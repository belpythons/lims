package com.badak.laboratory.blims;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.badak.laboratory.service.LdapService;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.Arrays;

/**
 * Module "Manpower & Schedule" — TERPISAH dari Laboratory Data.
 *
 * Rombak jadi 3 dashboard (planning: docs/PLANNING-ROMBAK-MPS-3-DASHBOARD.md):
 *   1. /mps            — tren kategori, shift hari ini/besok, kandidat prioritas agenda
 *   2. /mps/manpower   — grid personel x tanggal (drag-select untuk isi roster) + counter tahunan
 *   3. /mps/agenda     — daftar & registrasi agenda, status sudah/belum diregistrasi personel
 *
 * Fitur "Cuti & Pengganti" (MPS_GANTI) dan "Informasi Umum" (MPS_INFO) dari
 * versi sebelumnya DIHAPUS dari UI (tidak ada di spek 3 dashboard). Baris data
 * lamanya TIDAK dihapus dari basis data -- hanya tidak ada lagi halaman yang
 * membacanya, sama seperti keputusan client untuk section Training sebelumnya.
 *
 * Penyimpanan tetap memakai tabel generik blims_master_item (tanpa perubahan skema):
 *   MPS_PERSON : name=nama, code=employeeNo, c1=posisi, c2=perusahaan,
 *                c3=crew, c4=workTime, c5=unit/area, c6=supervisor, status=Active/Inactive
 *   MPS_SCHED  : parentId=id personel, code=tanggal ISO, c1=kode roster (P/S/M/O/L/B/C/T/A/V/E/SJ)
 *   MPS_EVENT  : name=judul, c1=kategori, c2=tanggal ISO, c3=jam mulai, c4=jam selesai,
 *                c5=lokasi, c6=personel, description=catatan, status, num1=durasi (hari)
 *   MPS_REF    : daftar nilai (crew, work time, dst) -> c1=grup, name=nilai
 */
@Controller
public class BlimsMpsController {

    private final BlimsService svc;
    /** boleh null: halaman ini tetap berfungsi penuh tanpa LDAP. */
    private final LdapService ldap;

    @Autowired
    public BlimsMpsController(BlimsService svc, LdapService ldap) {
        this.svc = svc;
        this.ldap = ldap;
    }

    /** dipakai uji: tanpa LDAP, pencarian personel hanya mengembalikan daftar kosong. */
    public BlimsMpsController(BlimsService svc) {
        this(svc, null);
    }

    /* ---------- pemetaan kode roster -> label yang dipahami user ----------
       Legend B/C/L/T/A/V/E/SJ diambil dari spreadsheet manning, warnanya
       PERSIS warna conditional-formatting spreadsheet sumber (permintaan
       client): setiap indikator kode kini punya kelas & warna sendiri,
       tidak lagi berbagi kelas dengan kode lain (P/S/M/O tetap warna lama,
       dan P/S/M sengaja TANPA warna atas permintaan client).
       Kode mentah TIDAK pernah ditampilkan langsung ke user. */
    private static final Map<String, String[]> CODE = new LinkedHashMap<>();
    static {
        CODE.put("P",  new String[]{"Morning",       "mps-b-morning"});
        CODE.put("S",  new String[]{"Evening",       "mps-b-evening"});
        CODE.put("M",  new String[]{"Night",         "mps-b-night"});
        CODE.put("O",  new String[]{"Off",           "mps-b-off"});
        CODE.put("L",  new String[]{"Leave",         "mps-i-l"});
        CODE.put("B",  new String[]{"Business Trip", "mps-i-b"});
        CODE.put("C",  new String[]{"Medical",       "mps-i-c"});
        CODE.put("T",  new String[]{"Training",      "mps-i-t"});
        CODE.put("A",  new String[]{"Dispen",        "mps-i-a"});
        CODE.put("V",  new String[]{"Overtime",      "mps-i-v"});
        CODE.put("E",  new String[]{"Emergency",     "mps-i-e"});
        CODE.put("SJ", new String[]{"SJ Hari Libur",  "mps-i-sj"});
    }

    /** 9 kode indikator kehadiran (bukan kode shift P/S/M/O) — urutan sesuai spreadsheet manning.
        "" (kosong) mewakili kategori "blank"/PERSONAL-DISP: hari yang sudah lewat tanpa kode roster sama sekali. */
    private static final List<String> INDICATOR_CODES =
            Arrays.asList("B", "C", "L", "T", "A", "", "V", "E", "SJ");

    /** Urutan section (Work Time) pada grid Manpower — sesuai tata letak roster manning client. */
    private static final List<String> SECTION_ORDER =
            Arrays.asList("Daily", "Shift A", "Shift B", "Shift C", "Shift D");

    private static final Locale ID = new Locale("id", "ID");

    /* ---------- pilihan yang dipakai form input ---------- */
    static final List<String> PERSON_STATUS = Arrays.asList("Active", "Inactive");

    /** Hak tulis mengikuti pola module lain; peran laboratorium ikut disertakan. */
    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_SUPERVISOR")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    /** daftar kode roster untuk dropdown & legenda: {kode, label, kelas warna} — 12 kode (P/S/M/O + 9 indikator) */
    static List<String[]> rosterOptions() {
        List<String[]> out = new ArrayList<>();
        for (Map.Entry<String, String[]> e : CODE.entrySet()) {
            out.add(new String[]{e.getKey(), e.getValue()[0], e.getValue()[1]});
        }
        return out;
    }

    /** legenda 9 kode indikator untuk chip/legend & header counter: {kode tampil, label, kelas warna} */
    static List<String[]> indicatorLegend() {
        List<String[]> out = new ArrayList<>();
        for (String c : INDICATOR_CODES) {
            out.add(c.isEmpty()
                    ? new String[]{"blank", "Personal / Disp", "mps-i-blank"}
                    : new String[]{c, CODE.get(c)[0], CODE.get(c)[1]});
        }
        return out;
    }

    private static String[] decode(String code) {
        if (code == null) return new String[]{"—", "mps-b-off"};
        String[] v = CODE.get(code.trim().toUpperCase(Locale.ROOT));
        // kode yang tidak dikenal tidak ditebak — ditampilkan apa adanya sebagai "tidak dikenal"
        return v != null ? v : new String[]{"Kode: " + code.trim(), "mps-b-off"};
    }

    private List<BlimsMasterItem> people() {
        return this.svc.masters("MPS_PERSON");
    }

    private List<BlimsMasterItem> activePeople() {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem p : people()) {
            if (!"Inactive".equalsIgnoreCase(p.getStatus())) out.add(p);
        }
        return out;
    }

    /**
     * Hari libur nasional, dipetakan tanggal ISO -> nama liburnya.
     *
     * <p>revisi48-25sep: daftarnya SENGAJA tidak dikunci di program. Tanggal
     * merah berubah tiap tahun dan ditetapkan lewat SKB tiga menteri, jadi
     * mengunciya di kode berarti halaman ini basi tiap Januari. Disimpan sebagai
     * MPS_REF grup HOLIDAY -- pola yang sudah dipakai modul ini untuk
     * CREW/POSITION/UNIT/WORKTIME, jadi tanpa tabel maupun pola baru.
     * name = tanggal ISO (yyyy-MM-dd), description = nama liburnya.
     */
    Map<String, String> holidays() {
        Map<String, String> out = new LinkedHashMap<>();
        for (BlimsMasterItem r : this.svc.masters("MPS_REF")) {
            if (!"HOLIDAY".equalsIgnoreCase(nz(r.getC1()))) continue;
            String iso = nz(r.getName()).trim();
            if (iso.isEmpty()) continue;
            String nama = nz(r.getDescription()).trim();
            out.put(iso, nama.isEmpty() ? "Hari libur nasional" : nama);
        }
        return out;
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
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "maintenance-manpower");
        model.addAttribute("active", active);
    }

    /**
     * Rekap kode indikator (B/C/L/T/A/blank/V/E/SJ) satu personel untuk satu tahun.
     * "blank" dihitung dari hari yang SUDAH LEWAT tanpa baris MPS_SCHED sama sekali
     * (tahun depan tidak dihitung sama sekali karena belum ada satu hari pun yang lewat).
     */
    private Map<String, Integer> annualIndicatorCounts(Long personId, int year, LocalDate today) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String c : INDICATOR_CODES) out.put(c, 0);
        Set<String> withRow = new HashSet<>();
        for (BlimsMasterItem s : this.svc.children("MPS_SCHED", personId)) {
            LocalDate d = parse(s.getCode());
            if (d == null || d.getYear() != year) continue;
            withRow.add(s.getCode());
            String c = nz(s.getC1()).trim().toUpperCase(Locale.ROOT);
            if (out.containsKey(c)) out.merge(c, 1, Integer::sum);
        }
        LocalDate start = LocalDate.of(year, 1, 1);
        LocalDate end = year < today.getYear() ? LocalDate.of(year, 12, 31)
                : (year > today.getYear() ? start.minusDays(1) : today);
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            if (!withRow.contains(d.toString())) out.merge("", 1, Integer::sum);
        }
        return out;
    }

    /** Personel dikelompokkan menurut kode roster (P/S/M/O) pada satu tanggal;
        yang kodenya salah satu indikator (tidak bertugas) masuk "notOnDuty" tersendiri. */
    private Map<String, Object> shiftBuckets(List<BlimsMasterItem> ppl, LocalDate date) {
        String iso = date.toString();
        Map<String, List<Map<String, Object>>> buckets = new LinkedHashMap<>();
        for (String k : Arrays.asList("P", "S", "M", "O")) buckets.put(k, new ArrayList<>());
        List<Map<String, Object>> notOnDuty = new ArrayList<>();
        for (BlimsMasterItem p : ppl) {
            String code = null;
            for (BlimsMasterItem s : this.svc.children("MPS_SCHED", p.getId())) {
                if (iso.equals(s.getCode())) { code = s.getC1(); break; }
            }
            String c = nz(code).trim().toUpperCase(Locale.ROOT);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", p.getName());
            row.put("initials", initials(p.getName()));
            row.put("position", nz(p.getC1()));
            if (buckets.containsKey(c)) {
                buckets.get(c).add(row);
            } else if (!c.isEmpty()) {
                row.put("label", decode(c)[0]);
                notOnDuty.add(row);
            }
            /* kode kosong (belum ada roster sama sekali) tidak dihitung di mana pun */
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("pagi", buckets.get("P"));
        out.put("siang", buckets.get("S"));
        out.put("malam", buckets.get("M"));
        out.put("off", buckets.get("O"));
        out.put("notOnDuty", notOnDuty);
        return out;
    }

    /* ================================================================
       DASHBOARD 1 — /mps
       Tren kategori, shift hari ini & besok, kandidat prioritas agenda.
       ================================================================ */
    @GetMapping({"/mps"})
    public String dashboard(Model model, Authentication auth) {
        common(model, "mps-dashboard");
        model.addAttribute("canWrite", canWrite(auth));

        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        model.addAttribute("todayLabel",
                today.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", ID)));
        model.addAttribute("tomorrowLabel",
                tomorrow.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", ID)));

        List<BlimsMasterItem> ppl = activePeople();
        model.addAttribute("totalPersonel", ppl.size());

        model.addAttribute("shiftToday", shiftBuckets(ppl, today));
        model.addAttribute("shiftTomorrow", shiftBuckets(ppl, tomorrow));

        /* ---------- tren kategori indikator, tahun berjalan ---------- */
        int year = today.getYear();
        Map<String, Integer> trend = new LinkedHashMap<>();
        for (String c : INDICATOR_CODES) trend.put(c, 0);
        for (BlimsMasterItem p : ppl) {
            Map<String, Integer> pc = annualIndicatorCounts(p.getId(), year, today);
            for (String c : INDICATOR_CODES) trend.merge(c, pc.get(c), Integer::sum);
        }
        List<Map<String, Object>> trendRows = new ArrayList<>();
        for (String c : INDICATOR_CODES) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("code", c.isEmpty() ? "blank" : c);
            row.put("label", c.isEmpty() ? "Personal / Disp" : CODE.get(c)[0]);
            row.put("count", trend.get(c));
            trendRows.add(row);
        }
        trendRows.sort((a, b) -> Integer.compare((Integer) b.get("count"), (Integer) a.get("count")));
        model.addAttribute("trendYear", year);
        model.addAttribute("trendRows", trendRows);
        int trendMax = 1;
        for (Map<String, Object> r : trendRows) trendMax = Math.max(trendMax, (Integer) r.get("count"));
        model.addAttribute("trendMax", trendMax);

        /* ---------- kandidat prioritas agenda berikutnya ----------
           Personel yang paling jarang muncul di field Personnel agenda tahun ini
           (termasuk 0x) diutamakan -- supaya beban keikutsertaan tidak menumpuk
           di orang yang sama terus-menerus. */
        Map<Long, Integer> muncul = new LinkedHashMap<>();
        for (BlimsMasterItem p : ppl) muncul.put(p.getId(), 0);
        for (BlimsMasterItem ev : this.svc.masters("MPS_EVENT")) {
            LocalDate d = parse(ev.getC2());
            if (d == null || d.getYear() != year) continue;
            String peopleRaw = nz(ev.getC6()).trim();
            if (peopleRaw.isEmpty()) continue;
            for (String bagian : peopleRaw.split("[,;/]")) {
                String nama = bagian.trim();
                if (nama.isEmpty()) continue;
                for (BlimsMasterItem p : ppl) {
                    if (nama.equalsIgnoreCase(nz(p.getName()).trim())) {
                        muncul.merge(p.getId(), 1, Integer::sum);
                    }
                }
            }
        }
        List<Map<String, Object>> kandidat = new ArrayList<>();
        for (BlimsMasterItem p : ppl) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", p.getId());
            row.put("name", p.getName());
            row.put("initials", initials(p.getName()));
            row.put("position", nz(p.getC1()));
            row.put("count", muncul.getOrDefault(p.getId(), 0));
            kandidat.add(row);
        }
        kandidat.sort((a, b) -> Integer.compare((Integer) a.get("count"), (Integer) b.get("count")));
        model.addAttribute("kandidatPrioritas", kandidat.size() > 5 ? kandidat.subList(0, 5) : kandidat);

        return "blims/mps-dashboard";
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

    private static YearMonth parseYearMonth(String s, YearMonth def) {
        try { return (s == null || s.trim().isEmpty()) ? def : YearMonth.parse(s.trim()); }
        catch (Exception e) { return def; }
    }

    /** Satu baris personel pada grid Manpower: identitas, sel per tanggal, dan counter tahunan. */
    private Map<String, Object> personRow(BlimsMasterItem p, List<Map<String, Object>> days, int tahun, LocalDate today) {
        Map<String, String> byDate = new LinkedHashMap<>();
        for (BlimsMasterItem s : this.svc.children("MPS_SCHED", p.getId())) {
            byDate.put(nz(s.getCode()), nz(s.getC1()));
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("isGroup", false);
        row.put("id", p.getId());
        row.put("name", nz(p.getName()));
        row.put("initials", initials(p.getName()));
        row.put("position", nz(p.getC1()));
        row.put("employeeNo", blank(p.getCode()));
        /* nilai mentah untuk form ubah — blank() mengganti kosong dengan "—",
           yang tidak boleh ikut tersimpan kembali ke database. */
        row.put("rEmployeeNo", nz(p.getCode()));
        row.put("rPosition", nz(p.getC1()));
        row.put("rCompany", nz(p.getC2()));
        row.put("rCrew", nz(p.getC3()));
        row.put("rWorkTime", nz(p.getC4()));
        row.put("rUnit", nz(p.getC5()));
        row.put("rSupervisor", nz(p.getC6()));
        row.put("rStatus", nz(p.getStatus()));

        List<Map<String, Object>> cells = new ArrayList<>();
        for (Map<String, Object> d : days) {
            String iso = (String) d.get("iso");
            String code = byDate.get(iso);
            String[] dd = decode(code);
            Map<String, Object> cell = new LinkedHashMap<>();
            cell.put("iso", iso);
            cell.put("code", nz(code));
            cell.put("label", code == null ? "" : dd[0]);
            /* revisi48-25sep butir 5: akhir pekan dan tanggal merah diberi latar
               abu-abu sampai ke SELnya, bukan hanya di baris judul tanggal. Kelas
               kode roster tetap ikut supaya warna kodenya tidak hilang. */
            String cls = code == null ? "" : dd[1];
            if (Boolean.TRUE.equals(d.get("weekend")) || Boolean.TRUE.equals(d.get("holiday"))) {
                cls = (cls + " mps-gweekend").trim();
            }
            cell.put("cls", cls);
            cell.put("holidayName", d.get("holidayName"));
            cells.add(cell);
        }
        row.put("cells", cells);

        Map<String, Integer> counts = annualIndicatorCounts(p.getId(), tahun, today);
        List<Map<String, Object>> counters = new ArrayList<>();
        for (String c : INDICATOR_CODES) {
            Map<String, Object> cc = new LinkedHashMap<>();
            cc.put("count", counts.get(c));
            counters.add(cc);
        }
        row.put("counters", counters);
        return row;
    }

    /* ================================================================
       DASHBOARD 2 — /mps/manpower
       Grid personel (baris) x tanggal sebulan (kolom), drag-select untuk isi
       roster, plus counter tahunan 9 kode indikator di ujung kanan tabel.
       ================================================================ */
    @GetMapping({"/mps/manpower"})
    public String manpower(Model model, Authentication auth,
                           @RequestParam(required = false) String month,
                           @RequestParam(required = false) Integer year,
                           @RequestParam(required = false) String filter,
                           @RequestParam(required = false) String pane) {
        common(model, "mps-manpower");
        model.addAttribute("canWrite", canWrite(auth));
        /* revisi48-25sep: panel aktif ikut dibawa di tautan ganti bulan/tahun.
           Tanpa ini, menekan panah bulan saat sedang di Manpower memuat ulang
           halaman tanpa parameter pane dan layarnya memantul balik ke Agenda. */
        model.addAttribute("pane", "manpower".equals(nz(pane)) ? "manpower" : "agenda");
        model.addAttribute("personStatus", PERSON_STATUS);
        model.addAttribute("rosterOptions", rosterOptions());
        model.addAttribute("indicatorLegend", indicatorLegend());
        model.addAttribute("refCompany",  refOf("COMPANY",  BlimsMasterItem::getC2));
        model.addAttribute("refPosition", refOf("POSITION", BlimsMasterItem::getC1));
        model.addAttribute("refUnit",     refOf("UNIT",     BlimsMasterItem::getC5));
        model.addAttribute("refCrew",     refOf("CREW",     BlimsMasterItem::getC3));
        model.addAttribute("refWorkTime", refOf("WORKTIME", BlimsMasterItem::getC4));
        model.addAttribute("refStatus",   refOf("STATUS",   BlimsMasterItem::getStatus));
        /* revisi48-25sep butir 3: Work Time jadi pilihan lima kelompok, bukan
           teks bebas -- supaya orang bisa langsung diisikan ke Daily/Shift A-D.
           Nilai lama di luar daftar tetap ikut agar data lama tidak hilang. */
        LinkedHashSet<String> pilihanSection = new LinkedHashSet<>(SECTION_ORDER);
        pilihanSection.addAll(refOf("WORKTIME", BlimsMasterItem::getC4));
        model.addAttribute("sections", new ArrayList<>(pilihanSection));
        /* daftar hari libur untuk layar pengelolanya (admin) */
        List<Map<String, Object>> daftarLibur = new ArrayList<>();
        for (BlimsMasterItem r : this.svc.masters("MPS_REF")) {
            if (!"HOLIDAY".equalsIgnoreCase(nz(r.getC1()))) continue;
            Map<String, Object> h = new LinkedHashMap<>();
            h.put("id", r.getId());
            h.put("iso", nz(r.getName()));
            h.put("nama", nz(r.getDescription()));
            daftarLibur.add(h);
        }
        daftarLibur.sort((x, y) -> String.valueOf(x.get("iso")).compareTo(String.valueOf(y.get("iso"))));
        model.addAttribute("holidayList", daftarLibur);

        LocalDate today = LocalDate.now();
        YearMonth ym = parseYearMonth(month, YearMonth.from(today));
        int tahun = year != null ? year : ym.getYear();

        Map<String, String> libur = holidays();
        List<Map<String, Object>> days = new ArrayList<>();
        for (int d = 1; d <= ym.lengthOfMonth(); d++) {
            LocalDate ld = ym.atDay(d);
            String iso = ld.toString();
            Map<String, Object> c = new LinkedHashMap<>();
            c.put("day", d);
            c.put("iso", iso);
            c.put("dow", ld.format(DateTimeFormatter.ofPattern("EEE", ID)));
            c.put("weekend", ld.getDayOfWeek() == DayOfWeek.SATURDAY || ld.getDayOfWeek() == DayOfWeek.SUNDAY);
            /* tanggal merah diperlakukan sama dengan akhir pekan di layar:
               kelas abu-abu yang sama, ditambah nama liburnya di tooltip */
            c.put("holiday", libur.containsKey(iso));
            c.put("holidayName", libur.get(iso));
            c.put("today", ld.equals(today));
            days.add(c);
        }
        model.addAttribute("days", days);
        model.addAttribute("monthTitle", ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", ID)));
        model.addAttribute("monthIso", ym.toString());
        model.addAttribute("prevMonth", ym.minusMonths(1).toString());
        model.addAttribute("nextMonth", ym.plusMonths(1).toString());
        model.addAttribute("tahun", tahun);
        model.addAttribute("prevTahun", tahun - 1);
        model.addAttribute("nextTahun", tahun + 1);

        /* Personel dikelompokkan per section (Work Time) dan diberi baris judul
           section (DAILY/SHIFT A/B/C/D) di depan anggotanya, sesuai tata letak
           roster manning yang diminta client. Urutan ANGGOTA dalam satu section
           mengikuti orderNo (urutan dibuat), bukan diurutkan ulang di sini. */
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, List<BlimsMasterItem>> bySection = new LinkedHashMap<>();
        for (String g : SECTION_ORDER) bySection.put(g, new ArrayList<>());
        List<BlimsMasterItem> lainnya = new ArrayList<>();
        for (BlimsMasterItem p : activePeople()) {
            String wt = nz(p.getC4()).trim();
            List<BlimsMasterItem> bucket = bySection.get(wt);
            (bucket != null ? bucket : lainnya).add(p);
        }
        for (String g : SECTION_ORDER) {
            List<BlimsMasterItem> members = bySection.get(g);
            if (members.isEmpty()) continue;
            Map<String, Object> header = new LinkedHashMap<>();
            header.put("isGroup", true);
            header.put("label", g.toUpperCase(Locale.ROOT));
            rows.add(header);
            for (BlimsMasterItem p : members) rows.add(personRow(p, days, tahun, today));
        }
        if (!lainnya.isEmpty()) {
            Map<String, Object> header = new LinkedHashMap<>();
            header.put("isGroup", true);
            header.put("label", "LAINNYA");
            rows.add(header);
            for (BlimsMasterItem p : lainnya) rows.add(personRow(p, days, tahun, today));
        }
        model.addAttribute("rows", rows);

        populateAgendaData(model, filter);

        return "blims/mps-manpower";
    }

    /* ================================================================
       DASHBOARD 3 — /mps/agenda
       Tabel agenda ditempatkan menjadi satu di /blims/mps/manpower tepat di
       bawah tabel manpower. Endpoint ini dialihkan ke /mps/manpower#agenda
       supaya bookmark & tautan lama tetap bekerja tanpa 404.
       ================================================================ */
    @GetMapping({"/mps/agenda"})
    public String agenda(@RequestParam(required = false) String filter) {
        String f = nz(filter).trim().toLowerCase(Locale.ROOT);
        if (f.equals("sudah") || f.equals("belum")) {
            return "redirect:/mps/manpower?filter=" + f + "#agenda";
        }
        return "redirect:/mps/manpower#agenda";
    }

    private void populateAgendaData(Model model, String filter) {
        model.addAttribute("todayIso", LocalDate.now().toString());

        String f = nz(filter).trim().toLowerCase(Locale.ROOT);
        if (!f.equals("sudah") && !f.equals("belum")) f = "semua";
        model.addAttribute("filter", f);

        List<Map<String, Object>> list = new ArrayList<>();
        int sudah = 0, belum = 0;
        for (BlimsMasterItem e : this.svc.masters("MPS_EVENT")) {
            LocalDate d = parse(e.getC2());
            if (d == null) continue;
            int durasi = e.getNum1() == null ? 1 : Math.max(1, e.getNum1().intValue());
            LocalDate akhir = d.plusDays(durasi - 1L);
            boolean assigned = !nz(e.getC6()).trim().isEmpty();
            if (assigned) sudah++; else belum++;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("title", nz(e.getName()));
            m.put("category", nz(e.getC1()));
            m.put("dateIso", nz(e.getC2()));
            m.put("durasi", durasi);
            m.put("start", nz(e.getC3()));
            m.put("end", nz(e.getC4()));
            m.put("locationRaw", nz(e.getC5()));
            m.put("peopleRaw", nz(e.getC6()));
            m.put("noteRaw", nz(e.getDescription()));
            m.put("dateLabel", d.format(DateTimeFormatter.ofPattern("dd MMM yyyy", ID)));
            m.put("rangeLabel", durasi <= 1 ? d.format(DateTimeFormatter.ofPattern("dd MMM yyyy", ID))
                    : d.format(DateTimeFormatter.ofPattern("dd MMM", ID)) + " – "
                            + akhir.format(DateTimeFormatter.ofPattern("dd MMM yyyy", ID)));
            String t1 = nz(e.getC3()), t2 = nz(e.getC4());
            m.put("timeLabel", t1.isEmpty() && t2.isEmpty() ? "—" : (t1 + (t2.isEmpty() ? "" : " - " + t2)));
            m.put("location", blank(e.getC5()));
            m.put("people", blank(e.getC6()));
            m.put("status", nz(e.getStatus()));
            m.put("assigned", assigned);
            m.put("note", blank(e.getDescription()));
            m.put("sort", d);
            list.add(m);
        }
        list.sort((a, b) -> ((LocalDate) a.get("sort")).compareTo((LocalDate) b.get("sort")));

        List<Map<String, Object>> shown = new ArrayList<>();
        for (Map<String, Object> m : list) {
            if (f.equals("sudah") && !Boolean.TRUE.equals(m.get("assigned"))) continue;
            if (f.equals("belum") && Boolean.TRUE.equals(m.get("assigned"))) continue;
            shown.add(m);
        }
        model.addAttribute("agenda", shown);
        model.addAttribute("allAgenda", list);
        model.addAttribute("totalAgenda", list.size());
        model.addAttribute("sudahCount", sudah);
        model.addAttribute("belumCount", belum);
    }

    /**
     * Section Training DIHAPUS dari module ini atas permintaan client
     * (30 Juli 2026). Rute ini dibiarkan hidup sebagai PENGALIHAN saja supaya
     * tautan atau bookmark lama tidak berujung 404.
     *
     * Data lamanya (blims_master_item module "MPS_TRAINING") TIDAK dihapus --
     * hanya tidak ada lagi halaman yang menampilkannya.
     */
    @GetMapping({"/mps/training"})
    public String training() {
        return "redirect:/mps";
    }

    /**
     * Route lama /mps/schedule (kalender bulan/minggu/hari, roster, informasi
     * umum) DIGANTI Dashboard 2 (grid) + Dashboard 3 (agenda) per rombak 3
     * dashboard. Dibiarkan sebagai pengalihan supaya tautan lama tidak 404.
     */
    @GetMapping({"/mps/schedule"})
    public String scheduleRedirect() {
        return "redirect:/mps/manpower";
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

    @PostMapping({"/mps/person/save"})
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
        String back = "/mps/manpower";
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

    /* ---------- hari libur nasional (revisi #48 butir 5 & 10) ---------- */

    @PostMapping({"/mps/holiday/save"})
    public String saveHoliday(@RequestParam String tanggal,
                              @RequestParam(required = false) String nama,
                              @RequestParam(required = false) String back,
                              Authentication auth, RedirectAttributes ra) {
        String kembali = nz(back).isEmpty() ? "/mps/manpower" : back;
        if (!canWrite(auth)) return deny(ra, kembali);
        String iso = nz(tanggal).trim();
        try {
            LocalDate.parse(iso);
        } catch (Exception e) {
            ra.addFlashAttribute("err", "Tanggal tidak valid. Gunakan format yyyy-MM-dd.");
            return "redirect:" + kembali;
        }
        for (BlimsMasterItem r : this.svc.masters("MPS_REF")) {
            if ("HOLIDAY".equalsIgnoreCase(nz(r.getC1())) && iso.equals(nz(r.getName()))) {
                ra.addFlashAttribute("err", "Tanggal " + iso + " sudah terdaftar sebagai hari libur.");
                return "redirect:" + kembali;
            }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("MPS_REF").c1("HOLIDAY").name(iso)
                .description(nz(nama).trim().isEmpty() ? "Hari libur nasional" : nz(nama).trim())
                .status("Active").build());
        ra.addFlashAttribute("msg", "Hari libur " + iso + " ditambahkan.");
        return "redirect:" + kembali;
    }

    @PostMapping({"/mps/holiday/{id}/delete"})
    public String deleteHoliday(@PathVariable Long id,
                                @RequestParam(required = false) String back,
                                Authentication auth, RedirectAttributes ra) {
        String kembali = nz(back).isEmpty() ? "/mps/manpower" : back;
        if (!canWrite(auth)) return deny(ra, kembali);
        BlimsMasterItem r = this.svc.master(id);
        /* modul DAN grup wajib diperiksa: MPS_REF menampung CREW, POSITION, UNIT,
           dan WORKTIME sekaligus -- tanpa ini sebuah id acak bisa menghapus
           nilai rujukan modul ini yang lain. */
        if (r == null || !"MPS_REF".equals(r.getModule())
                || !"HOLIDAY".equalsIgnoreCase(nz(r.getC1()))) {
            ra.addFlashAttribute("err", "Hari libur tidak ditemukan.");
            return "redirect:" + kembali;
        }
        String iso = nz(r.getName());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Hari libur " + iso + " dihapus.");
        return "redirect:" + kembali;
    }

    /* ---------- pencarian personel di LDAP (revisi #48 butir 2) ---------- */

    /**
     * Mencari pekerja di LDAP untuk mengisi Nama, Employee No., dan Posisi.
     *
     * <p>HANYA MEMBACA. Mekanisme login dan konfigurasi ldap.* tidak disentuh --
     * halaman ini memakai layanan yang sudah ada untuk menyalin datanya saja.
     * Kalau LDAP mati, isian manual di modal tetap bisa dipakai seperti biasa.
     */
    @GetMapping({"/mps/ldap/cari"})
    @ResponseBody
    public List<Map<String, String>> cariLdap(@RequestParam(required = false) String q,
                                              Authentication auth) {
        if (!canWrite(auth) || this.ldap == null) return new ArrayList<>();
        try {
            return this.ldap.searchUsers(nz(q));
        } catch (Exception e) {
            /* pencarian gagal tidak boleh menjatuhkan halaman -- modal cukup
               menampilkan "tidak ada hasil" dan isian manual tetap jalan */
            return new ArrayList<>();
        }
    }

    @PostMapping({"/mps/person/{id}/delete"})
    public String deletePerson(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "/mps/manpower";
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

    @PostMapping({"/mps/event/save"})
    public String saveEvent(@RequestParam(required = false) Long id,
                            @RequestParam String title,
                            @RequestParam(required = false) String category,
                            @RequestParam(required = false) String date,
                            @RequestParam(required = false) Integer durasi,
                            @RequestParam(required = false) String start,
                            @RequestParam(required = false) String end,
                            @RequestParam(required = false) String location,
                            @RequestParam(required = false) String people,
                            @RequestParam(required = false) String note,
                            @RequestParam(required = false) String status,
                            @RequestParam(required = false) String back,
                            Authentication auth, RedirectAttributes ra) {
        String to = nz(back).isEmpty() ? "/mps/manpower#agenda" : back;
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
        int dur = durasi == null ? 1 : Math.max(1, durasi);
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
        e.setNum1((double) dur);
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

    @PostMapping({"/mps/event/{id}/delete"})
    public String deleteEvent(@PathVariable Long id,
                              @RequestParam(required = false) String back,
                              Authentication auth, RedirectAttributes ra) {
        String to = nz(back).isEmpty() ? "/mps/manpower#agenda" : back;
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
     * pengguna bisa membatalkan tanpa perlu menu terpisah. Dipakai oleh
     * drag-select pada grid Dashboard 2 (Manpower).
     */
    @PostMapping({"/mps/roster/save"})
    public String saveRoster(@RequestParam Long personId,
                             @RequestParam String date,
                             @RequestParam(required = false) String dateTo,
                             @RequestParam(required = false) String code,
                             @RequestParam(required = false) String month,
                             @RequestParam(required = false) Integer year,
                             Authentication auth, RedirectAttributes ra) {
        String to = "/mps/manpower?month=" + nz(month) + "&year=" + (year == null ? "" : year);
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
}
