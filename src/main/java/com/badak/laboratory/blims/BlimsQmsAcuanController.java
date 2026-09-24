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

/**
 * Standar Acuan (Reference Standard) - kategori Method &amp; Standard.
 *
 * Lima folder menurut badan penerbit standar (SNI, ASTM, GPA, SM, ISO).
 * Di dalam tiap folder terdapat register dokumen acuan (No. Dokumen, Judul,
 * Revisi/Edisi, No. Terbit, Tgl Terbit, Keterangan, Status, Berkas).
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_ACUAN     : entri standar acuan. code=kode badan (SNI/ASTM/GPA/SM/ISO),
 *                   c1=No. Dokumen, name=Judul Dokumen, c2=Revisi/Edisi,
 *                   c3=No. Terbit, c4=Tanggal Terbit, description=Keterangan,
 *                   status Active/Withdrawn, orderNo, c5=jejak migrasi
 *   QMS_ACUANFILE : berkas standar acuan. parentId=id entri QMS_ACUAN,
 *                   code=kode badan, c1=file tersimpan, name=file asli,
 *                   c3=diunggah oleh, c4=waktu, status=Active
 */
@Controller
public class BlimsQmsAcuanController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    /** kode badan standar -> {nama panjang, keterangan singkat} */
    static final Map<String, String[]> BADAN = new LinkedHashMap<>();
    static {
        BADAN.put("SNI",  new String[]{"Standar Nasional Indonesia",
                "Standar nasional yang ditetapkan Badan Standardisasi Nasional (BSN)."});
        BADAN.put("ASTM", new String[]{"American Society for Testing and Materials",
                "Metode uji ASTM International."});
        BADAN.put("GPA",  new String[]{"Gas Processors Association",
                "Standar GPA Midstream untuk pengujian gas dan LNG."});
        BADAN.put("SM",   new String[]{"Standard Methods",
                "Standard Methods for the Examination of Water and Wastewater (APHA/AWWA/WEF)."});
        BADAN.put("ISO",  new String[]{"International Organization for Standardization",
                "Standar internasional ISO."});
    }

    private final BlimsService svc;

    public BlimsQmsAcuanController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean isAdmin(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "method");
        model.addAttribute("canWrite", isAdmin(auth));
        model.addAttribute("isAdmin", isAdmin(auth));
    }

    /** Migrasi idempoten data berkas acuan lama (QMS_ACUANFILE tanpa parentId) menjadi entri QMS_ACUAN */
    public void migrateLegacyAcuanFiles() {
        for (BlimsMasterItem f : this.svc.masters("QMS_ACUANFILE")) {
            if (f.getParentId() == null || f.getParentId() <= 0) {
                String trace = "ACUANFILE:" + f.getId();
                BlimsMasterItem exist = null;
                for (BlimsMasterItem a : this.svc.masters("QMS_ACUAN")) {
                    if (trace.equals(a.getC5())) {
                        exist = a;
                        break;
                    }
                }
                if (exist == null) {
                    String badan = nz(f.getCode()).toUpperCase(Locale.ROOT);
                    if (!BADAN.containsKey(badan)) badan = "SNI";
                    int next = 0;
                    for (BlimsMasterItem a : this.svc.masters("QMS_ACUAN")) {
                        if (badan.equalsIgnoreCase(nz(a.getCode()))) {
                            next = Math.max(next, a.getOrderNo() == null ? 0 : a.getOrderNo());
                        }
                    }
                    exist = this.svc.save(BlimsMasterItem.builder()
                            .module("QMS_ACUAN")
                            .code(badan)
                            .c1(nz(f.getC2()).isEmpty() ? f.getName() : f.getC2())
                            .name(nz(f.getDescription()).isEmpty() ? f.getName() : f.getDescription())
                            .c5(trace)
                            .orderNo(next + 1)
                            .status("Active")
                            .build());
                }
                f.setParentId(exist.getId());
                this.svc.save(f);
            }
        }
    }

    /** Migrasi idempoten data standar eksternal lama (QMS_EXTSTD & QMS_EXTSTDFILE) menjadi entri QMS_ACUAN & QMS_ACUANFILE */
    public void migrateLegacyExtStd() {
        for (BlimsMasterItem ext : this.svc.masters("QMS_EXTSTD")) {
            String trace = "EXTSTD:" + ext.getId();
            BlimsMasterItem exist = null;
            for (BlimsMasterItem a : this.svc.masters("QMS_ACUAN")) {
                if (trace.equals(a.getC5())) {
                    exist = a;
                    break;
                }
            }
            if (exist == null) {
                String badan = nz(ext.getC1()).toUpperCase(Locale.ROOT);
                if (!BADAN.containsKey(badan)) {
                    String num = nz(ext.getCode()).toUpperCase(Locale.ROOT);
                    if (num.startsWith("ASTM")) badan = "ASTM";
                    else if (num.startsWith("ISO")) badan = "ISO";
                    else if (num.startsWith("SNI")) badan = "SNI";
                    else if (num.startsWith("GPA")) badan = "GPA";
                    else if (num.startsWith("SM")) badan = "SM";
                }
                if (!BADAN.containsKey(badan)) {
                    System.out.println("[QMS_MIGRASI] Standar eksternal ID " + ext.getId() + " (" + ext.getCode() + ") tidak terpetakan ke 5 badan acuan - dilewati.");
                    continue;
                }

                int next = 0;
                for (BlimsMasterItem a : this.svc.masters("QMS_ACUAN")) {
                    if (badan.equalsIgnoreCase(nz(a.getCode()))) {
                        next = Math.max(next, a.getOrderNo() == null ? 0 : a.getOrderNo());
                    }
                }

                String st = "Active";
                if ("Digantikan".equalsIgnoreCase(ext.getC3()) || "Ditarik".equalsIgnoreCase(ext.getC3())
                        || "Withdrawn".equalsIgnoreCase(ext.getC3()) || "Withdrawn".equalsIgnoreCase(ext.getStatus())) {
                    st = "Withdrawn";
                }

                StringBuilder desc = new StringBuilder();
                if (!nz(ext.getDescription()).isEmpty()) desc.append(ext.getDescription());
                if (!nz(ext.getC4()).isEmpty()) desc.append(desc.length() > 0 ? " · " : "").append("Verifikasi: ").append(ext.getC4());
                if (!nz(ext.getC5()).isEmpty()) desc.append(desc.length() > 0 ? " · " : "").append("Lokasi: ").append(ext.getC5());
                if (!nz(ext.getC6()).isEmpty()) desc.append(desc.length() > 0 ? " · " : "").append("PIC: ").append(ext.getC6());

                exist = this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_ACUAN")
                        .code(badan)
                        .c1(nz(ext.getCode()))
                        .name(nz(ext.getName()))
                        .c2(nz(ext.getC2()))
                        .c5(trace)
                        .c9(nz(ext.getC9()))
                        .description(desc.toString())
                        .orderNo(next + 1)
                        .status(st)
                        .build());

                // Salin berkas terkait
                for (BlimsMasterItem ef : this.svc.masters("QMS_EXTSTDFILE")) {
                    if (ext.getId().equals(ef.getParentId())) {
                        this.svc.save(BlimsMasterItem.builder()
                                .module("QMS_ACUANFILE")
                                .parentId(exist.getId())
                                .code(badan)
                                .name(ef.getName())
                                .c1(ef.getC1())
                                .c3(ef.getC3())
                                .c4(ef.getC4())
                                .status("Active")
                                .build());
                    }
                }
            }
        }
    }

    private List<BlimsMasterItem> entries(String badan) {
        migrateLegacyAcuanFiles();
        migrateLegacyExtStd();
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem a : this.svc.masters("QMS_ACUAN")) {
            if (badan != null && !badan.equalsIgnoreCase(nz(a.getCode()))) continue;
            out.add(a);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return out;
    }

    private List<BlimsMasterItem> filesForEntry(Long entryId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.masters("QMS_ACUANFILE")) {
            if (entryId != null && entryId.equals(f.getParentId())) {
                out.add(f);
            }
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    /* ================= 1. Halaman Awal: 5 Folder Standar Acuan ================= */
    @GetMapping({"/qms/p/standar-eksternal"})
    public String redirectExtStd() {
        return "redirect:/qms/p/standar-acuan";
    }

    @GetMapping({"/qms/p/standar-acuan"})
    public String index(Model model, Authentication auth) {
        shell(model, auth);
        migrateLegacyAcuanFiles();
        migrateLegacyExtStd();

        List<Map<String, Object>> cards = new ArrayList<>();
        int total = 0;
        for (Map.Entry<String, String[]> b : BADAN.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            int count = entries(b.getKey()).size();
            total += count;
            m.put("kode", b.getKey());
            m.put("nama", b.getValue()[0]);
            m.put("ket", b.getValue()[1]);
            m.put("count", count);
            cards.add(m);
        }
        model.addAttribute("cards", cards);
        model.addAttribute("total", total);
        return "blims/qms-acuan";
    }

    /* ================= 2. Halaman Tabel Register per Folder Badan ================= */
    @GetMapping({"/qms/acuan/{kode}"})
    public String folder(@PathVariable String kode, Model model, Authentication auth) {
        String k = nz(kode).toUpperCase(Locale.ROOT);
        if (!BADAN.containsKey(k)) {
            return "redirect:/qms/p/standar-acuan";
        }
        shell(model, auth);
        String[] info = BADAN.get(k);
        model.addAttribute("badanKode", k);
        model.addAttribute("badanNama", info[0]);
        model.addAttribute("badanKet", info[1]);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem d : entries(k)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("no", d.getOrderNo());
            m.put("docno", blank(d.getC1()));
            m.put("judul", blank(d.getName()));
            m.put("rev", blank(d.getC2()));
            m.put("noTerbit", blank(d.getC3()));
            m.put("terbit", blank(d.getC4()));
            m.put("ket", nz(d.getDescription()));
            String st = nz(d.getStatus());
            m.put("status", st.isEmpty() ? "Active" : st);
            List<BlimsMasterItem> fs = filesForEntry(d.getId());
            m.put("file", fs.isEmpty() ? null : fs.get(0));
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        return "blims/qms-acuan-tabel";
    }

    /* ================= 3. Tambah / Ubah / Hapus Entri Standar Acuan ================= */
    @PostMapping({"/qms/acuan/{kode}/add"})
    public String add(@PathVariable String kode,
                      @RequestParam String docno, @RequestParam String judul,
                      @RequestParam(required = false) String rev,
                      @RequestParam(required = false) String noTerbit,
                      @RequestParam(required = false) String terbit,
                      @RequestParam(required = false) String ket,
                      @RequestParam(required = false, defaultValue = "Active") String status,
                      Authentication auth, RedirectAttributes ra) {
        String k = nz(kode).toUpperCase(Locale.ROOT);
        String backUrl = "redirect:/qms/acuan/" + k;
        if (!BADAN.containsKey(k)) return "redirect:/qms/p/standar-acuan";
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menambahkan standar acuan."); return backUrl; }
        if (nz(docno).isEmpty() || nz(judul).isEmpty()) {
            ra.addFlashAttribute("err", "No. Dokumen dan Judul Dokumen wajib diisi.");
            return backUrl;
        }
        int next = 0;
        for (BlimsMasterItem d : entries(k))
            next = Math.max(next, d.getOrderNo() == null ? 0 : d.getOrderNo());

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_ACUAN").code(k)
                .c1(nz(docno)).name(nz(judul))
                .c2(nz(rev)).c3(nz(noTerbit)).c4(nz(terbit)).description(nz(ket))
                .orderNo(next + 1).status(nz(status).isEmpty() ? "Active" : status)
                .build());
        ra.addFlashAttribute("msg", "Standar acuan " + nz(docno) + " ditambahkan.");
        return backUrl;
    }

    @PostMapping({"/qms/acuan/entry/{id}/update"})
    public String updateEntry(@PathVariable Long id,
                              @RequestParam String docno, @RequestParam String judul,
                              @RequestParam(required = false) String rev,
                              @RequestParam(required = false) String noTerbit,
                              @RequestParam(required = false) String terbit,
                              @RequestParam(required = false) String ket,
                              @RequestParam(required = false, defaultValue = "Active") String status,
                              Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_ACUAN".equals(d.getModule())) return "redirect:/qms/p/standar-acuan";
        String backUrl = "redirect:/qms/acuan/" + nz(d.getCode());
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengubah standar acuan."); return backUrl; }
        if (nz(docno).isEmpty() || nz(judul).isEmpty()) {
            ra.addFlashAttribute("err", "No. Dokumen dan Judul Dokumen wajib diisi.");
            return backUrl;
        }
        d.setC1(nz(docno));
        d.setName(nz(judul));
        d.setC2(nz(rev));
        d.setC3(nz(noTerbit));
        d.setC4(nz(terbit));
        d.setDescription(nz(ket));
        d.setStatus(nz(status).isEmpty() ? "Active" : status);
        this.svc.save(d);
        ra.addFlashAttribute("msg", "Standar acuan " + nz(docno) + " diperbarui.");
        return backUrl;
    }

    @PostMapping({"/qms/acuan/entry/{id}/delete"})
    public String deleteEntry(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_ACUAN".equals(d.getModule())) return "redirect:/qms/p/standar-acuan";
        String backUrl = "redirect:/qms/acuan/" + nz(d.getCode());
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menghapus standar acuan."); return backUrl; }
        for (BlimsMasterItem f : filesForEntry(id)) this.svc.deleteMaster(f.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Entri standar acuan dihapus.");
        return backUrl;
    }

    /* ================= 4. Berkas per Entri Standar Acuan ================= */
    @PostMapping({"/qms/acuan/entry/{id}/file"})
    public String uploadFile(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_ACUAN".equals(d.getModule())) return "redirect:/qms/p/standar-acuan";
        String backUrl = "redirect:/qms/acuan/" + nz(d.getCode());
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengunggah berkas."); return backUrl; }
        String stored = simpan(file, "acuan", ra);
        if (stored == null) return backUrl;
        for (BlimsMasterItem f : filesForEntry(id)) this.svc.deleteMaster(f.getId());
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_ACUANFILE").parentId(id)
                .code(nz(d.getCode()))
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Berkas dokumen standar acuan diunggah.");
        return backUrl;
    }

    @PostMapping({"/qms/acuan/file/{id}/delete"})
    public String deleteFile(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !"QMS_ACUANFILE".equals(f.getModule())) return "redirect:/qms/p/standar-acuan";
        String backUrl = "redirect:/qms/acuan/" + nz(f.getCode());
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menghapus berkas."); return backUrl; }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Berkas dihapus.");
        return backUrl;
    }

    /* ================= util ================= */
    private static String simpan(MultipartFile file, String prefix, RedirectAttributes ra) {
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return null; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return null; }
        String orig = file.getOriginalFilename();
        String fn = orig == null ? "" : orig.toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")
                || fn.endsWith(".doc") || fn.endsWith(".xls"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOC(X), atau XLS(X).");
            return null;
        }
        try {
            Files.createDirectories(Paths.get(DIR));
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            String stored = prefix + "-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
            return stored;
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return null;
        }
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return s == null || s.trim().isEmpty() ? "-" : s.trim(); }
}
