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
 * Jadwal Kegiatan Mutu - Tahap 1.
 *
 * Record per TAHUN, dinamis: tahun baru cukup dibuat lewat UI, tanpa ubah kode.
 * Urutan selalu tahun terbaru di atas.
 *
 * Tabel generik blims_master_item (tanpa tabel baru):
 *   QMS_JADWAL     : code=No. Rekaman, name=judul, c1=tahun, c2=No. Terbit,
 *                    c3=No. Revisi, c4=Tgl. Terbit, c5=No. Formulir,
 *                    c6=Source URL, description=catatan, status=workflow,
 *                    orderNo=tahun (untuk urutan)
 *   QMS_JADWALITEM : parentId=id jadwal, name=nama kegiatan, code=referensi prosedur,
 *                    c1=PIC, c2=tgl mulai, c3=tgl selesai, c4=bulan (csv 1-12),
 *                    c5=status kegiatan, c6=nama berkas evidence,
 *                    description=catatan, orderNo=urutan
 *   QMS_JADWALVER  : parentId=id jadwal, name=nama file asli, c1=nama file tersimpan,
 *                    c2=No. Terbit, c3=No. Revisi, c4=diunggah oleh, c5=waktu,
 *                    c6=Y/N versi aktif, description=catatan, status
 *
 * Lifecycle Status dihitung dari PERIODE tahun (bukan tanggal unggah):
 * tahun yang sudah lewat -> Expired, tetapi tetap dapat dibuka (read-only).
 * Workflow Status disimpan terpisah dan tidak terhapus saat Expired.
 */
@Controller
public class BlimsQmsJadwalController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final String[] MONTHS = {"Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
                                    "Jul", "Agt", "Sep", "Okt", "Nov", "Des"};

    private static final List<String> ACT_STATUS = Arrays.asList(
            "Planned", "In Progress", "Completed", "Delayed", "Cancelled");

    private final BlimsService svc;

    public BlimsQmsJadwalController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    /* ============================ WORKFLOW (Tahap 2) ============================ */

    /** Sah/tidaknya sebuah transisi; mengembalikan status tujuan atau null bila tidak sah. */
    static String transitionTarget(String from, String action) {
        String f = nz(from);
        String a = nz(action);
        switch (f.isEmpty() ? "Draft" : f) {
            case "Draft":
                if (a.equals("submit")) return "Submitted";
                break;
            case "Submitted":
                if (a.equals("startReview")) return "Under Review";
                if (a.equals("withdraw")) return "Draft";
                break;
            case "Under Review":
                if (a.equals("approve")) return "Approved";
                if (a.equals("requestRevision")) return "Revision Required";
                if (a.equals("reject")) return "Rejected";
                break;
            case "Revision Required":
                if (a.equals("resubmit")) return "Submitted";
                break;
            case "Rejected":
                if (a.equals("revise")) return "Draft";
                break;
            case "Approved":
                if (a.equals("reopen")) return "Draft";   /* admin only */
                break;
            default:
                break;
        }
        return null;
    }

    /** Dokumen boleh diubah (kegiatan/berkas) hanya saat Draft atau Revision Required. */
    static boolean isLocked(String status) {
        String s = nz(status);
        return !(s.isEmpty() || s.equals("Draft") || s.equals("Revision Required"));
    }

    /* key, label, style, needNote(0/1), confirm(0/1), adminOnly(0/1) */
    private static final String[][] ACTION_DEFS = {
            {"submit", "Ajukan untuk Review", "primary", "0", "0", "0"},
            {"startReview", "Mulai Review", "primary", "0", "0", "0"},
            {"withdraw", "Tarik Kembali", "ghost", "0", "1", "0"},
            {"approve", "Setujui", "ok", "0", "1", "0"},
            {"requestRevision", "Minta Revisi", "warn", "1", "0", "0"},
            {"reject", "Tolak", "danger", "1", "1", "0"},
            {"resubmit", "Ajukan Ulang", "primary", "0", "0", "0"},
            {"revise", "Revisi Kembali", "ghost", "0", "0", "0"},
            {"reopen", "Buka Kembali (Admin)", "danger", "0", "1", "1"},
    };

    static String actionLabel(String key) {
        for (String[] a : ACTION_DEFS) if (a[0].equals(key)) return a[1];
        return key;
    }

    static boolean actionNeedsNote(String key) {
        for (String[] a : ACTION_DEFS) if (a[0].equals(key)) return "1".equals(a[3]);
        return false;
    }

    static List<Map<String, Object>> workflowActions(String status, boolean admin) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (String[] a : ACTION_DEFS) {
            if (transitionTarget(status, a[0]) == null) continue;
            if ("1".equals(a[5]) && !admin) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", a[0]);
            m.put("label", a[1]);
            m.put("style", a[2]);
            m.put("needNote", "1".equals(a[3]));
            m.put("confirm", "1".equals(a[4]));
            m.put("to", transitionTarget(status, a[0]));
            out.add(m);
        }
        return out;
    }

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "governance");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> all() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_JADWAL"));
        /* tahun terbaru di atas */
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC1())).reversed());
        return l;
    }

    /** Lifecycle dihitung dari periode tahun - bukan dari tanggal unggah. */
    static String lifecycle(String year) {
        try {
            int y = Integer.parseInt(nz(year));
            int now = LocalDate.now().getYear();
            if (y < now) return "Expired";
            if (y > now) return "Upcoming";
            return "Active";
        } catch (Exception e) { return "-"; }
    }

    /* ---------------- daftar per tahun ---------------- */
    @GetMapping({"/qms/p/jadwal-kegiatan"})
    public String list(@RequestParam(required = false) String year,
                       @RequestParam(required = false) String wf,
                       @RequestParam(required = false) String life,
                       Model model, Authentication auth) {
        shell(model, auth);
        LinkedHashSet<String> years = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();

        for (BlimsMasterItem d : all()) {
            years.add(nz(d.getC1()));
            String lc = lifecycle(d.getC1());
            if (year != null && !year.isEmpty() && !year.equals(nz(d.getC1()))) continue;
            if (wf != null && !wf.isEmpty() && !wf.equalsIgnoreCase(nz(d.getStatus()))) continue;
            if (life != null && !life.isEmpty() && !life.equalsIgnoreCase(lc)) continue;

            BlimsMasterItem v = currentVer(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("year", blank(d.getC1()));
            m.put("code", blank(d.getCode()));
            m.put("form", blank(d.getC5()));
            m.put("title", blank(d.getName()));
            m.put("terbit", blank(d.getC2()));
            m.put("revisi", blank(d.getC3()));
            m.put("issue", blank(d.getC4()));
            m.put("wf", blank(d.getStatus()));
            m.put("life", lc);
            m.put("items", this.svc.children("QMS_JADWALITEM", d.getId()).size());
            m.put("verId", v == null ? null : v.getId());
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("years", years);
        model.addAttribute("fYear", year == null ? "" : year);
        model.addAttribute("fWf", wf == null ? "" : wf);
        model.addAttribute("fLife", life == null ? "" : life);
        model.addAttribute("nextYear", LocalDate.now().getYear());
        return "blims/qms-jadwal";
    }

    private BlimsMasterItem currentVer(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_JADWALVER", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    /* ---------------- detail: metadata + tabel kegiatan 12 bulan ---------------- */
    @GetMapping({"/qms/jadwal/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_JADWAL".equals(d.getModule())) return "redirect:/qms/p/jadwal-kegiatan";

        List<BlimsMasterItem> items = new ArrayList<>(this.svc.children("QMS_JADWALITEM", id));
        items.sort(Comparator.comparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem it : items) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", it.getId());
            m.put("name", nz(it.getName()));
            m.put("ref", nz(it.getCode()));
            m.put("pic", nz(it.getC1()));
            m.put("start", nz(it.getC2()));
            m.put("end", nz(it.getC3()));
            m.put("status", nz(it.getC5()).isEmpty() ? "Planned" : it.getC5());
            m.put("notes", nz(it.getDescription()));
            /* bulan: daftar boolean per Jan..Des */
            List<Boolean> mo = new ArrayList<>();
            String csv = "," + nz(it.getC4()) + ",";
            for (int i = 1; i <= 12; i++) mo.add(csv.contains("," + i + ","));
            m.put("months", mo);
            m.put("monthCsv", nz(it.getC4()));
            rows.add(m);
        }

        /* riwayat workflow - terbaru di atas */
        List<BlimsMasterItem> logs = new ArrayList<>(this.svc.children("QMS_JADWALLOG", id));
        logs.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
        List<Map<String, Object>> logRows = new ArrayList<>();
        for (BlimsMasterItem l : logs) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("action", nz(l.getName()));
            m.put("by", nz(l.getC1()));
            m.put("at", nz(l.getC2()));
            m.put("from", blank(l.getC3()));
            m.put("to", blank(l.getC4()));
            m.put("note", nz(l.getDescription()));
            logRows.add(m);
        }

        boolean locked = isLocked(d.getStatus());
        model.addAttribute("d", d);
        model.addAttribute("life", lifecycle(d.getC1()));
        model.addAttribute("items", rows);
        model.addAttribute("monthNames", MONTHS);
        model.addAttribute("actStatus", ACT_STATUS);
        model.addAttribute("ver", currentVer(id));
        model.addAttribute("vers", this.svc.children("QMS_JADWALVER", id));
        model.addAttribute("locked", locked);
        model.addAttribute("actions", workflowActions(nz(d.getStatus()), isAdmin(auth)));
        model.addAttribute("wfLogs", logRows);
        return "blims/qms-jadwal-detail";
    }

    /* ---------------- transisi workflow ---------------- */
    @PostMapping({"/qms/jadwal/{id}/workflow"})
    public String workflow(@PathVariable Long id, @RequestParam String action,
                           @RequestParam(required = false) String note,
                           Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah status.");
            return "redirect:/qms/jadwal/" + id;
        }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_JADWAL".equals(d.getModule())) return "redirect:/qms/p/jadwal-kegiatan";

        String from = nz(d.getStatus()).isEmpty() ? "Draft" : nz(d.getStatus());
        String to = transitionTarget(from, action);
        if (to == null) {
            ra.addFlashAttribute("err", "Transisi tidak sah dari status \"" + from + "\".");
            return "redirect:/qms/jadwal/" + id;
        }
        if ("reopen".equals(action) && !isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang dapat membuka kembali dokumen yang telah disetujui.");
            return "redirect:/qms/jadwal/" + id;
        }
        if (actionNeedsNote(action) && nz(note).isEmpty()) {
            ra.addFlashAttribute("err", "Catatan wajib diisi untuk aksi \"" + actionLabel(action) + "\".");
            return "redirect:/qms/jadwal/" + id;
        }

        d.setStatus(to);
        this.svc.save(d);

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_JADWALLOG").parentId(id)
                .name(actionLabel(action))
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c3(from).c4(to)
                .description(nz(note))
                .status("log")
                .build());

        String extra = "Approved".equals(to)
                ? " Dokumen dikunci - kegiatan & berkas tidak dapat diubah."
                : ("Draft".equals(to) && "Approved".equals(from))
                ? " Dokumen dibuka kembali untuk revisi."
                : "";
        ra.addFlashAttribute("msg", "Status diubah: " + from + " → " + to + "." + extra);
        return "redirect:/qms/jadwal/" + id;
    }

    /* ---------------- buat record tahun baru (dinamis) ---------------- */
    @PostMapping({"/qms/jadwal/create"})
    public String create(@RequestParam String year, @RequestParam String title,
                         @RequestParam(required = false) String code,
                         @RequestParam(required = false) String form,
                         @RequestParam(required = false) String terbit,
                         @RequestParam(required = false) String revisi,
                         @RequestParam(required = false) String issueDate,
                         @RequestParam(required = false) String sourceUrl,
                         @RequestParam(required = false) String notes,
                         @RequestParam(required = false) Long copyFrom,
                         Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin membuat jadwal."); return "redirect:/qms/p/jadwal-kegiatan"; }
        if (nz(year).isEmpty() || nz(title).isEmpty()) {
            ra.addFlashAttribute("err", "Tahun dan judul wajib diisi."); return "redirect:/qms/p/jadwal-kegiatan";
        }
        for (BlimsMasterItem d : all()) {
            if (nz(year).equals(nz(d.getC1()))) {
                ra.addFlashAttribute("err", "Jadwal Kegiatan tahun " + year + " sudah ada.");
                return "redirect:/qms/p/jadwal-kegiatan";
            }
        }
        Integer ord;
        try { ord = Integer.parseInt(nz(year)); } catch (Exception e) { ord = 0; }

        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_JADWAL").code(nz(code)).name(nz(title))
                .c1(nz(year)).c2(nz(terbit)).c3(nz(revisi)).c4(nz(issueDate))
                .c5(nz(form)).c6(nz(sourceUrl))
                .description(nz(notes)).status("Draft").orderNo(ord)
                .build());

        /* salin kegiatan tahun sebelumnya sebagai template awal */
        int copied = 0;
        if (copyFrom != null) {
            for (BlimsMasterItem it : this.svc.children("QMS_JADWALITEM", copyFrom)) {
                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_JADWALITEM").parentId(d.getId())
                        .name(it.getName()).code(it.getCode())
                        .c1(it.getC1()).c4(it.getC4())
                        .c5("Planned").orderNo(it.getOrderNo())
                        .build());
                copied++;
            }
        }
        ra.addFlashAttribute("msg", "Jadwal Kegiatan " + year + " dibuat"
                + (copied > 0 ? " (" + copied + " kegiatan disalin dari tahun sebelumnya)." : "."));
        return "redirect:/qms/jadwal/" + d.getId();
    }

    /* ---------------- tambah / ubah kegiatan ---------------- */
    @PostMapping({"/qms/jadwal/{id}/item"})
    public String saveItem(@PathVariable Long id,
                           @RequestParam(required = false) Long itemId,
                           @RequestParam String name,
                           @RequestParam(required = false) String ref,
                           @RequestParam(required = false) String pic,
                           @RequestParam(required = false) String start,
                           @RequestParam(required = false) String end,
                           @RequestParam(required = false) List<String> months,
                           @RequestParam(required = false) String status,
                           @RequestParam(required = false) String notes,
                           Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah kegiatan."); return "redirect:/qms/jadwal/" + id; }
        BlimsMasterItem parent = this.svc.master(id);
        if (parent != null && isLocked(parent.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci (status " + parent.getStatus() + "). Kegiatan tidak dapat diubah.");
            return "redirect:/qms/jadwal/" + id;
        }
        if (nz(name).isEmpty()) { ra.addFlashAttribute("err", "Nama kegiatan wajib diisi."); return "redirect:/qms/jadwal/" + id; }

        String csv = months == null ? "" : String.join(",", months);
        BlimsMasterItem it;
        if (itemId != null) {
            it = this.svc.master(itemId);
            if (it == null) return "redirect:/qms/jadwal/" + id;
        } else {
            int n = this.svc.children("QMS_JADWALITEM", id).size();
            it = BlimsMasterItem.builder().module("QMS_JADWALITEM").parentId(id).orderNo(n + 1).build();
        }
        it.setName(nz(name)); it.setCode(nz(ref)); it.setC1(nz(pic));
        it.setC2(nz(start)); it.setC3(nz(end)); it.setC4(csv);
        it.setC5(nz(status).isEmpty() ? "Planned" : status);
        it.setDescription(nz(notes));
        this.svc.save(it);
        ra.addFlashAttribute("msg", itemId != null ? "Kegiatan diperbarui." : "Kegiatan ditambahkan.");
        return "redirect:/qms/jadwal/" + id;
    }

    @PostMapping({"/qms/jadwal/{id}/item/{itemId}/delete"})
    public String deleteItem(@PathVariable Long id, @PathVariable Long itemId,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus kegiatan."); return "redirect:/qms/jadwal/" + id; }
        BlimsMasterItem parent = this.svc.master(id);
        if (parent != null && isLocked(parent.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci (status " + parent.getStatus() + "). Kegiatan tidak dapat dihapus.");
            return "redirect:/qms/jadwal/" + id;
        }
        this.svc.deleteMaster(itemId);
        ra.addFlashAttribute("msg", "Kegiatan dihapus.");
        return "redirect:/qms/jadwal/" + id;
    }

    /* ---------------- unggah berkas jadwal (versi) ---------------- */
    @PostMapping({"/qms/jadwal/{id}/file"})
    public String uploadFile(@PathVariable Long id,
                             @RequestParam(required = false) String terbit,
                             @RequestParam(required = false) String revisi,
                             @RequestParam(required = false) String notes,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah berkas."); return "redirect:/qms/jadwal/" + id; }
        BlimsMasterItem parent = this.svc.master(id);
        if (parent != null && isLocked(parent.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci (status " + parent.getStatus() + "). Berkas tidak dapat diubah.");
            return "redirect:/qms/jadwal/" + id;
        }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/qms/jadwal/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/jadwal/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/qms/jadwal/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "jadwal-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/qms/jadwal/" + id;
        }
        /* versi lama tidak dihapus - hanya ditandai bukan versi aktif */
        for (BlimsMasterItem v : this.svc.children("QMS_JADWALVER", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_JADWALVER").parentId(id)
                .name(file.getOriginalFilename()).c1(stored)
                .c2(nz(terbit)).c3(nz(revisi))
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").description(nz(notes)).status("Active")
                .build());
        ra.addFlashAttribute("msg", "Berkas jadwal diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/qms/jadwal/" + id;
    }

    /* ---------------- hapus jadwal ---------------- */
    @PostMapping({"/qms/jadwal/{id}/delete"})
    public String deleteJadwal(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus jadwal.");
            return "redirect:/qms/p/jadwal-kegiatan";
        }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) {
            ra.addFlashAttribute("err", "Jadwal tidak ditemukan.");
            return "redirect:/qms/p/jadwal-kegiatan";
        }
        for (BlimsMasterItem it : this.svc.children("QMS_JADWALITEM", id)) {
            this.svc.deleteMaster(it.getId());
        }
        for (BlimsMasterItem ver : this.svc.children("QMS_JADWALVER", id)) {
            this.svc.deleteMaster(ver.getId());
        }
        for (BlimsMasterItem log : this.svc.children("QMS_JADWALLOG", id)) {
            this.svc.deleteMaster(log.getId());
        }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Jadwal kegiatan berhasil dihapus.");
        return "redirect:/qms/p/jadwal-kegiatan";
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
