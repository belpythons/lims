package com.badak.laboratory.blims;

import java.security.Principal;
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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;

/**
 * Competency Matrix — matriks kompetensi personil laboratorium (Personnel & Competency).
 *
 * Personel TIDAK diduplikasi: baris matriks dibaca dari MPS_PERSON milik
 * Manpower & Schedule. Kompetensi (kolom) dan penilaian (sel) milik QMS.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_COMPETENCY : code=Kode, name=Nama Kompetensi, c1=Kategori, c2=Deskripsi,
 *                    orderNo, status (Aktif/Nonaktif)
 *   QMS_COMPASSESS : c1=employeeNo, c2=nama, c3=id kompetensi, c4=Level,
 *                    c5=tgl penilaian, c6=tgl review, code=asesor,
 *                    description=catatan, orderNo
 *   QMS_COMPLOG    : name=aksi, c1=oleh, c2=waktu, description=keterangan
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsCompetencyController {

    static final List<String> KATEGORI = Arrays.asList(
            "Metode Uji", "Peralatan", "Sistem Mutu", "K3 / Keselamatan", "Umum");
    /** 5 tingkat kompetensi laboratorium (urut naik). label, kode singkat, kelas warna, nilai. */
    static final String[][] LEVELS = {
            {"Belum Kompeten",     "BK", "cm-l0", "0"},
            {"Dalam Pelatihan",    "DP", "cm-l1", "1"},
            {"Kompeten (Diawasi)", "KD", "cm-l2", "2"},
            {"Mandiri",            "M",  "cm-l3", "3"},
            {"Dapat Melatih",      "DM", "cm-l4", "4"}
    };
    private static final List<String> STATUS = Arrays.asList("Aktif", "Nonaktif");

    private final BlimsService svc;

    public BlimsQmsCompetencyController(BlimsService svc) {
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
        model.addAttribute("activeCat", "personnel");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("levels", LEVELS);
        model.addAttribute("kategoriList", KATEGORI);
        model.addAttribute("statuses", STATUS);
    }

    private List<BlimsMasterItem> people() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("MPS_PERSON"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));
        return l;
    }

    private List<BlimsMasterItem> competencies() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_COMPETENCY"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return l;
    }

    private String[] level(String label) {
        for (String[] lv : LEVELS) if (lv[0].equalsIgnoreCase(nz(label))) return lv;
        return null;
    }

    /* ---------------- matriks ---------------- */
    @GetMapping({"/blims/qms/p/competency-matrix"})
    public String matrix(@RequestParam(required = false) String kategori,
                         Model model, Authentication auth) {
        shell(model, auth);

        List<BlimsMasterItem> comps = new ArrayList<>();
        for (BlimsMasterItem c : competencies()) {
            if (!"Nonaktif".equalsIgnoreCase(nz(c.getStatus()))) comps.add(c);
        }
        List<BlimsMasterItem> compsView = new ArrayList<>();
        for (BlimsMasterItem c : comps) {
            if (kategori != null && !kategori.isEmpty() && !kategori.equals(nz(c.getC1()))) continue;
            compsView.add(c);
        }

        // index penilaian: employeeNo|competencyId -> assessment
        Map<String, BlimsMasterItem> idx = new LinkedHashMap<>();
        int totalAssess = 0, mandiri = 0;
        for (BlimsMasterItem a : this.svc.masters("QMS_COMPASSESS")) {
            idx.put(nz(a.getC1()) + "|" + nz(a.getC3()), a);
            totalAssess++;
            String[] lv = level(a.getC4());
            if (lv != null && Integer.parseInt(lv[3]) >= 3) mandiri++;
        }

        List<BlimsMasterItem> persons = people();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem person : persons) {
            String emp = nz(person.getCode());
            List<Map<String, Object>> cells = new ArrayList<>();
            for (BlimsMasterItem c : compsView) {
                BlimsMasterItem a = idx.get(emp + "|" + c.getId());
                Map<String, Object> cell = new LinkedHashMap<>();
                cell.put("compId", c.getId());
                cell.put("compName", nz(c.getName()));
                cell.put("emp", emp);
                cell.put("empName", nz(person.getName()));
                if (a != null) {
                    String[] lv = level(a.getC4());
                    cell.put("assessId", a.getId());
                    cell.put("level", nz(a.getC4()));
                    cell.put("short", lv != null ? lv[1] : "?");
                    cell.put("cls", lv != null ? lv[2] : "cm-l0");
                    cell.put("date", nz(a.getC5()));
                    cell.put("review", nz(a.getC6()));
                    cell.put("assessor", nz(a.getCode()));
                    cell.put("notes", nz(a.getDescription()));
                } else {
                    cell.put("assessId", null);
                    cell.put("level", "");
                    cell.put("short", "");
                    cell.put("cls", "cm-none");
                    cell.put("date", ""); cell.put("review", "");
                    cell.put("assessor", ""); cell.put("notes", "");
                }
                cells.add(cell);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("emp", emp);
            row.put("name", nz(person.getName()));
            row.put("posisi", nz(person.getC1()));
            row.put("cells", cells);
            rows.add(row);
        }

        model.addAttribute("comps", compsView);
        model.addAttribute("allComps", competencies());
        model.addAttribute("rows", rows);
        model.addAttribute("persons", persons);
        model.addAttribute("fKategori", kategori == null ? "" : kategori);
        model.addAttribute("kPersons", persons.size());
        model.addAttribute("kComps", comps.size());
        model.addAttribute("kAssess", totalAssess);
        model.addAttribute("kMandiri", mandiri);
        return "blims/qms-competency";
    }

    /* ---------------- kelola kompetensi (kolom) ---------------- */
    @PostMapping({"/blims/qms/competency/save"})
    public String saveComp(@RequestParam(required = false) Long id,
                           @RequestParam String name,
                           @RequestParam(required = false) String code,
                           @RequestParam(required = false) String kategori,
                           @RequestParam(required = false) String deskripsi,
                           @RequestParam(required = false) String status,
                           Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/competency-matrix"; }
        if (nz(name).isEmpty()) { ra.addFlashAttribute("err", "Nama kompetensi wajib diisi."); return "redirect:/blims/qms/p/competency-matrix"; }
        BlimsMasterItem c;
        boolean isNew = id == null;
        if (!isNew) {
            c = this.svc.master(id);
            if (c == null || !"QMS_COMPETENCY".equals(c.getModule())) return "redirect:/blims/qms/p/competency-matrix";
        } else {
            int seq = this.svc.masters("QMS_COMPETENCY").size() + 1;
            String autoCode = nz(code).isEmpty() ? ("K-" + String.format("%02d", seq)) : code.trim();
            c = BlimsMasterItem.builder().module("QMS_COMPETENCY").code(autoCode).orderNo(seq).status("Aktif").build();
        }
        if (!isNew && !nz(code).isEmpty()) c.setCode(code.trim());
        c.setName(nz(name));
        c.setC1(nz(kategori)); c.setC2(nz(deskripsi));
        if (isNew) c.setStatus(nz(status).isEmpty() ? "Aktif" : status);
        else if (!nz(status).isEmpty()) c.setStatus(status);
        c = this.svc.save(c);
        log("Competency", p, (isNew ? "Kompetensi dibuat: " : "Kompetensi diperbarui: ") + c.getName());
        ra.addFlashAttribute("msg", isNew ? "Kompetensi ditambahkan." : "Kompetensi diperbarui.");
        return "redirect:/blims/qms/p/competency-matrix";
    }

    @PostMapping({"/blims/qms/competency/{id}/delete"})
    public String deleteComp(@PathVariable Long id, Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/competency-matrix"; }
        BlimsMasterItem c = this.svc.master(id);
        if (c == null || !"QMS_COMPETENCY".equals(c.getModule())) return "redirect:/blims/qms/p/competency-matrix";
        // hapus penilaian terkait agar tidak menggantung
        int removed = 0;
        for (BlimsMasterItem a : new ArrayList<>(this.svc.masters("QMS_COMPASSESS"))) {
            if (String.valueOf(id).equals(nz(a.getC3()))) { this.svc.deleteMaster(a.getId()); removed++; }
        }
        String nm = c.getName();
        this.svc.deleteMaster(id);
        log("Competency", p, "Kompetensi dihapus: " + nm + (removed > 0 ? " (" + removed + " penilaian ikut dihapus)" : ""));
        ra.addFlashAttribute("msg", "Kompetensi dihapus.");
        return "redirect:/blims/qms/p/competency-matrix";
    }

    /* ---------------- catat / ubah penilaian (sel) ---------------- */
    @PostMapping({"/blims/qms/competency/assess"})
    public String assess(@RequestParam(required = false) Long assessId,
                         @RequestParam String emp,
                         @RequestParam Long compId,
                         @RequestParam String level,
                         @RequestParam(required = false) String assessDate,
                         @RequestParam(required = false) String reviewDate,
                         @RequestParam(required = false) String assessor,
                         @RequestParam(required = false) String notes,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/competency-matrix"; }
        if (nz(emp).isEmpty()) { ra.addFlashAttribute("err", "Personil wajib dipilih."); return "redirect:/blims/qms/p/competency-matrix"; }
        if (level(level) == null) { ra.addFlashAttribute("err", "Tingkat kompetensi tidak valid."); return "redirect:/blims/qms/p/competency-matrix"; }
        BlimsMasterItem comp = this.svc.master(compId);
        if (comp == null || !"QMS_COMPETENCY".equals(comp.getModule())) { ra.addFlashAttribute("err", "Kompetensi tidak ditemukan."); return "redirect:/blims/qms/p/competency-matrix"; }

        // nama personil dari MPS_PERSON
        String empName = emp;
        for (BlimsMasterItem person : people()) if (emp.equals(nz(person.getCode()))) { empName = nz(person.getName()); break; }

        BlimsMasterItem a = null;
        if (assessId != null) { a = this.svc.master(assessId); }
        if (a == null) {
            // cegah duplikat sel: cari penilaian existing utk emp+comp
            for (BlimsMasterItem x : this.svc.masters("QMS_COMPASSESS")) {
                if (emp.equals(nz(x.getC1())) && String.valueOf(compId).equals(nz(x.getC3()))) { a = x; break; }
            }
        }
        if (a == null) {
            int n = this.svc.masters("QMS_COMPASSESS").size() + 1;
            a = BlimsMasterItem.builder().module("QMS_COMPASSESS").orderNo(n).status("Recorded").build();
        }
        a.setC1(emp); a.setC2(empName); a.setC3(String.valueOf(compId));
        a.setC4(nz(level)); a.setC5(nz(assessDate)); a.setC6(nz(reviewDate));
        a.setCode(nz(assessor)); a.setDescription(nz(notes));
        this.svc.save(a);
        log("Assessment", p, "Penilaian: " + empName + " — " + comp.getName() + " → " + level);
        ra.addFlashAttribute("msg", "Penilaian kompetensi tersimpan: " + empName + " — " + comp.getName() + ".");
        return "redirect:/blims/qms/p/competency-matrix";
    }

    @PostMapping({"/blims/qms/competency/assess/{id}/delete"})
    public String deleteAssess(@PathVariable Long id, Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/competency-matrix"; }
        this.svc.deleteMaster(id);
        log("Assessment", p, "Penilaian dihapus");
        ra.addFlashAttribute("msg", "Penilaian dihapus.");
        return "redirect:/blims/qms/p/competency-matrix";
    }

    private void log(String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_COMPLOG").name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
