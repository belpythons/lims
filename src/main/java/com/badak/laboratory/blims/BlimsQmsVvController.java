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
 * Validasi &amp; Verifikasi Metode (kunci: vv) dan Estimasi Ketidakpastian (kunci: kp).
 *
 * Menggunakan register parameter bersama (QMS_PARAMREG) dengan slot berkas terpisah (QMS_PARAMREGFILE):
 *   QMS_PARAMREG:
 *     - c1: Bidang Pengujian (mis. Gas Laboratory, Wet Chemical, Environmental)
 *     - c2: Bahan Uji (mis. Natural Gas, LPG, Air Limbah)
 *     - name: Nama Parameter (mis. Komposisi Hidrokarbon, Merkuri, pH)
 *     - c3: Satuan (mis. % mol, mg/m3, mg/L)
 *     - c4: Metode (mis. ASTM D1945, SNI 19-7117.1-2005)
 *     - c5: Tahun Verifikasi (mis. 2022; opsional, 4 digit)
 *     - c6: Tanggal Berlaku (yyyy-MM-dd; opsional)
 *     - c7: LOQ (Limit of Quantification, teks bebas mis. "0,05 mg/L"; opsional)
 *     - description: Keterangan
 *     - status: Active / Inactive
 *     - orderNo: urutan
 *
 *   QMS_PARAMREGFILE:
 *     - parentId: id entri QMS_PARAMREG
 *     - code: slot ("vv" atau "kp")
 *     - name: nama file asli
 *     - c1: nama file tersimpan
 *     - c3: diunggah oleh
 *     - c4: waktu unggah
 *     - c6: "Y" (aktif) / "N" (lama)
 *     - status: Active / Superseded
 */
@Controller
public class BlimsQmsVvController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    public static final class Config {
        public final String kunci, slug, judul, sub, reportHeader, reportLabelSudah, reportLabelBelum;
        Config(String kunci, String slug, String judul, String sub,
               String reportHeader, String reportLabelSudah, String reportLabelBelum) {
            this.kunci = kunci;
            this.slug = slug;
            this.judul = judul;
            this.sub = sub;
            this.reportHeader = reportHeader;
            this.reportLabelSudah = reportLabelSudah;
            this.reportLabelBelum = reportLabelBelum;
        }
        public String getKunci() { return kunci; }
        public String getSlug() { return slug; }
        public String getJudul() { return judul; }
        public String getSub() { return sub; }
        public String getReportHeader() { return reportHeader; }
        public String getReportLabelSudah() { return reportLabelSudah; }
        public String getReportLabelBelum() { return reportLabelBelum; }
    }

    static final Map<String, Config> CFG = new LinkedHashMap<>();
    static {
        CFG.put("vv", new Config("vv", "validasi-metode",
                "Verifikasi & Validasi Metode",
                "Register parameter uji laboratorium beserta laporan verifikasi/validasi metode.",
                "Report Verifikasi / Validasi",
                "Sudah Ada Verifikasi/Validasi",
                "Belum Ada Verifikasi/Validasi"));

        CFG.put("kp", new Config("kp", "ketidakpastian",
                "Estimasi Ketidakpastian Pengukuran",
                "Register parameter uji laboratorium beserta laporan estimasi ketidakpastian pengukuran.",
                "Report Ketidakpastian",
                "Sudah Ada Ketidakpastian",
                "Belum Ada Ketidakpastian"));
    }

    private final BlimsService svc;

    public BlimsQmsVvController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean isAdmin(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void shell(Model model, Authentication auth, Config c) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "method");
        model.addAttribute("canWrite", isAdmin(auth));
        model.addAttribute("isAdmin", isAdmin(auth));
        model.addAttribute("cfg", c);
        model.addAttribute("kunci", c.kunci);
        model.addAttribute("slug", c.slug);
        model.addAttribute("judul", c.judul);
        model.addAttribute("subJudul", c.sub);
    }

    private List<BlimsMasterItem> params() {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem p : this.svc.masters("QMS_PARAMREG")) {
            out.add(p);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return out;
    }

    private BlimsMasterItem currentFile(Long paramId, String slot) {
        for (BlimsMasterItem f : this.svc.masters("QMS_PARAMREGFILE")) {
            if (paramId.equals(f.getParentId()) && slot.equalsIgnoreCase(nz(f.getCode()))) {
                if ("Y".equalsIgnoreCase(nz(f.getC6())) || "Active".equalsIgnoreCase(nz(f.getStatus()))) {
                    return f;
                }
            }
        }
        return null;
    }

    private List<BlimsMasterItem> allFiles(Long paramId, String slot) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.masters("QMS_PARAMREGFILE")) {
            if (paramId.equals(f.getParentId()) && slot.equalsIgnoreCase(nz(f.getCode()))) {
                out.add(f);
            }
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    /* ================= 1. Halaman Utama Register ================= */
    @GetMapping({"/qms/p/validasi-metode"})
    public String indexVv(Model model, Authentication auth) {
        return renderIndex("vv", model, auth);
    }

    @GetMapping({"/qms/p/ketidakpastian"})
    public String indexKp(Model model, Authentication auth) {
        return renderIndex("kp", model, auth);
    }

    private String renderIndex(String kunci, Model model, Authentication auth) {
        Config c = CFG.get(kunci);
        if (c == null) c = CFG.get("vv");
        shell(model, auth, c);

        List<BlimsMasterItem> allParams = params();
        List<Map<String, Object>> rows = new ArrayList<>();
        int sudahCount = 0;

        for (BlimsMasterItem p : allParams) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.getId());
            m.put("no", p.getOrderNo());
            m.put("bidang", blank(p.getC1()));
            m.put("bahan", blank(p.getC2()));
            m.put("nama", blank(p.getName()));
            m.put("satuan", blank(p.getC3()));
            m.put("metode", blank(p.getC4()));
            m.put("tahun", blank(p.getC5()));
            m.put("berlaku", blank(p.getC6()));
            m.put("loq", blank(p.getC7()));
            m.put("statusBerlaku", statusBerlaku(p.getC6()));
            m.put("ket", nz(p.getDescription()));
            m.put("status", nz(p.getStatus()).isEmpty() ? "Active" : p.getStatus());

            BlimsMasterItem curFile = currentFile(p.getId(), c.kunci);
            m.put("file", curFile);
            if (curFile != null) {
                sudahCount++;
            }
            rows.add(m);
        }

        int total = allParams.size();
        model.addAttribute("rows", rows);
        model.addAttribute("totalParam", total);
        model.addAttribute("sudahCount", sudahCount);
        model.addAttribute("belumCount", Math.max(0, total - sudahCount));

        return "blims/qms-vv";
    }

    /* ================= 2. Tambah / Ubah / Hapus Parameter Register (HANYA ADMIN) ================= */
    /** tanggal boleh kosong; bila diisi harus yyyy-MM-dd yang sah */
    static boolean tanggalValid(String t) {
        String v = nz(t);
        if (v.isEmpty()) return true;
        try {
            java.time.LocalDate.parse(v);
            return true;
        } catch (java.time.format.DateTimeParseException e) {
            return false;
        }
    }

    /** Berlaku bila Tanggal Berlaku belum lewat, Kadaluarsa bila sudah lewat, "-" bila belum diisi */
    static String statusBerlaku(String tanggal) {
        String v = nz(tanggal);
        if (v.isEmpty()) return "-";
        try {
            return java.time.LocalDate.parse(v).isBefore(java.time.LocalDate.now()) ? "Kadaluarsa" : "Berlaku";
        } catch (java.time.format.DateTimeParseException e) {
            return "-";
        }
    }

    /** tahun boleh kosong; bila diisi harus 4 digit (1990-2100) */
    static boolean tahunValid(String t) {
        String v = nz(t);
        if (v.isEmpty()) return true;
        if (!v.matches("\\d{4}")) return false;
        int y = Integer.parseInt(v);
        return y >= 1990 && y <= 2100;
    }

    @PostMapping({"/qms/paramreg/add"})
    public String addParam(@RequestParam String bidang,
                           @RequestParam String bahan,
                           @RequestParam String nama,
                           @RequestParam(required = false) String satuan,
                           @RequestParam(required = false) String metode,
                           @RequestParam(required = false) String tahun,
                           @RequestParam(required = false) String berlaku,
                           @RequestParam(required = false) String loq,
                           @RequestParam(required = false) String ket,
                           @RequestParam(required = false, defaultValue = "vv") String kunci,
                           Authentication auth, RedirectAttributes ra) {
        String k = nz(kunci).toLowerCase(Locale.ROOT);
        Config c = CFG.getOrDefault(k, CFG.get("vv"));
        String backUrl = "redirect:/qms/p/" + c.slug;

        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menambahkan parameter uji.");
            return backUrl;
        }
        if (!tahunValid(tahun)) {
            ra.addFlashAttribute("err", "Tahun Verifikasi harus berupa 4 digit angka (mis. 2022).");
            return backUrl;
        }
        if (!tanggalValid(berlaku)) {
            ra.addFlashAttribute("err", "Tanggal Berlaku tidak valid (format yyyy-MM-dd).");
            return backUrl;
        }
        if (nz(bidang).isEmpty() || nz(bahan).isEmpty() || nz(nama).isEmpty()) {
            ra.addFlashAttribute("err", "Bidang Pengujian, Bahan Uji, dan Nama Parameter wajib diisi.");
            return backUrl;
        }

        int next = 0;
        for (BlimsMasterItem p : params()) {
            next = Math.max(next, p.getOrderNo() == null ? 0 : p.getOrderNo());
        }

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_PARAMREG")
                .c1(nz(bidang))
                .c2(nz(bahan))
                .name(nz(nama))
                .c3(nz(satuan))
                .c4(nz(metode))
                .c5(nz(tahun))
                .c6(nz(berlaku))
                .c7(nz(loq))
                .description(nz(ket))
                .orderNo(next + 1)
                .status("Active")
                .build());

        ra.addFlashAttribute("msg", "Parameter uji '" + nz(nama) + "' berhasil ditambahkan ke register.");
        return backUrl;
    }

    @PostMapping({"/qms/paramreg/{id}/update"})
    public String updateParam(@PathVariable Long id,
                              @RequestParam String bidang,
                              @RequestParam String bahan,
                              @RequestParam String nama,
                              @RequestParam(required = false) String satuan,
                              @RequestParam(required = false) String metode,
                              @RequestParam(required = false) String tahun,
                              @RequestParam(required = false) String berlaku,
                              @RequestParam(required = false) String loq,
                              @RequestParam(required = false) String ket,
                              @RequestParam(required = false, defaultValue = "vv") String kunci,
                              Authentication auth, RedirectAttributes ra) {
        String k = nz(kunci).toLowerCase(Locale.ROOT);
        Config c = CFG.getOrDefault(k, CFG.get("vv"));
        String backUrl = "redirect:/qms/p/" + c.slug;
        if (!tahunValid(tahun)) {
            ra.addFlashAttribute("err", "Tahun Verifikasi harus berupa 4 digit angka (mis. 2022).");
            return backUrl;
        }
        if (!tanggalValid(berlaku)) {
            ra.addFlashAttribute("err", "Tanggal Berlaku tidak valid (format yyyy-MM-dd).");
            return backUrl;
        }

        BlimsMasterItem p = this.svc.master(id);
        if (p == null || !"QMS_PARAMREG".equals(p.getModule())) {
            ra.addFlashAttribute("err", "Parameter uji tidak ditemukan.");
            return backUrl;
        }
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengubah parameter uji.");
            return backUrl;
        }
        if (nz(bidang).isEmpty() || nz(bahan).isEmpty() || nz(nama).isEmpty()) {
            ra.addFlashAttribute("err", "Bidang Pengujian, Bahan Uji, dan Nama Parameter wajib diisi.");
            return backUrl;
        }

        p.setC1(nz(bidang));
        p.setC2(nz(bahan));
        p.setName(nz(nama));
        p.setC3(nz(satuan));
        p.setC4(nz(metode));
        p.setC5(nz(tahun));
        p.setC6(nz(berlaku));
        p.setC7(nz(loq));
        p.setDescription(nz(ket));
        this.svc.save(p);

        ra.addFlashAttribute("msg", "Parameter uji '" + nz(nama) + "' berhasil diperbarui.");
        return backUrl;
    }

    @PostMapping({"/qms/paramreg/{id}/delete"})
    public String deleteParam(@PathVariable Long id,
                              @RequestParam(required = false, defaultValue = "vv") String kunci,
                              Authentication auth, RedirectAttributes ra) {
        String k = nz(kunci).toLowerCase(Locale.ROOT);
        Config c = CFG.getOrDefault(k, CFG.get("vv"));
        String backUrl = "redirect:/qms/p/" + c.slug;

        BlimsMasterItem p = this.svc.master(id);
        if (p == null || !"QMS_PARAMREG".equals(p.getModule())) {
            ra.addFlashAttribute("err", "Parameter uji tidak ditemukan.");
            return backUrl;
        }
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menghapus parameter uji.");
            return backUrl;
        }

        /* Hapus seluruh berkas lampiran di kedua slot (vv & kp) */
        for (BlimsMasterItem f : this.svc.masters("QMS_PARAMREGFILE")) {
            if (id.equals(f.getParentId())) {
                this.svc.deleteMaster(f.getId());
            }
        }
        this.svc.deleteMaster(id);

        ra.addFlashAttribute("msg", "Parameter uji '" + nz(p.getName()) + "' dan seluruh laporannya dihapus dari register.");
        return backUrl;
    }

    /* ================= 3. Unggah & Hapus Berkas Report per Slot ================= */
    @PostMapping({"/qms/paramreg/{id}/file/{slot}"})
    public String uploadReport(@PathVariable Long id,
                               @PathVariable String slot,
                               @RequestParam("file") MultipartFile file,
                               Principal principal,
                               Authentication auth,
                               RedirectAttributes ra) {
        String s = nz(slot).toLowerCase(Locale.ROOT);
        Config c = CFG.getOrDefault(s, CFG.get("vv"));
        String backUrl = "redirect:/qms/p/" + c.slug;

        BlimsMasterItem p = this.svc.master(id);
        if (p == null || !"QMS_PARAMREG".equals(p.getModule())) {
            ra.addFlashAttribute("err", "Parameter uji tidak ditemukan.");
            return backUrl;
        }
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengunggah laporan.");
            return backUrl;
        }

        String stored = simpan(file, s, ra);
        if (stored == null) return backUrl;

        /* Tandai versi sebelumnya sebagai non-aktif */
        for (BlimsMasterItem f : allFiles(id, s)) {
            f.setC6("N");
            f.setStatus("Superseded");
            this.svc.save(f);
        }

        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_PARAMREGFILE")
                .parentId(id)
                .code(s)
                .name(file.getOriginalFilename())
                .c1(stored)
                .c3(principal != null ? principal.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y")
                .status("Active")
                .build());

        ra.addFlashAttribute("msg", "Laporan " + c.reportHeader + " untuk '" + nz(p.getName()) + "' berhasil diunggah.");
        return backUrl;
    }

    @PostMapping({"/qms/paramreg/file/{fileId}/delete"})
    public String deleteReportFile(@PathVariable Long fileId,
                                   @RequestParam(required = false, defaultValue = "vv") String kunci,
                                   Authentication auth,
                                   RedirectAttributes ra) {
        String k = nz(kunci).toLowerCase(Locale.ROOT);
        Config c = CFG.getOrDefault(k, CFG.get("vv"));
        String backUrl = "redirect:/qms/p/" + c.slug;

        BlimsMasterItem f = this.svc.master(fileId);
        if (f == null || !"QMS_PARAMREGFILE".equals(f.getModule())) {
            ra.addFlashAttribute("err", "Berkas laporan tidak ditemukan.");
            return backUrl;
        }
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menghapus berkas laporan.");
            return backUrl;
        }

        this.svc.deleteMaster(fileId);
        ra.addFlashAttribute("msg", "Berkas laporan berhasil dihapus.");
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
            String stored = "paramreg-" + prefix + "-" + System.currentTimeMillis() + ext;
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
