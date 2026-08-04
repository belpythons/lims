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
 * Laboratorium Subkontrak — daftar laboratorium eksternal untuk subkontrak pengujian.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_SUBLAB     : code=Kode Lab, name=Nama Lab, c1=No. Akreditasi, c2=Ruang Lingkup,
 *                    c3=Status Akreditasi, c4=Masa Berlaku Akreditasi, c5=Kontak,
 *                    c6=(cadangan), description=catatan, status (Aktif/Nonaktif/Suspended), orderNo
 *   QMS_SUBLABEVAL : parentId=lab, c1=Periode, c2=Skor, c3=Hasil (Layak/Bersyarat/Tidak Layak),
 *                    code=Evaluator, name=Ringkasan, description=catatan, orderNo
 *   QMS_SUBLABCERT : parentId=lab, code=rev, name=file asli, c1=file tersimpan, c2=tgl,
 *                    c4=oleh, c5=waktu, c6=Y/N aktif, status  (sertifikat akreditasi)
 *   QMS_SUBLABLOG  : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsSubLabController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final List<String> AKREDITASI = Arrays.asList("Terakreditasi", "Belum Terakreditasi", "Kadaluarsa");
    static final List<String> HASIL = Arrays.asList("Layak", "Bersyarat", "Tidak Layak");
    private static final List<String> STATUS = Arrays.asList("Aktif", "Nonaktif", "Suspended");

    private final BlimsService svc;

    public BlimsQmsSubLabController(BlimsService svc) {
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

    private List<BlimsMasterItem> labs() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_SUBLAB"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));
        return l;
    }

    private List<BlimsMasterItem> evals(Long labId) {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.children("QMS_SUBLABEVAL", labId));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()).reversed());
        return l;
    }

    private BlimsMasterItem currentCert(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_SUBLABCERT", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    /* ---------------- daftar ---------------- */
    @GetMapping({"/blims/qms/p/subkontrak"})
    public String list(@RequestParam(required = false) String akreditasi,
                       @RequestParam(required = false) String status,
                       Model model, Authentication auth) {
        shell(model, auth);
        List<Map<String, Object>> rows = new ArrayList<>();
        int total = 0, accredited = 0, active = 0;

        for (BlimsMasterItem d : labs()) {
            total++;
            if ("Terakreditasi".equalsIgnoreCase(nz(d.getC3()))) accredited++;
            if ("Aktif".equalsIgnoreCase(nz(d.getStatus()))) active++;

            if (akreditasi != null && !akreditasi.isEmpty() && !akreditasi.equals(nz(d.getC3()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;

            BlimsMasterItem cert = currentCert(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("name", blank(d.getName()));
            m.put("akreditasiNo", blank(d.getC1()));
            m.put("scope", blank(d.getC2()));
            m.put("akreditasi", nz(d.getC3()).isEmpty() ? "-" : d.getC3());
            m.put("valid", blank(d.getC4()));
            m.put("status", blank(d.getStatus()));
            m.put("certId", cert == null ? null : cert.getId());
            m.put("evals", evals(d.getId()).size());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("akreditasiList", AKREDITASI);
        model.addAttribute("statuses", STATUS);
        model.addAttribute("fAkreditasi", akreditasi == null ? "" : akreditasi);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("kTotal", total);
        model.addAttribute("kAccredited", accredited);
        model.addAttribute("kActive", active);
        return "blims/qms-sublab";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/blims/qms/sublab/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_SUBLAB".equals(d.getModule())) return "redirect:/blims/qms/p/subkontrak";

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
        model.addAttribute("akreditasiList", AKREDITASI);
        model.addAttribute("hasilList", HASIL);
        model.addAttribute("statuses", STATUS);
        model.addAttribute("cert", currentCert(id));
        model.addAttribute("certs", this.svc.children("QMS_SUBLABCERT", id));
        model.addAttribute("logs", this.svc.children("QMS_SUBLABLOG", id));
        return "blims/qms-sublab-detail";
    }

    /* ---------------- buat / ubah ---------------- */
    @PostMapping({"/blims/qms/sublab/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String name,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String akreditasiNo,
                       @RequestParam(required = false) String scope,
                       @RequestParam(required = false) String akreditasi,
                       @RequestParam(required = false) String valid,
                       @RequestParam(required = false) String kontak,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String notes,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/subkontrak"; }
        if (nz(name).isEmpty()) { ra.addFlashAttribute("err", "Nama laboratorium wajib diisi."); return "redirect:/blims/qms/p/subkontrak"; }
        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_SUBLAB".equals(d.getModule())) return "redirect:/blims/qms/p/subkontrak";
        } else {
            int seq = this.svc.masters("QMS_SUBLAB").size() + 1;
            String autoCode = nz(code).isEmpty() ? ("SL-" + String.format("%02d", seq)) : code.trim();
            d = BlimsMasterItem.builder().module("QMS_SUBLAB").code(autoCode).orderNo(seq).status("Aktif").build();
        }
        if (!isNew && !nz(code).isEmpty()) d.setCode(code.trim());
        d.setName(nz(name));
        d.setC1(nz(akreditasiNo)); d.setC2(nz(scope));
        d.setC3(nz(akreditasi)); d.setC4(nz(valid)); d.setC5(nz(kontak));
        d.setDescription(nz(notes));
        if (isNew) d.setStatus(nz(status).isEmpty() ? "Aktif" : status);
        else if (!nz(status).isEmpty()) d.setStatus(status);
        d = this.svc.save(d);
        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "Lab subkontrak dibuat: " + d.getName() : "Data lab diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Laboratorium " + d.getName() + " ditambahkan." : "Data diperbarui.");
        return "redirect:/blims/qms/sublab/" + d.getId();
    }

    /* ---------------- tambah/ubah evaluasi kompetensi ---------------- */
    @PostMapping({"/blims/qms/sublab/{id}/eval"})
    public String addEval(@PathVariable Long id,
                          @RequestParam(required = false) Long evalId,
                          @RequestParam String period,
                          @RequestParam(required = false) String score,
                          @RequestParam(required = false) String hasil,
                          @RequestParam(required = false) String evaluator,
                          @RequestParam(required = false) String summary,
                          @RequestParam(required = false) String notes,
                          Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/sublab/" + id; }
        if (nz(period).isEmpty()) { ra.addFlashAttribute("err", "Periode evaluasi wajib diisi."); return "redirect:/blims/qms/sublab/" + id; }
        BlimsMasterItem it;
        if (evalId != null) { it = this.svc.master(evalId); if (it == null) return "redirect:/blims/qms/sublab/" + id; }
        else {
            int n = this.svc.children("QMS_SUBLABEVAL", id).size();
            it = BlimsMasterItem.builder().module("QMS_SUBLABEVAL").parentId(id).orderNo(n + 1).build();
        }
        it.setC1(nz(period)); it.setC2(nz(score)); it.setC3(nz(hasil));
        it.setCode(nz(evaluator)); it.setName(nz(summary)); it.setDescription(nz(notes));
        this.svc.save(it);
        log(id, "Eval", p, "Evaluasi kompetensi " + nz(period));
        ra.addFlashAttribute("msg", evalId != null ? "Evaluasi diperbarui." : "Evaluasi ditambahkan.");
        return "redirect:/blims/qms/sublab/" + id;
    }

    @PostMapping({"/blims/qms/sublab/{id}/eval/{evalId}/delete"})
    public String deleteEval(@PathVariable Long id, @PathVariable Long evalId,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/sublab/" + id; }
        this.svc.deleteMaster(evalId);
        ra.addFlashAttribute("msg", "Evaluasi dihapus.");
        return "redirect:/blims/qms/sublab/" + id;
    }

    /* ---------------- unggah sertifikat akreditasi ---------------- */
    @PostMapping({"/blims/qms/sublab/{id}/cert"})
    public String uploadCert(@PathVariable Long id,
                             @RequestParam(required = false) String certDate,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/sublab/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/blims/qms/sublab/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/qms/sublab/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/blims/qms/sublab/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "sublab-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/qms/sublab/" + id;
        }
        for (BlimsMasterItem v : this.svc.children("QMS_SUBLABCERT", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_SUBLABCERT").parentId(id)
                .name(file.getOriginalFilename()).c1(stored)
                .c2(nz(certDate).isEmpty() ? LocalDate.now().toString() : certDate)
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Certificate", p, "Sertifikat akreditasi diunggah");
        ra.addFlashAttribute("msg", "Sertifikat diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/blims/qms/sublab/" + id;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_SUBLABLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
