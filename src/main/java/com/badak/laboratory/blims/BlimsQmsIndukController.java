package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.Principal;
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
 * Induk Dokumen - daftar induk dokumen terkendali (Master List of Controlled Documents).
 *
 * Register semua dokumen mutu berdasarkan hierarki ISO/IEC 17025:
 *   Manual Mutu (Level 1) - Prosedur (Level 2) - Instruksi Kerja (Level 3) -
 *   Formulir (Level 4) - Standar/Acuan - Dokumen Eksternal.
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_INDUK    : code=No. Dokumen, name=Judul, c1=Jenis, c2=Bagian/Divisi,
 *                  c3=Distribusi, c4=Masa Simpan, c5=Source URL, c6=(cadangan),
 *                  description=keterangan, status
 *   QMS_INDUKVER : parentId=id dokumen, code=No. Revisi, name=nama file asli,
 *                  c1=file tersimpan, c2=tgl terbit, c3=tgl berlaku, c4=oleh,
 *                  c5=waktu, c6=Y/N versi aktif, description=catatan, status
 *   QMS_INDUKLOG : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Versi lama TIDAK PERNAH dihapus saat revisi baru diunggah.
 * Daftar mulai KOSONG - diisi lewat unggah manual (tidak ada data dibuat-buat).
 */
@Controller
public class BlimsQmsIndukController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    /** jenis dokumen sesuai hierarki dokumen mutu */
    static final List<String> JENIS = Arrays.asList(
            "Manual Mutu", "Prosedur", "Instruksi Kerja", "Formulir",
            "Standar / Acuan", "Dokumen Eksternal");

    private static final List<String> STATUSES = Arrays.asList(
            "Draft", "Dalam Peninjauan", "Berlaku", "Kadaluarsa", "Ditarik");

    private final BlimsService svc;

    public BlimsQmsIndukController(BlimsService svc) {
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
        model.addAttribute("activeCat", "governance");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> docs() { return this.svc.masters("QMS_INDUK"); }

    private List<BlimsMasterItem> versions(Long docId) {
        List<BlimsMasterItem> v = new ArrayList<>(this.svc.children("QMS_INDUKVER", docId));
        v.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC5())).reversed());
        return v;
    }

    private BlimsMasterItem currentVersion(Long docId) {
        for (BlimsMasterItem v : versions(docId)) if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        List<BlimsMasterItem> all = versions(docId);
        return all.isEmpty() ? null : all.get(0);
    }

    /* ---------------- daftar induk ---------------- */
    @GetMapping({"/qms/p/induk-dokumen"})
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String bagian,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false, defaultValue = "code") String sort,
                       @RequestParam(required = false, defaultValue = "1") int page,
                       Model model, Authentication auth) {
        shell(model, auth);
        LinkedHashSet<String> bagians = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();

        /* ringkasan per jenis untuk kartu statistik */
        Map<String, Integer> byJenis = new LinkedHashMap<>();
        for (String j : JENIS) byJenis.put(j, 0);
        int active = 0;

        Map<String, Integer> pemakaianNomor = new LinkedHashMap<>();
        for (BlimsMasterItem d : docs()) pemakaianNomor.merge(nz(d.getCode()).toLowerCase(Locale.ROOT), 1, Integer::sum);
        for (BlimsMasterItem d : docs()) {
            if (!nz(d.getC2()).isEmpty()) bagians.add(nz(d.getC2()));
            byJenis.merge(nz(d.getC1()), 1, Integer::sum);
            if ("Berlaku".equalsIgnoreCase(nz(d.getStatus()))) active++;

            if (jenis != null && !jenis.isEmpty() && !jenis.equals(nz(d.getC1()))) continue;
            if (bagian != null && !bagian.isEmpty() && !bagian.equals(nz(d.getC2()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;
            if (q != null && !q.trim().isEmpty()) {
                String needle = q.trim().toLowerCase(Locale.ROOT);
                if (!nz(d.getCode()).toLowerCase(Locale.ROOT).contains(needle)
                        && !nz(d.getName()).toLowerCase(Locale.ROOT).contains(needle)) continue;
            }

            BlimsMasterItem v = currentVersion(d.getId());
            String revNo = v == null ? "" : nz(v.getCode());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("kembar", pemakaianNomor.getOrDefault(nz(d.getCode()).toLowerCase(Locale.ROOT), 1));
            m.put("title", blank(d.getName()));
            m.put("jenis", blank(d.getC1()));
            m.put("bagian", blank(d.getC2()));
            m.put("rev", revNo.isEmpty() ? "-" : revNo);
            m.put("issue", v == null ? "-" : blank(v.getC2()));
            m.put("effective", v == null ? "-" : blank(v.getC3()));
            m.put("status", blank(d.getStatus()));
            m.put("verId", v == null ? null : v.getId());
            m.put("file", v == null ? "-" : blank(v.getName()));
            rows.add(m);
        }

        rows.sort((a, b) -> {
            String key = "title".equals(sort) ? "title" : "jenis".equals(sort) ? "jenis" : "code";
            int c = String.valueOf(a.get(key)).compareTo(String.valueOf(b.get(key)));
            /* nomor yang sama berdampingan, yang Berlaku di atas */
            if (c == 0) c = String.valueOf(a.get("status")).compareTo(String.valueOf(b.get("status")));
            return c;
        });

        int per = 12, total = rows.size();
        int pages = Math.max(1, (int) Math.ceil(total / (double) per));
        page = Math.max(1, Math.min(page, pages));
        List<Map<String, Object>> pageRows = rows.subList(Math.min((page - 1) * per, total), Math.min(page * per, total));

        List<Map<String, Object>> jenisCards = new ArrayList<>();
        for (String j : JENIS) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", j); m.put("count", byJenis.getOrDefault(j, 0));
            jenisCards.add(m);
        }

        model.addAttribute("rows", pageRows);
        model.addAttribute("total", total);
        model.addAttribute("activeCount", active);
        model.addAttribute("jenisCards", jenisCards);
        model.addAttribute("page", page);
        model.addAttribute("pages", pages);
        model.addAttribute("sort", sort);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("fJenis", jenis == null ? "" : jenis);
        model.addAttribute("fBagian", bagian == null ? "" : bagian);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("bagians", bagians);
        model.addAttribute("statuses", STATUSES);
        return "blims/qms-induk";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/qms/induk/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_INDUK".equals(d.getModule())) return "redirect:/qms/p/induk-dokumen";
        BlimsMasterItem cur = currentVersion(id);

        List<Map<String, Object>> hist = new ArrayList<>();
        for (BlimsMasterItem v : versions(id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", v.getId());
            m.put("rev", nz(v.getCode()).isEmpty() ? "-" : v.getCode());
            m.put("file", blank(v.getName()));
            m.put("issue", blank(v.getC2()));
            m.put("effective", blank(v.getC3()));
            m.put("by", blank(v.getC4()));
            m.put("at", blank(v.getC5()));
            m.put("current", "Y".equalsIgnoreCase(nz(v.getC6())));
            m.put("notes", blank(v.getDescription()));
            m.put("status", blank(v.getStatus()));
            hist.add(m);
        }

        String nextRev = "01";
        if (cur != null && !nz(cur.getCode()).isEmpty()) {
            try {
                int curNum = Integer.parseInt(nz(cur.getCode()).replaceAll("[^0-9]", ""));
                int nxt = curNum + 1;
                nextRev = (nxt < 10 ? "0" : "") + nxt;
            } catch (Exception ignored) {
                nextRev = "01";
            }
        }

        model.addAttribute("d", d);
        model.addAttribute("cur", cur);
        model.addAttribute("curId", cur == null ? null : cur.getId());
        model.addAttribute("nextRev", nextRev);
        model.addAttribute("hist", hist);
        model.addAttribute("logs", this.svc.children("QMS_INDUKLOG", id));
        model.addAttribute("statuses", STATUSES);
        return "blims/qms-induk-detail";
    }

    /* ---------------- tambah dokumen (versi pertama) ---------------- */
    @PostMapping({"/qms/induk/upload"})
    public String upload(@RequestParam String code, @RequestParam String title,
                         @RequestParam String jenis,
                         @RequestParam(required = false) String bagian,
                         @RequestParam(required = false) String distribusi,
                         @RequestParam(required = false) String retensi,
                         @RequestParam(required = false) String rev,
                         @RequestParam(required = false) String issueDate,
                         @RequestParam(required = false) String effectiveDate,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String description,
                         @RequestParam(required = false) String sourceUrl,
                         @RequestParam(required = false) String notes,
                         @RequestParam(required = false) String reviewDate,
                         @RequestParam("file") MultipartFile file,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menambah dokumen."); return "redirect:/qms/p/induk-dokumen"; }
        String err = validate(code, title, file);
        if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/qms/p/induk-dokumen"; }
        /* nomor-ganda-01okt: nomor dokumen yang sama BOLEH didaftarkan lebih dari satu kali (mis. versi lama yang
           sudah kadaluarsa di samping yang berlaku). Yang membedakan adalah Status tiap entri. Sebelumnya ditolak
           dengan "Gunakan Upload Revisi". */
        int sudahAda = 0;
        for (BlimsMasterItem d : docs()) {
            if (nz(d.getCode()).equalsIgnoreCase(code.trim())) sudahAda++;
        }
        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/qms/p/induk-dokumen"; }

        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_INDUK").code(code.trim()).name(title.trim())
                .c1(nz(jenis)).c2(nz(bagian)).c3(nz(distribusi)).c4(nz(retensi))
                .c5(nz(sourceUrl))
                /* c7 = tgl kaji ulang berikutnya (dashboard Tab Dokumen) */
                .c7(nz(reviewDate))
                .description(nz(description))
                .status(status == null || status.isEmpty() ? "Draft" : status)
                .build());
        saveVersion(d.getId(), rev, file.getOriginalFilename(), stored, issueDate, effectiveDate, p, notes, true);
        log(d.getId(), "Create", p, "Dokumen dibuat: " + code);
        ra.addFlashAttribute("msg", "Dokumen '" + title + "' berhasil ditambahkan ke Induk Dokumen."
                + (sudahAda > 0 ? " Nomor '" + code.trim() + "' kini dipakai " + (sudahAda + 1)
                + " entri - pastikan Status tiap entri (Berlaku / Kadaluarsa) sudah benar." : ""));
        return "redirect:/qms/induk/" + d.getId();
    }

    /* ---------------- upload revisi ---------------- */
    @PostMapping({"/qms/induk/{id}/revision"})
    public String revision(@PathVariable Long id,
                           @RequestParam(required = false) String rev,
                           @RequestParam(required = false) String issueDate,
                           @RequestParam(required = false) String effectiveDate,
                           @RequestParam(required = false) String notes,
                           @RequestParam("file") MultipartFile file,
                           Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah revisi."); return "redirect:/qms/induk/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/qms/p/induk-dokumen";
        String err = validate(d.getCode(), d.getName(), file);
        if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/qms/induk/" + id; }
        for (BlimsMasterItem v : versions(id)) {
            if (!nz(rev).isEmpty() && nz(v.getCode()).equalsIgnoreCase(nz(rev))) {
                ra.addFlashAttribute("err", "Revisi '" + rev + "' sudah ada pada dokumen ini.");
                return "redirect:/qms/induk/" + id;
            }
        }
        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/qms/induk/" + id; }

        for (BlimsMasterItem v : versions(id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        saveVersion(id, rev, file.getOriginalFilename(), stored, issueDate, effectiveDate, p, notes, true);
        log(id, "Revision", p, "Revisi baru diunggah: " + (nz(rev).isEmpty() ? "-" : rev));
        ra.addFlashAttribute("msg", "Revisi berhasil diunggah. Versi sebelumnya ditandai Superseded dan tetap dapat dibuka.");
        return "redirect:/qms/induk/" + id;
    }

    /* ---------------- ubah status ---------------- */
    /**
     * Menyetel tanggal kaji ulang berikutnya ({@code c7}).
     *
     * <p>Kolom baru 23 Sep 2026 untuk tab Document Control pada dashboard QMS:
     * KPI "Due for Review" dan "Overdue" serta keempat keranjang jatuh tempo
     * membacanya. {@code c7} dipilih karena bebas di kedua module - {@code c6}
     * sudah terpakai edisi pada QMS_DOC - sehingga aturannya satu, bukan dua.
     * ({@code c9} tidak boleh dipakai: itu penanda seeder UJI-MASIF.)
     *
     * <p>Dibiarkan kosong berarti "belum ditentukan", BUKAN "tidak perlu
     * ditinjau" - dashboard menghitungnya terpisah dan menyebutkannya.
     */
    @PostMapping({"/qms/induk/{id}/review"})
    public String review(@PathVariable Long id,
                         @RequestParam(required = false) String reviewDate,
                         Principal principal, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return "redirect:/qms/induk/" + id;
        }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) {
            return "redirect:/qms/p/induk-dokumen";
        }
        String old = nz(d.getC7());
        d.setC7(nz(reviewDate));
        this.svc.save(d);
        log(id, "Review", principal, "Tgl kaji ulang: "
                + (old.isEmpty() ? "-" : old) + " -> "
                + (nz(reviewDate).isEmpty() ? "-" : nz(reviewDate)));
        ra.addFlashAttribute("msg", nz(reviewDate).isEmpty()
                ? "Tanggal kaji ulang dikosongkan."
                : "Tanggal kaji ulang disetel ke " + nz(reviewDate) + ".");
        return "redirect:/qms/induk/" + id;
    }

    @PostMapping({"/qms/induk/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah status."); return "redirect:/qms/induk/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/qms/p/induk-dokumen";
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", p, "Status: " + old + " -> " + status);
        ra.addFlashAttribute("msg", "Status dokumen diubah menjadi " + status + ".");
        return "redirect:/qms/induk/" + id;
    }

    /* ---------------- hapus dokumen ---------------- */
    @PostMapping({"/qms/induk/{id}/delete"})
    public String deleteDoc(@PathVariable Long id, Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus dokumen.");
            return "redirect:/qms/p/induk-dokumen";
        }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_INDUK".equals(d.getModule())) return "redirect:/qms/p/induk-dokumen";
        String code = nz(d.getCode());
        for (BlimsMasterItem v : this.svc.children("QMS_INDUKVER", id)) {
            this.svc.deleteMaster(v.getId());
        }
        for (BlimsMasterItem l : this.svc.children("QMS_INDUKLOG", id)) {
            this.svc.deleteMaster(l.getId());
        }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Dokumen " + code + " berhasil dihapus.");
        return "redirect:/qms/p/induk-dokumen";
    }

    /* ---------------- util ---------------- */
    private String validate(String code, String title, MultipartFile file) {
        if (code == null || code.trim().isEmpty()) return "Nomor dokumen wajib diisi.";
        if (title == null || title.trim().isEmpty()) return "Judul dokumen wajib diisi.";
        if (file == null || file.isEmpty()) return "Berkas wajib dipilih.";
        if (file.getSize() > MAX_BYTES) return "Ukuran berkas melebihi 25 MB.";
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")))
            return "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.";
        return null;
    }

    private String store(MultipartFile file) throws IOException {
        Files.createDirectories(Paths.get(DIR));
        String orig = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
        ext = ext.replaceAll("[^A-Za-z0-9.]", "");
        String safe = "induk-" + System.currentTimeMillis() + ext;
        file.transferTo(new File(DIR + safe));
        return safe;
    }

    private void saveVersion(Long docId, String rev, String origName, String stored,
                             String issue, String effective, Principal p, String notes, boolean current) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_INDUKVER").parentId(docId)
                .code(nz(rev)).name(origName == null ? "" : origName)
                .c1(stored).c2(nz(issue)).c3(nz(effective))
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6(current ? "Y" : "N").description(nz(notes))
                .status(current ? "Active" : "Superseded")
                .build());
    }

    private void log(Long docId, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_INDUKLOG").parentId(docId).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
