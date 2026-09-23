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
 * Internal Audit — audit mutu internal beserta temuannya.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_AUDIT       : code=No. Audit, name=Judul/Lingkup, c1=tahun, c2=tgl pelaksanaan,
 *                      c3=Area/Bagian (auditee), c4=Auditor, c5=Standar Acuan,
 *                      c6=(cadangan), description=ringkasan, status, orderNo=tahun*100+urut
 *   QMS_FINDING     : parentId=audit, code=No. Temuan, name=uraian temuan,
 *                      c1=Klasifikasi, c2=Klausul, c3=Area/Proses, c4=status,
 *                      c5=target penyelesaian, c6=kategori, c7=asesor, c8=jenis temuan,
 *                      description=bukti objektif, orderNo
 *   QMS_AUDITVER    : parentId=audit, code=rev, name=file asli, c1=file tersimpan,
 *                      c2=tgl, c4=oleh, c5=waktu, c6=Y/N aktif, status  (laporan audit keseluruhan)
 *   QMS_AUDITLOG    : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 *   QMS_AUDITFILE   : checklist dokumen wajib (5 slot, PM/008 §4.2 &amp; §5 Lampiran) —
 *                      parentId=audit, code=slot, name=file asli, c1=file tersimpan,
 *                      c2=referensi FL, c3=diunggah oleh, c4=waktu, c6=Y/N versi aktif, status
 *   QMS_AUDITAGENDA : Agenda Internal Audit (FL/ADK.04) — parentId=audit, name=topik,
 *                      c1=kategori, description=pembahasan, orderNo
 *
 * Data mulai KOSONG — diisi lewat UI (tidak ada audit/temuan dibuat-buat).
 */
@Controller
public class BlimsQmsAuditController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    private static final List<String> AUDIT_STATUS = Arrays.asList("Planned", "In Progress", "Completed", "Closed");
    static final List<String> FINDING_CLASS = Arrays.asList(
            "Ketidaksesuaian Major", "Ketidaksesuaian Minor", "Observasi", "Peluang Perbaikan (OFI)");
    private static final List<String> FINDING_STATUS =
            Arrays.asList("Open", "In Progress", "Memenuhi", "Tidak Memenuhi", "Closed");
    /** Kategori temuan pada formulir asesmen client - angka, bukan teks. */
    static final List<String> FINDING_KATEGORI = Arrays.asList("1", "2", "3");

    /** 5 dokumen wajib Internal Audit, sesuai PM/008 §4.2 &amp; §5 Lampiran. {slot, label, referensi FL} */
    static final String[][] SLOTS = {
            {"undangan",  "Surat Undangan",                                    "FL/ADK.05"},
            {"checklist", "Check List Internal Audit Mutu Laboratorium",       "FL/ADK.02"},
            {"temuan",    "Laporan Temuan Ketidaksesuaian",                    "FL/ADK.01"},
            {"tindakan",  "Daftar Status Tindakan Perbaikan dan Pencegahan",   "FL/ADK.03"},
            {"notulen",   "Notulen Rapat & Daftar Hadir",                      "FL/FIL.01"},
    };

    private final BlimsService svc;

    public BlimsQmsAuditController(BlimsService svc) {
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
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_AUDIT"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()).reversed());
        return l;
    }

    private List<BlimsMasterItem> findings(Long auditId) {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.children("QMS_FINDING", auditId));
        l.sort(Comparator.comparing(x -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return l;
    }

    private BlimsMasterItem currentVer(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_AUDITVER", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    /**
     * Status temuan yang berarti "tidak ada lagi yang perlu dikerjakan".
     *
     * <p>Alur F (23 Sep 2026) menambah kosakata {@code Memenuhi}/{@code Tidak
     * Memenuhi} mengikuti formulir asesmen client, sementara {@code Closed}
     * dipertahankan untuk temuan lama. Tanpa fungsi ini pemeriksaan tersebar
     * masih berbunyi {@code !"Closed".equals(c4)}, sehingga temuan yang sudah
     * dinyatakan MEMENUHI tetap terhitung terbuka - auditnya tidak bisa ditutup
     * dan KPI-nya menghitungnya sebagai pekerjaan tersisa.
     *
     * <p>{@code Tidak Memenuhi} sengaja TIDAK termasuk: itu vonis bahwa
     * tindakannya belum memadai, jadi memang masih terbuka.
     */
    static boolean temuanSelesai(String status) {
        String s = status == null ? "" : status.trim();
        return "Closed".equalsIgnoreCase(s) || "Memenuhi".equalsIgnoreCase(s);
    }

    private int openFindings(Long auditId) {
        int n = 0;
        for (BlimsMasterItem f : findings(auditId)) if (!temuanSelesai(nz(f.getC4()))) n++;
        return n;
    }

    /* ---------------- checklist dokumen wajib (QMS_AUDITFILE) ---------------- */

    private BlimsMasterItem currentFile(Long auditId, String slot) {
        BlimsMasterItem best = null;
        for (BlimsMasterItem f : this.svc.children("QMS_AUDITFILE", auditId)) {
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

    private int completeness(Long auditId) {
        return (int) Math.round(haveCount(auditId) * 100.0 / SLOTS.length);
    }

    private static String slotLabel(String slot) {
        for (String[] s : SLOTS) if (s[0].equalsIgnoreCase(slot)) return s[1];
        return slot;
    }

    /* ---------------- daftar audit ---------------- */
    @GetMapping({"/qms/p/internal-audit"})
    public String list(@RequestParam(required = false) String year,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String area,
                       Model model, Authentication auth) {
        shell(model, auth);
        LinkedHashSet<String> years = new LinkedHashSet<>(), areas = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        int totAudit = 0, totOpen = 0, totFindings = 0, totClosed = 0;

        for (BlimsMasterItem d : audits()) {
            if (!nz(d.getC1()).isEmpty()) years.add(nz(d.getC1()));
            if (!nz(d.getC3()).isEmpty()) areas.add(nz(d.getC3()));
            totAudit++;
            List<BlimsMasterItem> fs = findings(d.getId());
            totFindings += fs.size();
            for (BlimsMasterItem f : fs) {
                if (temuanSelesai(nz(f.getC4()))) totClosed++; else totOpen++;
            }

            if (year != null && !year.isEmpty() && !year.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;
            if (area != null && !area.isEmpty() && !area.equals(nz(d.getC3()))) continue;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("title", blank(d.getName()));
            m.put("year", blank(d.getC1()));
            m.put("date", blank(d.getC2()));
            m.put("area", blank(d.getC3()));
            m.put("auditor", blank(d.getC4()));
            m.put("status", blank(d.getStatus()));
            m.put("findings", fs.size());
            m.put("open", openFindings(d.getId()));
            m.put("have", haveCount(d.getId()));
            m.put("slotCount", SLOTS.length);
            m.put("complete", (int) Math.round(haveCount(d.getId()) * 100.0 / SLOTS.length));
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
        model.addAttribute("areas", areas);
        model.addAttribute("fYear", year == null ? "" : year);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("fArea", area == null ? "" : area);
        model.addAttribute("auditStatus", AUDIT_STATUS);
        model.addAttribute("nextYear", LocalDate.now().getYear());
        model.addAttribute("kTotal", totAudit);
        model.addAttribute("kFindings", totFindings);
        model.addAttribute("kOpen", totOpen);
        model.addAttribute("kClosed", totClosed);
        return "blims/qms-audit";
    }

    /* ---------------- detail audit ---------------- */
    @GetMapping({"/qms/audit/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_AUDIT".equals(d.getModule())) return "redirect:/qms/p/internal-audit";

        List<Map<String, Object>> fr = new ArrayList<>();
        int major = 0, minor = 0, obs = 0, ofi = 0, open = 0, closed = 0;
        for (BlimsMasterItem f : findings(id)) {
            String cls = nz(f.getC1());
            if (cls.startsWith("Ketidaksesuaian Major")) major++;
            else if (cls.startsWith("Ketidaksesuaian Minor")) minor++;
            else if (cls.startsWith("Observasi")) obs++;
            else if (cls.startsWith("Peluang")) ofi++;
            String st = nz(f.getC4()).isEmpty() ? "Open" : f.getC4();
            if (temuanSelesai(st)) closed++; else open++;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("code", nz(f.getCode()));
            m.put("desc", nz(f.getName()));
            m.put("cls", cls);
            m.put("clause", nz(f.getC2()));
            m.put("area", nz(f.getC3()));
            m.put("status", st);
            m.put("target", nz(f.getC5()));
            m.put("kategori", nz(f.getC6()));
            m.put("asesor", nz(f.getC7()));
            m.put("jenis", nz(f.getC8()));
            m.put("evidence", nz(f.getDescription()));
            /* Tindakan perbaikan TERBARU. Kolom PIC dan Tgl Perbaikan di tabel
               membacanya, jadi keduanya terisi dinamis begitu tindakan pertama ada. */
            BlimsMasterItem act = currentAction(f.getId());
            m.put("actId", act == null ? null : act.getId());
            m.put("actTgl", act == null ? "" : nz(act.getC1()));
            m.put("actPic", act == null ? "" : nz(act.getC2()));
            m.put("actSebab", act == null ? "" : nz(act.getC3()));
            m.put("actKoreksi", act == null ? "" : nz(act.getC4()));
            m.put("actKorektif", act == null ? "" : nz(act.getC5()));
            m.put("actFiles", fileRows(f.getId()));
            fr.add(m);
        }

        /* checklist 5 dokumen wajib */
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

        /* riwayat semua berkas checklist */
        List<BlimsMasterItem> cfiles = new ArrayList<>(this.svc.children("QMS_AUDITFILE", id));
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

        /* agenda internal audit (FL/ADK.04) */
        List<BlimsMasterItem> ag = new ArrayList<>(this.svc.children("QMS_AUDITAGENDA", id));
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
        model.addAttribute("findingKategori", FINDING_KATEGORI);
        model.addAttribute("auditStatus", AUDIT_STATUS);
        model.addAttribute("ver", currentVer(id));
        model.addAttribute("vers", this.svc.children("QMS_AUDITVER", id));
        model.addAttribute("logs", this.svc.children("QMS_AUDITLOG", id));
        model.addAttribute("checklist", checklist);
        model.addAttribute("complete", (int) Math.round(have * 100.0 / SLOTS.length));
        model.addAttribute("haveCount", have);
        model.addAttribute("slotCount", SLOTS.length);
        model.addAttribute("cfiles", cfileRows);
        model.addAttribute("agenda", agenda);
        return "blims/qms-audit-detail";
    }

    /* ---------------- buat audit ---------------- */
    @PostMapping({"/qms/audit/create"})
    public String create(@RequestParam String title,
                         @RequestParam(required = false) String code,
                         @RequestParam(required = false) String year,
                         @RequestParam(required = false) String date,
                         @RequestParam(required = false) String area,
                         @RequestParam(required = false) String auditor,
                         @RequestParam(required = false) String standard,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String notes,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin membuat audit."); return "redirect:/qms/p/internal-audit"; }
        if (nz(title).isEmpty()) { ra.addFlashAttribute("err", "Judul/lingkup audit wajib diisi."); return "redirect:/qms/p/internal-audit"; }
        int y;
        try { y = Integer.parseInt(nz(year)); } catch (Exception e) { y = LocalDate.now().getYear(); }
        int seq = 1;
        for (BlimsMasterItem a : this.svc.masters("QMS_AUDIT")) if (String.valueOf(y).equals(nz(a.getC1()))) seq++;
        String autoCode = nz(code).isEmpty() ? ("IA-" + y + "-" + String.format("%02d", seq)) : code.trim();

        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_AUDIT").code(autoCode).name(title.trim())
                .c1(String.valueOf(y)).c2(nz(date)).c3(nz(area)).c4(nz(auditor)).c5(nz(standard))
                .description(nz(notes))
                .status(nz(status).isEmpty() ? "Planned" : status)
                .orderNo(y * 100 + seq).build());
        log(d.getId(), "Create", p, "Audit dibuat: " + autoCode);
        ra.addFlashAttribute("msg", "Audit " + autoCode + " dibuat.");
        return "redirect:/qms/audit/" + d.getId();
    }

    /* ---------------- ubah identitas audit ----------------
       revisi22-24sep: sebelumnya hanya status yang dapat diubah, sehingga salah
       ketik pada judul atau No. Audit bersifat permanen. Endpoint ini HANYA
       menyentuh record audit yang sedang dibuka - temuan, agenda, berkas, dan
       riwayat tidak ikut tersentuh, dan status sengaja TIDAK termasuk supaya
       form ubah status yang sudah ada tetap satu-satunya jalur untuk itu. */
    @PostMapping({"/qms/audit/{id}/edit"})
    public String edit(@PathVariable Long id, @RequestParam String title,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String year,
                       @RequestParam(required = false) String date,
                       @RequestParam(required = false) String area,
                       @RequestParam(required = false) String auditor,
                       @RequestParam(required = false) String standard,
                       @RequestParam(required = false) String notes,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/audit/" + id;
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah audit.");
            return back;
        }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_AUDIT".equals(d.getModule())) {
            return "redirect:/qms/p/internal-audit";
        }
        if (nz(title).isEmpty()) {
            ra.addFlashAttribute("err", "Judul/lingkup audit wajib diisi.");
            return back;
        }
        int y;
        try {
            y = Integer.parseInt(nz(year));
            if (y < 2000 || y > 2100) { throw new NumberFormatException(); }
        } catch (Exception e) {
            ra.addFlashAttribute("err", "Tahun tidak valid - isi angka antara 2000 dan 2100.");
            return back;
        }
        /* No. Audit dikosongkan berarti dipertahankan, bukan dihapus */
        String kode = nz(code).isEmpty() ? nz(d.getCode()) : nz(code);
        for (BlimsMasterItem a : this.svc.masters("QMS_AUDIT")) {
            if (!id.equals(a.getId()) && kode.equalsIgnoreCase(nz(a.getCode()))) {
                ra.addFlashAttribute("err", "No. Audit \"" + kode + "\" sudah dipakai audit lain.");
                return back;
            }
        }
        d.setName(nz(title));
        d.setCode(kode);
        d.setC1(String.valueOf(y));
        d.setC2(nz(date));
        d.setC3(nz(area));
        d.setC4(nz(auditor));
        d.setC5(nz(standard));
        d.setDescription(nz(notes));
        /* orderNo = tahun*100 + urut. Bila tahunnya diubah, bagian tahunnya ikut
           diperbarui supaya urutan daftar tetap benar; nomor urutnya dipertahankan. */
        int urut = d.getOrderNo() == null ? 1 : Math.max(1, d.getOrderNo().intValue() % 100);
        d.setOrderNo(Integer.valueOf(y * 100 + urut));
        this.svc.save(d);
        log(id, "Edit", p, "Identitas audit diubah.");
        ra.addFlashAttribute("msg", "Identitas audit diperbarui.");
        return back;
    }

    /* ---------------- ubah status audit ---------------- */
    @PostMapping({"/qms/audit/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/audit/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/qms/p/internal-audit";
        /* audit tidak boleh ditutup bila masih ada temuan terbuka */
        if ("Closed".equalsIgnoreCase(status) && openFindings(id) > 0) {
            ra.addFlashAttribute("err", "Audit belum dapat ditutup — masih ada " + openFindings(id)
                    + " temuan berstatus terbuka. Tutup seluruh temuan terlebih dahulu.");
            return "redirect:/qms/audit/" + id;
        }
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", p, "Status: " + old + " -> " + status);
        ra.addFlashAttribute("msg", "Status audit diubah menjadi " + status + ".");
        return "redirect:/qms/audit/" + id;
    }

    /* ---------------- tambah/ubah temuan ---------------- */
    @PostMapping({"/qms/audit/{id}/finding"})
    public String saveFinding(@PathVariable Long id,
                              @RequestParam(required = false) Long findingId,
                              @RequestParam String desc,
                              @RequestParam(required = false) String code,
                              @RequestParam(required = false) String cls,
                              @RequestParam(required = false) String clause,
                              @RequestParam(required = false) String area,
                              @RequestParam(required = false) String status,
                              @RequestParam(required = false) String target,
                              @RequestParam(required = false) String evidence,
                              @RequestParam(required = false) String kategori,
                              @RequestParam(required = false) String asesor,
                              @RequestParam(required = false) String jenis,
                              Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/audit/" + id; }
        if (nz(desc).isEmpty()) { ra.addFlashAttribute("err", "Uraian temuan wajib diisi."); return "redirect:/qms/audit/" + id; }
        BlimsMasterItem it;
        boolean isNew = findingId == null;
        if (!isNew) { it = this.svc.master(findingId); if (it == null) return "redirect:/qms/audit/" + id; }
        else {
            int n = this.svc.children("QMS_FINDING", id).size();
            String autoCode = nz(code).isEmpty() ? ("F-" + String.format("%02d", n + 1)) : code.trim();
            it = BlimsMasterItem.builder().module("QMS_FINDING").parentId(id).code(autoCode).orderNo(n + 1).build();
        }
        if (!isNew && !nz(code).isEmpty()) it.setCode(code.trim());
        it.setName(nz(desc));
        it.setC1(nz(cls).isEmpty() ? "Observasi" : cls);
        it.setC2(nz(clause)); it.setC3(nz(area));
        it.setC4(nz(status).isEmpty() ? "Open" : status);
        it.setC5(nz(target));
        /* c6 bekas Ref. CAPA (fitur dicabut 23 Sep 2026), kini kategori temuan.
           c9 TIDAK dipakai: kolom itu penanda seeder UJI-MASIF. */
        it.setC6(nz(kategori));
        it.setC7(nz(asesor));
        it.setC8(nz(jenis));
        it.setDescription(nz(evidence));
        this.svc.save(it);
        log(id, isNew ? "Finding+" : "Finding~", p, (isNew ? "Temuan ditambah: " : "Temuan diperbarui: ") + nz(it.getCode()));
        ra.addFlashAttribute("msg", isNew ? "Temuan ditambahkan." : "Temuan diperbarui.");
        return "redirect:/qms/audit/" + id;
    }

    @PostMapping({"/qms/audit/{id}/finding/{findingId}/delete"})
    public String deleteFinding(@PathVariable Long id, @PathVariable Long findingId,
                                Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/audit/" + id; }
        this.svc.deleteMaster(findingId);
        log(id, "Finding-", p, "Temuan dihapus (id " + findingId + ")");
        ra.addFlashAttribute("msg", "Temuan dihapus.");
        return "redirect:/qms/audit/" + id;
    }

    /* ---------------- tindakan perbaikan atas temuan ---------------- */

    /** Tindakan perbaikan terbaru sebuah temuan, atau null bila belum ada. */
    private BlimsMasterItem currentAction(Long findingId) {
        BlimsMasterItem fallback = null;
        for (BlimsMasterItem a : this.svc.children("QMS_FINDACTION", findingId)) {
            if ("Y".equalsIgnoreCase(nz(a.getC6()))) {
                return a;
            }
            fallback = a;
        }
        return fallback;
    }

    /** Berkas bukti sebuah temuan, terbaru di atas. */
    private List<Map<String, Object>> fileRows(Long findingId) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.children("QMS_FINDFILE", findingId)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", f.getId());
            m.put("name", nz(f.getName()));
            m.put("by", nz(f.getC3()));
            m.put("at", nz(f.getC4()));
            out.add(m);
        }
        out.sort(Comparator.comparing((Map<String, Object> x) -> String.valueOf(x.get("at"))).reversed());
        return out;
    }

    /**
     * Menyimpan satu revisi tindakan perbaikan (analisa penyebab, koreksi,
     * tindakan korektif) beserta berkas buktinya.
     *
     * <p>Setiap penyimpanan membuat baris BARU dan menandai yang lama
     * {@code Superseded} - bukan menimpa. Riwayat tindakan itu justru yang
     * diperiksa asesor pada audit berikutnya; menimpanya menghapus bukti bahwa
     * tindakan pertama pernah dicoba dan ternyata belum menyelesaikan masalah.
     *
     * <p>c3/c4/c5 menampung teks panjang (sampai 1000 karakter) - lihat
     * {@link BlimsSkemaMigrasi} dan sql/migration_20260923_qms_findaction.sql.
     */
    @PostMapping({"/qms/audit/{id}/finding/{findingId}/action"})
    public String saveAction(@PathVariable Long id, @PathVariable Long findingId,
                             @RequestParam(required = false) String tgl,
                             @RequestParam(required = false) String pic,
                             @RequestParam(required = false) String sebab,
                             @RequestParam(required = false) String koreksi,
                             @RequestParam(required = false) String korektif,
                             @RequestParam(value = "bukti", required = false) MultipartFile bukti,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/audit/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        BlimsMasterItem f = this.svc.master(findingId);
        if (f == null || !"QMS_FINDING".equals(f.getModule())) { return back; }
        if (nz(sebab).isEmpty() && nz(koreksi).isEmpty() && nz(korektif).isEmpty()) {
            ra.addFlashAttribute("err", "Isi minimal salah satu dari analisa penyebab, koreksi, atau tindakan korektif.");
            return back;
        }
        for (BlimsMasterItem a : this.svc.children("QMS_FINDACTION", findingId)) {
            if ("Y".equalsIgnoreCase(nz(a.getC6()))) { a.setC6("N"); a.setStatus("Superseded"); this.svc.save(a); }
        }
        int n = this.svc.children("QMS_FINDACTION", findingId).size();
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_FINDACTION").parentId(findingId)
                .name("Tindakan perbaikan " + (n + 1))
                .c1(nz(tgl).isEmpty() ? LocalDate.now().toString() : nz(tgl))
                .c2(nz(pic))
                .c3(nz(sebab)).c4(nz(koreksi)).c5(nz(korektif))
                .c6("Y").orderNo(n + 1).status("Active").build());

        if (bukti != null && !bukti.isEmpty()) {
            String err = simpanBukti(findingId, bukti, p);
            if (err != null) { ra.addFlashAttribute("err", err); return back; }
        }
        log(id, "Action", p, "Tindakan perbaikan disimpan untuk temuan " + nz(f.getCode()));
        ra.addFlashAttribute("msg", "Tindakan perbaikan tersimpan.");
        return back;
    }

    @PostMapping({"/qms/audit/{id}/finding/{findingId}/bukti/{fileId}/delete"})
    public String deleteBukti(@PathVariable Long id, @PathVariable Long findingId,
                              @PathVariable Long fileId, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/audit/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        BlimsMasterItem f = this.svc.master(fileId);
        if (f != null && "QMS_FINDFILE".equals(f.getModule())) {
            this.svc.deleteMaster(fileId);
            ra.addFlashAttribute("msg", "Berkas bukti dihapus.");
        }
        return back;
    }

    /** Menyimpan berkas bukti; mengembalikan pesan galat, atau null bila berhasil. */
    private String simpanBukti(Long findingId, MultipartFile file, Principal p) {
        if (file.getSize() > MAX_BYTES) {
            return "Ukuran berkas bukti melebihi 25 MB.";
        }
        String orig = file.getOriginalFilename();
        String fn = orig == null ? "" : orig.toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")
                || fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".png"))) {
            return "Tipe berkas bukti tidak didukung. Gunakan PDF, DOCX, XLSX, atau gambar.";
        }
        try {
            Files.createDirectories(Paths.get(DIR));
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            String stored = "bukti-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_FINDFILE").parentId(findingId)
                    .name(orig).c1(stored)
                    .c3(p != null ? p.getName() : "system")
                    .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                    .status("Active").build());
            return null;
        } catch (IOException e) {
            return "Gagal menyimpan berkas bukti: " + e.getMessage();
        }
    }

    /* ---------------- unggah laporan audit keseluruhan (versi) ---------------- */
    @PostMapping({"/qms/audit/{id}/file"})
    public String uploadFile(@PathVariable Long id,
                             @RequestParam(required = false) String notes,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/audit/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/qms/audit/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/audit/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/qms/audit/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "audit-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/qms/audit/" + id;
        }
        for (BlimsMasterItem v : this.svc.children("QMS_AUDITVER", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_AUDITVER").parentId(id)
                .name(file.getOriginalFilename()).c1(stored)
                .c2(LocalDate.now().toString())
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").description(nz(notes)).status("Active").build());
        log(id, "Report", p, "Laporan audit diunggah");
        ra.addFlashAttribute("msg", "Laporan audit diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/qms/audit/" + id;
    }

    /* ---------------- unggah berkas checklist ke salah satu slot (PM/008) ---------------- */
    @PostMapping({"/qms/audit/{id}/checklist-file"})
    public String uploadChecklistFile(@PathVariable Long id, @RequestParam String slot,
                                      @RequestParam("file") MultipartFile file,
                                      Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah berkas."); return "redirect:/qms/audit/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_AUDIT".equals(d.getModule())) return "redirect:/qms/p/internal-audit";
        String fl = null;
        for (String[] s : SLOTS) if (s[0].equals(slot)) fl = s[2];
        if (fl == null) { ra.addFlashAttribute("err", "Slot dokumen tidak dikenal."); return "redirect:/qms/audit/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/qms/audit/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/audit/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")
                || fn.endsWith(".pptx") || fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".png"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, XLSX, PPTX, atau gambar.");
            return "redirect:/qms/audit/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "auditchk-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/qms/audit/" + id;
        }
        /* versi lama di slot yang sama tidak dihapus — hanya ditandai bukan aktif */
        for (BlimsMasterItem f : this.svc.children("QMS_AUDITFILE", id)) {
            if (slot.equalsIgnoreCase(nz(f.getCode())) && "Y".equalsIgnoreCase(nz(f.getC6()))) {
                f.setC6("N"); f.setStatus("Superseded"); this.svc.save(f);
            }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_AUDITFILE").parentId(id).code(slot)
                .name(file.getOriginalFilename()).c1(stored).c2(nz(fl))
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active")
                .build());
        log(id, "Checklist", p, "Dokumen checklist \"" + slotLabel(slot) + "\" diunggah");
        ra.addFlashAttribute("msg", "Dokumen \"" + slotLabel(slot) + "\" diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/qms/audit/" + id;
    }

    /* ---------------- agenda internal audit (FL/ADK.04) ---------------- */
    @PostMapping({"/qms/audit/{id}/agenda"})
    public String saveAgenda(@PathVariable Long id,
                             @RequestParam(required = false) Long itemId,
                             @RequestParam String topic,
                             @RequestParam(required = false) String cat,
                             @RequestParam(required = false) String notes,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/audit/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_AUDIT".equals(d.getModule())) return "redirect:/qms/p/internal-audit";
        if (nz(topic).isEmpty()) { ra.addFlashAttribute("err", "Topik agenda wajib diisi."); return "redirect:/qms/audit/" + id; }
        BlimsMasterItem it;
        if (itemId != null) { it = this.svc.master(itemId); if (it == null) return "redirect:/qms/audit/" + id; }
        else {
            int n = this.svc.children("QMS_AUDITAGENDA", id).size();
            it = BlimsMasterItem.builder().module("QMS_AUDITAGENDA").parentId(id).orderNo(n + 1).build();
        }
        it.setName(nz(topic)); it.setC1(nz(cat)); it.setDescription(nz(notes));
        this.svc.save(it);
        ra.addFlashAttribute("msg", itemId != null ? "Agenda diperbarui." : "Agenda ditambahkan.");
        return "redirect:/qms/audit/" + id;
    }

    @PostMapping({"/qms/audit/{id}/agenda/{itemId}/delete"})
    public String deleteAgenda(@PathVariable Long id, @PathVariable Long itemId,
                               Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/audit/" + id; }
        this.svc.deleteMaster(itemId);
        ra.addFlashAttribute("msg", "Agenda dihapus.");
        return "redirect:/qms/audit/" + id;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_AUDITLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
