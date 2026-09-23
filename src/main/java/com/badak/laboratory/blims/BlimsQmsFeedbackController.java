package com.badak.laboratory.blims;

import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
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
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;

/**
 * Customer Related / Feedback - keluhan, saran, pujian, dan survei kepuasan pelanggan.
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_FEEDBACK  : code=No., name=Subjek/Ringkasan, c1=Tgl diterima, c2=Jenis,
 *                   c3=Customer, c4=Kanal, c5=PIC, c6=Skor Kepuasan (1-5),
 *                   description=Uraian, status (Baru/Diproses/Selesai), orderNo
 *   QMS_FBACTION  : parentId=feedback, code=oleh, c1=tanggal, name=uraian tanggapan, orderNo
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsFeedbackController {

    static final List<String> JENIS = Arrays.asList("Keluhan", "Saran", "Pujian", "Survei Kepuasan");
    static final List<String> KANAL = Arrays.asList("Email", "Telepon", "Surat", "Langsung", "Survei", "Lainnya");
    private static final List<String> STATUS = Arrays.asList("Baru", "Diproses", "Selesai");

    private final BlimsService svc;

    private final BlimsQmsCsat csat;

    public BlimsQmsFeedbackController(BlimsService svc, BlimsQmsCsat csat) {
        this.svc = svc;
        this.csat = csat;
    }

    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "qa");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> all() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_FEEDBACK"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()).reversed());
        return l;
    }

    /** Berkas ber-tanda aktif (c6=Y); kalau tidak ada, versi pertama. */
    private BlimsMasterItem firstActive(String module, Long parentId) {
        BlimsMasterItem best = null;
        for (BlimsMasterItem f : this.svc.children(module, parentId)) {
            if ("Y".equalsIgnoreCase(nz(f.getC6()))) return f;
            if (best == null) best = f;
        }
        return best;
    }

    private static Double score(String s) {
        try { double v = Double.parseDouble(nz(s)); return (v >= 1 && v <= 5) ? v : null; }
        catch (Exception e) { return null; }
    }

    static String stars(Double sc) {
        if (sc == null) return "";
        int n = (int) Math.round(sc);
        if (n < 0) n = 0; if (n > 5) n = 5;
        return String.join("", Collections.nCopies(n, "★")) + String.join("", Collections.nCopies(5 - n, "☆"));
    }

    /* ---------------- daftar: kartu per TAHUN ---------------- */
    @GetMapping({"/qms/p/customer-feedback"})
    public String list(Model model, Authentication auth) {
        shell(model, auth);

        Map<String, BlimsMasterItem> byYear = new LinkedHashMap<>();
        for (BlimsMasterItem s : this.svc.masters("QMS_SURVEY")) {
            String y = nz(s.getC1());
            if (!y.isEmpty() && !byYear.containsKey(y)) byYear.put(y, s);
        }

        LinkedHashSet<Integer> yset = new LinkedHashSet<>();
        for (String y : byYear.keySet()) {
            try { yset.add(Integer.parseInt(y)); } catch (Exception ignore) {}
        }
        int curYear = LocalDate.now().getYear();
        yset.add(curYear);
        List<Integer> yl = new ArrayList<>(yset);
        yl.sort(Comparator.reverseOrder());

        List<Map<String, Object>> cards = new ArrayList<>();
        int totSurvey = 0;
        for (Integer y : yl) {
            BlimsMasterItem sv = byYear.get(String.valueOf(y));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("year", y);
            m.put("has", sv != null);
            if (sv != null) {
                totSurvey++;
                List<BlimsMasterItem> respList = this.svc.children("QMS_CSRESP", sv.getId());
                int nResp = respList.isEmpty() ? (sv.getNum2() != null ? sv.getNum2().intValue() : 0) : respList.size();
                Double avg = sv.getNum1();
                String kat = (avg != null && avg > 0) ? BlimsQmsCsat.kategori(avg) : "-";
                m.put("id", sv.getId());
                m.put("code", blank(sv.getCode()));
                m.put("title", blank(sv.getName()));
                m.put("status", blank(sv.getStatus()));
                m.put("respCount", nResp);
                m.put("avgScore", avg != null ? String.format(Locale.US, "%.2f", avg) : "-");
                m.put("kategori", kat);
                m.put("hasSheet", firstActive("QMS_SURVEYSHEET", sv.getId()) != null);
                m.put("hasReport", firstActive("QMS_SURVEYREPORT", sv.getId()) != null);
            }
            int nComplaints = 0;
            for (BlimsMasterItem fb : all()) {
                if (nz(fb.getC1()).startsWith(String.valueOf(y))) nComplaints++;
            }
            m.put("complaints", nComplaints);
            cards.add(m);
        }

        model.addAttribute("cards", cards);
        model.addAttribute("nextYear", curYear);
        model.addAttribute("totSurvey", totSurvey);
        return "blims/qms-cr-years";
    }

    /* ---------------- tambah tahun survei ---------------- */
    @PostMapping({"/qms/p/customer-feedback/add-year"})
    public String addYear(@RequestParam int year, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/customer-feedback"; }
        BlimsMasterItem exist = null;
        for (BlimsMasterItem s : this.svc.masters("QMS_SURVEY")) {
            if (String.valueOf(year).equals(nz(s.getC1()))) { exist = s; break; }
        }
        if (exist == null) {
            exist = this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_SURVEY")
                    .code("CS-" + year)
                    .name("Customer Satisfaction Survey " + year)
                    .c1(String.valueOf(year))
                    .status("Draft")
                    .orderNo(year * 100 + 1)
                    .build());
            ra.addFlashAttribute("msg", "Tahun survei " + year + " ditambahkan.");
        }
        return "redirect:/qms/p/customer-feedback/year/" + year;
    }

    /* ---------------- detail per tahun (halaman analisa 1 page) ---------------- */
    @GetMapping({"/qms/p/customer-feedback/year/{year}"})
    public String yearDetail(@PathVariable int year,
                             @RequestParam(required = false, defaultValue = "1") int tab,
                             Model model, Authentication auth, RedirectAttributes ra) {
        shell(model, auth);
        BlimsMasterItem sv = null;
        for (BlimsMasterItem s : this.svc.masters("QMS_SURVEY")) {
            if (String.valueOf(year).equals(nz(s.getC1()))) { sv = s; break; }
        }
        if (sv == null) {
            if (!canWrite(auth)) {
                ra.addFlashAttribute("err", "Data survei tahun " + year + " belum tersedia.");
                return "redirect:/qms/p/customer-feedback";
            }
            sv = this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_SURVEY")
                    .code("CS-" + year)
                    .name("Customer Satisfaction Survey " + year)
                    .c1(String.valueOf(year))
                    .status("Draft")
                    .orderNo(year * 100 + 1)
                    .build());
        }

        model.addAttribute("sv", sv);
        model.addAttribute("svSheet", firstActive("QMS_SURVEYSHEET", sv.getId()));
        model.addAttribute("svReport", firstActive("QMS_SURVEYREPORT", sv.getId()));
        model.addAttribute("svSheetCount", this.svc.children("QMS_SURVEYSHEET", sv.getId()).size());
        model.addAttribute("svReportCount", this.svc.children("QMS_SURVEYREPORT", sv.getId()).size());
        this.csat.model(model, sv);

        // Feedback & keluhan tahun tsb
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, complaints = 0, open = 0;
        for (BlimsMasterItem d : all()) {
            if (!nz(d.getC1()).startsWith(String.valueOf(year))) continue;
            total++;
            if ("Keluhan".equalsIgnoreCase(nz(d.getC2()))) complaints++;
            if (!"Selesai".equalsIgnoreCase(nz(d.getStatus()))) open++;
            Double sc = score(d.getC6());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("subject", blank(d.getName()));
            m.put("date", blank(d.getC1()));
            m.put("jenis", blank(d.getC2()));
            m.put("customer", blank(d.getC3()));
            m.put("channel", blank(d.getC4()));
            m.put("pic", blank(d.getC5()));
            m.put("score", sc == null ? null : sc);
            m.put("stars", stars(sc));
            m.put("status", blank(d.getStatus()));
            m.put("responses", this.svc.children("QMS_FBACTION", d.getId()).size());
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("kTotal", total);
        model.addAttribute("kComplaints", complaints);
        model.addAttribute("kOpen", open);
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("statuses", STATUS);
        model.addAttribute("tab", tab);
        return "blims/qms-feedback";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/qms/feedback/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_FEEDBACK".equals(d.getModule())) return "redirect:/qms/p/customer-feedback";

        List<BlimsMasterItem> acts = new ArrayList<>(this.svc.children("QMS_FBACTION", id));
        acts.sort(Comparator.comparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        List<Map<String, Object>> resp = new ArrayList<>();
        for (BlimsMasterItem a : acts) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("date", nz(a.getC1()));
            m.put("by", nz(a.getCode()));
            m.put("text", nz(a.getName()));
            resp.add(m);
        }

        model.addAttribute("d", d);
        model.addAttribute("status", nz(d.getStatus()).isEmpty() ? "Baru" : nz(d.getStatus()));
        model.addAttribute("score", score(d.getC6()));
        model.addAttribute("stars", stars(score(d.getC6())));
        model.addAttribute("responses", resp);
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("kanalList", KANAL);
        model.addAttribute("statuses", STATUS);
        return "blims/qms-feedback-detail";
    }

    /* ---------------- buat / ubah ---------------- */
    @PostMapping({"/qms/feedback/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String subject,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String date,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String customer,
                       @RequestParam(required = false) String channel,
                       @RequestParam(required = false) String pic,
                       @RequestParam(required = false) String scoreVal,
                       @RequestParam(required = false) String detail,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String backYear,
                       Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/customer-feedback"; }
        if (nz(subject).isEmpty()) { ra.addFlashAttribute("err", "Subjek/ringkasan wajib diisi."); return "redirect:/qms/p/customer-feedback"; }

        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_FEEDBACK".equals(d.getModule())) return "redirect:/qms/p/customer-feedback";
        } else {
            int y = LocalDate.now().getYear();
            int seq = 1;
            for (BlimsMasterItem c : this.svc.masters("QMS_FEEDBACK")) if (nz(c.getCode()).startsWith("CF-" + y)) seq++;
            String autoCode = nz(code).isEmpty() ? ("CF-" + y + "-" + String.format("%03d", seq)) : code.trim();
            d = BlimsMasterItem.builder().module("QMS_FEEDBACK").code(autoCode)
                    .orderNo(y * 1000 + seq).status("Baru").build();
        }
        if (!isNew && !nz(code).isEmpty()) d.setCode(code.trim());
        d.setName(nz(subject));
        d.setC1(nz(date).isEmpty() ? LocalDate.now().toString() : date);
        d.setC2(nz(jenis).isEmpty() ? "Keluhan" : jenis);
        d.setC3(nz(customer)); d.setC4(nz(channel)); d.setC5(nz(pic));
        d.setC6(nz(scoreVal));
        d.setDescription(nz(detail));
        if (isNew) d.setStatus(nz(status).isEmpty() ? "Baru" : status);
        else if (!nz(status).isEmpty()) d.setStatus(status);
        d = this.svc.save(d);
        ra.addFlashAttribute("msg", isNew ? "Feedback " + d.getCode() + " dicatat." : "Feedback diperbarui.");
        if (!nz(backYear).isEmpty()) {
            return "redirect:/qms/p/customer-feedback/year/" + backYear.trim();
        }
        return "redirect:/qms/feedback/" + d.getId();
    }

    /* ---------------- ubah status ---------------- */
    @PostMapping({"/qms/feedback/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/feedback/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/qms/p/customer-feedback";
        d.setStatus(status);
        this.svc.save(d);
        ra.addFlashAttribute("msg", "Status feedback diubah menjadi " + status + ".");
        return "redirect:/qms/feedback/" + id;
    }

    /* ---------------- tambah tanggapan (timeline) ---------------- */
    @PostMapping({"/qms/feedback/{id}/response"})
    public String addResponse(@PathVariable Long id,
                              @RequestParam String text,
                              @RequestParam(required = false) String date,
                              Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/feedback/" + id; }
        if (nz(text).isEmpty()) { ra.addFlashAttribute("err", "Uraian tanggapan wajib diisi."); return "redirect:/qms/feedback/" + id; }
        int n = this.svc.children("QMS_FBACTION", id).size();
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_FBACTION").parentId(id)
                .name(nz(text))
                .code(p != null ? p.getName() : "system")
                .c1(nz(date).isEmpty() ? LocalDate.now().toString() : date)
                .orderNo(n + 1).status("resp").build());
        ra.addFlashAttribute("msg", "Tanggapan ditambahkan.");
        return "redirect:/qms/feedback/" + id;
    }

    @PostMapping({"/qms/feedback/{id}/response/{rid}/delete"})
    public String deleteResponse(@PathVariable Long id, @PathVariable Long rid,
                                 Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/feedback/" + id; }
        this.svc.deleteMaster(rid);
        ra.addFlashAttribute("msg", "Tanggapan dihapus.");
        return "redirect:/qms/feedback/" + id;
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
