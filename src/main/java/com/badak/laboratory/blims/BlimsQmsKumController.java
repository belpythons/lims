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
 * Kaji Ulang Manajemen (Management Review) - paket per TAHUN.
 *
 * Fitur:
 *   - Checklist 5 dokumen wajib + persentase kelengkapan (completeness %)
 *   - Agenda / bahasan rapat
 *   - Tindak lanjut (action items) dengan deteksi OVERDUE otomatis
 *   - Alur persetujuan (workflow) memakai mesin yang sama dengan Jadwal Kegiatan
 *   - Versioning berkas: versi lama tidak dihapus
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_KUM       : code=No. Rekaman, name=judul, c1=tahun, c2=tgl pelaksanaan,
 *                   c3=No. Formulir, c4=tempat, c5=pemimpin rapat, c6=source url,
 *                   description=catatan, status=workflow, orderNo=tahun
 *   QMS_KUMFILE   : parentId=kum, code=slot (undangan|notulen|laporan|slide|bukti),
 *                   name=nama file asli, c1=file tersimpan, c2=referensi FL,
 *                   c3=diunggah oleh, c4=waktu, c6=Y/N versi aktif, status
 *   QMS_KUMAGENDA : parentId=kum, name=topik, c1=kategori, description=pembahasan, orderNo
 *   QMS_KUMACTION : parentId=kum, name=uraian tindakan, code=PIC, c1=target selesai,
 *                   c2=status, c3=tgl selesai, description=catatan, orderNo
 *   QMS_KUMLOG    : parentId=kum, name=aksi, c1=oleh, c2=waktu, c3=dari, c4=menjadi, description=catatan
 *
 * TIDAK ADA DATA CONTOH yang dibuat-buat - halaman mulai kosong, diisi lewat UI.
 * Workflow & penguncian identik dengan Jadwal Kegiatan (transisi dari
 * BlimsQmsJadwalController dipakai ulang agar konsisten).
 */
@Controller
public class BlimsQmsKumController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    /** 5 dokumen wajib Kaji Ulang Manajemen: {slot, label, referensi FL} */
    static final String[][] SLOTS = {
            {"mom",      "MoM (Notulen Rapat)",            "FL/FIL.01"},
            {"undangan", "Undangan KUM",                   "FL/ADK.05"},
            {"laporan",  "Laporan KUM",                    "FL/ADK.06"},
            {"absensi",  "Absensi (Daftar Hadir)",         ""},
            {"bukti",    "Bukti Kegiatan",                 ""},
    };

    private static final List<String> ACTION_STATUS = Arrays.asList(
            "Open", "In Progress", "Done", "Cancelled");

    private final BlimsService svc;

    public BlimsQmsKumController(BlimsService svc) {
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

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "governance");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> all() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_KUM"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC1())).reversed());
        return l;
    }

    /** Lifecycle dari periode tahun - sama seperti Jadwal Kegiatan. */
    static String lifecycle(String year) { return BlimsQmsJadwalController.lifecycle(year); }

    /** berkas aktif per slot (versi terbaru dengan c6=Y). */
    private BlimsMasterItem currentFile(Long kumId, String slot) {
        BlimsMasterItem best = null;
        for (BlimsMasterItem f : this.svc.children("QMS_KUMFILE", kumId)) {
            if (!slot.equalsIgnoreCase(nz(f.getCode()))) continue;
            if ("Y".equalsIgnoreCase(nz(f.getC6()))) return f;
            if (best == null) best = f;
        }
        return best;
    }

    /* ---- penjaga kepemilikan objek ----
       blims_master_item dipakai bersama 16+ modul, jadi id saja tidak cukup:
       endpoint wajib memastikan record yang disentuh memang milik konteksnya.
       Pola ini sudah dipakai detail() dan workflow(); dua helper di bawah
       membuatnya bisa dipakai seragam oleh endpoint lain. */

    /** Paket KUM bila id-nya memang record QMS_KUM, selain itu null. */
    private BlimsMasterItem kum(Long id) {
        if (id == null) return null;
        BlimsMasterItem d = this.svc.master(id);
        return (d != null && "QMS_KUM".equals(d.getModule())) ? d : null;
    }

    /** Anak bila itemId benar-benar milik paket kumId pada modul yang diminta. */
    private BlimsMasterItem ownedChild(String module, Long kumId, Long itemId) {
        if (itemId == null || kumId == null) return null;
        BlimsMasterItem it = this.svc.master(itemId);
        if (it == null || !module.equals(it.getModule())) return null;
        if (it.getParentId() == null || !it.getParentId().equals(kumId)) return null;
        return it;
    }

    private int completeness(Long kumId) {
        int have = 0;
        for (String[] s : SLOTS) if (currentFile(kumId, s[0]) != null) have++;
        return (int) Math.round(have * 100.0 / SLOTS.length);
    }

    /** true bila action sudah lewat target dan belum selesai. */
    static boolean isOverdue(String due, String status) {
        String s = nz(status);
        if (s.equals("Done") || s.equals("Cancelled")) return false;
        try { return LocalDate.parse(nz(due)).isBefore(LocalDate.now()); }
        catch (Exception e) { return false; }
    }

    /* ---------------- daftar: kartu per TAHUN (mirip Monthly Report) ---------------- */
    @GetMapping({"/qms/p/kaji-ulang"})
    public String list(Model model, Authentication auth) {
        shell(model, auth);

        /* satu paket per tahun (dijaga oleh create()). Petakan tahun -> paket. */
        Map<String, BlimsMasterItem> byYear = new LinkedHashMap<>();
        for (BlimsMasterItem d : all()) {
            String y = nz(d.getC1());
            if (!y.isEmpty() && !byYear.containsKey(y)) byYear.put(y, d);
        }
        /* tahun yang tampil = tahun berdata + tahun berjalan */
        LinkedHashSet<Integer> yset = new LinkedHashSet<>();
        for (String y : byYear.keySet()) { try { yset.add(Integer.parseInt(y)); } catch (Exception ignore) {} }
        yset.add(LocalDate.now().getYear());
        List<Integer> yl = new ArrayList<>(yset);
        yl.sort(Comparator.reverseOrder());

        int done = 0;
        List<Map<String, Object>> cards = new ArrayList<>();
        for (Integer y : yl) {
            BlimsMasterItem d = byYear.get(String.valueOf(y));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("year", y);
            m.put("has", d != null);
            if (d != null) {
                int comp = completeness(d.getId());
                if (comp == 100) done++;
                List<BlimsMasterItem> acts = this.svc.children("QMS_KUMACTION", d.getId());
                int overdue = 0;
                for (BlimsMasterItem a : acts) if (isOverdue(a.getC1(), a.getC2())) overdue++;
                int have = 0;
                for (String[] s : SLOTS) if (currentFile(d.getId(), s[0]) != null) have++;
                m.put("id", d.getId());
                m.put("title", blank(d.getName()));
                m.put("wf", blank(d.getStatus()));
                m.put("complete", comp);
                m.put("have", have);
                m.put("overdue", overdue);
            }
            cards.add(m);
        }
        model.addAttribute("cards", cards);
        model.addAttribute("slotCount", SLOTS.length);
        model.addAttribute("pkgCount", byYear.size());
        model.addAttribute("doneCount", done);
        model.addAttribute("nextYear", LocalDate.now().getYear());
        return "blims/qms-kum";
    }

    /* ---------------- tambah tahun (buat paket kosong utk tahun tsb) ---------------- */
    @PostMapping({"/qms/kum/add-year"})
    public String addYear(@RequestParam String year, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menambah tahun."); return "redirect:/qms/p/kaji-ulang"; }
        int yv;
        try { yv = Integer.parseInt(nz(year)); if (yv < 2000 || yv > 2100) throw new NumberFormatException(); }
        catch (Exception e) { ra.addFlashAttribute("err", "Tahun tidak valid."); return "redirect:/qms/p/kaji-ulang"; }
        for (BlimsMasterItem d : all()) {
            if (nz(year).equals(nz(d.getC1()))) {
                ra.addFlashAttribute("msg", "Paket tahun " + year + " sudah ada.");
                return "redirect:/qms/kum/" + d.getId();
            }
        }
        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KUM").code("").name("Kaji Ulang Manajemen " + year)
                .c1(nz(year)).status("Draft").orderNo(yv).build());
        ra.addFlashAttribute("msg", "Paket Kaji Ulang Manajemen " + year + " dibuat. Lengkapi 5 dokumen wajib.");
        return "redirect:/qms/kum/" + d.getId();
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/qms/kum/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_KUM".equals(d.getModule())) return "redirect:/qms/p/kaji-ulang";

        /* checklist 5 dokumen */
        List<Map<String, Object>> checklist = new ArrayList<>();
        int have = 0;
        for (String[] s : SLOTS) {
            BlimsMasterItem cur = currentFile(id, s[0]);
            if (cur != null) have++;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("slot", s[0]);
            m.put("label", s[1]);
            m.put("fl", s[2]);
            m.put("present", cur != null);
            m.put("verId", cur == null ? null : cur.getId());
            m.put("file", cur == null ? "-" : nz(cur.getName()));
            m.put("by", cur == null ? "-" : blank(cur.getC3()));
            m.put("at", cur == null ? "-" : blank(cur.getC4()));
            checklist.add(m);
        }

        /* riwayat semua berkas */
        List<BlimsMasterItem> files = new ArrayList<>(this.svc.children("QMS_KUMFILE", id));
        files.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        List<Map<String, Object>> fileRows = new ArrayList<>();
        for (BlimsMasterItem f : files) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("slot", slotLabel(nz(f.getCode())));
            m.put("file", blank(f.getName()));
            m.put("by", blank(f.getC3()));
            m.put("at", blank(f.getC4()));
            m.put("current", "Y".equalsIgnoreCase(nz(f.getC6())));
            m.put("status", blank(f.getStatus()));
            fileRows.add(m);
        }

        /* agenda */
        List<BlimsMasterItem> ag = new ArrayList<>(this.svc.children("QMS_KUMAGENDA", id));
        ag.sort(Comparator.comparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        List<Map<String, Object>> agenda = new ArrayList<>();
        for (BlimsMasterItem a : ag) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("topic", nz(a.getName()));
            m.put("cat", nz(a.getC1()));
            m.put("notes", nz(a.getDescription()));
            agenda.add(m);
        }

        /* action items + overdue */
        List<BlimsMasterItem> ac = new ArrayList<>(this.svc.children("QMS_KUMACTION", id));
        ac.sort(Comparator.comparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        List<Map<String, Object>> actions = new ArrayList<>();
        int openCnt = 0, overdueCnt = 0, doneCnt = 0;
        for (BlimsMasterItem a : ac) {
            boolean ov = isOverdue(a.getC1(), a.getC2());
            String stat = nz(a.getC2()).isEmpty() ? "Open" : a.getC2();
            if (ov) overdueCnt++;
            if (stat.equals("Done")) doneCnt++;
            else if (!stat.equals("Cancelled")) openCnt++;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("desc", nz(a.getName()));
            m.put("pic", nz(a.getCode()));
            m.put("due", nz(a.getC1()));
            m.put("status", stat);
            m.put("done", nz(a.getC3()));
            m.put("notes", nz(a.getDescription()));
            m.put("overdue", ov);
            actions.add(m);
        }

        String status = nz(d.getStatus()).isEmpty() ? "Draft" : nz(d.getStatus());
        boolean locked = BlimsQmsJadwalController.isLocked(status);

        /* riwayat workflow */
        List<BlimsMasterItem> logs = new ArrayList<>(this.svc.children("QMS_KUMLOG", id));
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

        model.addAttribute("d", d);
        model.addAttribute("status", status);
        model.addAttribute("life", lifecycle(d.getC1()));
        model.addAttribute("locked", locked);
        model.addAttribute("checklist", checklist);
        model.addAttribute("complete", (int) Math.round(have * 100.0 / SLOTS.length));
        model.addAttribute("haveCount", have);
        model.addAttribute("slotCount", SLOTS.length);
        model.addAttribute("files", fileRows);
        model.addAttribute("agenda", agenda);
        model.addAttribute("actions", actions);
        model.addAttribute("openCnt", openCnt);
        model.addAttribute("overdueCnt", overdueCnt);
        model.addAttribute("doneCnt", doneCnt);
        model.addAttribute("actionStatus", ACTION_STATUS);
        model.addAttribute("wfActions", BlimsQmsJadwalController.workflowActions(status, isAdmin(auth)));
        model.addAttribute("wfLogs", logRows);
        return "blims/qms-kum-detail";
    }

    private static String slotLabel(String slot) {
        for (String[] s : SLOTS) if (s[0].equalsIgnoreCase(slot)) return s[1];
        return slot;
    }

    /* ---------------- buat paket tahun baru ---------------- */
    @PostMapping({"/qms/kum/create"})
    public String create(@RequestParam String year, @RequestParam String title,
                         @RequestParam(required = false) String code,
                         @RequestParam(required = false) String form,
                         @RequestParam(required = false) String meetDate,
                         @RequestParam(required = false) String place,
                         @RequestParam(required = false) String chair,
                         @RequestParam(required = false) String notes,
                         Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin membuat paket."); return "redirect:/qms/p/kaji-ulang"; }
        if (nz(year).isEmpty() || nz(title).isEmpty()) {
            ra.addFlashAttribute("err", "Tahun dan judul wajib diisi."); return "redirect:/qms/p/kaji-ulang";
        }
        /* Validasi setara addYear(). Sebelumnya hanya atribut HTML5 type=number
           min/max yang menjaga - proteksi itu hilang begitu request dikirim di
           luar browser, dan tahun non-angka lolos tersimpan dengan orderNo 0
           sehingga kartunya tidak pernah muncul di daftar. */
        int yv;
        try { yv = Integer.parseInt(nz(year)); if (yv < 2000 || yv > 2100) throw new NumberFormatException(); }
        catch (Exception e) {
            ra.addFlashAttribute("err", "Tahun tidak valid."); return "redirect:/qms/p/kaji-ulang";
        }
        for (BlimsMasterItem d : all()) {
            if (nz(year).equals(nz(d.getC1()))) {
                ra.addFlashAttribute("err", "Kaji Ulang Manajemen tahun " + year + " sudah ada.");
                return "redirect:/qms/p/kaji-ulang";
            }
        }
        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KUM").code(nz(code)).name(nz(title))
                .c1(nz(year)).c2(nz(meetDate)).c3(nz(form)).c4(nz(place)).c5(nz(chair))
                .description(nz(notes)).status("Draft").orderNo(yv)
                .build());
        ra.addFlashAttribute("msg", "Paket Kaji Ulang Manajemen " + year + " dibuat. Lengkapi 5 dokumen wajib.");
        return "redirect:/qms/kum/" + d.getId();
    }

    /* ---------------- unggah berkas ke salah satu slot checklist ---------------- */
    @PostMapping({"/qms/kum/{id}/file"})
    public String uploadFile(@PathVariable Long id, @RequestParam String slot,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah berkas."); return "redirect:/qms/kum/" + id; }
        BlimsMasterItem d = kum(id);
        if (d == null) return "redirect:/qms/p/kaji-ulang";
        if (BlimsQmsJadwalController.isLocked(d.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci (status " + d.getStatus() + "). Berkas tidak dapat diubah.");
            return "redirect:/qms/kum/" + id;
        }
        String fl = null;
        for (String[] s : SLOTS) if (s[0].equals(slot)) fl = s[2];
        if (fl == null) { ra.addFlashAttribute("err", "Slot dokumen tidak dikenal."); return "redirect:/qms/kum/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/qms/kum/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/kum/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")
                || fn.endsWith(".pptx") || fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".png"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, XLSX, PPTX, atau gambar.");
            return "redirect:/qms/kum/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "kum-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/qms/kum/" + id;
        }
        /* versi lama di slot yang sama tidak dihapus - hanya ditandai bukan aktif */
        for (BlimsMasterItem f : this.svc.children("QMS_KUMFILE", id)) {
            if (slot.equalsIgnoreCase(nz(f.getCode())) && "Y".equalsIgnoreCase(nz(f.getC6()))) {
                f.setC6("N"); f.setStatus("Superseded"); this.svc.save(f);
            }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KUMFILE").parentId(id).code(slot)
                .name(file.getOriginalFilename()).c1(stored).c2(nz(fl))
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active")
                .build());
        ra.addFlashAttribute("msg", "Berkas \"" + slotLabel(slot) + "\" diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/qms/kum/" + id;
    }

    /* ---------------- agenda ---------------- */
    @PostMapping({"/qms/kum/{id}/agenda"})
    public String saveAgenda(@PathVariable Long id,
                             @RequestParam(required = false) Long itemId,
                             @RequestParam String topic,
                             @RequestParam(required = false) String cat,
                             @RequestParam(required = false) String notes,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/kum/" + id; }
        BlimsMasterItem d = kum(id);
        if (d == null) return "redirect:/qms/p/kaji-ulang";
        if (BlimsQmsJadwalController.isLocked(d.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci (status " + d.getStatus() + ")."); return "redirect:/qms/kum/" + id;
        }
        if (nz(topic).isEmpty()) { ra.addFlashAttribute("err", "Topik agenda wajib diisi."); return "redirect:/qms/kum/" + id; }
        BlimsMasterItem it;
        if (itemId != null) {
            /* itemId berasal dari request - wajib dipastikan milik paket ini */
            it = ownedChild("QMS_KUMAGENDA", id, itemId);
            if (it == null) { ra.addFlashAttribute("err", "Agenda tidak ditemukan pada paket ini."); return "redirect:/qms/kum/" + id; }
        }
        else {
            int n = this.svc.children("QMS_KUMAGENDA", id).size();
            it = BlimsMasterItem.builder().module("QMS_KUMAGENDA").parentId(id).orderNo(n + 1).build();
        }
        it.setName(nz(topic)); it.setC1(nz(cat)); it.setDescription(nz(notes));
        this.svc.save(it);
        ra.addFlashAttribute("msg", itemId != null ? "Agenda diperbarui." : "Agenda ditambahkan.");
        return "redirect:/qms/kum/" + id;
    }

    @PostMapping({"/qms/kum/{id}/agenda/{itemId}/delete"})
    public String deleteAgenda(@PathVariable Long id, @PathVariable Long itemId,
                               Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/kum/" + id; }
        BlimsMasterItem d = kum(id);
        if (d == null) return "redirect:/qms/p/kaji-ulang";
        if (BlimsQmsJadwalController.isLocked(d.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci."); return "redirect:/qms/kum/" + id;
        }
        BlimsMasterItem it = ownedChild("QMS_KUMAGENDA", id, itemId);
        if (it == null) { ra.addFlashAttribute("err", "Agenda tidak ditemukan pada paket ini."); return "redirect:/qms/kum/" + id; }
        this.svc.deleteMaster(it.getId());
        ra.addFlashAttribute("msg", "Agenda dihapus.");
        return "redirect:/qms/kum/" + id;
    }

    /* ---------------- action items ---------------- */
    @PostMapping({"/qms/kum/{id}/action"})
    public String saveAction(@PathVariable Long id,
                             @RequestParam(required = false) Long itemId,
                             @RequestParam String desc,
                             @RequestParam(required = false) String pic,
                             @RequestParam(required = false) String due,
                             @RequestParam(required = false) String status,
                             @RequestParam(required = false) String done,
                             @RequestParam(required = false) String notes,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/kum/" + id; }
        BlimsMasterItem d = kum(id);
        if (d == null) return "redirect:/qms/p/kaji-ulang";
        if (BlimsQmsJadwalController.isLocked(d.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci (status " + d.getStatus() + ")."); return "redirect:/qms/kum/" + id;
        }
        if (nz(desc).isEmpty()) { ra.addFlashAttribute("err", "Uraian tindakan wajib diisi."); return "redirect:/qms/kum/" + id; }
        BlimsMasterItem it;
        if (itemId != null) {
            /* itemId berasal dari request - wajib dipastikan milik paket ini */
            it = ownedChild("QMS_KUMACTION", id, itemId);
            if (it == null) { ra.addFlashAttribute("err", "Tindak lanjut tidak ditemukan pada paket ini."); return "redirect:/qms/kum/" + id; }
        }
        else {
            int n = this.svc.children("QMS_KUMACTION", id).size();
            it = BlimsMasterItem.builder().module("QMS_KUMACTION").parentId(id).orderNo(n + 1).build();
        }
        it.setName(nz(desc)); it.setCode(nz(pic)); it.setC1(nz(due));
        it.setC2(nz(status).isEmpty() ? "Open" : status); it.setC3(nz(done));
        it.setDescription(nz(notes));
        this.svc.save(it);
        ra.addFlashAttribute("msg", itemId != null ? "Tindak lanjut diperbarui." : "Tindak lanjut ditambahkan.");
        return "redirect:/qms/kum/" + id;
    }

    @PostMapping({"/qms/kum/{id}/action/{itemId}/delete"})
    public String deleteAction(@PathVariable Long id, @PathVariable Long itemId,
                               Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/kum/" + id; }
        BlimsMasterItem d = kum(id);
        if (d == null) return "redirect:/qms/p/kaji-ulang";
        if (BlimsQmsJadwalController.isLocked(d.getStatus())) {
            ra.addFlashAttribute("err", "Dokumen terkunci."); return "redirect:/qms/kum/" + id;
        }
        BlimsMasterItem it = ownedChild("QMS_KUMACTION", id, itemId);
        if (it == null) { ra.addFlashAttribute("err", "Tindak lanjut tidak ditemukan pada paket ini."); return "redirect:/qms/kum/" + id; }
        this.svc.deleteMaster(it.getId());
        ra.addFlashAttribute("msg", "Tindak lanjut dihapus.");
        return "redirect:/qms/kum/" + id;
    }

    /* ---------------- transisi workflow (mesin sama dengan Jadwal Kegiatan) ---------------- */
    @PostMapping({"/qms/kum/{id}/workflow"})
    public String workflow(@PathVariable Long id, @RequestParam String action,
                           @RequestParam(required = false) String note,
                           Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah status."); return "redirect:/qms/kum/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_KUM".equals(d.getModule())) return "redirect:/qms/p/kaji-ulang";

        String from = nz(d.getStatus()).isEmpty() ? "Draft" : nz(d.getStatus());
        String to = BlimsQmsJadwalController.transitionTarget(from, action);
        if (to == null) {
            ra.addFlashAttribute("err", "Transisi tidak sah dari status \"" + from + "\".");
            return "redirect:/qms/kum/" + id;
        }
        if ("reopen".equals(action) && !isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang dapat membuka kembali dokumen yang telah disetujui.");
            return "redirect:/qms/kum/" + id;
        }
        if (BlimsQmsJadwalController.actionNeedsNote(action) && nz(note).isEmpty()) {
            ra.addFlashAttribute("err", "Catatan wajib diisi untuk aksi \"" + BlimsQmsJadwalController.actionLabel(action) + "\".");
            return "redirect:/qms/kum/" + id;
        }
        /* penjagaan mutu: tidak boleh diajukan bila 5 dokumen belum lengkap */
        if ("submit".equals(action) && completeness(id) < 100) {
            ra.addFlashAttribute("err", "Belum dapat diajukan - 5 dokumen wajib belum lengkap ("
                    + completeness(id) + "%). Lengkapi checklist terlebih dahulu.");
            return "redirect:/qms/kum/" + id;
        }

        d.setStatus(to);
        this.svc.save(d);
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KUMLOG").parentId(id)
                .name(BlimsQmsJadwalController.actionLabel(action))
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c3(from).c4(to).description(nz(note)).status("log")
                .build());

        String extra = "Approved".equals(to)
                ? " Paket dikunci - dokumen, agenda, dan tindak lanjut tidak dapat diubah."
                : ("Draft".equals(to) && "Approved".equals(from)) ? " Paket dibuka kembali untuk revisi." : "";
        ra.addFlashAttribute("msg", "Status diubah: " + from + " → " + to + "." + extra);
        return "redirect:/qms/kum/" + id;
    }

    /* ---------------- hapus kum ---------------- */
    @PostMapping({"/qms/kum/{id}/delete"})
    public String deleteKum(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus kaji ulang manajemen.");
            return "redirect:/qms/p/kaji-ulang";
        }
        /* WAJIB memeriksa modul: blims_master_item dipakai bersama 16+ modul, jadi
           tanpa penjagaan ini alamat /qms/kum/<id>/delete menghapus record modul
           MANA PUN yang kebetulan ber-id sama. */
        BlimsMasterItem d = kum(id);
        if (d == null) {
            ra.addFlashAttribute("err", "Data tidak ditemukan.");
            return "redirect:/qms/p/kaji-ulang";
        }
        /* QMS_KUMACTION, bukan QMS_KUMITEM: modul terakhir itu tidak pernah ditulis
           di mana pun, sehingga tindak lanjut dulu tertinggal sebagai yatim. */
        for (BlimsMasterItem f : this.svc.children("QMS_KUMFILE", id)) this.svc.deleteMaster(f.getId());
        for (BlimsMasterItem a : this.svc.children("QMS_KUMAGENDA", id)) this.svc.deleteMaster(a.getId());
        for (BlimsMasterItem it : this.svc.children("QMS_KUMACTION", id)) this.svc.deleteMaster(it.getId());
        for (BlimsMasterItem l : this.svc.children("QMS_KUMLOG", id)) this.svc.deleteMaster(l.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Kaji Ulang Manajemen berhasil dihapus.");
        return "redirect:/qms/p/kaji-ulang";
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
