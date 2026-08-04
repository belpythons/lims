package com.badak.laboratory.blims;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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

/**
 * CAPA — Corrective & Preventive Action (Tindakan Korektif & Preventif).
 *
 * Terhubung dari temuan audit (field Ref. CAPA pada Internal Audit).
 * Setiap CAPA memiliki pernyataan masalah, akar masalah, dan tindakan berlapis
 * (steps) yang masing-masing punya PIC & target — dengan deteksi OVERDUE otomatis.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_CAPA     : code=No. CAPA, name=Pernyataan Masalah, c1=Sumber, c2=Jenis,
 *                  c3=PIC, c4=Target selesai, c5=Tanggal ditutup, c6=Ref sumber,
 *                  description=Akar Masalah, status, orderNo
 *   QMS_CAPASTEP : parentId=capa, name=uraian tindakan, code=PIC, c1=target,
 *                  c2=status, c3=tgl selesai, c4=jenis, description=catatan/verifikasi, orderNo
 *   QMS_CAPALOG  : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG — diisi lewat UI (tidak ada CAPA dibuat-buat).
 */
@Controller
public class BlimsQmsCapaController {

    static final List<String> SOURCES = Arrays.asList(
            "Audit Internal", "Audit Eksternal", "Keluhan Customer",
            "Uji Banding / Profisiensi", "Kaji Ulang Manajemen", "Lainnya");
    static final List<String> JENIS = Arrays.asList("Korektif", "Preventif");
    private static final List<String> CAPA_STATUS = Arrays.asList("Open", "In Progress", "Verifikasi", "Closed");
    private static final List<String> STEP_STATUS = Arrays.asList("Open", "In Progress", "Done", "Cancelled");

    private final BlimsService svc;

    public BlimsQmsCapaController(BlimsService svc) {
        this.svc = svc;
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

    private List<BlimsMasterItem> capas() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_CAPA"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()).reversed());
        return l;
    }

    private List<BlimsMasterItem> steps(Long capaId) {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.children("QMS_CAPASTEP", capaId));
        l.sort(Comparator.comparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return l;
    }

    /** overdue: melewati tanggal target dan belum selesai. */
    static boolean overdue(String due, boolean done) {
        if (done) return false;
        try { return LocalDate.parse(nz(due)).isBefore(LocalDate.now()); }
        catch (Exception e) { return false; }
    }

    private boolean isClosed(String s) { return "Closed".equalsIgnoreCase(nz(s)); }

    private int openSteps(Long capaId) {
        int n = 0;
        for (BlimsMasterItem s : steps(capaId)) {
            String st = nz(s.getC2());
            if (!st.equalsIgnoreCase("Done") && !st.equalsIgnoreCase("Cancelled")) n++;
        }
        return n;
    }

    /* ---------------- daftar CAPA ---------------- */
    @GetMapping({"/blims/qms/p/capa"})
    public String list(@RequestParam(required = false) String source,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String status,
                       Model model, Authentication auth) {
        shell(model, auth);
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, open = 0, overdue = 0, closed = 0;

        for (BlimsMasterItem d : capas()) {
            total++;
            boolean cl = isClosed(d.getStatus());
            boolean ov = overdue(d.getC4(), cl);
            if (cl) closed++; else open++;
            if (ov) overdue++;

            if (source != null && !source.isEmpty() && !source.equals(nz(d.getC1()))) continue;
            if (jenis != null && !jenis.isEmpty() && !jenis.equals(nz(d.getC2()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;

            List<BlimsMasterItem> st = steps(d.getId());
            int done = 0;
            for (BlimsMasterItem s : st) if ("Done".equalsIgnoreCase(nz(s.getC2()))) done++;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("problem", blank(d.getName()));
            m.put("source", blank(d.getC1()));
            m.put("jenis", blank(d.getC2()));
            m.put("pic", blank(d.getC3()));
            m.put("target", blank(d.getC4()));
            m.put("ref", blank(d.getC6()));
            m.put("status", blank(d.getStatus()));
            m.put("overdue", ov);
            m.put("steps", st.size());
            m.put("stepsDone", done);
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("sources", SOURCES);
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("statuses", CAPA_STATUS);
        model.addAttribute("fSource", source == null ? "" : source);
        model.addAttribute("fJenis", jenis == null ? "" : jenis);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("kTotal", total);
        model.addAttribute("kOpen", open);
        model.addAttribute("kOverdue", overdue);
        model.addAttribute("kClosed", closed);
        return "blims/qms-capa";
    }

    /* ---------------- detail CAPA ---------------- */
    @GetMapping({"/blims/qms/capa/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_CAPA".equals(d.getModule())) return "redirect:/blims/qms/p/capa";

        List<Map<String, Object>> sr = new ArrayList<>();
        int done = 0, overdueCnt = 0;
        for (BlimsMasterItem s : steps(id)) {
            String st = nz(s.getC2()).isEmpty() ? "Open" : s.getC2();
            boolean isDone = st.equalsIgnoreCase("Done") || st.equalsIgnoreCase("Cancelled");
            boolean ov = overdue(s.getC1(), isDone);
            if ("Done".equalsIgnoreCase(st)) done++;
            if (ov) overdueCnt++;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("desc", nz(s.getName()));
            m.put("pic", nz(s.getCode()));
            m.put("target", nz(s.getC1()));
            m.put("status", st);
            m.put("finished", nz(s.getC3()));
            m.put("jenis", nz(s.getC4()));
            m.put("notes", nz(s.getDescription()));
            m.put("overdue", ov);
            sr.add(m);
        }

        String status = nz(d.getStatus()).isEmpty() ? "Open" : nz(d.getStatus());
        model.addAttribute("d", d);
        model.addAttribute("status", status);
        model.addAttribute("capaOverdue", overdue(d.getC4(), isClosed(status)));
        model.addAttribute("steps", sr);
        model.addAttribute("stepTotal", sr.size());
        model.addAttribute("stepDone", done);
        model.addAttribute("stepOverdue", overdueCnt);
        model.addAttribute("openSteps", openSteps(id));
        model.addAttribute("sources", SOURCES);
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("statuses", CAPA_STATUS);
        model.addAttribute("stepStatus", STEP_STATUS);
        model.addAttribute("logs", this.svc.children("QMS_CAPALOG", id));
        return "blims/qms-capa-detail";
    }

    /* ---------------- buat / ubah CAPA ---------------- */
    @PostMapping({"/blims/qms/capa/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String problem,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String source,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String pic,
                       @RequestParam(required = false) String target,
                       @RequestParam(required = false) String ref,
                       @RequestParam(required = false) String rootcause,
                       @RequestParam(required = false) String status,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/capa"; }
        if (nz(problem).isEmpty()) { ra.addFlashAttribute("err", "Pernyataan masalah wajib diisi."); return "redirect:/blims/qms/p/capa"; }

        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_CAPA".equals(d.getModule())) return "redirect:/blims/qms/p/capa";
        } else {
            int y = LocalDate.now().getYear();
            int seq = 1;
            for (BlimsMasterItem c : this.svc.masters("QMS_CAPA")) {
                if (nz(c.getCode()).startsWith("CAPA-" + y)) seq++;
            }
            String autoCode = nz(code).isEmpty() ? ("CAPA-" + y + "-" + String.format("%02d", seq)) : code.trim();
            d = BlimsMasterItem.builder().module("QMS_CAPA").code(autoCode)
                    .orderNo(y * 1000 + seq).status("Open").build();
        }
        if (!isNew && !nz(code).isEmpty()) d.setCode(code.trim());
        d.setName(nz(problem));
        d.setC1(nz(source)); d.setC2(nz(jenis).isEmpty() ? "Korektif" : jenis);
        d.setC3(nz(pic)); d.setC4(nz(target)); d.setC6(nz(ref));
        d.setDescription(nz(rootcause));
        if (isNew) d.setStatus(nz(status).isEmpty() ? "Open" : status);
        else if (!nz(status).isEmpty()) d.setStatus(status);
        d = this.svc.save(d);
        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "CAPA dibuat: " + d.getCode() : "Metadata diperbarui");
        ra.addFlashAttribute("msg", isNew ? "CAPA " + d.getCode() + " dibuat." : "CAPA diperbarui.");
        return "redirect:/blims/qms/capa/" + d.getId();
    }

    /* ---------------- ubah status CAPA (dengan penjagaan) ---------------- */
    @PostMapping({"/blims/qms/capa/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/capa/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/blims/qms/p/capa";
        if (isClosed(status) && openSteps(id) > 0) {
            ra.addFlashAttribute("err", "CAPA belum dapat ditutup — masih ada " + openSteps(id)
                    + " tindakan yang belum selesai. Selesaikan seluruh tindakan terlebih dahulu.");
            return "redirect:/blims/qms/capa/" + id;
        }
        String old = nz(d.getStatus());
        d.setStatus(status);
        if (isClosed(status) && nz(d.getC5()).isEmpty()) d.setC5(LocalDate.now().toString());
        if (!isClosed(status)) d.setC5("");
        this.svc.save(d);
        log(id, "Status", p, "Status: " + old + " -> " + status);
        ra.addFlashAttribute("msg", "Status CAPA diubah menjadi " + status + ".");
        return "redirect:/blims/qms/capa/" + id;
    }

    /* ---------------- tambah/ubah tindakan ---------------- */
    @PostMapping({"/blims/qms/capa/{id}/step"})
    public String saveStep(@PathVariable Long id,
                           @RequestParam(required = false) Long stepId,
                           @RequestParam String desc,
                           @RequestParam(required = false) String pic,
                           @RequestParam(required = false) String target,
                           @RequestParam(required = false) String status,
                           @RequestParam(required = false) String finished,
                           @RequestParam(required = false) String jenis,
                           @RequestParam(required = false) String notes,
                           Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/capa/" + id; }
        if (nz(desc).isEmpty()) { ra.addFlashAttribute("err", "Uraian tindakan wajib diisi."); return "redirect:/blims/qms/capa/" + id; }
        BlimsMasterItem it;
        if (stepId != null) { it = this.svc.master(stepId); if (it == null) return "redirect:/blims/qms/capa/" + id; }
        else {
            int n = this.svc.children("QMS_CAPASTEP", id).size();
            it = BlimsMasterItem.builder().module("QMS_CAPASTEP").parentId(id).orderNo(n + 1).build();
        }
        it.setName(nz(desc)); it.setCode(nz(pic)); it.setC1(nz(target));
        it.setC2(nz(status).isEmpty() ? "Open" : status); it.setC3(nz(finished));
        it.setC4(nz(jenis)); it.setDescription(nz(notes));
        this.svc.save(it);
        ra.addFlashAttribute("msg", stepId != null ? "Tindakan diperbarui." : "Tindakan ditambahkan.");
        return "redirect:/blims/qms/capa/" + id;
    }

    @PostMapping({"/blims/qms/capa/{id}/step/{stepId}/delete"})
    public String deleteStep(@PathVariable Long id, @PathVariable Long stepId,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/capa/" + id; }
        this.svc.deleteMaster(stepId);
        ra.addFlashAttribute("msg", "Tindakan dihapus.");
        return "redirect:/blims/qms/capa/" + id;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_CAPALOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
