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
 * External Audit — audit/asesmen dari pihak luar (mis. KAN, badan sertifikasi).
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_EXTAUDIT     : code=No. Audit, name=Judul/Lingkup, c1=tahun, c2=tgl,
 *                       c3=Badan Audit, c4=Lead Assessor, c5=Skema/Standar,
 *                       c6=Hasil/Rekomendasi, description=ringkasan, status, orderNo
 *   QMS_EXTFINDING   : parentId=audit, code=No. Temuan, name=uraian,
 *                       c1=Klasifikasi, c2=Klausul, c3=Area, c4=status,
 *                       c5=target, c6=Ref CAPA, description=bukti, orderNo
 *   QMS_EXTAUDITVER  : parentId, code=rev, name=file asli, c1=file tersimpan,
 *                       c2=tgl, c4=oleh, c5=waktu, c6=Y/N aktif, status (laporan audit keseluruhan)
 *   QMS_EXTAUDITLOG  : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 *   QMS_EXTAUDITFILE   : checklist dokumen (5 slot, pola sama seperti Internal Audit
 *                         namun tanpa nomor formulir resmi — belum ada dokumen client
 *                         yang mengaturnya) — parentId, code=slot, name=file asli,
 *                         c1=file tersimpan, c2=referensi (kosong), c3=oleh, c4=waktu,
 *                         c6=Y/N aktif, status
 *   QMS_EXTAUDITAGENDA : agenda pertemuan asesmen — parentId, name=topik, c1=kategori,
 *                         description=pembahasan, orderNo
 *   QMS_EXTAUDITCYCLE  : satu baris per audit — parentId, c1=interval siklus (tahun,
 *                         default "2", dapat disesuaikan per audit/badan sertifikasi)
 *   QMS_EXTAUDITMEMO   : catatan/memo internal terkait audit — parentId, name=judul,
 *                         description=isi, c1=oleh, c2=waktu, orderNo
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsExtAuditController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    private static final List<String> AUDIT_STATUS = Arrays.asList("Planned", "In Progress", "Completed", "Closed");
    static final List<String> FINDING_CLASS = Arrays.asList(
            "Ketidaksesuaian Major", "Ketidaksesuaian Minor", "Observasi", "Peluang Perbaikan (OFI)");
    private static final List<String> FINDING_STATUS = Arrays.asList("Open", "In Progress", "Closed");

    /** default siklus asesmen ulang (tahun) bila belum diatur — dapat disesuaikan per audit. */
    private static final int DEFAULT_CYCLE_YEARS = 2;

    /** 5 dokumen checklist audit eksternal. Tidak ada nomor formulir resmi client untuk
     *  audit eksternal (berbeda dari Internal Audit yang diatur PM/008) — referensi dibiarkan kosong. */
    static final String[][] SLOTS = {
            {"undangan",  "Surat Pemberitahuan / Undangan Asesmen",              ""},
            {"checklist", "Checklist / Kriteria Asesmen Eksternal",              ""},
            {"temuan",    "Laporan Temuan Ketidaksesuaian",                      ""},
            {"tindakan",  "Daftar Status Tindakan Perbaikan dan Pencegahan",     ""},
            {"notulen",   "Notulen Rapat Pembukaan/Penutupan & Daftar Hadir",    ""},
    };

    private static final String[] D_IN = {"yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy", "yyyy/MM/dd"};
    private static final DateTimeFormatter D_OUT = DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID"));

    private final BlimsService svc;

    public BlimsQmsExtAuditController(BlimsService svc) {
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
        model.addAttribute("activeCat", "qa");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> audits() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_EXTAUDIT"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()).reversed());
        return l;
    }

    private List<BlimsMasterItem> findings(Long auditId) {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.children("QMS_EXTFINDING", auditId));
        l.sort(Comparator.comparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return l;
    }

    private BlimsMasterItem currentVer(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_EXTAUDITVER", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    private int openFindings(Long auditId) {
        int n = 0;
        for (BlimsMasterItem f : findings(auditId)) if (!"Closed".equalsIgnoreCase(nz(f.getC4()))) n++;
        return n;
    }

    /* ---------------- checklist dokumen (QMS_EXTAUDITFILE) ---------------- */

    private BlimsMasterItem currentFile(Long auditId, String slot) {
        BlimsMasterItem best = null;
        for (BlimsMasterItem f : this.svc.children("QMS_EXTAUDITFILE", auditId)) {
            if (!slot.equalsIgnoreCase(nz(f.getCode()))) continue;
            if ("Y".equalsIgnoreCase(nz(f.getC6()))) return f;
            if (best == null) best = f;
        }
        return best;
    }

    private int haveCount(Long auditId) {
        int have = 0;
        for (String[] s : SLOTS) if (currentFile(auditId, s[0]) != null) have++;
        return have;
    }

    private static String slotLabel(String slot) {
        for (String[] s : SLOTS) if (s[0].equalsIgnoreCase(slot)) return s[1];
        return slot;
    }

    /* ---------------- siklus / jatuh tempo (QMS_EXTAUDITCYCLE) ---------------- */

    private BlimsMasterItem cycleRow(Long auditId) {
        for (BlimsMasterItem c : this.svc.children("QMS_EXTAUDITCYCLE", auditId)) return c;
        return null;
    }

    private int cycleYears(Long auditId) {
        BlimsMasterItem c = cycleRow(auditId);
        if (c == null) return DEFAULT_CYCLE_YEARS;
        try { int y = Integer.parseInt(nz(c.getC1())); return y > 0 ? y : DEFAULT_CYCLE_YEARS; }
        catch (Exception e) { return DEFAULT_CYCLE_YEARS; }
    }

    private static LocalDate parseDate(String s) {
        String v = nz(s);
        if (v.isEmpty()) return null;
        if (v.length() > 10) v = v.substring(0, 10);
        for (String p : D_IN) {
            try { return LocalDate.parse(v, DateTimeFormatter.ofPattern(p)); } catch (Exception ignored) { }
        }
        return null;
    }

    /** tanggal audit berikutnya jatuh tempo = tgl pelaksanaan + interval siklus. */
    private LocalDate nextDue(BlimsMasterItem d) {
        LocalDate base = parseDate(d.getC2());
        if (base == null) return null;
        return base.plusYears(cycleYears(d.getId()));
    }

    /** ok | warn (<=90 hari) | bad (lewat) | none (tak dapat dihitung). */
    private static String dueTone(LocalDate due) {
        if (due == null) return "mute";
        LocalDate today = LocalDate.now();
        if (due.isBefore(today)) return "bad";
        if (!due.isAfter(today.plusDays(90))) return "warn";
        return "ok";
    }

    /* ---------------- daftar ---------------- */
    @GetMapping({"/blims/qms/p/external-audit"})
    public String list(@RequestParam(required = false) String year,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String body,
                       Model model, Authentication auth) {
        shell(model, auth);
        LinkedHashSet<String> years = new LinkedHashSet<>(), bodies = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        int totAudit = 0, totOpen = 0, totFindings = 0, totClosed = 0;
        LocalDate soonest = null;

        for (BlimsMasterItem d : audits()) {
            if (!nz(d.getC1()).isEmpty()) years.add(nz(d.getC1()));
            if (!nz(d.getC3()).isEmpty()) bodies.add(nz(d.getC3()));
            totAudit++;
            List<BlimsMasterItem> fs = findings(d.getId());
            totFindings += fs.size();
            for (BlimsMasterItem f : fs) {
                if ("Closed".equalsIgnoreCase(nz(f.getC4()))) totClosed++; else totOpen++;
            }
            LocalDate due = nextDue(d);
            if (due != null && (soonest == null || due.isBefore(soonest))) soonest = due;

            if (year != null && !year.isEmpty() && !year.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;
            if (body != null && !body.isEmpty() && !body.equals(nz(d.getC3()))) continue;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("title", blank(d.getName()));
            m.put("year", blank(d.getC1()));
            m.put("date", blank(d.getC2()));
            m.put("body", blank(d.getC3()));
            m.put("assessor", blank(d.getC4()));
            m.put("result", blank(d.getC6()));
            m.put("status", blank(d.getStatus()));
            m.put("findings", fs.size());
            m.put("open", openFindings(d.getId()));
            m.put("have", haveCount(d.getId()));
            m.put("slotCount", SLOTS.length);
            m.put("complete", (int) Math.round(haveCount(d.getId()) * 100.0 / SLOTS.length));
            m.put("dueLabel", due == null ? "-" : due.format(D_OUT));
            m.put("dueTone", dueTone(due));
            rows.add(m);
        }

        LinkedHashMap<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        for (Map<String, Object> m : rows) {
            String y = (String) m.get("year");
            groups.computeIfAbsent(y.isEmpty() ? "-" : y, k -> new ArrayList<>()).add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("groups", groups);
        model.addAttribute("years", years);
        model.addAttribute("bodies", bodies);
        model.addAttribute("fYear", year == null ? "" : year);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("fBody", body == null ? "" : body);
        model.addAttribute("auditStatus", AUDIT_STATUS);
        model.addAttribute("nextYear", LocalDate.now().getYear());
        model.addAttribute("kTotal", totAudit);
        model.addAttribute("kFindings", totFindings);
        model.addAttribute("kOpen", totOpen);
        model.addAttribute("kClosed", totClosed);
        model.addAttribute("kNextDue", soonest == null ? "-" : soonest.format(D_OUT));
        model.addAttribute("kNextDueTone", dueTone(soonest));
        return "blims/qms-extaudit";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/blims/qms/extaudit/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_EXTAUDIT".equals(d.getModule())) return "redirect:/blims/qms/p/external-audit";

        List<Map<String, Object>> fr = new ArrayList<>();
        int major = 0, minor = 0, obs = 0, ofi = 0, open = 0, closed = 0;
        for (BlimsMasterItem f : findings(id)) {
            String cls = nz(f.getC1());
            if (cls.startsWith("Ketidaksesuaian Major")) major++;
            else if (cls.startsWith("Ketidaksesuaian Minor")) minor++;
            else if (cls.startsWith("Observasi")) obs++;
            else if (cls.startsWith("Peluang")) ofi++;
            String st = nz(f.getC4()).isEmpty() ? "Open" : f.getC4();
            if ("Closed".equalsIgnoreCase(st)) closed++; else open++;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("code", nz(f.getCode()));
            m.put("desc", nz(f.getName()));
            m.put("cls", cls);
            m.put("clause", nz(f.getC2()));
            m.put("area", nz(f.getC3()));
            m.put("status", st);
            m.put("target", nz(f.getC5()));
            m.put("capa", nz(f.getC6()));
            m.put("evidence", nz(f.getDescription()));
            fr.add(m);
        }

        /* checklist dokumen */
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

        List<BlimsMasterItem> cfiles = new ArrayList<>(this.svc.children("QMS_EXTAUDITFILE", id));
        cfiles.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        List<Map<String, Object>> cfileRows = new ArrayList<>();
        for (BlimsMasterItem f : cfiles) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("slot", slotLabel(nz(f.getCode())));
            m.put("file", blank(f.getName()));
            m.put("by", blank(f.getC3()));
            m.put("at", blank(f.getC4()));
            m.put("current", "Y".equalsIgnoreCase(nz(f.getC6())));
            m.put("status", blank(f.getStatus()));
            cfileRows.add(m);
        }

        /* agenda */
        List<BlimsMasterItem> ag = new ArrayList<>(this.svc.children("QMS_EXTAUDITAGENDA", id));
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

        /* memo */
        List<BlimsMasterItem> mm = new ArrayList<>(this.svc.children("QMS_EXTAUDITMEMO", id));
        mm.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
        List<Map<String, Object>> memos = new ArrayList<>();
        for (BlimsMasterItem m0 : mm) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", m0.getId());
            m.put("title", nz(m0.getName()));
            m.put("body", nz(m0.getDescription()));
            m.put("by", nz(m0.getC1()));
            m.put("at", nz(m0.getC2()));
            memos.add(m);
        }

        /* siklus & jatuh tempo */
        int cyc = cycleYears(id);
        LocalDate due = nextDue(d);

        model.addAttribute("d", d);
        model.addAttribute("findings", fr);
        model.addAttribute("kMajor", major);
        model.addAttribute("kMinor", minor);
        model.addAttribute("kObs", obs);
        model.addAttribute("kOfi", ofi);
        model.addAttribute("kOpen", open);
        model.addAttribute("kClosed", closed);
        model.addAttribute("findingClass", FINDING_CLASS);
        model.addAttribute("findingStatus", FINDING_STATUS);
        model.addAttribute("auditStatus", AUDIT_STATUS);
        model.addAttribute("ver", currentVer(id));
        model.addAttribute("vers", this.svc.children("QMS_EXTAUDITVER", id));
        model.addAttribute("logs", this.svc.children("QMS_EXTAUDITLOG", id));
        model.addAttribute("checklist", checklist);
        model.addAttribute("complete", (int) Math.round(have * 100.0 / SLOTS.length));
        model.addAttribute("haveCount", have);
        model.addAttribute("slotCount", SLOTS.length);
        model.addAttribute("cfiles", cfileRows);
        model.addAttribute("agenda", agenda);
        model.addAttribute("memos", memos);
        model.addAttribute("cycleYears", cyc);
        model.addAttribute("dueLabel", due == null ? "-" : due.format(D_OUT));
        model.addAttribute("dueTone", dueTone(due));
        return "blims/qms-extaudit-detail";
    }

    /* ---------------- buat ---------------- */
    @PostMapping({"/blims/qms/extaudit/create"})
    public String create(@RequestParam String title,
                         @RequestParam(required = false) String code,
                         @RequestParam(required = false) String year,
                         @RequestParam(required = false) String date,
                         @RequestParam(required = false) String body,
                         @RequestParam(required = false) String assessor,
                         @RequestParam(required = false) String scheme,
                         @RequestParam(required = false) String result,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String notes,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin membuat audit."); return "redirect:/blims/qms/p/external-audit"; }
        if (nz(title).isEmpty()) { ra.addFlashAttribute("err", "Judul/lingkup audit wajib diisi."); return "redirect:/blims/qms/p/external-audit"; }
        int y;
        try { y = Integer.parseInt(nz(year)); } catch (Exception e) { y = LocalDate.now().getYear(); }
        int seq = 1;
        for (BlimsMasterItem a : this.svc.masters("QMS_EXTAUDIT")) if (String.valueOf(y).equals(nz(a.getC1()))) seq++;
        String autoCode = nz(code).isEmpty() ? ("EA-" + y + "-" + String.format("%02d", seq)) : code.trim();

        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_EXTAUDIT").code(autoCode).name(title.trim())
                .c1(String.valueOf(y)).c2(nz(date)).c3(nz(body)).c4(nz(assessor)).c5(nz(scheme)).c6(nz(result))
                .description(nz(notes))
                .status(nz(status).isEmpty() ? "Planned" : status)
                .orderNo(y * 100 + seq).build());
        log(d.getId(), "Create", p, "Audit eksternal dibuat: " + autoCode);
        ra.addFlashAttribute("msg", "Audit " + autoCode + " dibuat.");
        return "redirect:/blims/qms/extaudit/" + d.getId();
    }

    /* ---------------- ubah status ---------------- */
    @PostMapping({"/blims/qms/extaudit/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/extaudit/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/blims/qms/p/external-audit";
        if ("Closed".equalsIgnoreCase(status) && openFindings(id) > 0) {
            ra.addFlashAttribute("err", "Audit belum dapat ditutup — masih ada " + openFindings(id)
                    + " temuan berstatus terbuka.");
            return "redirect:/blims/qms/extaudit/" + id;
        }
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", p, "Status: " + old + " -> " + status);
        ra.addFlashAttribute("msg", "Status audit diubah menjadi " + status + ".");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    /* ---------------- tambah/ubah temuan ---------------- */
    @PostMapping({"/blims/qms/extaudit/{id}/finding"})
    public String saveFinding(@PathVariable Long id,
                              @RequestParam(required = false) Long findingId,
                              @RequestParam String desc,
                              @RequestParam(required = false) String code,
                              @RequestParam(required = false) String cls,
                              @RequestParam(required = false) String clause,
                              @RequestParam(required = false) String area,
                              @RequestParam(required = false) String status,
                              @RequestParam(required = false) String target,
                              @RequestParam(required = false) String capa,
                              @RequestParam(required = false) String evidence,
                              Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/extaudit/" + id; }
        if (nz(desc).isEmpty()) { ra.addFlashAttribute("err", "Uraian temuan wajib diisi."); return "redirect:/blims/qms/extaudit/" + id; }
        BlimsMasterItem it;
        boolean isNew = findingId == null;
        if (!isNew) { it = this.svc.master(findingId); if (it == null) return "redirect:/blims/qms/extaudit/" + id; }
        else {
            int n = this.svc.children("QMS_EXTFINDING", id).size();
            String autoCode = nz(code).isEmpty() ? ("F-" + String.format("%02d", n + 1)) : code.trim();
            it = BlimsMasterItem.builder().module("QMS_EXTFINDING").parentId(id).code(autoCode).orderNo(n + 1).build();
        }
        if (!isNew && !nz(code).isEmpty()) it.setCode(code.trim());
        it.setName(nz(desc));
        it.setC1(nz(cls).isEmpty() ? "Observasi" : cls);
        it.setC2(nz(clause)); it.setC3(nz(area));
        it.setC4(nz(status).isEmpty() ? "Open" : status);
        it.setC5(nz(target)); it.setC6(nz(capa));
        it.setDescription(nz(evidence));
        this.svc.save(it);
        log(id, isNew ? "Finding+" : "Finding~", p, (isNew ? "Temuan ditambah: " : "Temuan diperbarui: ") + nz(it.getCode()));
        ra.addFlashAttribute("msg", isNew ? "Temuan ditambahkan." : "Temuan diperbarui.");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    @PostMapping({"/blims/qms/extaudit/{id}/finding/{findingId}/delete"})
    public String deleteFinding(@PathVariable Long id, @PathVariable Long findingId,
                                Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/extaudit/" + id; }
        this.svc.deleteMaster(findingId);
        log(id, "Finding-", p, "Temuan dihapus (id " + findingId + ")");
        ra.addFlashAttribute("msg", "Temuan dihapus.");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    /* ---------------- unggah laporan (versi) ---------------- */
    @PostMapping({"/blims/qms/extaudit/{id}/file"})
    public String uploadFile(@PathVariable Long id,
                             @RequestParam(required = false) String notes,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/extaudit/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/blims/qms/extaudit/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/qms/extaudit/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/blims/qms/extaudit/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "extaudit-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/qms/extaudit/" + id;
        }
        for (BlimsMasterItem v : this.svc.children("QMS_EXTAUDITVER", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_EXTAUDITVER").parentId(id)
                .name(file.getOriginalFilename()).c1(stored)
                .c2(LocalDate.now().toString())
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").description(nz(notes)).status("Active").build());
        log(id, "Report", p, "Laporan audit diunggah");
        ra.addFlashAttribute("msg", "Laporan audit diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    /* ---------------- unggah berkas checklist ke slot ---------------- */
    @PostMapping({"/blims/qms/extaudit/{id}/checklist-file"})
    public String uploadChecklistFile(@PathVariable Long id, @RequestParam String slot,
                                      @RequestParam("file") MultipartFile file,
                                      Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah berkas."); return "redirect:/blims/qms/extaudit/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_EXTAUDIT".equals(d.getModule())) return "redirect:/blims/qms/p/external-audit";
        boolean known = false;
        for (String[] s : SLOTS) if (s[0].equals(slot)) known = true;
        if (!known) { ra.addFlashAttribute("err", "Slot dokumen tidak dikenal."); return "redirect:/blims/qms/extaudit/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/blims/qms/extaudit/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/qms/extaudit/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")
                || fn.endsWith(".pptx") || fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".png"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, XLSX, PPTX, atau gambar.");
            return "redirect:/blims/qms/extaudit/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "extauditchk-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/qms/extaudit/" + id;
        }
        for (BlimsMasterItem f : this.svc.children("QMS_EXTAUDITFILE", id)) {
            if (slot.equalsIgnoreCase(nz(f.getCode())) && "Y".equalsIgnoreCase(nz(f.getC6()))) {
                f.setC6("N"); f.setStatus("Superseded"); this.svc.save(f);
            }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_EXTAUDITFILE").parentId(id).code(slot)
                .name(file.getOriginalFilename()).c1(stored).c2("")
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active")
                .build());
        log(id, "Checklist", p, "Dokumen checklist \"" + slotLabel(slot) + "\" diunggah");
        ra.addFlashAttribute("msg", "Dokumen \"" + slotLabel(slot) + "\" diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    /* ---------------- agenda ---------------- */
    @PostMapping({"/blims/qms/extaudit/{id}/agenda"})
    public String saveAgenda(@PathVariable Long id,
                             @RequestParam(required = false) Long itemId,
                             @RequestParam String topic,
                             @RequestParam(required = false) String cat,
                             @RequestParam(required = false) String notes,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/extaudit/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_EXTAUDIT".equals(d.getModule())) return "redirect:/blims/qms/p/external-audit";
        if (nz(topic).isEmpty()) { ra.addFlashAttribute("err", "Topik agenda wajib diisi."); return "redirect:/blims/qms/extaudit/" + id; }
        BlimsMasterItem it;
        if (itemId != null) { it = this.svc.master(itemId); if (it == null) return "redirect:/blims/qms/extaudit/" + id; }
        else {
            int n = this.svc.children("QMS_EXTAUDITAGENDA", id).size();
            it = BlimsMasterItem.builder().module("QMS_EXTAUDITAGENDA").parentId(id).orderNo(n + 1).build();
        }
        it.setName(nz(topic)); it.setC1(nz(cat)); it.setDescription(nz(notes));
        this.svc.save(it);
        ra.addFlashAttribute("msg", itemId != null ? "Agenda diperbarui." : "Agenda ditambahkan.");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    @PostMapping({"/blims/qms/extaudit/{id}/agenda/{itemId}/delete"})
    public String deleteAgenda(@PathVariable Long id, @PathVariable Long itemId,
                               Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/extaudit/" + id; }
        this.svc.deleteMaster(itemId);
        ra.addFlashAttribute("msg", "Agenda dihapus.");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    /* ---------------- siklus asesmen ulang ---------------- */
    @PostMapping({"/blims/qms/extaudit/{id}/cycle"})
    public String saveCycle(@PathVariable Long id, @RequestParam String intervalYears,
                            Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/extaudit/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_EXTAUDIT".equals(d.getModule())) return "redirect:/blims/qms/p/external-audit";
        int y;
        try { y = Integer.parseInt(nz(intervalYears)); if (y < 1 || y > 10) throw new NumberFormatException(); }
        catch (Exception e) { ra.addFlashAttribute("err", "Interval siklus harus angka 1–10 tahun."); return "redirect:/blims/qms/extaudit/" + id; }
        BlimsMasterItem c = cycleRow(id);
        if (c == null) c = BlimsMasterItem.builder().module("QMS_EXTAUDITCYCLE").parentId(id).build();
        c.setC1(String.valueOf(y));
        this.svc.save(c);
        ra.addFlashAttribute("msg", "Interval siklus diatur menjadi " + y + " tahun.");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    /* ---------------- memo internal ---------------- */
    @PostMapping({"/blims/qms/extaudit/{id}/memo"})
    public String saveMemo(@PathVariable Long id,
                           @RequestParam(required = false) Long memoId,
                           @RequestParam String title,
                           @RequestParam(required = false) String body,
                           Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/extaudit/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_EXTAUDIT".equals(d.getModule())) return "redirect:/blims/qms/p/external-audit";
        if (nz(title).isEmpty()) { ra.addFlashAttribute("err", "Judul memo wajib diisi."); return "redirect:/blims/qms/extaudit/" + id; }
        BlimsMasterItem it;
        boolean isNew = memoId == null;
        if (!isNew) { it = this.svc.master(memoId); if (it == null) return "redirect:/blims/qms/extaudit/" + id; }
        else { it = BlimsMasterItem.builder().module("QMS_EXTAUDITMEMO").parentId(id).build(); }
        it.setName(nz(title));
        it.setDescription(nz(body));
        it.setC1(p != null ? p.getName() : "system");
        it.setC2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
        this.svc.save(it);
        ra.addFlashAttribute("msg", isNew ? "Memo ditambahkan." : "Memo diperbarui.");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    @PostMapping({"/blims/qms/extaudit/{id}/memo/{memoId}/delete"})
    public String deleteMemo(@PathVariable Long id, @PathVariable Long memoId,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/extaudit/" + id; }
        this.svc.deleteMaster(memoId);
        ra.addFlashAttribute("msg", "Memo dihapus.");
        return "redirect:/blims/qms/extaudit/" + id;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_EXTAUDITLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
