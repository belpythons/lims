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
 * Templates - register template dokumen terkendali (Form & Record).
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_TEMPLATE    : code=Kode Template, name=Nama Template, c1=Jenis,
 *                     c2=Format, c3=Revisi, c4=Pemilik, c5=Keterangan Penggunaan,
 *                     description=deskripsi, status (Draft/Berlaku/Ditarik), orderNo
 *   QMS_TEMPLATEVER : parentId, code=rev, name=file asli, c1=file tersimpan, c2=tgl,
 *                     c4=oleh, c5=waktu, c6=Y/N aktif, status
 *   QMS_TEMPLATELOG : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsTemplateController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final List<String> JENIS = Arrays.asList(
            "Laporan Hasil Uji", "Sertifikat", "Surat", "Worksheet", "Prosedur", "Lainnya");
    private static final List<String> STATUS = Arrays.asList("Draft", "Berlaku", "Ditarik");

    private final BlimsService svc;

    public BlimsQmsTemplateController(BlimsService svc) {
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
        model.addAttribute("activeCat", "form-record");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("statuses", STATUS);
    }

    private List<BlimsMasterItem> templates() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_TEMPLATE"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));
        return l;
    }

    private BlimsMasterItem currentFile(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_TEMPLATEVER", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    /* ---------------- daftar ---------------- */
    @GetMapping({"/qms/p/templates"})
    public String list(@RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String q,
                       Model model, Authentication auth) {
        shell(model, auth);
        String needle = q == null ? "" : q.trim().toLowerCase();
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, berlaku = 0;

        for (BlimsMasterItem d : templates()) {
            total++;
            if ("Berlaku".equalsIgnoreCase(nz(d.getStatus()))) berlaku++;

            if (jenis != null && !jenis.isEmpty() && !jenis.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;
            if (!needle.isEmpty()
                    && !nz(d.getName()).toLowerCase().contains(needle)
                    && !nz(d.getCode()).toLowerCase().contains(needle)) continue;

            BlimsMasterItem f = currentFile(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("name", blank(d.getName()));
            m.put("jenis", blank(d.getC1()));
            m.put("format", blank(d.getC2()));
            m.put("rev", blank(d.getC3()));
            m.put("owner", blank(d.getC4()));
            m.put("status", blank(d.getStatus()));
            m.put("fileId", f == null ? null : f.getId());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("fJenis", jenis == null ? "" : jenis);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("kTotal", total);
        model.addAttribute("kBerlaku", berlaku);
        return "blims/qms-templates";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/qms/template/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_TEMPLATE".equals(d.getModule())) return "redirect:/qms/p/templates";
        model.addAttribute("d", d);
        model.addAttribute("file", currentFile(id));
        model.addAttribute("files", this.svc.children("QMS_TEMPLATEVER", id));
        model.addAttribute("logs", this.svc.children("QMS_TEMPLATELOG", id));
        return "blims/qms-templates-detail";
    }

    /* ---------------- buat / ubah ---------------- */
    @PostMapping({"/qms/template/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String name,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String format,
                       @RequestParam(required = false) String rev,
                       @RequestParam(required = false) String owner,
                       @RequestParam(required = false) String usage,
                       @RequestParam(required = false) String notes,
                       @RequestParam(required = false) String status,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/templates"; }
        if (nz(name).isEmpty()) { ra.addFlashAttribute("err", "Nama template wajib diisi."); return "redirect:/qms/p/templates"; }
        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_TEMPLATE".equals(d.getModule())) return "redirect:/qms/p/templates";
        } else {
            int seq = this.svc.masters("QMS_TEMPLATE").size() + 1;
            String autoCode = nz(code).isEmpty() ? ("TPL-" + String.format("%03d", seq)) : code.trim();
            d = BlimsMasterItem.builder().module("QMS_TEMPLATE").code(autoCode).orderNo(seq).status("Draft").build();
        }
        if (!isNew && !nz(code).isEmpty()) d.setCode(code.trim());
        d.setName(nz(name));
        d.setC1(nz(jenis)); d.setC2(nz(format)); d.setC3(nz(rev));
        d.setC4(nz(owner)); d.setC5(nz(usage));
        d.setDescription(nz(notes));
        if (isNew) d.setStatus(nz(status).isEmpty() ? "Draft" : status);
        else if (!nz(status).isEmpty()) d.setStatus(status);
        d = this.svc.save(d);
        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "Template dibuat: " + d.getName() : "Data template diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Template " + d.getCode() + " dibuat." : "Data diperbarui.");
        return "redirect:/qms/template/" + d.getId();
    }

    /* ---------------- unggah berkas template ---------------- */
    @PostMapping({"/qms/template/{id}/file"})
    public String uploadFile(@PathVariable Long id,
                             @RequestParam(required = false) String fileDate,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/template/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/qms/template/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/template/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/qms/template/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "template-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/qms/template/" + id;
        }
        int rev = this.svc.children("QMS_TEMPLATEVER", id).size() + 1;
        for (BlimsMasterItem v : this.svc.children("QMS_TEMPLATEVER", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_TEMPLATEVER").parentId(id)
                .code(String.valueOf(rev))
                .name(file.getOriginalFilename()).c1(stored)
                .c2(nz(fileDate).isEmpty() ? LocalDate.now().toString() : fileDate)
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Document", p, "Berkas template diunggah (rev " + rev + ")");
        ra.addFlashAttribute("msg", "Template diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/qms/template/" + id;
    }

    /* ---------------- hapus template ---------------- */
    @PostMapping({"/qms/template/{id}/delete"})
    public String deleteTemplate(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus template.");
            return "redirect:/qms/p/templates";
        }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) {
            ra.addFlashAttribute("err", "Template tidak ditemukan.");
            return "redirect:/qms/p/templates";
        }
        for (BlimsMasterItem v : this.svc.children("QMS_TEMPLATEVER", id)) this.svc.deleteMaster(v.getId());
        for (BlimsMasterItem l : this.svc.children("QMS_TEMPLATELOG", id)) this.svc.deleteMaster(l.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Template berhasil dihapus.");
        return "redirect:/qms/p/templates";
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_TEMPLATELOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
