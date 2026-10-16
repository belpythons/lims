package com.badak.laboratory.blims;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Shift Report - Laboratory &rarr; Shift Report.
 *
 * <p>Ringkasan operasional lab per shift (Morning / Evening / Night) untuk satu
 * tanggal: sample yang diambil, yang masih pending, yang sudah dianalisa,
 * persentase On&nbsp;Time Completion, siapa supervisor &amp; personel yang bertugas,
 * serta rekap hasil on-spec / off-spec hari itu. Halaman detail per shift
 * menampilkan seluruh hasil analisa pada rentang jam shift tersebut plus catatan
 * serah-terima (handover) ke shift berikutnya.
 *
 * <p><b>SEMUA ANGKA DIHITUNG DARI DATA YANG SUDAH ADA</b> - tidak ada satu pun
 * nilai contoh/dummy:
 * <ul>
 *   <li>Sample &amp; jam sampling: {@link BlimsSample#getDateOfSampling()} +
 *       {@code timeSampled} (fallback {@code registeredAt} kalau jam tidak diisi).</li>
 *   <li>Hasil analisa: {@link BlimsSampleTest#getEnteredAt()} - inilah penentu
 *       sebuah hasil masuk shift yang mana.</li>
 *   <li>Batas spec on/off: master {@code TEST} kolom {@code num1} (min) /
 *       {@code num2} (max) / {@code c4} (satuan) - sumber yang sama persis dengan
 *       yang dipakai halaman Approval &amp; Report, supaya tidak ada dua versi
 *       kebenaran.</li>
 *   <li>Supervisor &amp; personel shift: roster MPS ({@code MPS_SCHED} kode P/S/M per
 *       tanggal) + {@code MPS_PERSON} (c1 jabatan, c3 crew, c5 unit, c6 atasan).</li>
 * </ul>
 *
 * <p><b>Downtime dan instrument health SENGAJA TIDAK ditampilkan</b> - client
 * eksplisit menyatakan keduanya tidak diperlukan di sini.
 *
 * <p>Catatan handover disimpan di tabel generik {@code blims_master_item} modul
 * {@code SHIFT_HANDOVER} (tanpa tabel baru): {@code code}={@code yyyy-MM-dd|KODE},
 * {@code c1}=kode shift, {@code c2}=penulis, {@code c3}=waktu simpan,
 * {@code description}=isi catatan.
 */
@Controller
@RequestMapping(value={"/laboratory/shift-report"})
public class BlimsShiftReportController {

    /**
     * Definisi shift: {kode roster MPS, label, jam mulai, jam selesai}.
     *
     * <p>Kode P/S/M sengaja disamakan dengan roster MPS yang sudah dipakai
     * (P=Morning, S=Evening, M=Night) supaya satu tanggal cuma punya satu
     * kebenaran soal siapa bertugas di shift mana.
     *
     * <p>Batas jamnya mengikuti pola 3-shift 8 jam yang konsisten dengan waktu
     * sampling yang sudah ada di aplikasi (07:30 / 15:30 / 23:30). Jamnya
     * DITAMPILKAN di halaman supaya kalau ternyata beda dengan praktik lapangan,
     * langsung kelihatan dan bisa dikoreksi di satu tempat ini saja.
     */
    static final String[][] SHIFTS = {
        {"P", "Morning", "07:00", "15:00"},
        {"S", "Evening", "15:00", "23:00"},
        {"M", "Night",   "23:00", "07:00"}
    };

    private static final String MOD_HANDOVER = "SHIFT_HANDOVER";

    /**
     * Personel Bertugas yang diisi supervisor (16-10, permintaan Lab):
     * code=yyyy-MM-dd|KODE shift, name=nama, c1=badge (NIK), c2=jabatan,
     * c3=keterangan (KETERANGAN_PERSONEL), c4=diisi oleh, c5=waktu, orderNo.
     */
    static final String MOD_PERSONEL = "SHIFT_PERSON";
    static final List<String> KETERANGAN_PERSONEL = java.util.Arrays.asList(
            "On Schedule", "Overtime", "Business", "Training", "Leave", "Sick");
    private static final Pattern TIME_RE = Pattern.compile("(\\d{1,2})[:.](\\d{2})");
    private static final Pattern NUM_RE  = Pattern.compile("[-+]?[0-9]*\\.?[0-9]+");
    private static final DateTimeFormatter TGL_ID =
            DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", new Locale("id", "ID"));
    private static final DateTimeFormatter JAM = DateTimeFormatter.ofPattern("HH:mm");

    private final BlimsService svc;
    private final BlimsSpecTitik specTitik;

    public BlimsShiftReportController(BlimsService svc, BlimsSpecTitik specTitik) {
        this.specTitik = specTitik;
        this.svc = svc;
    }

    /* ===================== halaman ringkasan ===================== */

    @GetMapping(value={"", "/"})
    public String index(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
                        Model model) {
        LocalDate day = date != null ? date : LocalDate.now();
        this.addCommon(model, day);

        Map<String, BlimsMasterItem> testMaster = this.testMasterByCode();
        List<BlimsSample> pool = this.samplePool(day);
        List<BlimsSampleTest> tests = this.svc.allTests();
        Map<Long, List<BlimsSampleTest>> bySample = groupBySample(tests);

        List<Map<String, Object>> shifts = new ArrayList<Map<String, Object>>();
        for (String[] def : SHIFTS) {
            shifts.add(this.ringkasShift(def, day, pool, tests, bySample, testMaster, false));
        }
        model.addAttribute("shifts", shifts);

        // Rekap spec untuk SELURUH HARI KERJA - permintaan client: "offspec sample
        // hari itu apa aja dan on spec nya apa aja".
        //
        // "Sehari" di sini = GABUNGAN KETIGA SHIFT (mulai Morning 07:00 sampai Night
        // berakhir 07:00 keesokan hari), BUKAN kalender 00:00-24:00. Kalau memakai
        // kalender, angkanya tidak akan pernah cocok dengan penjumlahan per shift:
        // hasil yang dimasukkan pukul 00:00-07:00 masuk hitungan kalender hari ini
        // tapi secara shift milik Night KEMARIN. Sempat terlihat nyata saat
        // verifikasi (17 Jul 2026: KPI "8 hasil" vs rincian spec 4+10+4=18).
        LocalDateTime[] wPagi = window(day, "P");
        LocalDateTime[] wMalam = window(day, "M");
        model.addAttribute("periodeLabel",
                wPagi[0].format(JAM) + " hari ini s/d " + wMalam[1].format(JAM) + " besok (3 shift)");
        Map<String, Object> spec = this.rekapSpec(tests, testMaster, wPagi[0], wMalam[1]);
        model.addAttribute("offSpecRows", spec.get("off"));
        model.addAttribute("onSpecRows",  spec.get("on"));
        model.addAttribute("offSpecCount", spec.get("offCount"));
        model.addAttribute("onSpecCount",  spec.get("onCount"));
        model.addAttribute("tanpaSpecCount", spec.get("tanpaCount"));

        int totHasil = 0, totPending = 0, totSample = 0;
        for (Map<String, Object> s : shifts) {
            totHasil  += (Integer) s.get("hasilCount");
            totPending += (Integer) s.get("pendingCount");
            totSample += (Integer) s.get("sampleCount");
        }
        model.addAttribute("totHasil", totHasil);
        model.addAttribute("totPending", totPending);
        model.addAttribute("totSample", totSample);
        return "blims/shift-report";
    }

    /* ===================== halaman detail + handover ===================== */

    @GetMapping(value={"/{kode}"})
    public String detail(@PathVariable String kode,
                         @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
                         Model model) {
        String[] def = defOf(kode);
        if (def == null) return "redirect:/laboratory/shift-report";
        LocalDate day = date != null ? date : LocalDate.now();
        this.addCommon(model, day);

        Map<String, BlimsMasterItem> testMaster = this.testMasterByCode();
        List<BlimsSample> pool = this.samplePool(day);
        List<BlimsSampleTest> tests = this.svc.allTests();
        Map<Long, List<BlimsSampleTest>> bySample = groupBySample(tests);

        Map<String, Object> s = this.ringkasShift(def, day, pool, tests, bySample, testMaster, true);
        model.addAttribute("s", s);
        model.addAttribute("kode", def[0]);

        LocalDateTime[] w = window(day, def[0]);
        Map<String, Object> spec = this.rekapSpec(tests, testMaster, w[0], w[1]);
        model.addAttribute("offSpecRows", spec.get("off"));
        model.addAttribute("onSpecRows",  spec.get("on"));

        // catatan handover yang sudah tersimpan (kalau ada)
        BlimsMasterItem h = this.handoverItem(day, def[0]);
        model.addAttribute("handoverText", h != null ? nz(h.getDescription()) : "");
        model.addAttribute("handoverBy",   h != null ? nz(h.getC2()) : "");
        model.addAttribute("handoverAt",   h != null ? nz(h.getC3()) : "");
        model.addAttribute("personel", this.personel(day, def[0]));
        model.addAttribute("keteranganPersonel", KETERANGAN_PERSONEL);
        model.addAttribute("bolehIsiPersonel", bolehIsiPersonel());
        return "blims/shift-report-detail";
    }

    /* ===================== Personel Bertugas (isian supervisor) ===================== */

    private List<BlimsMasterItem> personel(LocalDate day, String kode) {
        String k = day.toString() + "|" + kode;
        List<BlimsMasterItem> out = new ArrayList<BlimsMasterItem>();
        for (BlimsMasterItem m : this.svc.masters(MOD_PERSONEL)) {
            if (k.equals(m.getCode())) out.add(m);
        }
        out.sort(java.util.Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return out;
    }

    /** Supervisor (atau manajer / admin) yang mengisi personel bertugas. */
    static boolean bolehIsiPersonel() {
        org.springframework.security.core.Authentication a =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (a == null || !a.isAuthenticated()) return false;
        return a.getAuthorities().stream().anyMatch(x -> "ROLE_ADMIN".equals(x.getAuthority())
                || "ROLE_MANAGER".equals(x.getAuthority()) || "ROLE_SUPERVISOR".equals(x.getAuthority()));
    }

    @PostMapping(value={"/personel"})
    public String simpanPersonel(@RequestParam String kode,
                                 @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
                                 @RequestParam(required=false) Long id,
                                 @RequestParam(required=false) String nama,
                                 @RequestParam(required=false) String badge,
                                 @RequestParam(required=false) String jabatan,
                                 @RequestParam(required=false) String keterangan,
                                 Principal principal, RedirectAttributes ra) {
        String[] def = defOf(kode);
        if (def == null) return "redirect:/laboratory/shift-report";
        String balik = "redirect:/laboratory/shift-report/" + def[0] + "?date=" + date;
        if (!bolehIsiPersonel()) {
            ra.addFlashAttribute("flashError", "Personel bertugas hanya bisa diisi supervisor.");
            return balik;
        }
        if (nz(nama).isEmpty()) {
            ra.addFlashAttribute("flashError", "Pilih nama personel dulu.");
            return balik;
        }
        String ket = KETERANGAN_PERSONEL.contains(nz(keterangan)) ? nz(keterangan) : KETERANGAN_PERSONEL.get(0);
        String k = date.toString() + "|" + def[0];
        BlimsMasterItem p = id != null ? this.svc.master(id) : null;
        if (p != null && (!MOD_PERSONEL.equals(p.getModule()) || !k.equals(p.getCode()))) p = null;
        if (p == null) {
            for (BlimsMasterItem x : this.personel(date, def[0])) {
                boolean samaBadge = !nz(badge).isEmpty() && nz(badge).equalsIgnoreCase(nz(x.getC1()));
                if (samaBadge || nz(nama).equalsIgnoreCase(nz(x.getName()))) {
                    ra.addFlashAttribute("flashError", nz(nama) + " sudah tercatat di shift ini - ubah keterangannya di barisnya.");
                    return balik;
                }
            }
            p = BlimsMasterItem.builder().module(MOD_PERSONEL).code(k)
                    .orderNo(this.personel(date, def[0]).size() + 1).status("Active").build();
        }
        p.setName(nz(nama));
        p.setC1(nz(badge));
        p.setC2(nz(jabatan));
        p.setC3(ket);
        p.setC4(principal != null ? principal.getName() : "admin");
        p.setC5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        this.svc.save(p);
        ra.addFlashAttribute("flash", nz(nama) + " (" + ket + ") tersimpan di personel shift " + def[1] + ".");
        return balik;
    }

    @PostMapping(value={"/personel/{id}/hapus"})
    public String hapusPersonel(@PathVariable Long id, @RequestParam String kode,
                                @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
                                RedirectAttributes ra) {
        String[] def = defOf(kode);
        if (def == null) return "redirect:/laboratory/shift-report";
        String balik = "redirect:/laboratory/shift-report/" + def[0] + "?date=" + date;
        if (!bolehIsiPersonel()) {
            ra.addFlashAttribute("flashError", "Personel bertugas hanya bisa diubah supervisor.");
            return balik;
        }
        BlimsMasterItem p = this.svc.master(id);
        if (p != null && MOD_PERSONEL.equals(p.getModule())) {
            this.svc.deleteMaster(id);
            ra.addFlashAttribute("flash", nz(p.getName()) + " dihapus dari personel shift ini.");
        }
        return balik;
    }

    @PostMapping(value={"/handover"})
    public String saveHandover(@RequestParam String kode,
                               @RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
                               @RequestParam(required=false) String catatan,
                               Principal principal, RedirectAttributes ra) {
        String[] def = defOf(kode);
        if (def == null) return "redirect:/laboratory/shift-report";

        String isi = catatan != null ? catatan.trim() : "";
        BlimsMasterItem h = this.handoverItem(date, def[0]);

        // Mengosongkan catatan = MENGHAPUS barisnya, bukan menyimpan baris kosong.
        // Kalau tidak, baris sisa itu tetap memunculkan jejak "Terakhir disimpan
        // <waktu> oleh <orang>" padahal isinya sudah tidak ada - terbaca seolah
        // shift itu menyerahkan catatan kosong, bukan tidak punya catatan.
        if (isi.isEmpty()) {
            if (h != null) this.svc.deleteMaster(h.getId());
            ra.addFlashAttribute("flash", "Catatan handover shift " + def[1] + " dikosongkan.");
            return "redirect:/laboratory/shift-report/" + def[0] + "?date=" + date;
        }

        if (h == null) {
            h = BlimsMasterItem.builder()
                    .module(MOD_HANDOVER)
                    .code(date.toString() + "|" + def[0])
                    .build();
        }
        h.setName("Handover " + def[1] + " " + date);
        h.setC1(def[0]);
        h.setC2(principal != null ? principal.getName() : "admin");
        h.setC3(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        h.setDescription(isi);
        h.setStatus("Active");
        this.svc.save(h);

        ra.addFlashAttribute("flash", "Catatan handover shift " + def[1] + " tersimpan.");
        return "redirect:/laboratory/shift-report/" + def[0] + "?date=" + date;
    }

    /* ===================== inti perhitungan ===================== */

    /**
     * Ringkasan satu shift. {@code rinci=true} menambahkan daftar baris lengkap
     * (hasil analisa + pending + personel) untuk halaman detail; halaman ringkasan
     * cuma perlu angka + cuplikan.
     */
    private Map<String, Object> ringkasShift(String[] def, LocalDate day,
                                             List<BlimsSample> pool,
                                             List<BlimsSampleTest> tests,
                                             Map<Long, List<BlimsSampleTest>> bySample,
                                             Map<String, BlimsMasterItem> testMaster,
                                             boolean rinci) {
        LocalDateTime[] w = window(day, def[0]);
        Map<String, Object> o = new LinkedHashMap<String, Object>();
        o.put("kode", def[0]);
        o.put("label", def[1]);
        o.put("jam", def[2] + " – " + def[3]);
        o.put("mulai", def[2]);
        o.put("selesai", def[3]);
        o.put("lewatTengahMalam", Boolean.valueOf(def[0].equals("M")));
        o.put("sedangBerjalan", Boolean.valueOf(within(LocalDateTime.now(), w)));

        // --- sample yang DIAMBIL pada rentang jam shift ini ---
        List<BlimsSample> milik = new ArrayList<BlimsSample>();
        for (BlimsSample s : pool) {
            if (within(samplingTs(s), w)) milik.add(s);
        }
        o.put("sampleCount", Integer.valueOf(milik.size()));

        // --- pending: belum tuntas sampai Approved/Reported ---
        List<Map<String, Object>> pendingRows = new ArrayList<Map<String, Object>>();
        for (BlimsSample s : milik) {
            if (selesai(s.getStatus())) continue;
            Map<String, Object> r = new LinkedHashMap<String, Object>();
            r.put("id", s.getId());
            r.put("kode", nz(s.getSampleCode()));
            r.put("substance", nz(s.getSubstanceCode()));
            r.put("status", nz(s.getStatus()));
            r.put("analyst", nz(s.getAnalyst()));
            r.put("prioritas", Boolean.valueOf(s.isHighPriority()));
            LocalDateTime tgt = targetTs(s);
            r.put("target", tgt == null ? "-"
                    : tgt.format(DateTimeFormatter.ofPattern("dd MMM HH:mm", new Locale("id", "ID"))));
            r.put("telat", Boolean.valueOf(tgt != null && LocalDateTime.now().isAfter(tgt)));
            pendingRows.add(r);
        }
        o.put("pendingCount", Integer.valueOf(pendingRows.size()));
        o.put("pendingRows", rinci ? pendingRows : head(pendingRows, 5));
        o.put("pendingLebih", Integer.valueOf(Math.max(0, pendingRows.size() - 5)));

        // --- hasil analisa yang DIMASUKKAN pada rentang jam shift ini ---
        List<Map<String, Object>> hasilRows = new ArrayList<Map<String, Object>>();
        LinkedHashSet<String> sampleDianalisa = new LinkedHashSet<String>();
        LinkedHashSet<String> analis = new LinkedHashSet<String>();
        int off = 0, on = 0, tanpa = 0;
        for (BlimsSampleTest t : tests) {
            if (!within(t.getEnteredAt(), w)) continue;
            BlimsSample s = t.getSample();
            if (s != null) sampleDianalisa.add(nz(s.getSampleCode()));
            if (!nz(t.getEnteredBy()).isEmpty()) analis.add(nz(t.getEnteredBy()));

            BlimsMasterItem tm = this.specTitik.efektif(testMaster.get(nz(t.getTestCode())), t);
            String kelas = klasifikasiSpec(tm, t.getResult());
            if ("off".equals(kelas)) off++; else if ("on".equals(kelas)) on++; else tanpa++;

            if (rinci) {
                Map<String, Object> r = new LinkedHashMap<String, Object>();
                r.put("sampleId", s != null ? s.getId() : null);
                r.put("sample", s != null ? nz(s.getSampleCode()) : "-");
                r.put("substance", s != null ? nz(s.getSubstanceCode()) : "-");
                r.put("param", nz(t.getTestCode()));
                r.put("hasil", nz(t.getResult()));
                r.put("satuan", satuan(tm, t));
                r.put("spec", specText(tm));
                r.put("kelas", kelas);
                r.put("status", nz(t.getStatus()));
                r.put("oleh", nz(t.getEnteredBy()));
                r.put("jam", t.getEnteredAt() != null ? t.getEnteredAt().format(JAM) : "-");
                hasilRows.add(r);
            }
        }
        o.put("hasilCount", Integer.valueOf(off + on + tanpa));
        o.put("hasilRows", hasilRows);
        o.put("dianalisaCount", Integer.valueOf(sampleDianalisa.size()));
        o.put("offSpec", Integer.valueOf(off));
        o.put("onSpec", Integer.valueOf(on));
        o.put("tanpaSpec", Integer.valueOf(tanpa));
        o.put("analisList", new ArrayList<String>(analis));

        // --- On Time Completion ---
        // Hanya sample yang PUNYA target DAN sudah selesai dianalisa yang dinilai.
        // Kalau tidak ada yang bisa dinilai, tampilkan "-", BUKAN 0% (0% berarti
        // "semua telat", itu klaim yang berbeda dan menyesatkan).
        int otcOn = 0, otcEval = 0;
        for (BlimsSample s : milik) {
            LocalDateTime tgt = targetTs(s);
            if (tgt == null) continue;
            LocalDateTime don = completionTs(bySample.get(s.getId()));
            if (don == null) continue;
            otcEval++;
            if (!don.isAfter(tgt)) otcOn++;
        }
        o.put("otcOn", Integer.valueOf(otcOn));
        o.put("otcEval", Integer.valueOf(otcEval));
        o.put("otcPersen", otcEval == 0 ? "-" : String.valueOf(Math.round(otcOn * 100.0 / otcEval)) + "%");
        o.put("otcAngka", Integer.valueOf(otcEval == 0 ? -1 : (int) Math.round(otcOn * 100.0 / otcEval)));

        // --- personel & supervisor dari roster MPS ---
        Map<String, Object> crew = this.crewShift(day, def[0]);
        o.put("spvText", crew.get("spvText"));
        o.put("adaSpv", crew.get("ada"));
        o.put("spvDariAtasan", crew.get("dariAtasan"));
        o.put("anggota", rinci ? crew.get("anggota") : head(asRows(crew.get("anggota")), 6));
        o.put("anggotaCount", crew.get("jumlah"));
        /* 16-10: personel yang diisi supervisor menggantikan roster MPS bila ada */
        List<BlimsMasterItem> isian = this.personel(day, def[0]);
        if (!isian.isEmpty()) {
            List<String> spv = new ArrayList<String>();
            for (BlimsMasterItem p : isian) {
                if (nz(p.getC2()).toLowerCase(Locale.ROOT).contains("supervisor")) spv.add(nz(p.getName()));
            }
            o.put("anggotaCount", Integer.valueOf(isian.size()));
            if (!spv.isEmpty()) {
                o.put("spvText", String.join(", ", spv));
                o.put("adaSpv", Boolean.TRUE);
                o.put("spvDariAtasan", Boolean.FALSE);
            }
        }
        return o;
    }

    /** Rekap on-spec / off-spec untuk rentang waktu tertentu. */
    private Map<String, Object> rekapSpec(List<BlimsSampleTest> tests,
                                          Map<String, BlimsMasterItem> testMaster,
                                          LocalDateTime dari, LocalDateTime sampai) {
        List<Map<String, Object>> off = new ArrayList<Map<String, Object>>();
        List<Map<String, Object>> on = new ArrayList<Map<String, Object>>();
        int tanpa = 0;
        for (BlimsSampleTest t : tests) {
            LocalDateTime at = t.getEnteredAt();
            if (at == null || at.isBefore(dari) || !at.isBefore(sampai)) continue;
            BlimsMasterItem tm = this.specTitik.efektif(testMaster.get(nz(t.getTestCode())), t);
            String kelas = klasifikasiSpec(tm, t.getResult());
            if ("none".equals(kelas)) { tanpa++; continue; }
            BlimsSample s = t.getSample();
            Map<String, Object> r = new LinkedHashMap<String, Object>();
            r.put("sampleId", s != null ? s.getId() : null);
            r.put("sample", s != null ? nz(s.getSampleCode()) : "-");
            r.put("substance", s != null ? nz(s.getSubstanceCode()) : "-");
            r.put("plant", s != null ? nz(s.getPlant()) : "");
            r.put("param", nz(t.getTestCode()));
            r.put("hasil", nz(t.getResult()));
            r.put("satuan", satuan(tm, t));
            r.put("spec", specText(tm));
            r.put("jam", at.format(JAM));
            r.put("oleh", nz(t.getEnteredBy()));
            if ("off".equals(kelas)) off.add(r); else on.add(r);
        }
        Map<String, Object> o = new LinkedHashMap<String, Object>();
        o.put("off", off);
        o.put("on", on);
        o.put("offCount", Integer.valueOf(off.size()));
        o.put("onCount", Integer.valueOf(on.size()));
        o.put("tanpaCount", Integer.valueOf(tanpa));
        return o;
    }

    /**
     * Personel yang di-roster pada shift ini menurut MPS, dan siapa supervisornya.
     * Kalau tidak ada satu pun yang jabatannya supervisor di roster hari itu,
     * dipakai kolom "atasan" (hasil sinkronisasi POS_REPORT_TO dari Oracle HR) -
     * dan halaman menandai bahwa itu berasal dari atasan, bukan dari roster,
     * supaya tidak terbaca seolah orangnya memang bertugas di shift itu.
     */
    private Map<String, Object> crewShift(LocalDate day, String kode) {
        String iso = day.toString();
        List<Map<String, Object>> anggota = new ArrayList<Map<String, Object>>();
        LinkedHashSet<String> spv = new LinkedHashSet<String>();
        LinkedHashSet<String> atasan = new LinkedHashSet<String>();

        for (BlimsMasterItem p : this.svc.masters("MPS_PERSON")) {
            if ("Inactive".equalsIgnoreCase(nz(p.getStatus()))) continue;
            String rc = null;
            for (BlimsMasterItem sc : this.svc.children("MPS_SCHED", p.getId())) {
                if (iso.equals(sc.getCode())) { rc = sc.getC1(); break; }
            }
            if (rc == null || !rc.trim().equalsIgnoreCase(kode)) continue;

            Map<String, Object> r = new LinkedHashMap<String, Object>();
            r.put("nama", nz(p.getName()));
            r.put("nik", nz(p.getCode()));
            r.put("jabatan", nz(p.getC1()));
            r.put("crew", nz(p.getC3()));
            r.put("unit", nz(p.getC5()));
            r.put("atasan", nz(p.getC6()));
            anggota.add(r);

            String jab = nz(p.getC1()).toUpperCase();
            if (jab.contains("SUPERVISOR") || jab.contains("SPV")) spv.add(nz(p.getName()));
            if (!nz(p.getC6()).isEmpty()) atasan.add(nz(p.getC6()));
        }

        boolean dariAtasan = false;
        if (spv.isEmpty() && !atasan.isEmpty()) { spv.addAll(atasan); dariAtasan = true; }

        Map<String, Object> o = new LinkedHashMap<String, Object>();
        o.put("anggota", anggota);
        o.put("jumlah", Integer.valueOf(anggota.size()));
        o.put("dariAtasan", Boolean.valueOf(dariAtasan));
        // Flag boolean terpisah supaya template tidak perlu membandingkan teks "-"
        // (perbandingan string non-ASCII lintas encoding sumber Java <-> template
        // gampang gagal diam-diam).
        o.put("ada", Boolean.valueOf(!spv.isEmpty()));
        o.put("spvText", spv.isEmpty() ? "-" : String.join(", ", spv));
        return o;
    }

    /* ===================== util ===================== */

    private void addCommon(Model model, LocalDate day) {
        model.addAttribute("active", "shift-report");
        model.addAttribute("tanggal", day);
        model.addAttribute("tanggalIso", day.toString());
        model.addAttribute("tanggalLabel", day.format(TGL_ID));
        model.addAttribute("prevDate", day.minusDays(1).toString());
        model.addAttribute("nextDate", day.plusDays(1).toString());
        model.addAttribute("hariIni", Boolean.valueOf(day.equals(LocalDate.now())));
        model.addAttribute("todayIso", LocalDate.now().toString());
    }

    /**
     * Sample kandidat untuk satu hari laporan. Diambil H-1..H+1 karena shift Night
     * melewati tengah malam - sample jam 02:00 tanggal berikutnya masih milik shift
     * Night tanggal ini. Penyaringan tepatnya dilakukan per shift lewat {@link #within}.
     */
    private List<BlimsSample> samplePool(LocalDate day) {
        return this.svc.findSamples(null, null, null, null, null, day.minusDays(1), day.plusDays(1), null);
    }

    private Map<String, BlimsMasterItem> testMasterByCode() {
        Map<String, BlimsMasterItem> m = new LinkedHashMap<String, BlimsMasterItem>();
        for (BlimsMasterItem t : this.svc.masters("TEST")) {
            if (t.getCode() != null) m.putIfAbsent(t.getCode(), t);
        }
        return m;
    }

    private BlimsMasterItem handoverItem(LocalDate day, String kode) {
        String key = day.toString() + "|" + kode;
        for (BlimsMasterItem m : this.svc.masters(MOD_HANDOVER)) {
            if (key.equals(m.getCode())) return m;
        }
        return null;
    }

    /**
     * Waktu selesai analisa = saat hasil TERAKHIR dimasukkan; null kalau masih ada
     * parameter yang belum diisi (berarti belum bisa dinilai tepat waktu/tidak).
     * Sengaja memakai daftar test yang SUDAH dimuat sekali di awal request, bukan
     * memanggil {@code testsOf()} per sample - kalau tidak, satu halaman bisa
     * menembak puluhan query terpisah (N+1).
     */
    private static LocalDateTime completionTs(List<BlimsSampleTest> ts) {
        if (ts == null || ts.isEmpty()) return null;
        LocalDateTime last = null;
        for (BlimsSampleTest t : ts) {
            if (t.getEnteredAt() == null) return null;
            if (last == null || t.getEnteredAt().isAfter(last)) last = t.getEnteredAt();
        }
        return last;
    }

    private static Map<Long, List<BlimsSampleTest>> groupBySample(List<BlimsSampleTest> tests) {
        Map<Long, List<BlimsSampleTest>> m = new LinkedHashMap<Long, List<BlimsSampleTest>>();
        for (BlimsSampleTest t : tests) {
            BlimsSample s = t.getSample();
            if (s == null || s.getId() == null) continue;
            List<BlimsSampleTest> l = m.get(s.getId());
            if (l == null) { l = new ArrayList<BlimsSampleTest>(); m.put(s.getId(), l); }
            l.add(t);
        }
        return m;
    }

    static String[] defOf(String kode) {
        if (kode == null) return null;
        for (String[] s : SHIFTS) if (s[0].equalsIgnoreCase(kode.trim())) return s;
        return null;
    }

    static LocalDateTime[] window(LocalDate day, String kode) {
        String[] def = defOf(kode);
        if (def == null) return null;
        LocalTime a = LocalTime.parse(def[2]);
        LocalTime b = LocalTime.parse(def[3]);
        LocalDateTime start = LocalDateTime.of(day, a);
        LocalDateTime end = b.isAfter(a) ? LocalDateTime.of(day, b) : LocalDateTime.of(day.plusDays(1), b);
        return new LocalDateTime[]{start, end};
    }

    private static boolean within(LocalDateTime ts, LocalDateTime[] w) {
        return ts != null && w != null && !ts.isBefore(w[0]) && ts.isBefore(w[1]);
    }

    private static LocalDateTime samplingTs(BlimsSample s) {
        if (s.getDateOfSampling() != null) {
            LocalTime t = parseTime(s.getTimeSampled());
            if (t != null) return LocalDateTime.of(s.getDateOfSampling(), t);
        }
        return s.getRegisteredAt();
    }

    private static LocalDateTime targetTs(BlimsSample s) {
        if (s.getTargetCompletionDate() == null) return null;
        LocalTime t = parseTime(s.getTargetCompletionTime());
        return LocalDateTime.of(s.getTargetCompletionDate(), t != null ? t : LocalTime.of(23, 59));
    }

    private static LocalTime parseTime(String v) {
        if (v == null) return null;
        Matcher m = TIME_RE.matcher(v);
        if (!m.find()) return null;
        try {
            int h = Integer.parseInt(m.group(1));
            int mi = Integer.parseInt(m.group(2));
            if (h > 23 || mi > 59) return null;
            return LocalTime.of(h, mi);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static boolean selesai(String status) {
        String s = nz(status).trim();
        return s.equalsIgnoreCase("Approved") || s.equalsIgnoreCase("Reported");
    }

    /** "off" = di luar batas, "on" = di dalam batas, "none" = tidak ada spec / hasil bukan angka. */
    private static String klasifikasiSpec(BlimsMasterItem tm, String result) {
        if (tm == null) return "none";
        Double min = tm.getNum1(), max = tm.getNum2();
        if (min == null && max == null) return "none";
        Double v = parseNum(result);
        if (v == null) return "none";
        if (min != null && v < min) return "off";
        if (max != null && v > max) return "off";
        return "on";
    }

    private static String specText(BlimsMasterItem tm) {
        if (tm == null) return "";
        Double min = tm.getNum1(), max = tm.getNum2();
        if (min != null && max != null) return fmtNum(min) + " – " + fmtNum(max);
        if (min != null) return "≥ " + fmtNum(min);
        if (max != null) return "≤ " + fmtNum(max);
        return "";
    }

    private static String satuan(BlimsMasterItem tm, BlimsSampleTest t) {
        if (!nz(t.getResultUnits()).isEmpty()) return nz(t.getResultUnits());
        return tm != null ? nz(tm.getC4()) : "";
    }

    private static Double parseNum(String s) {
        if (s == null) return null;
        Matcher m = NUM_RE.matcher(s);
        if (m.find()) {
            try { return Double.valueOf(Double.parseDouble(m.group())); }
            catch (NumberFormatException e) { return null; }
        }
        return null;
    }

    private static String fmtNum(Double d) {
        if (d == null) return "";
        if (d.doubleValue() == Math.floor(d.doubleValue()) && !Double.isInfinite(d.doubleValue())) {
            return String.valueOf(d.longValue());
        }
        return String.valueOf(d);
    }

    private static <T> List<T> head(List<T> src, int n) {
        if (src == null) return new ArrayList<T>();
        return src.size() <= n ? src : new ArrayList<T>(src.subList(0, n));
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> asRows(Object o) {
        return o instanceof List ? (List<Map<String, Object>>) o : new ArrayList<Map<String, Object>>();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
