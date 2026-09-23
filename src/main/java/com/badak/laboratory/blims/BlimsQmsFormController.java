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
 * Forms - register formulir terkendali laboratorium (Form & Record).
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_FORM    : code=No. Formulir, name=Judul Formulir, c1=Kategori,
 *                 c2=Prosedur/Dokumen Terkait, c3=Revisi, c4=Departemen/Seksi,
 *                 c5=Masa Retensi, c6=Distribusi, description=keterangan,
 *                 status (Draft/Berlaku/Ditarik), orderNo
 *   QMS_FORMVER : parentId, code=rev, name=file asli, c1=file tersimpan, c2=tgl,
 *                 c4=oleh, c5=waktu, c6=Y/N aktif, status  (formulir kosong terkendali)
 *   QMS_FORMLOG : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsFormController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final List<String> KATEGORI = Arrays.asList(
            "Pengambilan Sampel", "Pengujian / Worksheet", "Kalibrasi",
            "Pemeliharaan Alat", "Rekaman Mutu", "Lainnya");
    private static final List<String> STATUS = Arrays.asList("Draft", "Berlaku", "Ditarik");

    private final BlimsService svc;

    public BlimsQmsFormController(BlimsService svc) {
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
        model.addAttribute("kategoriList", KATEGORI);
        model.addAttribute("statuses", STATUS);
    }

    private List<BlimsMasterItem> forms() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_FORM"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getCode()).toLowerCase()));
        return l;
    }

    private BlimsMasterItem currentFile(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_FORMVER", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    /* ---------------- daftar ---------------- */
    @GetMapping({"/qms/p/forms"})
    public String list(@RequestParam(required = false) String kategori,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String q,
                       Model model, Authentication auth) {
        shell(model, auth);
        String needle = q == null ? "" : q.trim().toLowerCase();
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, berlaku = 0;

        for (BlimsMasterItem d : forms()) {
            total++;
            if ("Berlaku".equalsIgnoreCase(nz(d.getStatus()))) berlaku++;

            if (kategori != null && !kategori.isEmpty() && !kategori.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;
            if (!needle.isEmpty()
                    && !nz(d.getName()).toLowerCase().contains(needle)
                    && !nz(d.getCode()).toLowerCase().contains(needle)) continue;

            BlimsMasterItem f = currentFile(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("no", d.getOrderNo() == null ? (rows.size() + 1) : d.getOrderNo());
            m.put("code", blank(d.getCode()));
            m.put("name", blank(d.getName()));
            m.put("kategori", blank(d.getC1()));
            m.put("proc", blank(d.getC2()));
            m.put("rev", nz(d.getC3()).isEmpty() ? "00" : d.getC3());
            m.put("noTerbit", blank(d.getC6()));
            m.put("tglTerbit", blank(d.getC7()));
            m.put("dept", blank(d.getC4()));
            m.put("ket", nz(d.getDescription()).isEmpty() ? (nz(d.getC1()).isEmpty() ? "-" : d.getC1()) : d.getDescription());
            m.put("status", nz(d.getStatus()).isEmpty() ? "Berlaku" : d.getStatus());
            m.put("file", f);
            m.put("fileId", f == null ? null : f.getId());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("fKategori", kategori == null ? "" : kategori);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("kTotal", total);
        model.addAttribute("kBerlaku", berlaku);
        return "blims/qms-forms";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/qms/form/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_FORM".equals(d.getModule())) return "redirect:/qms/p/forms";
        model.addAttribute("d", d);
        model.addAttribute("file", currentFile(id));
        model.addAttribute("files", this.svc.children("QMS_FORMVER", id));
        model.addAttribute("logs", this.svc.children("QMS_FORMLOG", id));
        return "blims/qms-forms-detail";
    }

    /* ---------------- buat / ubah ---------------- */
    @PostMapping({"/qms/form/save", "/qms/form/add"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam(value = "name", required = false) String name,
                       @RequestParam(value = "judul", required = false) String judul,
                       @RequestParam(value = "code", required = false) String code,
                       @RequestParam(value = "docno", required = false) String docno,
                       @RequestParam(required = false) String kategori,
                       @RequestParam(required = false) String proc,
                       @RequestParam(required = false) String rev,
                       @RequestParam(value = "noTerbit", required = false) String noTerbit,
                       @RequestParam(value = "terbit", required = false) String terbit,
                       @RequestParam(value = "tglTerbit", required = false) String tglTerbit,
                       @RequestParam(required = false) String dept,
                       @RequestParam(required = false) String retensi,
                       @RequestParam(required = false) String distribusi,
                       @RequestParam(value = "notes", required = false) String notes,
                       @RequestParam(value = "ket", required = false) String ket,
                       @RequestParam(required = false) String status,
                       @RequestParam(value = "file", required = false) MultipartFile file,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/forms"; }
        String formTitle = !nz(judul).isEmpty() ? judul : name;
        String formCode = !nz(docno).isEmpty() ? docno : code;
        String formTerbit = !nz(terbit).isEmpty() ? terbit : tglTerbit;
        String formKet = !nz(ket).isEmpty() ? ket : notes;

        if (nz(formTitle).isEmpty()) { ra.addFlashAttribute("err", "Judul formulir wajib diisi."); return "redirect:/qms/p/forms"; }
        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_FORM".equals(d.getModule())) return "redirect:/qms/p/forms";
        } else {
            int seq = this.svc.masters("QMS_FORM").size() + 1;
            String autoCode = nz(formCode).isEmpty() ? ("FRM-" + String.format("%03d", seq)) : formCode.trim();
            d = BlimsMasterItem.builder().module("QMS_FORM").code(autoCode).orderNo(seq).status("Berlaku").build();
        }
        if (!isNew && !nz(formCode).isEmpty()) d.setCode(formCode.trim());
        d.setName(nz(formTitle));
        d.setC1(nz(kategori)); d.setC2(nz(proc)); d.setC3(nz(rev).isEmpty() ? "00" : rev.trim());
        d.setC4(nz(dept)); d.setC5(nz(retensi));
        d.setC6(nz(noTerbit).isEmpty() ? (!nz(distribusi).isEmpty() ? distribusi : "01") : noTerbit.trim());
        d.setC7(nz(formTerbit));
        d.setDescription(nz(formKet));
        if (isNew) d.setStatus(nz(status).isEmpty() ? "Berlaku" : status);
        else if (!nz(status).isEmpty()) d.setStatus(status);
        d = this.svc.save(d);

        // Upload berkas jika ada
        if (file != null && !file.isEmpty()) {
            simpanBerkasForm(d.getId(), file, p);
        }

        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "Formulir dibuat: " + d.getName() : "Data formulir diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Formulir " + d.getCode() + " berhasil ditambahkan." : "Data formulir diperbarui.");
        return "redirect:/qms/p/forms";
    }

    /* ---------------- unggah formulir kosong per baris / detail ---------------- */
    @PostMapping({"/qms/form/{id}/file", "/qms/form/entry/{id}/file"})
    public String uploadFile(@PathVariable Long id,
                             @RequestParam(required = false) String fileDate,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/forms"; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/qms/p/forms"; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/p/forms"; }
        String err = simpanBerkasForm(id, file, p);
        if (err != null) {
            ra.addFlashAttribute("err", err);
        } else {
            ra.addFlashAttribute("msg", "Berkas formulir berhasil diunggah.");
        }
        return "redirect:/qms/p/forms";
    }

    private String simpanBerkasForm(Long id, MultipartFile file, Principal p) {
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx") || fn.endsWith(".doc") || fn.endsWith(".xls"))) {
            return "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.";
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "form-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            return "Gagal menyimpan berkas: " + e.getMessage();
        }
        int rev = this.svc.children("QMS_FORMVER", id).size() + 1;
        for (BlimsMasterItem v : this.svc.children("QMS_FORMVER", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_FORMVER").parentId(id)
                .code(String.valueOf(rev))
                .name(file.getOriginalFilename()).c1(stored)
                .c2(LocalDate.now().toString())
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Document", p, "Formulir kosong diunggah (rev " + rev + ")");
        return null;
    }

    /* ---------------- hapus formulir ---------------- */
    @PostMapping({"/qms/form/{id}/delete", "/qms/form/entry/{id}/delete"})
    public String deleteForm(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus formulir.");
            return "redirect:/qms/p/forms";
        }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) {
            ra.addFlashAttribute("err", "Formulir tidak ditemukan.");
            return "redirect:/qms/p/forms";
        }
        for (BlimsMasterItem v : this.svc.children("QMS_FORMVER", id)) this.svc.deleteMaster(v.getId());
        for (BlimsMasterItem l : this.svc.children("QMS_FORMLOG", id)) this.svc.deleteMaster(l.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Formulir berhasil dihapus.");
        return "redirect:/qms/p/forms";
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_FORMLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
