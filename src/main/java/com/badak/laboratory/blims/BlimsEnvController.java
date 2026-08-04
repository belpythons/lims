package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
 * Module Environment Control — penyimpanan dokumen &amp; data laboratory per
 * folder (permintaan client, 30 Jul 2026): kartu-kartu folder, di dalamnya bisa
 * unggah berkas yang bisa direvisi bersama (riwayat versi, versi lama tidak
 * pernah hilang), dan bisa diunggah versi bertanda tangan lewat alur B-Sign
 * yang sama seperti QMS Monthly Report: tulis/siapkan berkas -> unduh PDF ->
 * tanda tangan di B-Sign -> unggah hasilnya di sini sebagai versi resmi.
 *
 * Module BERDIRI SENDIRI seperti QMS/MPS/Inventory/Maintenance: bar atas + nav
 * sendiri (env-layout.html), kartunya di Module Selection diaktifkan.
 *
 * Folder dibuat oleh pengguna sendiri (bukan kategori tetap) karena modul ini
 * dimaksudkan sebagai tempat penyimpanan umum data laboratory, bukan daftar
 * kategori yang sudah ditentukan dari awal.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   ENV_FOLDER : code=slug, name=nama folder, description=keterangan,
 *                c1=dibuat oleh, c2=dibuat pada, status=Active|Archived
 *   ENV_DOC    : parentId=folder. code=nomor dokumen (opsional), name=judul,
 *                c1=kategori/jenis (bebas), description=deskripsi,
 *                status=Draft|Under Review|Active|Approved|Superseded|Obsolete|Archived
 *   ENV_DOCVER : parentId=dokumen. code=no revisi, name=nama file asli,
 *                c1=nama file tersimpan, c2=tanggal, c4=diunggah oleh,
 *                c5=waktu unggah, c6=Y/N versi aktif, description=catatan,
 *                status=Active|Superseded|Signed
 *   ENV_DOCLOG : parentId=dokumen. name=aksi, c1=user, c2=waktu,
 *                description=keterangan
 *
 * Semua folder & dokumen mulai KOSONG -- data milik client, tidak ada satu
 * baris contoh pun yang dibuat sendiri di sini.
 */
@Controller
public class BlimsEnvController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/env/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final String M_FOLDER = "ENV_FOLDER";
    static final String M_DOC = "ENV_DOC";
    static final String M_DOCVER = "ENV_DOCVER";
    static final String M_DOCLOG = "ENV_DOCLOG";

    static final List<String> STATUSES = Arrays.asList(
            "Draft", "Under Review", "Active", "Approved", "Superseded", "Obsolete", "Archived");

    private final BlimsService svc;

    public BlimsEnvController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private void shell(Model model, Authentication auth, String active) {
        model.addAttribute("active", active);
        model.addAttribute("canWrite", canWrite(auth));
    }

    /* ==================================================================
       data dasar
       ================================================================== */

    private List<BlimsMasterItem> folders() { return this.svc.masters(M_FOLDER); }

    private List<BlimsMasterItem> docsOf(Long folderId) { return this.svc.children(M_DOC, folderId); }

    private List<BlimsMasterItem> versions(Long docId) {
        List<BlimsMasterItem> v = new ArrayList<>(this.svc.children(M_DOCVER, docId));
        v.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC5())).reversed());
        return v;
    }

    private BlimsMasterItem currentVersion(Long docId) {
        for (BlimsMasterItem v : versions(docId)) if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        List<BlimsMasterItem> all = versions(docId);
        return all.isEmpty() ? null : all.get(0);
    }

    private static final DateTimeFormatter LOG_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private boolean recentlyUpdated(BlimsMasterItem version, LocalDateTime cutoff) {
        try { return LocalDateTime.parse(nz(version.getC5()), LOG_FMT).isAfter(cutoff); }
        catch (Exception e) { return false; }
    }

    /** aktivitas terbaru lintas folder (dari ENV_DOCLOG semua dokumen), untuk panel
        "Aktivitas Terbaru" di halaman folder -- data asli dari log yang sudah ada,
        tidak ada satu baris pun dikarang. */
    private List<Map<String, Object>> recentActivity(List<BlimsMasterItem> allFolders, int limit) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsMasterItem f : allFolders) {
            for (BlimsMasterItem d : docsOf(f.getId())) {
                for (BlimsMasterItem l : this.svc.children(M_DOCLOG, d.getId())) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("action", blank(l.getName()));
                    m.put("by", blank(l.getC1()));
                    m.put("at", blank(l.getC2()));
                    m.put("desc", blank(l.getDescription()));
                    m.put("docId", d.getId());
                    m.put("docTitle", blank(d.getName()));
                    m.put("folderName", blank(f.getName()));
                    out.add(m);
                }
            }
        }
        out.sort((a, b) -> String.valueOf(b.get("at")).compareTo(String.valueOf(a.get("at"))));
        return out.size() > limit ? out.subList(0, limit) : out;
    }

    /* ==================================================================
       halaman: kartu-kartu folder (gaya "My Drive" -- permintaan client 31 Jul 2026:
       tampilan sebelumnya dinilai "polos banget cuma folder dokumen", diminta
       dikembangkan supaya mirip Google Drive)
       ================================================================== */
    @GetMapping({"/blims/env", "/blims/env/"})
    public String folderGrid(Model model, Authentication auth, Principal p) {
        shell(model, auth, "dashboard");
        model.addAttribute("displayName", p != null ? p.getName() : "Pengguna");
        model.addAttribute("todayLabel",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", new Locale("id", "ID"))));

        List<BlimsMasterItem> all = folders();
        all.sort(Comparator.comparing((BlimsMasterItem f) -> nz(f.getName()).toLowerCase(Locale.ROOT)));
        List<Map<String, Object>> cards = new ArrayList<>();
        int totalDoc = 0, draftCount = 0, recentCount = 0;
        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
        for (BlimsMasterItem f : all) {
            if ("Archived".equalsIgnoreCase(nz(f.getStatus()))) continue;
            List<BlimsMasterItem> docs = docsOf(f.getId());
            int n = docs.size();
            totalDoc += n;
            for (BlimsMasterItem d : docs) {
                if ("Draft".equalsIgnoreCase(nz(d.getStatus()))) draftCount++;
                BlimsMasterItem cur = currentVersion(d.getId());
                if (cur != null && recentlyUpdated(cur, cutoff)) recentCount++;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("name", blank(f.getName()));
            m.put("desc", blank(f.getDescription()));
            m.put("count", n);
            m.put("by", blank(f.getC1()));
            cards.add(m);
        }
        model.addAttribute("folders", cards);
        model.addAttribute("totalFolder", cards.size());
        model.addAttribute("totalDoc", totalDoc);
        model.addAttribute("draftCount", draftCount);
        model.addAttribute("recentCount", recentCount);
        model.addAttribute("activity", recentActivity(all, 8));
        return "blims/env-folders";
    }

    @PostMapping({"/blims/env/folder"})
    public String createFolder(@RequestParam String name,
                               @RequestParam(required = false) String description,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin membuat folder."); return "redirect:/blims/env"; }
        if (name == null || name.trim().isEmpty()) { ra.addFlashAttribute("err", "Nama folder wajib diisi."); return "redirect:/blims/env"; }
        for (BlimsMasterItem f : folders()) {
            if (nz(f.getName()).equalsIgnoreCase(name.trim())) {
                ra.addFlashAttribute("err", "Folder '" + name + "' sudah ada.");
                return "redirect:/blims/env";
            }
        }
        String slug = name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        this.svc.save(BlimsMasterItem.builder()
                .module(M_FOLDER).code(slug).name(name.trim())
                .description(nz(description))
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Folder '" + name.trim() + "' berhasil dibuat.");
        return "redirect:/blims/env";
    }

    @PostMapping({"/blims/env/folder/{id}/archive"})
    public String archiveFolder(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengarsipkan folder."); return "redirect:/blims/env"; }
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FOLDER.equals(f.getModule())) return "redirect:/blims/env";
        boolean archived = "Archived".equalsIgnoreCase(nz(f.getStatus()));
        f.setStatus(archived ? "Active" : "Archived");
        this.svc.save(f);
        ra.addFlashAttribute("msg", archived ? "Folder diaktifkan kembali." : "Folder diarsipkan.");
        return "redirect:/blims/env";
    }

    @PostMapping({"/blims/env/folder/{id}/delete"})
    public String deleteFolder(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus folder."); return "redirect:/blims/env"; }
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FOLDER.equals(f.getModule())) return "redirect:/blims/env";
        if (!docsOf(id).isEmpty()) {
            ra.addFlashAttribute("err", "Folder '" + f.getName() + "' tidak kosong -- arsipkan saja, atau hapus dulu semua dokumen di dalamnya.");
            return "redirect:/blims/env";
        }
        String nama = f.getName();
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Folder '" + nama + "' dihapus.");
        return "redirect:/blims/env";
    }

    /* ==================================================================
       halaman: daftar dokumen dalam satu folder
       ================================================================== */
    @GetMapping({"/blims/env/{folderId}"})
    public String docList(@PathVariable Long folderId,
                          @RequestParam(required = false) String q,
                          @RequestParam(required = false) String status,
                          Model model, Authentication auth) {
        BlimsMasterItem folder = this.svc.master(folderId);
        if (folder == null || !M_FOLDER.equals(folder.getModule())) return "redirect:/blims/env";
        shell(model, auth, "dashboard");

        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem d : docsOf(folderId)) {
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;
            if (q != null && !q.trim().isEmpty()) {
                String needle = q.trim().toLowerCase(Locale.ROOT);
                if (!nz(d.getCode()).toLowerCase(Locale.ROOT).contains(needle)
                        && !nz(d.getName()).toLowerCase(Locale.ROOT).contains(needle)) continue;
            }
            BlimsMasterItem v = currentVersion(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("title", blank(d.getName()));
            m.put("type", blank(d.getC1()));
            m.put("status", blank(d.getStatus()));
            m.put("rev", v == null || nz(v.getCode()).isEmpty() ? "-" : v.getCode());
            m.put("file", v == null ? "—" : blank(v.getName()));
            m.put("verId", v == null ? null : v.getId());
            m.put("at", v == null ? "-" : blank(v.getC5()));
            rows.add(m);
        }
        rows.sort((a, b) -> String.valueOf(b.get("at")).compareTo(String.valueOf(a.get("at"))));

        model.addAttribute("folder", folder);
        model.addAttribute("rows", rows);
        model.addAttribute("total", rows.size());
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("statuses", STATUSES);
        return "blims/env-doclist";
    }

    /* ---------------- tambah dokumen (versi pertama) ---------------- */
    @PostMapping({"/blims/env/{folderId}/upload"})
    public String upload(@PathVariable Long folderId,
                         @RequestParam(required = false) String code,
                         @RequestParam String title,
                         @RequestParam(required = false) String type,
                         @RequestParam(required = false) String rev,
                         @RequestParam(required = false) String notes,
                         @RequestParam("file") MultipartFile file,
                         Principal principal, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah dokumen."); return "redirect:/blims/env/" + folderId; }
        BlimsMasterItem folder = this.svc.master(folderId);
        if (folder == null || !M_FOLDER.equals(folder.getModule())) return "redirect:/blims/env";

        String err = validate(title, file);
        if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/blims/env/" + folderId; }

        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/blims/env/" + folderId; }

        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module(M_DOC).parentId(folderId)
                .code(nz(code)).name(title.trim()).c1(nz(type))
                .description(nz(notes)).status("Draft").build());

        saveVersion(d.getId(), rev, file.getOriginalFilename(), stored, principal, "Berkas pertama diunggah.", true);
        log(d.getId(), "Create", principal, "Dokumen dibuat pada folder '" + folder.getName() + "'.");
        ra.addFlashAttribute("msg", "Dokumen '" + title + "' berhasil ditambahkan.");
        return "redirect:/blims/env/" + folderId;
    }

    /* ==================================================================
       halaman: detail dokumen + riwayat revisi
       ================================================================== */
    @GetMapping({"/blims/env/doc/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !M_DOC.equals(d.getModule())) return "redirect:/blims/env";
        BlimsMasterItem folder = this.svc.master(d.getParentId());
        shell(model, auth, "dashboard");

        BlimsMasterItem cur = currentVersion(id);
        List<Map<String, Object>> hist = new ArrayList<>();
        for (BlimsMasterItem v : versions(id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", v.getId());
            m.put("rev", nz(v.getCode()).isEmpty() ? "-" : v.getCode());
            m.put("file", blank(v.getName()));
            m.put("by", blank(v.getC4()));
            m.put("at", blank(v.getC5()));
            m.put("current", "Y".equalsIgnoreCase(nz(v.getC6())));
            m.put("notes", blank(v.getDescription()));
            m.put("status", blank(v.getStatus()));
            hist.add(m);
        }

        model.addAttribute("folder", folder);
        model.addAttribute("d", d);
        model.addAttribute("cur", cur);
        model.addAttribute("curId", cur == null ? null : cur.getId());
        model.addAttribute("hist", hist);
        model.addAttribute("logs", this.svc.children(M_DOCLOG, id));
        model.addAttribute("statuses", STATUSES);
        return "blims/env-docdetail";
    }

    /* ---------------- sajikan file: preview (inline) / download (attachment) ---------------- */
    @GetMapping({"/blims/env/file/{verId}"})
    public ResponseEntity<?> file(@PathVariable Long verId,
                                  @RequestParam(required = false, defaultValue = "false") boolean download,
                                  Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).build();
        BlimsMasterItem v = this.svc.master(verId);
        if (v == null || !M_DOCVER.equals(v.getModule())) return ResponseEntity.notFound().build();

        Path p = Paths.get(DIR).resolve(nz(v.getC1())).normalize();
        if (!p.startsWith(Paths.get(DIR).normalize()) || !Files.exists(p)) return ResponseEntity.notFound().build();

        String fn = nz(v.getName()).isEmpty() ? p.getFileName().toString() : v.getName();
        MediaType mt = fn.toLowerCase(Locale.ROOT).endsWith(".pdf")
                ? MediaType.APPLICATION_PDF : MediaType.APPLICATION_OCTET_STREAM;
        String disp = (download ? "attachment" : "inline") + "; filename=\"" + fn.replace("\"", "") + "\"";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disp)
                .contentType(mt)
                .body(new FileSystemResource(p.toFile()));
    }

    /* ---------------- unggah revisi baru: versi lama TIDAK dihapus (edit bersama) ---------------- */
    @PostMapping({"/blims/env/doc/{id}/revision"})
    public String revision(@PathVariable Long id,
                           @RequestParam(required = false) String rev,
                           @RequestParam(required = false) String notes,
                           @RequestParam("file") MultipartFile file,
                           Principal principal, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah revisi."); return "redirect:/blims/env/doc/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !M_DOC.equals(d.getModule())) return "redirect:/blims/env";

        String err = validate(d.getName(), file);
        if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/blims/env/doc/" + id; }

        for (BlimsMasterItem v : versions(id)) {
            if (!nz(rev).isEmpty() && nz(v.getCode()).equalsIgnoreCase(nz(rev))) {
                ra.addFlashAttribute("err", "Revisi '" + rev + "' sudah ada pada dokumen ini.");
                return "redirect:/blims/env/doc/" + id;
            }
        }

        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/blims/env/doc/" + id; }

        for (BlimsMasterItem v : versions(id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        saveVersion(id, rev, file.getOriginalFilename(), stored, principal, notes, true);
        if (!"Approved".equalsIgnoreCase(nz(d.getStatus()))) { d.setStatus("Active"); this.svc.save(d); }
        log(id, "Revision", principal, "Revisi baru diunggah: " + (nz(rev).isEmpty() ? "-" : rev));
        ra.addFlashAttribute("msg", "Revisi berhasil diunggah. Versi sebelumnya ditandai Superseded dan tetap dapat dilihat.");
        return "redirect:/blims/env/doc/" + id;
    }

    /* ---------------- unggah PDF hasil tanda tangan B-Sign -> versi aktif + status Approved.
       Alur: unduh berkas terbaru -> tanda tangan di B-Sign -> unggah hasilnya di sini. ---------------- */
    @PostMapping({"/blims/env/doc/{id}/sign-upload"})
    public String signUpload(@PathVariable Long id,
                             @RequestParam(required = false) String signer,
                             @RequestParam(required = false) String rev,
                             @RequestParam(required = false) String notes,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah dokumen bertanda tangan."); return "redirect:/blims/env/doc/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !M_DOC.equals(d.getModule())) return "redirect:/blims/env";
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas PDF bertanda tangan wajib dipilih."); return "redirect:/blims/env/doc/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/env/doc/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!fn.endsWith(".pdf")) { ra.addFlashAttribute("err", "Dokumen bertanda tangan harus berformat PDF."); return "redirect:/blims/env/doc/" + id; }

        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/blims/env/doc/" + id; }

        for (BlimsMasterItem v : versions(id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        String who = (signer == null || signer.trim().isEmpty()) ? (p != null ? p.getName() : "system") : signer.trim();
        String note = "Ditandatangani oleh " + who + " via B-Sign."
                + (notes == null || notes.trim().isEmpty() ? "" : (" " + notes.trim()));
        saveVersion(id, rev, file.getOriginalFilename(), stored, p, note, true);
        // tandai versi ini sebagai hasil tanda tangan, bukan revisi biasa
        List<BlimsMasterItem> vs = versions(id);
        if (!vs.isEmpty()) { vs.get(0).setStatus("Signed"); this.svc.save(vs.get(0)); }

        String old = nz(d.getStatus());
        d.setStatus("Approved");
        this.svc.save(d);
        log(id, "Signed", p, "PDF bertanda tangan (B-Sign) diunggah; status: " + old + " -> Approved.");
        ra.addFlashAttribute("msg", "Dokumen bertanda tangan berhasil diunggah dan ditetapkan sebagai versi resmi. Status menjadi Approved.");
        return "redirect:/blims/env/doc/" + id;
    }

    /* ---------------- ubah status manual ---------------- */
    @PostMapping({"/blims/env/doc/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Principal principal, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah status."); return "redirect:/blims/env/doc/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !M_DOC.equals(d.getModule())) return "redirect:/blims/env";
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", principal, "Status: " + old + " -> " + status);
        ra.addFlashAttribute("msg", "Status dokumen diubah menjadi " + status + ".");
        return "redirect:/blims/env/doc/" + id;
    }

    /** hapus dokumen + seluruh riwayat versi + log-nya (berkas fisik ikut dihapus, best-effort). */
    @PostMapping({"/blims/env/doc/{id}/delete"})
    public String deleteDoc(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus dokumen."); return "redirect:/blims/env"; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !M_DOC.equals(d.getModule())) return "redirect:/blims/env";
        Long folderId = d.getParentId();
        String nama = d.getName();
        for (BlimsMasterItem v : versions(id)) {
            try { Files.deleteIfExists(Paths.get(DIR).resolve(nz(v.getC1()))); } catch (IOException ignored) { }
            this.svc.deleteMaster(v.getId());
        }
        for (BlimsMasterItem l : this.svc.children(M_DOCLOG, id)) this.svc.deleteMaster(l.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Dokumen '" + nama + "' dihapus.");
        return "redirect:/blims/env/" + folderId;
    }

    /* ---------------- util ---------------- */
    private String validate(String title, MultipartFile file) {
        if (title == null || title.trim().isEmpty()) return "Judul dokumen wajib diisi.";
        if (file == null || file.isEmpty()) return "Berkas wajib dipilih.";
        if (file.getSize() > MAX_BYTES) return "Ukuran berkas melebihi 25 MB.";
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".doc") || fn.endsWith(".docx")
                || fn.endsWith(".xls") || fn.endsWith(".xlsx")))
            return "Tipe berkas tidak didukung. Gunakan PDF, DOC/DOCX, atau XLS/XLSX.";
        return null;
    }

    private String store(MultipartFile file) throws IOException {
        Files.createDirectories(Paths.get(DIR));
        String orig = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
        ext = ext.replaceAll("[^A-Za-z0-9.]", "");
        String safe = "env-" + System.currentTimeMillis() + ext;
        file.transferTo(new File(DIR + safe));
        return safe;
    }

    private void saveVersion(Long docId, String rev, String origName, String stored,
                             Principal p, String notes, boolean current) {
        this.svc.save(BlimsMasterItem.builder()
                .module(M_DOCVER).parentId(docId)
                .code(nz(rev))
                .name(origName == null ? "" : origName)
                .c1(stored)
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6(current ? "Y" : "N")
                .description(nz(notes))
                .status(current ? "Active" : "Superseded")
                .build());
    }

    private void log(Long docId, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module(M_DOCLOG).parentId(docId).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
