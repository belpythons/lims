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
 * Records - daftar rekaman mutu & pengendalian retensi (Form & Record).
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_RECORD  : code=Kode Rekaman, name=Nama Rekaman, c1=Jenis,
 *                 c2=Formulir Terkait, c3=Masa Retensi, c4=Lokasi Simpan,
 *                 c5=Penanggung Jawab, c6=Media, description=keterangan,
 *                 status (Aktif/Diarsipkan/Dimusnahkan), orderNo
 *   QMS_RECFILE : parentId, name=file asli, c1=file tersimpan, c2=tgl,
 *                 c3=Periode/keterangan, c4=oleh, c5=waktu, c6=Y, status
 *                 (berkas bukti rekaman - daftar bertambah, tidak menggantikan)
 *   QMS_RECLOG  : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsRecordController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final List<String> JENIS = Arrays.asList(
            "Rekaman Pengujian", "Rekaman Kalibrasi", "Rekaman Pemeliharaan",
            "Rekaman Pelatihan", "Rekaman Sistem Mutu", "Lainnya");
    static final List<String> MEDIA = Arrays.asList("Fisik", "Digital", "Fisik & Digital");
    private static final List<String> STATUS = Arrays.asList("Aktif", "Diarsipkan", "Dimusnahkan");

    private final BlimsService svc;

    public BlimsQmsRecordController(BlimsService svc) {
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
        model.addAttribute("mediaList", MEDIA);
        model.addAttribute("statuses", STATUS);
    }

    private List<BlimsMasterItem> records() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_RECORD"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getCode()).toLowerCase()));
        return l;
    }

    /* ---------------- daftar ---------------- */
    @GetMapping({"/qms/p/records"})
    public String list(@RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String q,
                       Model model, Authentication auth) {
        shell(model, auth);
        String needle = q == null ? "" : q.trim().toLowerCase();
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, aktif = 0, arsip = 0;

        for (BlimsMasterItem d : records()) {
            total++;
            if ("Aktif".equalsIgnoreCase(nz(d.getStatus()))) aktif++;
            if ("Diarsipkan".equalsIgnoreCase(nz(d.getStatus()))) arsip++;

            if (jenis != null && !jenis.isEmpty() && !jenis.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;
            if (!needle.isEmpty()
                    && !nz(d.getName()).toLowerCase().contains(needle)
                    && !nz(d.getCode()).toLowerCase().contains(needle)) continue;

            List<BlimsMasterItem> files = new ArrayList<>(this.svc.children("QMS_RECFILE", d.getId()));
            files.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
            BlimsMasterItem f = files.isEmpty() ? null : files.get(0);

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("no", d.getOrderNo() == null ? (rows.size() + 1) : d.getOrderNo());
            m.put("code", blank(d.getCode()));
            m.put("name", blank(d.getName()));
            m.put("jenis", blank(d.getC1()));
            m.put("form", blank(d.getC2()));
            m.put("rev", nz(d.getC3()).isEmpty() ? "00" : d.getC3());
            m.put("noTerbit", blank(d.getC4()));
            m.put("tglTerbit", blank(d.getC5()));
            m.put("media", blank(d.getC6()));
            m.put("ket", nz(d.getDescription()).isEmpty() ? (nz(d.getC1()).isEmpty() ? "-" : d.getC1()) : d.getDescription());
            m.put("status", nz(d.getStatus()).isEmpty() ? "Aktif" : d.getStatus());
            m.put("files", files.size());
            m.put("file", f);
            m.put("fileId", f == null ? null : f.getId());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("fJenis", jenis == null ? "" : jenis);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("kTotal", total);
        model.addAttribute("kAktif", aktif);
        model.addAttribute("kArsip", arsip);
        return "blims/qms-records";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/qms/record/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_RECORD".equals(d.getModule())) return "redirect:/qms/p/records";
        List<BlimsMasterItem> files = new ArrayList<>(this.svc.children("QMS_RECFILE", id));
        files.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
        model.addAttribute("d", d);
        model.addAttribute("files", files);
        model.addAttribute("logs", this.svc.children("QMS_RECLOG", id));
        return "blims/qms-records-detail";
    }

    /* ---------------- buat / ubah ---------------- */
    @PostMapping({"/qms/record/save", "/qms/record/add"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam(value = "name", required = false) String name,
                       @RequestParam(value = "judul", required = false) String judul,
                       @RequestParam(value = "code", required = false) String code,
                       @RequestParam(value = "recno", required = false) String recno,
                       @RequestParam(value = "docno", required = false) String docno,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String form,
                       @RequestParam(required = false) String retensi,
                       @RequestParam(required = false) String lokasi,
                       @RequestParam(required = false) String pic,
                       @RequestParam(required = false) String media,
                       @RequestParam(required = false) String rev,
                       @RequestParam(value = "noTerbit", required = false) String noTerbit,
                       @RequestParam(value = "terbit", required = false) String terbit,
                       @RequestParam(value = "tglTerbit", required = false) String tglTerbit,
                       @RequestParam(value = "notes", required = false) String notes,
                       @RequestParam(value = "ket", required = false) String ket,
                       @RequestParam(required = false) String status,
                       @RequestParam(value = "file", required = false) MultipartFile file,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/records"; }
        String recTitle = !nz(judul).isEmpty() ? judul : name;
        String recCode = !nz(recno).isEmpty() ? recno : (!nz(docno).isEmpty() ? docno : code);
        String recTerbit = !nz(terbit).isEmpty() ? terbit : tglTerbit;
        String recKet = !nz(ket).isEmpty() ? ket : notes;

        if (nz(recTitle).isEmpty()) { ra.addFlashAttribute("err", "Nama rekaman wajib diisi."); return "redirect:/qms/p/records"; }
        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_RECORD".equals(d.getModule())) return "redirect:/qms/p/records";
        } else {
            int seq = this.svc.masters("QMS_RECORD").size() + 1;
            String autoCode = nz(recCode).isEmpty() ? ("REC-" + String.format("%03d", seq)) : recCode.trim();
            d = BlimsMasterItem.builder().module("QMS_RECORD").code(autoCode).orderNo(seq).status("Aktif").build();
        }
        if (!isNew && !nz(recCode).isEmpty()) d.setCode(recCode.trim());
        d.setName(nz(recTitle));
        d.setC1(nz(jenis)); d.setC2(nz(form));
        d.setC3(nz(rev).isEmpty() ? (!nz(retensi).isEmpty() ? retensi : "00") : rev.trim());
        d.setC4(nz(noTerbit).isEmpty() ? (!nz(lokasi).isEmpty() ? lokasi : "01") : noTerbit.trim());
        d.setC5(nz(recTerbit).isEmpty() ? (!nz(pic).isEmpty() ? pic : "") : recTerbit.trim());
        d.setC6(nz(media));
        d.setDescription(nz(recKet));
        if (isNew) d.setStatus(nz(status).isEmpty() ? "Aktif" : status);
        else if (!nz(status).isEmpty()) d.setStatus(status);
        d = this.svc.save(d);

        // Upload berkas jika ada
        if (file != null && !file.isEmpty()) {
            simpanBerkasRec(d.getId(), file, p);
        }

        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "Rekaman didaftarkan: " + d.getName() : "Data rekaman diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Rekaman " + d.getCode() + " didaftarkan." : "Data diperbarui.");
        return "redirect:/qms/p/records";
    }

    /* ---------------- ubah status (arsip / musnah) ---------------- */
    @PostMapping({"/qms/record/{id}/status"})
    public String changeStatus(@PathVariable Long id,
                               @RequestParam String status,
                               @RequestParam(required = false) String note,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/record/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_RECORD".equals(d.getModule())) return "redirect:/qms/p/records";
        if (!STATUS.contains(status)) { ra.addFlashAttribute("err", "Status tidak valid."); return "redirect:/qms/record/" + id; }
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", p, "Status: " + old + " → " + status + (nz(note).isEmpty() ? "" : " - " + note.trim()));
        ra.addFlashAttribute("msg", "Status rekaman diubah menjadi " + status + ".");
        return "redirect:/qms/record/" + id;
    }

    /* ---------------- tambah berkas bukti per baris / detail ---------------- */
    @PostMapping({"/qms/record/{id}/file", "/qms/record/entry/{id}/file"})
    public String uploadFile(@PathVariable Long id,
                             @RequestParam(required = false) String fileDate,
                             @RequestParam(required = false) String periode,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/records"; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/qms/p/records"; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/p/records"; }
        String err = simpanBerkasRec(id, file, p);
        if (err != null) {
            ra.addFlashAttribute("err", err);
        } else {
            ra.addFlashAttribute("msg", "Berkas rekaman berhasil diunggah.");
        }
        return "redirect:/qms/p/records";
    }

    private String simpanBerkasRec(Long id, MultipartFile file, Principal p) {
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
            stored = "record-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            return "Gagal menyimpan berkas: " + e.getMessage();
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_RECFILE").parentId(id)
                .name(file.getOriginalFilename()).c1(stored)
                .c2(LocalDate.now().toString())
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Document", p, "Berkas bukti rekaman ditambahkan");
        return null;
    }

    @PostMapping({"/qms/record/{id}/file/{fileId}/delete"})
    public String deleteFile(@PathVariable Long id, @PathVariable Long fileId,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/record/" + id; }
        this.svc.deleteMaster(fileId);
        log(id, "Document", p, "Berkas bukti dihapus");
        ra.addFlashAttribute("msg", "Berkas dihapus.");
        return "redirect:/qms/record/" + id;
    }

    /* ---------------- hapus rekaman ---------------- */
    @PostMapping({"/qms/record/{id}/delete", "/qms/record/entry/{id}/delete"})
    public String deleteRecord(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus rekaman.");
            return "redirect:/qms/p/records";
        }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) {
            ra.addFlashAttribute("err", "Rekaman tidak ditemukan.");
            return "redirect:/qms/p/records";
        }
        for (BlimsMasterItem f : this.svc.children("QMS_RECFILE", id)) this.svc.deleteMaster(f.getId());
        for (BlimsMasterItem l : this.svc.children("QMS_RECLOG", id)) this.svc.deleteMaster(l.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Rekaman berhasil dihapus.");
        return "redirect:/qms/p/records";
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_RECLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
