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
    private static final List<String> STATUS = Arrays.asList("Active", "Withdrawn");

    private final BlimsService svc;

    public BlimsQmsTemplateController(BlimsService svc) {
        this.svc = svc;
    }

    /* revisi37-24sep: Konvensi D paket revisi #31-#44 - pengisian data hanya
       untuk admin. Sebelumnya MANAGER dan REVIEWER ikut bisa menulis. */
    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    /* revisi37-24sep: Konvensi B - kolom Status hanya mengenal Active/Withdrawn.
       Data lama memakai Draft/Berlaku/Ditarik, jadi dipetakan saat dibaca supaya
       tidak perlu migrasi basis data dan entri lama tetap tampil wajar. */
    static String statusTampil(String raw) {
        String v = nz(raw);
        if (v.isEmpty()) return "Active";
        if (v.equalsIgnoreCase("Withdrawn") || v.equalsIgnoreCase("Ditarik")
                || v.equalsIgnoreCase("Obsolete")) return "Withdrawn";
        return "Active";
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
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getCode()).toLowerCase()));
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
        int total = 0, aktif = 0, ditarik = 0;

        for (BlimsMasterItem d : templates()) {
            total++;
            if ("Withdrawn".equals(statusTampil(d.getStatus()))) ditarik++; else aktif++;

            if (jenis != null && !jenis.isEmpty() && !jenis.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(statusTampil(d.getStatus()))) continue;
            if (!needle.isEmpty()
                    && !nz(d.getName()).toLowerCase().contains(needle)
                    && !nz(d.getCode()).toLowerCase().contains(needle)) continue;

            BlimsMasterItem f = currentFile(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("no", d.getOrderNo() == null ? (rows.size() + 1) : d.getOrderNo());
            m.put("code", blank(d.getCode()));
            m.put("name", blank(d.getName()));
            m.put("jenis", blank(d.getC1()));
            m.put("format", blank(d.getC2()));
            m.put("rev", nz(d.getC3()).isEmpty() ? "00" : d.getC3());
            m.put("noTerbit", nz(d.getC4()).isEmpty() ? "01" : d.getC4());
            m.put("tglTerbit", blank(d.getC5()));
            m.put("ket", nz(d.getDescription()).isEmpty() ? "-" : d.getDescription());
            m.put("status", statusTampil(d.getStatus()));
            m.put("file", f);
            m.put("fileId", f == null ? null : f.getId());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("fJenis", jenis == null ? "" : jenis);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("kTotal", total);
        model.addAttribute("kActive", aktif);
        model.addAttribute("kWithdrawn", ditarik);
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
    @PostMapping({"/qms/template/save", "/qms/template/add"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam(value = "name", required = false) String name,
                       @RequestParam(value = "judul", required = false) String judul,
                       @RequestParam(value = "code", required = false) String code,
                       @RequestParam(value = "docno", required = false) String docno,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String format,
                       @RequestParam(required = false) String rev,
                       @RequestParam(value = "noTerbit", required = false) String noTerbit,
                       @RequestParam(value = "owner", required = false) String owner,
                       @RequestParam(value = "tglTerbit", required = false) String tglTerbit,
                       @RequestParam(value = "terbit", required = false) String terbit,
                       @RequestParam(value = "usage", required = false) String usage,
                       @RequestParam(value = "notes", required = false) String notes,
                       @RequestParam(value = "ket", required = false) String ket,
                       @RequestParam(required = false) String status,
                       @RequestParam(value = "file", required = false) MultipartFile file,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/templates"; }
        String tplTitle = !nz(judul).isEmpty() ? judul : name;
        String tplCode = !nz(docno).isEmpty() ? docno : code;
        String tplTerbit = !nz(terbit).isEmpty() ? terbit : tglTerbit;
        String tplKet = !nz(ket).isEmpty() ? ket : (!nz(usage).isEmpty() ? usage : notes);

        if (nz(tplTitle).isEmpty()) { ra.addFlashAttribute("err", "Nama template wajib diisi."); return "redirect:/qms/p/templates"; }
        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_TEMPLATE".equals(d.getModule())) return "redirect:/qms/p/templates";
        } else {
            int seq = this.svc.masters("QMS_TEMPLATE").size() + 1;
            String autoCode = nz(tplCode).isEmpty() ? ("TPL-" + String.format("%03d", seq)) : tplCode.trim();
            d = BlimsMasterItem.builder().module("QMS_TEMPLATE").code(autoCode).orderNo(seq).status("Active").build();
        }
        if (!isNew && !nz(tplCode).isEmpty()) d.setCode(tplCode.trim());
        d.setName(nz(tplTitle));
        d.setC1(nz(jenis)); d.setC2(nz(format)); d.setC3(nz(rev).isEmpty() ? "00" : rev.trim());
        d.setC4(nz(noTerbit).isEmpty() ? (!nz(owner).isEmpty() ? owner : "01") : noTerbit.trim());
        d.setC5(nz(tplTerbit));
        d.setDescription(nz(tplKet));
        if (isNew) d.setStatus(statusTampil(status));
        else if (!nz(status).isEmpty()) d.setStatus(statusTampil(status));
        d = this.svc.save(d);

        if (file != null && !file.isEmpty()) {
            simpanBerkasTemplate(d.getId(), file, p);
        }

        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "Template dibuat: " + d.getName() : "Data template diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Template " + d.getCode() + " berhasil ditambahkan." : "Data diperbarui.");
        return "redirect:/qms/p/templates";
    }

    /* ---------------- unggah berkas template per baris / detail ---------------- */
    @PostMapping({"/qms/template/{id}/file", "/qms/template/entry/{id}/file"})
    public String uploadFile(@PathVariable Long id,
                             @RequestParam(required = false) String fileDate,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/templates"; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/qms/p/templates"; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/p/templates"; }
        String err = simpanBerkasTemplate(id, file, p);
        if (err != null) {
            ra.addFlashAttribute("err", err);
        } else {
            ra.addFlashAttribute("msg", "Berkas template berhasil diunggah.");
        }
        return "redirect:/qms/p/templates";
    }

    private String simpanBerkasTemplate(Long id, MultipartFile file, Principal p) {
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
            stored = "template-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            return "Gagal menyimpan berkas: " + e.getMessage();
        }
        int rev = this.svc.children("QMS_TEMPLATEVER", id).size() + 1;
        for (BlimsMasterItem v : this.svc.children("QMS_TEMPLATEVER", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_TEMPLATEVER").parentId(id)
                .code(String.valueOf(rev))
                .name(file.getOriginalFilename()).c1(stored)
                .c2(LocalDate.now().toString())
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Document", p, "Berkas template diunggah (rev " + rev + ")");
        return null;
    }

    /* ---------------- hapus template ---------------- */
    @PostMapping({"/qms/template/{id}/delete", "/qms/template/entry/{id}/delete"})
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
