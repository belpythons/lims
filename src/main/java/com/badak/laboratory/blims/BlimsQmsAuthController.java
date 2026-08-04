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
 * Authorization Record — catatan penunjukan/otorisasi personil (Personnel & Competency).
 *
 * Menetapkan siapa berwenang melakukan aktivitas apa (metode uji, operasi alat,
 * verifikasi/pengesahan hasil) beserta dasar penunjukan dan masa berlakunya.
 * Personel dibaca dari MPS_PERSON (tidak diduplikasi).
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_AUTH    : code=No. Otorisasi, name=Nama Personil, c1=employeeNo,
 *                 c2=Ruang Lingkup/Aktivitas, c3=Jenis, c4=Diberikan Oleh,
 *                 c5=Tgl Efektif, c6=Tgl Review, description=Dasar/Catatan,
 *                 status (Aktif/Ditangguhkan/Dicabut/Kadaluarsa), orderNo
 *   QMS_AUTHVER : parentId, code=rev, name=file asli, c1=file tersimpan, c2=tgl,
 *                 c4=oleh, c5=waktu, c6=Y/N aktif, status  (SK / surat penunjukan)
 *   QMS_AUTHLOG : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsAuthController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final List<String> JENIS = Arrays.asList(
            "Metode Uji", "Operasi Peralatan", "Verifikasi Hasil",
            "Pengesahan Laporan", "Sampling", "Kalibrasi", "Lainnya");
    private static final List<String> STATUS = Arrays.asList("Aktif", "Ditangguhkan", "Dicabut", "Kadaluarsa");

    private final BlimsService svc;

    public BlimsQmsAuthController(BlimsService svc) {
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

    private List<BlimsMasterItem> people() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("MPS_PERSON"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));
        return l;
    }

    private List<BlimsMasterItem> auths() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_AUTH"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()).reversed());
        return l;
    }

    private BlimsMasterItem currentDoc(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_AUTHVER", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    /* ---------------- daftar ---------------- */
    @GetMapping({"/blims/qms/p/authorization"})
    public String list(@RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String status,
                       Model model, Authentication auth) {
        shell(model, auth);
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, aktif = 0, review = 0;
        String today = LocalDate.now().toString();

        for (BlimsMasterItem d : auths()) {
            total++;
            if ("Aktif".equalsIgnoreCase(nz(d.getStatus()))) aktif++;
            boolean due = !nz(d.getC6()).isEmpty() && nz(d.getC6()).compareTo(today) <= 0
                    && "Aktif".equalsIgnoreCase(nz(d.getStatus()));
            if (due) review++;

            if (jenis != null && !jenis.isEmpty() && !jenis.equals(nz(d.getC3()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;

            BlimsMasterItem doc = currentDoc(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("name", blank(d.getName()));
            m.put("emp", blank(d.getC1()));
            m.put("scope", blank(d.getC2()));
            m.put("jenis", blank(d.getC3()));
            m.put("by", blank(d.getC4()));
            m.put("eff", blank(d.getC5()));
            m.put("review", nz(d.getC6()));
            m.put("due", due);
            m.put("status", blank(d.getStatus()));
            m.put("docId", doc == null ? null : doc.getId());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("fJenis", jenis == null ? "" : jenis);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("persons", people());
        model.addAttribute("kTotal", total);
        model.addAttribute("kAktif", aktif);
        model.addAttribute("kReview", review);
        return "blims/qms-auth";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/blims/qms/auth/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_AUTH".equals(d.getModule())) return "redirect:/blims/qms/p/authorization";
        model.addAttribute("d", d);
        model.addAttribute("persons", people());
        model.addAttribute("doc", currentDoc(id));
        model.addAttribute("docs", this.svc.children("QMS_AUTHVER", id));
        model.addAttribute("logs", this.svc.children("QMS_AUTHLOG", id));
        boolean due = !nz(d.getC6()).isEmpty() && nz(d.getC6()).compareTo(LocalDate.now().toString()) <= 0
                && "Aktif".equalsIgnoreCase(nz(d.getStatus()));
        model.addAttribute("due", due);
        return "blims/qms-auth-detail";
    }

    /* ---------------- buat / ubah ---------------- */
    @PostMapping({"/blims/qms/auth/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String emp,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String scope,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String by,
                       @RequestParam(required = false) String eff,
                       @RequestParam(required = false) String review,
                       @RequestParam(required = false) String notes,
                       @RequestParam(required = false) String status,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/authorization"; }
        if (nz(emp).isEmpty()) { ra.addFlashAttribute("err", "Personil wajib dipilih."); return "redirect:/blims/qms/p/authorization"; }

        String empName = emp;
        for (BlimsMasterItem person : people()) if (emp.equals(nz(person.getCode()))) { empName = nz(person.getName()); break; }

        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_AUTH".equals(d.getModule())) return "redirect:/blims/qms/p/authorization";
        } else {
            int seq = this.svc.masters("QMS_AUTH").size() + 1;
            String autoCode = nz(code).isEmpty() ? ("AUTH-" + String.format("%03d", seq)) : code.trim();
            d = BlimsMasterItem.builder().module("QMS_AUTH").code(autoCode).orderNo(seq).status("Aktif").build();
        }
        if (!isNew && !nz(code).isEmpty()) d.setCode(code.trim());
        d.setName(empName);
        d.setC1(nz(emp)); d.setC2(nz(scope)); d.setC3(nz(jenis));
        d.setC4(nz(by)); d.setC5(nz(eff)); d.setC6(nz(review));
        d.setDescription(nz(notes));
        if (isNew) d.setStatus(nz(status).isEmpty() ? "Aktif" : status);
        else if (!nz(status).isEmpty()) d.setStatus(status);
        d = this.svc.save(d);
        log(d.getId(), isNew ? "Create" : "Update", p,
                isNew ? "Otorisasi dibuat: " + empName + " — " + nz(jenis) : "Data otorisasi diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Otorisasi " + d.getCode() + " dibuat." : "Data diperbarui.");
        return "redirect:/blims/qms/auth/" + d.getId();
    }

    /* ---------------- ubah status (tangguhkan / cabut / aktifkan) ---------------- */
    @PostMapping({"/blims/qms/auth/{id}/status"})
    public String changeStatus(@PathVariable Long id,
                               @RequestParam String status,
                               @RequestParam(required = false) String note,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/auth/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_AUTH".equals(d.getModule())) return "redirect:/blims/qms/p/authorization";
        if (!STATUS.contains(status)) { ra.addFlashAttribute("err", "Status tidak valid."); return "redirect:/blims/qms/auth/" + id; }
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", p, "Status: " + old + " → " + status + (nz(note).isEmpty() ? "" : " — " + note.trim()));
        ra.addFlashAttribute("msg", "Status otorisasi diubah menjadi " + status + ".");
        return "redirect:/blims/qms/auth/" + id;
    }

    /* ---------------- unggah SK / surat penunjukan ---------------- */
    @PostMapping({"/blims/qms/auth/{id}/doc"})
    public String uploadDoc(@PathVariable Long id,
                            @RequestParam(required = false) String docDate,
                            @RequestParam("file") MultipartFile file,
                            Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/auth/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/blims/qms/auth/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/qms/auth/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/blims/qms/auth/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "auth-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/qms/auth/" + id;
        }
        int rev = this.svc.children("QMS_AUTHVER", id).size() + 1;
        for (BlimsMasterItem v : this.svc.children("QMS_AUTHVER", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_AUTHVER").parentId(id)
                .code(String.valueOf(rev))
                .name(file.getOriginalFilename()).c1(stored)
                .c2(nz(docDate).isEmpty() ? LocalDate.now().toString() : docDate)
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Document", p, "SK / surat penunjukan diunggah (rev " + rev + ")");
        ra.addFlashAttribute("msg", "Dokumen diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/blims/qms/auth/" + id;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_AUTHLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
