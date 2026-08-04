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
 * Kaji Ulang Dokumen (Document Review) — paket per TAHUN, tampilan kartu.
 *
 * Sederhana: checklist 5 dokumen wajib + upload per slot + persentase kelengkapan.
 * Tanpa agenda/action/workflow (berbeda dari Kaji Ulang Manajemen yang lebih lengkap).
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_KRD     : code=No. Rekaman, name=judul, c1=tahun, c2=tgl pelaksanaan,
 *                 c3=No. Formulir, c4=tempat, c5=penanggung jawab,
 *                 description=catatan, status(Draft/Final/Approved), orderNo=tahun
 *   QMS_KRDFILE : parentId=krd, code=slot, name=nama file asli, c1=file tersimpan,
 *                 c2=referensi FL, c3=diunggah oleh, c4=waktu, c6=Y/N aktif, status
 *
 * TIDAK ADA DATA CONTOH — halaman mulai kosong, diisi lewat UI.
 */
@Controller
public class BlimsQmsKrdController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    /** 5 dokumen wajib (mengikuti pola Kaji Ulang Manajemen). {slot, label, referensi FL} */
    static final String[][] SLOTS = {
            {"mom",      "MoM (Notulen)",                  "FL/FIL.01"},
            {"undangan", "Undangan Rapat",                 "FL/ADK.05"},
            {"laporan",  "Laporan Kaji Ulang Dokumen",     ""},
            {"absensi",  "Absensi (Daftar Hadir)",         ""},
            {"bukti",    "Bukti Kegiatan",                 ""},
    };

    private static final List<String> STATUSES = Arrays.asList("Draft", "Final", "Approved");

    private final BlimsService svc;

    public BlimsQmsKrdController(BlimsService svc) { this.svc = svc; }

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

    private List<BlimsMasterItem> all() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_KRD"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC1())).reversed());
        return l;
    }

    private BlimsMasterItem currentFile(Long id, String slot) {
        BlimsMasterItem best = null;
        for (BlimsMasterItem f : this.svc.children("QMS_KRDFILE", id)) {
            if (!slot.equalsIgnoreCase(nz(f.getCode()))) continue;
            if ("Y".equalsIgnoreCase(nz(f.getC6()))) return f;
            if (best == null) best = f;
        }
        return best;
    }

    private int have(Long id) {
        int h = 0;
        for (String[] s : SLOTS) if (currentFile(id, s[0]) != null) h++;
        return h;
    }

    private int completeness(Long id) {
        return (int) Math.round(have(id) * 100.0 / SLOTS.length);
    }

    private static String slotLabel(String slot) {
        for (String[] s : SLOTS) if (s[0].equalsIgnoreCase(slot)) return s[1];
        return slot;
    }

    /* ---------------- daftar: kartu per TAHUN ---------------- */
    @GetMapping({"/blims/qms/p/kaji-ulang-dokumen"})
    public String list(Model model, Authentication auth) {
        shell(model, auth);
        Map<String, BlimsMasterItem> byYear = new LinkedHashMap<>();
        for (BlimsMasterItem d : all()) {
            String y = nz(d.getC1());
            if (!y.isEmpty() && !byYear.containsKey(y)) byYear.put(y, d);
        }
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
                m.put("id", d.getId());
                m.put("title", blank(d.getName()));
                m.put("wf", blank(d.getStatus()));
                m.put("complete", comp);
                m.put("have", have(d.getId()));
            }
            cards.add(m);
        }
        model.addAttribute("cards", cards);
        model.addAttribute("slotCount", SLOTS.length);
        model.addAttribute("pkgCount", byYear.size());
        model.addAttribute("doneCount", done);
        model.addAttribute("nextYear", LocalDate.now().getYear());
        return "blims/qms-krd";
    }

    /* ---------------- tambah tahun (paket kosong) ---------------- */
    @PostMapping({"/blims/qms/krd/add-year"})
    public String addYear(@RequestParam String year, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menambah tahun."); return "redirect:/blims/qms/p/kaji-ulang-dokumen"; }
        int yv;
        try { yv = Integer.parseInt(nz(year)); if (yv < 2000 || yv > 2100) throw new NumberFormatException(); }
        catch (Exception e) { ra.addFlashAttribute("err", "Tahun tidak valid."); return "redirect:/blims/qms/p/kaji-ulang-dokumen"; }
        for (BlimsMasterItem d : all()) {
            if (nz(year).equals(nz(d.getC1()))) {
                ra.addFlashAttribute("msg", "Paket tahun " + year + " sudah ada.");
                return "redirect:/blims/qms/krd/" + d.getId();
            }
        }
        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KRD").code("").name("Kaji Ulang Dokumen " + year)
                .c1(nz(year)).status("Draft").orderNo(yv).build());
        ra.addFlashAttribute("msg", "Paket Kaji Ulang Dokumen " + year + " dibuat. Lengkapi 5 dokumen wajib.");
        return "redirect:/blims/qms/krd/" + d.getId();
    }

    /* ---------------- buat paket (lengkap) ---------------- */
    @PostMapping({"/blims/qms/krd/create"})
    public String create(@RequestParam String year, @RequestParam String title,
                         @RequestParam(required = false) String code,
                         @RequestParam(required = false) String form,
                         @RequestParam(required = false) String meetDate,
                         @RequestParam(required = false) String place,
                         @RequestParam(required = false) String chair,
                         @RequestParam(required = false) String notes,
                         Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin membuat paket."); return "redirect:/blims/qms/p/kaji-ulang-dokumen"; }
        if (nz(year).isEmpty() || nz(title).isEmpty()) {
            ra.addFlashAttribute("err", "Tahun dan judul wajib diisi."); return "redirect:/blims/qms/p/kaji-ulang-dokumen";
        }
        for (BlimsMasterItem d : all()) {
            if (nz(year).equals(nz(d.getC1()))) {
                ra.addFlashAttribute("err", "Kaji Ulang Dokumen tahun " + year + " sudah ada.");
                return "redirect:/blims/qms/p/kaji-ulang-dokumen";
            }
        }
        int ord; try { ord = Integer.parseInt(nz(year)); } catch (Exception e) { ord = 0; }
        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KRD").code(nz(code)).name(nz(title))
                .c1(nz(year)).c2(nz(meetDate)).c3(nz(form)).c4(nz(place)).c5(nz(chair))
                .description(nz(notes)).status("Draft").orderNo(ord).build());
        ra.addFlashAttribute("msg", "Paket Kaji Ulang Dokumen " + year + " dibuat. Lengkapi 5 dokumen wajib.");
        return "redirect:/blims/qms/krd/" + d.getId();
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/blims/qms/krd/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_KRD".equals(d.getModule())) return "redirect:/blims/qms/p/kaji-ulang-dokumen";

        List<Map<String, Object>> checklist = new ArrayList<>();
        int h = 0;
        for (String[] s : SLOTS) {
            BlimsMasterItem cur = currentFile(id, s[0]);
            if (cur != null) h++;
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

        List<BlimsMasterItem> files = new ArrayList<>(this.svc.children("QMS_KRDFILE", id));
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

        model.addAttribute("d", d);
        model.addAttribute("status", nz(d.getStatus()).isEmpty() ? "Draft" : nz(d.getStatus()));
        model.addAttribute("checklist", checklist);
        model.addAttribute("complete", completeness(id));
        model.addAttribute("haveCount", h);
        model.addAttribute("slotCount", SLOTS.length);
        model.addAttribute("files", fileRows);
        model.addAttribute("statuses", STATUSES);
        return "blims/qms-krd-detail";
    }

    /* ---------------- unggah berkas ke slot ---------------- */
    @PostMapping({"/blims/qms/krd/{id}/file"})
    public String uploadFile(@PathVariable Long id, @RequestParam String slot,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah berkas."); return "redirect:/blims/qms/krd/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_KRD".equals(d.getModule())) return "redirect:/blims/qms/p/kaji-ulang-dokumen";
        String fl = null;
        for (String[] s : SLOTS) if (s[0].equals(slot)) fl = s[2];
        if (fl == null) { ra.addFlashAttribute("err", "Slot dokumen tidak dikenal."); return "redirect:/blims/qms/krd/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/blims/qms/krd/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/qms/krd/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")
                || fn.endsWith(".pptx") || fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".png"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, XLSX, PPTX, atau gambar.");
            return "redirect:/blims/qms/krd/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "krd-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/qms/krd/" + id;
        }
        for (BlimsMasterItem f : this.svc.children("QMS_KRDFILE", id)) {
            if (slot.equalsIgnoreCase(nz(f.getCode())) && "Y".equalsIgnoreCase(nz(f.getC6()))) {
                f.setC6("N"); f.setStatus("Superseded"); this.svc.save(f);
            }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_KRDFILE").parentId(id).code(slot)
                .name(file.getOriginalFilename()).c1(stored).c2(nz(fl))
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        ra.addFlashAttribute("msg", "Berkas \"" + slotLabel(slot) + "\" diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/blims/qms/krd/" + id;
    }

    /* ---------------- ubah status ---------------- */
    @PostMapping({"/blims/qms/krd/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah status."); return "redirect:/blims/qms/krd/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_KRD".equals(d.getModule())) return "redirect:/blims/qms/p/kaji-ulang-dokumen";
        if (!STATUSES.contains(status)) { ra.addFlashAttribute("err", "Status tidak valid."); return "redirect:/blims/qms/krd/" + id; }
        d.setStatus(status); this.svc.save(d);
        ra.addFlashAttribute("msg", "Status diubah menjadi " + status + ".");
        return "redirect:/blims/qms/krd/" + id;
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
