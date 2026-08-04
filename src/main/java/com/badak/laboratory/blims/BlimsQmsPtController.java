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
 * Uji Banding & Uji Profisiensi (Interlaboratory Comparison / Proficiency Testing).
 *
 * Satu modul menangani tiga submenu:
 *   /p/uji-banding     -> daftar jenis "Uji Banding"
 *   /p/uji-profisiensi -> daftar jenis "Uji Profisiensi"
 *   /p/sertifikat-pt   -> daftar sertifikat yang terunggah
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_PT       : code=No., name=Judul/Skema, c1=tahun, c2=Jenis, c3=Penyelenggara,
 *                  c4=Matriks/Bidang, c5=Periode/Tanggal, c6=Ref CAPA,
 *                  description=catatan, status, orderNo
 *   QMS_PTRESULT : parentId=pt, name=Parameter, code=Satuan, c1=Hasil Lab,
 *                  c2=Nilai Acuan, c3=z-score/En, c4=Evaluasi, c5=Metode,
 *                  description=catatan, orderNo
 *   QMS_PTCERT   : parentId=pt, code=rev, name=file asli, c1=file tersimpan,
 *                  c2=tgl, c4=oleh, c5=waktu, c6=Y/N aktif, status
 *   QMS_PTLOG    : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Hasil "Unsatisfactory" ditandai merah dan dianjurkan menautkan CAPA.
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsPtController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final String UB = "Uji Banding";
    static final String UP = "Uji Profisiensi";
    private static final List<String> PT_STATUS = Arrays.asList("Planned", "Ongoing", "Completed", "Evaluated");
    static final List<String> EVAL = Arrays.asList("Satisfactory", "Questionable", "Unsatisfactory");

    private final BlimsService svc;

    public BlimsQmsPtController(BlimsService svc) {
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
        model.addAttribute("activeCat", "uji");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> events() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_PT"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()).reversed());
        return l;
    }

    private List<BlimsMasterItem> results(Long ptId) {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.children("QMS_PTRESULT", ptId));
        l.sort(Comparator.comparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return l;
    }

    private BlimsMasterItem currentCert(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_PTCERT", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    private int unsatisfactory(Long ptId) {
        int n = 0;
        for (BlimsMasterItem r : results(ptId)) if ("Unsatisfactory".equalsIgnoreCase(nz(r.getC4()))) n++;
        return n;
    }

    /* ---------------- daftar (Uji Banding / Uji Profisiensi) ---------------- */
    @GetMapping({"/blims/qms/p/uji-banding"})
    public String listUB(@RequestParam(required = false) String year, @RequestParam(required = false) String status,
                         Model model, Authentication auth) {
        return listByType(UB, "Uji Banding (Interlaboratory Comparison)", "uji-banding", year, status, model, auth);
    }

    @GetMapping({"/blims/qms/p/uji-profisiensi"})
    public String listUP(@RequestParam(required = false) String year, @RequestParam(required = false) String status,
                         Model model, Authentication auth) {
        return listByType(UP, "Uji Profisiensi (Proficiency Testing)", "uji-profisiensi", year, status, model, auth);
    }

    private String listByType(String jenis, String pageTitle, String slug, String year, String status,
                              Model model, Authentication auth) {
        shell(model, auth);
        LinkedHashSet<String> years = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, evaluated = 0, unsat = 0;

        for (BlimsMasterItem d : events()) {
            if (!jenis.equalsIgnoreCase(nz(d.getC2()))) continue;
            if (!nz(d.getC1()).isEmpty()) years.add(nz(d.getC1()));
            total++;
            if ("Evaluated".equalsIgnoreCase(nz(d.getStatus()))) evaluated++;
            int u = unsatisfactory(d.getId());
            unsat += u;

            if (year != null && !year.isEmpty() && !year.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;

            BlimsMasterItem cert = currentCert(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("title", blank(d.getName()));
            m.put("year", blank(d.getC1()));
            m.put("provider", blank(d.getC3()));
            m.put("matrix", blank(d.getC4()));
            m.put("period", blank(d.getC5()));
            m.put("status", blank(d.getStatus()));
            m.put("results", results(d.getId()).size());
            m.put("unsat", u);
            m.put("certId", cert == null ? null : cert.getId());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("years", years);
        model.addAttribute("fYear", year == null ? "" : year);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("ptStatus", PT_STATUS);
        model.addAttribute("jenis", jenis);
        model.addAttribute("pageTitle", pageTitle);
        model.addAttribute("slug", slug);
        model.addAttribute("nextYear", LocalDate.now().getYear());
        model.addAttribute("kTotal", total);
        model.addAttribute("kEvaluated", evaluated);
        model.addAttribute("kUnsat", unsat);
        return "blims/qms-pt";
    }

    /* ---------------- daftar sertifikat ---------------- */
    @GetMapping({"/blims/qms/p/sertifikat-pt"})
    public String certs(Model model, Authentication auth) {
        shell(model, auth);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem d : events()) {
            BlimsMasterItem cert = currentCert(d.getId());
            if (cert == null) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("title", blank(d.getName()));
            m.put("jenis", blank(d.getC2()));
            m.put("year", blank(d.getC1()));
            m.put("provider", blank(d.getC3()));
            m.put("certId", cert.getId());
            m.put("certFile", blank(cert.getName()));
            m.put("certDate", blank(cert.getC2()));
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        return "blims/qms-pt-cert";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/blims/qms/pt/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_PT".equals(d.getModule())) return "redirect:/blims/qms/p/uji-profisiensi";

        List<Map<String, Object>> rr = new ArrayList<>();
        int sat = 0, quest = 0, unsat = 0;
        for (BlimsMasterItem r : results(id)) {
            String ev = nz(r.getC4());
            if (ev.equalsIgnoreCase("Satisfactory")) sat++;
            else if (ev.equalsIgnoreCase("Questionable")) quest++;
            else if (ev.equalsIgnoreCase("Unsatisfactory")) unsat++;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("param", nz(r.getName()));
            m.put("unit", nz(r.getCode()));
            m.put("labVal", nz(r.getC1()));
            m.put("refVal", nz(r.getC2()));
            m.put("zscore", nz(r.getC3()));
            m.put("eval", ev.isEmpty() ? "-" : ev);
            m.put("method", nz(r.getC5()));
            m.put("notes", nz(r.getDescription()));
            rr.add(m);
        }

        String backSlug = UB.equalsIgnoreCase(nz(d.getC2())) ? "uji-banding" : "uji-profisiensi";
        model.addAttribute("d", d);
        model.addAttribute("results", rr);
        model.addAttribute("kSat", sat);
        model.addAttribute("kQuest", quest);
        model.addAttribute("kUnsat", unsat);
        model.addAttribute("evalList", EVAL);
        model.addAttribute("ptStatus", PT_STATUS);
        model.addAttribute("backSlug", backSlug);
        model.addAttribute("cert", currentCert(id));
        model.addAttribute("certs", this.svc.children("QMS_PTCERT", id));
        model.addAttribute("logs", this.svc.children("QMS_PTLOG", id));
        return "blims/qms-pt-detail";
    }

    /* ---------------- buat ---------------- */
    @PostMapping({"/blims/qms/pt/create"})
    public String create(@RequestParam String title, @RequestParam String jenis,
                         @RequestParam(required = false) String code,
                         @RequestParam(required = false) String year,
                         @RequestParam(required = false) String provider,
                         @RequestParam(required = false) String matrix,
                         @RequestParam(required = false) String period,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String notes,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        String slug = UB.equalsIgnoreCase(nz(jenis)) ? "uji-banding" : "uji-profisiensi";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/" + slug; }
        if (nz(title).isEmpty()) { ra.addFlashAttribute("err", "Judul/skema wajib diisi."); return "redirect:/blims/qms/p/" + slug; }
        int y;
        try { y = Integer.parseInt(nz(year)); } catch (Exception e) { y = LocalDate.now().getYear(); }
        String prefix = UB.equalsIgnoreCase(nz(jenis)) ? "UB" : "PT";
        int seq = 1;
        for (BlimsMasterItem a : this.svc.masters("QMS_PT"))
            if (nz(a.getCode()).startsWith(prefix + "-" + y)) seq++;
        String autoCode = nz(code).isEmpty() ? (prefix + "-" + y + "-" + String.format("%02d", seq)) : code.trim();

        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_PT").code(autoCode).name(title.trim())
                .c1(String.valueOf(y)).c2(nz(jenis).isEmpty() ? UP : jenis)
                .c3(nz(provider)).c4(nz(matrix)).c5(nz(period))
                .description(nz(notes))
                .status(nz(status).isEmpty() ? "Planned" : status)
                .orderNo(y * 100 + seq).build());
        log(d.getId(), "Create", p, "Kegiatan dibuat: " + autoCode);
        ra.addFlashAttribute("msg", jenis + " " + autoCode + " dibuat.");
        return "redirect:/blims/qms/pt/" + d.getId();
    }

    /* ---------------- ubah status ---------------- */
    @PostMapping({"/blims/qms/pt/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/pt/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/blims/qms/p/uji-profisiensi";
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", p, "Status: " + old + " -> " + status);
        ra.addFlashAttribute("msg", "Status diubah menjadi " + status + ".");
        return "redirect:/blims/qms/pt/" + id;
    }

    /* ---------------- tambah/ubah hasil ---------------- */
    @PostMapping({"/blims/qms/pt/{id}/result"})
    public String saveResult(@PathVariable Long id,
                             @RequestParam(required = false) Long resultId,
                             @RequestParam String param,
                             @RequestParam(required = false) String unit,
                             @RequestParam(required = false) String labVal,
                             @RequestParam(required = false) String refVal,
                             @RequestParam(required = false) String zscore,
                             @RequestParam(required = false) String eval,
                             @RequestParam(required = false) String method,
                             @RequestParam(required = false) String notes,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/pt/" + id; }
        if (nz(param).isEmpty()) { ra.addFlashAttribute("err", "Parameter wajib diisi."); return "redirect:/blims/qms/pt/" + id; }
        BlimsMasterItem it;
        if (resultId != null) { it = this.svc.master(resultId); if (it == null) return "redirect:/blims/qms/pt/" + id; }
        else {
            int n = this.svc.children("QMS_PTRESULT", id).size();
            it = BlimsMasterItem.builder().module("QMS_PTRESULT").parentId(id).orderNo(n + 1).build();
        }
        it.setName(nz(param)); it.setCode(nz(unit)); it.setC1(nz(labVal));
        it.setC2(nz(refVal)); it.setC3(nz(zscore)); it.setC4(nz(eval));
        it.setC5(nz(method)); it.setDescription(nz(notes));
        this.svc.save(it);
        ra.addFlashAttribute("msg", resultId != null ? "Hasil diperbarui." : "Hasil ditambahkan.");
        return "redirect:/blims/qms/pt/" + id;
    }

    @PostMapping({"/blims/qms/pt/{id}/result/{resultId}/delete"})
    public String deleteResult(@PathVariable Long id, @PathVariable Long resultId,
                               Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/pt/" + id; }
        this.svc.deleteMaster(resultId);
        ra.addFlashAttribute("msg", "Hasil dihapus.");
        return "redirect:/blims/qms/pt/" + id;
    }

    /* ---------------- unggah sertifikat (versi) ---------------- */
    @PostMapping({"/blims/qms/pt/{id}/cert"})
    public String uploadCert(@PathVariable Long id,
                             @RequestParam(required = false) String certDate,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/pt/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/blims/qms/pt/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/qms/pt/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/blims/qms/pt/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "pt-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/qms/pt/" + id;
        }
        for (BlimsMasterItem v : this.svc.children("QMS_PTCERT", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_PTCERT").parentId(id)
                .name(file.getOriginalFilename()).c1(stored)
                .c2(nz(certDate).isEmpty() ? LocalDate.now().toString() : certDate)
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Certificate", p, "Sertifikat diunggah");
        ra.addFlashAttribute("msg", "Sertifikat diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/blims/qms/pt/" + id;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_PTLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
