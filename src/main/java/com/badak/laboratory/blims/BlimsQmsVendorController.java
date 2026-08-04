package com.badak.laboratory.blims;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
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
 * Vendor Evaluation — evaluasi pemasok/penyedia (reagen, alat, kalibrasi, jasa, subkontrak).
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_VENDOR     : code=Kode Vendor, name=Nama Vendor, c1=Kategori, c2=Produk/Jasa,
 *                    c3=Kontak, c4=Hasil Kualifikasi terakhir, c5=Periode evaluasi terakhir,
 *                    c6=Skor terakhir, description=catatan, status (Aktif/Nonaktif), orderNo
 *   QMS_VENDOREVAL : parentId=vendor, c1=Periode, c2=Skor(0-100), c3=Hasil,
 *                    code=Evaluator, name=Ringkasan, description=kriteria/catatan, orderNo
 *   QMS_VENDORLOG  : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Menambahkan evaluasi otomatis memutakhirkan skor & hasil terakhir vendor.
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsVendorController {

    static final List<String> KATEGORI = Arrays.asList(
            "Reagen / Bahan", "Peralatan", "Kalibrasi", "Jasa", "Subkontrak Lab", "Lainnya");
    static final List<String> HASIL = Arrays.asList("Approved", "Conditional", "Rejected");
    private static final List<String> STATUS = Arrays.asList("Aktif", "Nonaktif");

    private final BlimsService svc;

    public BlimsQmsVendorController(BlimsService svc) {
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
        model.addAttribute("activeCat", "external-lab");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> vendors() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_VENDOR"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));
        return l;
    }

    private List<BlimsMasterItem> evals(Long vendorId) {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.children("QMS_VENDOREVAL", vendorId));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()).reversed());
        return l;
    }

    /* ---------------- daftar ---------------- */
    @GetMapping({"/blims/qms/p/vendor-evaluation"})
    public String list(@RequestParam(required = false) String kategori,
                       @RequestParam(required = false) String hasil,
                       Model model, Authentication auth) {
        shell(model, auth);
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, approved = 0, conditional = 0, rejected = 0;

        for (BlimsMasterItem d : vendors()) {
            total++;
            String h = nz(d.getC4());
            if (h.equalsIgnoreCase("Approved")) approved++;
            else if (h.equalsIgnoreCase("Conditional")) conditional++;
            else if (h.equalsIgnoreCase("Rejected")) rejected++;

            if (kategori != null && !kategori.isEmpty() && !kategori.equals(nz(d.getC1()))) continue;
            if (hasil != null && !hasil.isEmpty() && !hasil.equalsIgnoreCase(h)) continue;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("name", blank(d.getName()));
            m.put("kategori", blank(d.getC1()));
            m.put("produk", blank(d.getC2()));
            m.put("hasil", nz(d.getC4()).isEmpty() ? "-" : d.getC4());
            m.put("period", blank(d.getC5()));
            m.put("score", nz(d.getC6()));
            m.put("status", blank(d.getStatus()));
            m.put("evals", evals(d.getId()).size());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("kategoriList", KATEGORI);
        model.addAttribute("hasilList", HASIL);
        model.addAttribute("statuses", STATUS);
        model.addAttribute("fKategori", kategori == null ? "" : kategori);
        model.addAttribute("fHasil", hasil == null ? "" : hasil);
        model.addAttribute("kTotal", total);
        model.addAttribute("kApproved", approved);
        model.addAttribute("kConditional", conditional);
        model.addAttribute("kRejected", rejected);
        return "blims/qms-vendor";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/blims/qms/vendor/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_VENDOR".equals(d.getModule())) return "redirect:/blims/qms/p/vendor-evaluation";

        List<Map<String, Object>> er = new ArrayList<>();
        for (BlimsMasterItem e : evals(id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", e.getId());
            m.put("period", nz(e.getC1()));
            m.put("score", nz(e.getC2()));
            m.put("hasil", nz(e.getC3()));
            m.put("evaluator", nz(e.getCode()));
            m.put("summary", nz(e.getName()));
            m.put("notes", nz(e.getDescription()));
            er.add(m);
        }

        model.addAttribute("d", d);
        model.addAttribute("evals", er);
        model.addAttribute("kategoriList", KATEGORI);
        model.addAttribute("hasilList", HASIL);
        model.addAttribute("statuses", STATUS);
        model.addAttribute("logs", this.svc.children("QMS_VENDORLOG", id));
        return "blims/qms-vendor-detail";
    }

    /* ---------------- buat / ubah vendor ---------------- */
    @PostMapping({"/blims/qms/vendor/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String name,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String kategori,
                       @RequestParam(required = false) String produk,
                       @RequestParam(required = false) String kontak,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String notes,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/vendor-evaluation"; }
        if (nz(name).isEmpty()) { ra.addFlashAttribute("err", "Nama vendor wajib diisi."); return "redirect:/blims/qms/p/vendor-evaluation"; }
        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_VENDOR".equals(d.getModule())) return "redirect:/blims/qms/p/vendor-evaluation";
        } else {
            int seq = this.svc.masters("QMS_VENDOR").size() + 1;
            String autoCode = nz(code).isEmpty() ? ("V-" + String.format("%03d", seq)) : code.trim();
            d = BlimsMasterItem.builder().module("QMS_VENDOR").code(autoCode).orderNo(seq).status("Aktif").build();
        }
        if (!isNew && !nz(code).isEmpty()) d.setCode(code.trim());
        d.setName(nz(name));
        d.setC1(nz(kategori)); d.setC2(nz(produk)); d.setC3(nz(kontak));
        d.setDescription(nz(notes));
        if (isNew) d.setStatus(nz(status).isEmpty() ? "Aktif" : status);
        else if (!nz(status).isEmpty()) d.setStatus(status);
        d = this.svc.save(d);
        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "Vendor dibuat: " + d.getName() : "Data vendor diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Vendor " + d.getName() + " ditambahkan." : "Vendor diperbarui.");
        return "redirect:/blims/qms/vendor/" + d.getId();
    }

    /* ---------------- tambah evaluasi (memutakhirkan skor terakhir) ---------------- */
    @PostMapping({"/blims/qms/vendor/{id}/eval"})
    public String addEval(@PathVariable Long id,
                          @RequestParam(required = false) Long evalId,
                          @RequestParam String period,
                          @RequestParam(required = false) String score,
                          @RequestParam(required = false) String hasil,
                          @RequestParam(required = false) String evaluator,
                          @RequestParam(required = false) String summary,
                          @RequestParam(required = false) String notes,
                          Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/vendor/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/blims/qms/p/vendor-evaluation";
        if (nz(period).isEmpty()) { ra.addFlashAttribute("err", "Periode evaluasi wajib diisi."); return "redirect:/blims/qms/vendor/" + id; }

        BlimsMasterItem it;
        if (evalId != null) { it = this.svc.master(evalId); if (it == null) return "redirect:/blims/qms/vendor/" + id; }
        else {
            int n = this.svc.children("QMS_VENDOREVAL", id).size();
            it = BlimsMasterItem.builder().module("QMS_VENDOREVAL").parentId(id).orderNo(n + 1).build();
        }
        it.setC1(nz(period)); it.setC2(nz(score)); it.setC3(nz(hasil));
        it.setCode(nz(evaluator)); it.setName(nz(summary)); it.setDescription(nz(notes));
        this.svc.save(it);

        /* mutakhirkan ringkasan terakhir di vendor bila evaluasi terbaru (orderNo tertinggi) */
        BlimsMasterItem latest = null;
        for (BlimsMasterItem e : this.svc.children("QMS_VENDOREVAL", id)) {
            if (latest == null || (nz1(e.getOrderNo()) >= nz1(latest.getOrderNo()))) latest = e;
        }
        if (latest != null) {
            d.setC4(nz(latest.getC3())); d.setC5(nz(latest.getC1())); d.setC6(nz(latest.getC2()));
            this.svc.save(d);
        }
        log(id, "Eval", p, "Evaluasi " + nz(period) + " ditambahkan/diperbarui");
        ra.addFlashAttribute("msg", evalId != null ? "Evaluasi diperbarui." : "Evaluasi ditambahkan.");
        return "redirect:/blims/qms/vendor/" + id;
    }

    @PostMapping({"/blims/qms/vendor/{id}/eval/{evalId}/delete"})
    public String deleteEval(@PathVariable Long id, @PathVariable Long evalId,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/vendor/" + id; }
        this.svc.deleteMaster(evalId);
        ra.addFlashAttribute("msg", "Evaluasi dihapus.");
        return "redirect:/blims/qms/vendor/" + id;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_VENDORLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static int nz1(Integer i) { return i == null ? 0 : i; }
    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
