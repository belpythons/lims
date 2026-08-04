package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;

/**
 * Job Description — uraian jabatan personil laboratorium (Personnel & Competency).
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_JOBDESC : code=No. Dokumen, name=Posisi/Jabatan, c1=Departemen/Seksi,
 *                 c2=Melapor Kepada, c3=Pendidikan Minimal, c4=Pengalaman Minimal,
 *                 c5=Kompetensi Kunci, c6=Tgl Berlaku, description=Tujuan Jabatan,
 *                 status (Draft/Berlaku/Ditarik), orderNo
 *   QMS_JDITEM  : parentId, c1=Jenis (Tugas/Wewenang/Persyaratan), name=uraian, orderNo
 *   QMS_JDVER   : parentId, code=rev, name=file asli, c1=file tersimpan, c2=tgl,
 *                 c4=oleh, c5=waktu, c6=Y/N aktif, status (dokumen JD disahkan)
 *   QMS_JDLOG   : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsJobDescController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final List<String> JENIS = Arrays.asList(
            "Tugas & Tanggung Jawab", "Wewenang", "Persyaratan / Kualifikasi");
    private static final List<String> STATUS = Arrays.asList("Draft", "Berlaku", "Ditarik");

    private final BlimsService svc;

    public BlimsQmsJobDescController(BlimsService svc) {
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
        model.addAttribute("activeCat", "personnel");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("statuses", STATUS);
    }

    private List<BlimsMasterItem> jds() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_JOBDESC"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));
        return l;
    }

    private BlimsMasterItem currentDoc(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_JDVER", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    /* ---------------- daftar ---------------- */
    @GetMapping({"/blims/qms/p/job-description"})
    public String list(@RequestParam(required = false) String departemen,
                       @RequestParam(required = false) String status,
                       Model model, Authentication auth) {
        shell(model, auth);
        List<Map<String, Object>> rows = new ArrayList<>();
        LinkedHashSet<String> depts = new LinkedHashSet<>();
        int total = 0, berlaku = 0;

        for (BlimsMasterItem d : jds()) {
            total++;
            if ("Berlaku".equalsIgnoreCase(nz(d.getStatus()))) berlaku++;
            if (!nz(d.getC1()).isEmpty()) depts.add(d.getC1().trim());

            if (departemen != null && !departemen.isEmpty() && !departemen.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;

            BlimsMasterItem doc = currentDoc(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("name", blank(d.getName()));
            m.put("dept", blank(d.getC1()));
            m.put("reportsTo", blank(d.getC2()));
            m.put("edu", blank(d.getC3()));
            m.put("eff", blank(d.getC6()));
            m.put("status", blank(d.getStatus()));
            m.put("docId", doc == null ? null : doc.getId());
            m.put("items", this.svc.children("QMS_JDITEM", d.getId()).size());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("deptList", depts);
        model.addAttribute("fDept", departemen == null ? "" : departemen);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("kTotal", total);
        model.addAttribute("kBerlaku", berlaku);
        return "blims/qms-jobdesc";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/blims/qms/jobdesc/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_JOBDESC".equals(d.getModule())) return "redirect:/blims/qms/p/job-description";

        List<BlimsMasterItem> items = new ArrayList<>(this.svc.children("QMS_JDITEM", id));
        items.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        Map<String, List<BlimsMasterItem>> grouped = new LinkedHashMap<>();
        for (String j : JENIS) grouped.put(j, new ArrayList<>());
        for (BlimsMasterItem it : items) {
            String j = nz(it.getC1());
            grouped.computeIfAbsent(j.isEmpty() ? JENIS.get(0) : j, k -> new ArrayList<>()).add(it);
        }

        model.addAttribute("d", d);
        model.addAttribute("grouped", grouped);
        model.addAttribute("itemCount", items.size());
        model.addAttribute("doc", currentDoc(id));
        model.addAttribute("docs", this.svc.children("QMS_JDVER", id));
        model.addAttribute("logs", this.svc.children("QMS_JDLOG", id));
        return "blims/qms-jobdesc-detail";
    }

    /* ---------------- buat / ubah ---------------- */
    @PostMapping({"/blims/qms/jobdesc/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String name,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String dept,
                       @RequestParam(required = false) String reportsTo,
                       @RequestParam(required = false) String edu,
                       @RequestParam(required = false) String exp,
                       @RequestParam(required = false) String keyComp,
                       @RequestParam(required = false) String eff,
                       @RequestParam(required = false) String purpose,
                       @RequestParam(required = false) String status,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/job-description"; }
        if (nz(name).isEmpty()) { ra.addFlashAttribute("err", "Posisi/jabatan wajib diisi."); return "redirect:/blims/qms/p/job-description"; }
        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_JOBDESC".equals(d.getModule())) return "redirect:/blims/qms/p/job-description";
        } else {
            int seq = this.svc.masters("QMS_JOBDESC").size() + 1;
            String autoCode = nz(code).isEmpty() ? ("JD-" + String.format("%02d", seq)) : code.trim();
            d = BlimsMasterItem.builder().module("QMS_JOBDESC").code(autoCode).orderNo(seq).status("Draft").build();
        }
        if (!isNew && !nz(code).isEmpty()) d.setCode(code.trim());
        d.setName(nz(name));
        d.setC1(nz(dept)); d.setC2(nz(reportsTo)); d.setC3(nz(edu));
        d.setC4(nz(exp)); d.setC5(nz(keyComp)); d.setC6(nz(eff));
        d.setDescription(nz(purpose));
        if (isNew) d.setStatus(nz(status).isEmpty() ? "Draft" : status);
        else if (!nz(status).isEmpty()) d.setStatus(status);
        d = this.svc.save(d);
        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "Job description dibuat: " + d.getName() : "Data JD diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Job description " + d.getName() + " dibuat." : "Data diperbarui.");
        return "redirect:/blims/qms/jobdesc/" + d.getId();
    }

    /* ---------------- tambah/ubah butir ---------------- */
    @PostMapping({"/blims/qms/jobdesc/{id}/item"})
    public String saveItem(@PathVariable Long id,
                           @RequestParam(required = false) Long itemId,
                           @RequestParam String jenis,
                           @RequestParam String uraian,
                           Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/jobdesc/" + id; }
        if (nz(uraian).isEmpty()) { ra.addFlashAttribute("err", "Uraian wajib diisi."); return "redirect:/blims/qms/jobdesc/" + id; }
        BlimsMasterItem it;
        if (itemId != null) { it = this.svc.master(itemId); if (it == null) return "redirect:/blims/qms/jobdesc/" + id; }
        else {
            int n = this.svc.children("QMS_JDITEM", id).size();
            it = BlimsMasterItem.builder().module("QMS_JDITEM").parentId(id).orderNo(n + 1).status("Active").build();
        }
        it.setC1(nz(jenis).isEmpty() ? JENIS.get(0) : jenis);
        it.setName(nz(uraian));
        this.svc.save(it);
        log(id, "Item", p, (itemId != null ? "Butir diperbarui: " : "Butir ditambah: ") + nz(jenis));
        ra.addFlashAttribute("msg", itemId != null ? "Butir diperbarui." : "Butir ditambahkan.");
        return "redirect:/blims/qms/jobdesc/" + id;
    }

    @PostMapping({"/blims/qms/jobdesc/{id}/item/{itemId}/delete"})
    public String deleteItem(@PathVariable Long id, @PathVariable Long itemId,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/jobdesc/" + id; }
        this.svc.deleteMaster(itemId);
        ra.addFlashAttribute("msg", "Butir dihapus.");
        return "redirect:/blims/qms/jobdesc/" + id;
    }

    /* ---------------- unggah dokumen JD ---------------- */
    @PostMapping({"/blims/qms/jobdesc/{id}/doc"})
    public String uploadDoc(@PathVariable Long id,
                            @RequestParam(required = false) String docDate,
                            @RequestParam("file") MultipartFile file,
                            Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/jobdesc/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/blims/qms/jobdesc/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/qms/jobdesc/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/blims/qms/jobdesc/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "jobdesc-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/qms/jobdesc/" + id;
        }
        int rev = this.svc.children("QMS_JDVER", id).size() + 1;
        for (BlimsMasterItem v : this.svc.children("QMS_JDVER", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_JDVER").parentId(id)
                .code(String.valueOf(rev))
                .name(file.getOriginalFilename()).c1(stored)
                .c2(nz(docDate).isEmpty() ? LocalDate.now().toString() : docDate)
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Document", p, "Dokumen JD disahkan diunggah (rev " + rev + ")");
        ra.addFlashAttribute("msg", "Dokumen diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/blims/qms/jobdesc/" + id;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_JDLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
