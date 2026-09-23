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
 * Metode Uji (Test Method) - kategori Method &amp; Standard.
 *
 * Struktur (permintaan client, 29 Jul 2026; folder Oil/LNG Laboratory dihapus
 * 3 Agustus 2026 -- tidak pernah punya dokumen terisi di TKI/TKPA/TRA manapun,
 * lihat catatan pada LABS di bawah):
 *   - 4 kartu jenis dokumen: TKI, TKPA, TKO, TRA - sejajar dengan tab Register.
 *   - TKI / TKPA / TRA: folder per laboratorium (Gas, Wet, Environment Control)
 *     berisi TABEL register dokumen (No. Dokumen, Judul, Revisi, Tanggal
 *     Terbit, Keterangan) - isinya di-seed dari PDF register resmi client
 *     (REG/BP32/..., diparse apa adanya, bukan dikarang).
 *   - TKO: langsung unggah/unduh berkas, tanpa folder lab.
 *   - Register: PDF register per (jenis, lab) dapat diunduh, lalu versi yang sudah
 *     ditandatangani diunggah kembali ke sini (versi lama tersimpan).
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_METODE     : entri register. c1=jenis (TKI/TKPA/TKO/TRA), c2=lab,
 *                    code=No. Dokumen, name=Judul, c3=Revisi, c4=Tanggal Terbit,
 *                    description=Keterangan, orderNo=no urut register
 *   QMS_METODEFILE : berkas. c1=file tersimpan, name=file asli, code=jenis,
 *                    c2=lab (boleh kosong utk TKO), c3=oleh, c4=waktu,
 *                    parentId=id entri QMS_METODE (kosong utk berkas TKO lepas),
 *                    description=keterangan
 *   QMS_METODEREG  : register bertanda tangan per (jenis, lab). c1=file tersimpan,
 *                    name=file asli, code=jenis, c2=lab, c3=oleh, c4=waktu,
 *                    c6=Y/N aktif, status Active/Superseded
 */
@Controller
public class BlimsQmsMetodeController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    /** jenis dokumen: kode -> nama panjang */
    static final Map<String, String> JENIS = new LinkedHashMap<>();
    /** folder laboratorium: slug -> nama tampil.
     *  Oil Laboratory &amp; LNG Laboratory dihapus 3 Agustus 2026: diverifikasi
     *  kosong (0 entri QMS_METODE, 0 berkas QMS_METODEFILE/QMS_METODEREG) di
     *  SETIAP kombinasi TKI/TKPA/TRA sebelum dihapus, jadi bukan penghapusan
     *  data client. Jangan tambahkan lagi tanpa permintaan client ulang. */
    static final Map<String, String> LABS = new LinkedHashMap<>();
    static {
        JENIS.put("TKI",  "Tata Kerja Individu");
        JENIS.put("TKPA", "Tata Kerja Penggunaan Alat");
        JENIS.put("TKO",  "Tata Kerja Organisasi");
        JENIS.put("TRA",  "Task Risk Assessment");
        LABS.put("gas",    "Gas Laboratory");
        LABS.put("wet",    "Wet Laboratory");
        LABS.put("enviro", "Environment Control");
    }

    private final BlimsService svc;

    public BlimsQmsMetodeController(BlimsService svc) {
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

    private static String labName(String slug) { return LABS.get(nz(slug).toLowerCase(Locale.ROOT)); }

    private static String labSlug(String name) {
        for (Map.Entry<String, String> e : LABS.entrySet())
            if (e.getValue().equalsIgnoreCase(nz(name))) return e.getKey();
        return "";
    }

    private List<BlimsMasterItem> entries(String jenis, String labNama) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem d : this.svc.masters("QMS_METODE")) {
            if (!jenis.equalsIgnoreCase(nz(d.getC1()))) continue;
            if (labNama != null && !labNama.equalsIgnoreCase(nz(d.getC2()))) continue;
            out.add(d);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        return out;
    }

    private List<BlimsMasterItem> files(String jenis, Long parentId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.masters("QMS_METODEFILE")) {
            if (!jenis.equalsIgnoreCase(nz(f.getCode()))) continue;
            if (parentId == null ? f.getParentId() != null : !parentId.equals(f.getParentId())) continue;
            out.add(f);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    /* ================= halaman utama: 4 kartu + Register ================= */
    @GetMapping({"/qms/p/metode-uji"})
    public String index(Model model, Authentication auth) {
        shell(model, auth);
        List<Map<String, Object>> cards = new ArrayList<>();
        for (Map.Entry<String, String> j : JENIS.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kode", j.getKey());
            m.put("nama", j.getValue());
            if ("TKO".equals(j.getKey())) {
                m.put("count", files("TKO", null).size());
                m.put("satuan", "berkas");
            } else {
                m.put("count", entries(j.getKey(), null).size());
                m.put("satuan", "dokumen");
            }
            cards.add(m);
        }
        model.addAttribute("cards", cards);
        model.addAttribute("regCount", this.svc.masters("QMS_METODEREG").size());
        return "blims/qms-metode";
    }

    /* ================= per jenis: folder lab (TKI/TKPA/TRA) atau TKO ================= */
    @GetMapping({"/qms/metode/{jenis}"})
    public String jenis(@PathVariable String jenis, Model model, Authentication auth) {
        String j = nz(jenis).toUpperCase(Locale.ROOT);
        if (!JENIS.containsKey(j)) return "redirect:/qms/p/metode-uji";
        shell(model, auth);
        model.addAttribute("jenis", j);
        model.addAttribute("jenisNama", JENIS.get(j));

        if ("TKO".equals(j)) {
            model.addAttribute("files", files("TKO", null));
            return "blims/qms-metode-tko";
        }
        List<Map<String, Object>> folders = new ArrayList<>();
        for (Map.Entry<String, String> l : LABS.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("slug", l.getKey());
            m.put("nama", l.getValue());
            m.put("count", entries(j, l.getValue()).size());
            folders.add(m);
        }
        model.addAttribute("folders", folders);
        return "blims/qms-metode-jenis";
    }

    /* ================= tabel register per (jenis, lab) ================= */
    @GetMapping({"/qms/metode/{jenis}/{lab}"})
    public String tabel(@PathVariable String jenis, @PathVariable String lab,
                        Model model, Authentication auth) {
        String j = nz(jenis).toUpperCase(Locale.ROOT);
        String labNama = labName(lab);
        if (!JENIS.containsKey(j) || "TKO".equals(j) || labNama == null)
            return "redirect:/qms/p/metode-uji";
        shell(model, auth);
        model.addAttribute("jenis", j);
        model.addAttribute("jenisNama", JENIS.get(j));
        model.addAttribute("labSlug", nz(lab).toLowerCase(Locale.ROOT));
        model.addAttribute("labNama", labNama);

        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem d : entries(j, labNama)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("no", d.getOrderNo());
            m.put("docno", blank(d.getCode()));
            m.put("judul", blank(d.getName()));
            m.put("rev", blank(d.getC3()));
            m.put("terbit", blank(d.getC4()));
            m.put("noTerbit", blank(d.getC5()));
            m.put("ket", nz(d.getDescription()));
            String st = nz(d.getStatus());
            m.put("status", st.isEmpty() ? "Active" : st);
            List<BlimsMasterItem> fs = files(j, d.getId());
            m.put("file", fs.isEmpty() ? null : fs.get(0));
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        return "blims/qms-metode-tabel";
    }

    /* ================= tambah / ubah / hapus entri register ================= */
    @PostMapping({"/qms/metode/{jenis}/{lab}/add"})
    public String add(@PathVariable String jenis, @PathVariable String lab,
                      @RequestParam String docno, @RequestParam String judul,
                      @RequestParam(required = false) String rev,
                      @RequestParam(required = false) String noTerbit,
                      @RequestParam(required = false) String terbit,
                      @RequestParam(required = false) String ket,
                      @RequestParam(required = false, defaultValue = "Active") String status,
                      Authentication auth, RedirectAttributes ra) {
        String j = nz(jenis).toUpperCase(Locale.ROOT);
        String labNama = labName(lab);
        String backUrl = "redirect:/qms/metode/" + j + "/" + nz(lab).toLowerCase(Locale.ROOT);
        if (!JENIS.containsKey(j) || labNama == null) return "redirect:/qms/p/metode-uji";
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menambahkan metode uji."); return backUrl; }
        if (nz(docno).isEmpty() || nz(judul).isEmpty()) {
            ra.addFlashAttribute("err", "No. Dokumen dan Judul wajib diisi.");
            return backUrl;
        }
        int next = 0;
        for (BlimsMasterItem d : entries(j, labNama))
            next = Math.max(next, d.getOrderNo() == null ? 0 : d.getOrderNo());
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_METODE").c1(j).c2(labNama)
                .code(nz(docno)).name(nz(judul))
                .c3(nz(rev)).c4(nz(terbit)).c5(nz(noTerbit)).description(nz(ket))
                .orderNo(next + 1).status(nz(status).isEmpty() ? "Active" : status)
                .build());
        ra.addFlashAttribute("msg", "Dokumen " + nz(docno) + " ditambahkan.");
        return backUrl;
    }

    @PostMapping({"/qms/metode/entry/{id}/update"})
    public String updateEntry(@PathVariable Long id,
                              @RequestParam String docno, @RequestParam String judul,
                              @RequestParam(required = false) String rev,
                              @RequestParam(required = false) String noTerbit,
                              @RequestParam(required = false) String terbit,
                              @RequestParam(required = false) String ket,
                              @RequestParam(required = false, defaultValue = "Active") String status,
                              Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_METODE".equals(d.getModule())) return "redirect:/qms/p/metode-uji";
        String backUrl = "redirect:/qms/metode/" + nz(d.getC1()) + "/" + labSlug(d.getC2());
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengubah metode uji."); return backUrl; }
        if (nz(docno).isEmpty() || nz(judul).isEmpty()) {
            ra.addFlashAttribute("err", "No. Dokumen dan Judul wajib diisi.");
            return backUrl;
        }
        d.setCode(nz(docno));
        d.setName(nz(judul));
        d.setC3(nz(rev));
        d.setC4(nz(terbit));
        d.setC5(nz(noTerbit));
        d.setDescription(nz(ket));
        d.setStatus(nz(status).isEmpty() ? "Active" : status);
        this.svc.save(d);
        ra.addFlashAttribute("msg", "Dokumen " + nz(docno) + " diperbarui.");
        return backUrl;
    }

    @PostMapping({"/qms/metode/entry/{id}/delete"})
    public String deleteEntry(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_METODE".equals(d.getModule())) return "redirect:/qms/p/metode-uji";
        String backUrl = "redirect:/qms/metode/" + nz(d.getC1()) + "/" + labSlug(d.getC2());
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menghapus metode uji."); return backUrl; }
        for (BlimsMasterItem f : files(nz(d.getC1()), id)) this.svc.deleteMaster(f.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Entri dihapus.");
        return backUrl;
    }

    /* ================= berkas per entri (lampiran dokumen) ================= */
    @PostMapping({"/qms/metode/entry/{id}/file"})
    public String uploadEntryFile(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                                  Principal p, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_METODE".equals(d.getModule())) return "redirect:/qms/p/metode-uji";
        String backUrl = "redirect:/qms/metode/" + nz(d.getC1()) + "/" + labSlug(d.getC2());
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengunggah berkas."); return backUrl; }
        String stored = simpan(file, "metode", ra);
        if (stored == null) return backUrl;
        /* satu berkas aktif per entri: yang lama dihapus recordnya (berkas tetap di disk) */
        for (BlimsMasterItem f : files(nz(d.getC1()), id)) this.svc.deleteMaster(f.getId());
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_METODEFILE").parentId(id)
                .code(nz(d.getC1())).c2(nz(d.getC2()))
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Berkas dokumen diunggah.");
        return backUrl;
    }

    /* ================= berkas TKO (langsung, tanpa folder) ================= */
    @PostMapping({"/qms/metode/tko/upload"})
    public String uploadTko(@RequestParam("file") MultipartFile file,
                            @RequestParam(required = false) String ket,
                            Principal p, Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/qms/metode/TKO";
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengunggah berkas."); return backUrl; }
        String stored = simpan(file, "metode-tko", ra);
        if (stored == null) return backUrl;
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_METODEFILE")
                .code("TKO").c2("")
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(nz(ket))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Berkas TKO diunggah.");
        return backUrl;
    }

    @PostMapping({"/qms/metode/file/{id}/delete"})
    public String deleteFile(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !"QMS_METODEFILE".equals(f.getModule())) return "redirect:/qms/p/metode-uji";
        String backUrl = f.getParentId() == null
                ? "redirect:/qms/metode/TKO"
                : "redirect:/qms/metode/" + nz(f.getCode()) + "/" + labSlug(f.getC2());
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menghapus berkas."); return backUrl; }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Berkas dihapus.");
        return backUrl;
    }

    /* ================= Register: unduh + unggah versi bertanda tangan ================= */
    @GetMapping({"/qms/metode/register"})
    public String register(Model model, Authentication auth) {
        shell(model, auth);
        /* susun baris per (jenis, lab): berkas aktif + jumlah riwayat */
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, String> j : JENIS.entrySet()) {
            for (Map.Entry<String, String> l : LABS.entrySet()) {
                BlimsMasterItem aktif = null;
                int riwayat = 0;
                for (BlimsMasterItem r : this.svc.masters("QMS_METODEREG")) {
                    if (!j.getKey().equalsIgnoreCase(nz(r.getCode()))) continue;
                    if (!l.getValue().equalsIgnoreCase(nz(r.getC2()))) continue;
                    riwayat++;
                    if ("Y".equalsIgnoreCase(nz(r.getC6()))) aktif = r;
                }
                if (aktif == null && riwayat == 0
                        && ("TKO".equals(j.getKey()) || "TRA".equals(j.getKey()))) continue;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("jenis", j.getKey());
                m.put("jenisNama", j.getValue());
                m.put("lab", l.getValue());
                m.put("labSlug", l.getKey());
                m.put("aktif", aktif);
                m.put("riwayat", riwayat);
                rows.add(m);
            }
        }
        model.addAttribute("rows", rows);
        model.addAttribute("jenisMap", JENIS);
        model.addAttribute("labsMap", LABS);
        return "blims/qms-metode-register";
    }

    @PostMapping({"/qms/metode/register/upload"})
    public String uploadRegister(@RequestParam String jenis, @RequestParam String lab,
                                 @RequestParam("file") MultipartFile file,
                                 Principal p, Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/qms/metode/register";
        if (!isAdmin(auth)) { ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengunggah register."); return backUrl; }
        String j = nz(jenis).toUpperCase(Locale.ROOT);
        String labNama = labName(lab);
        if (!JENIS.containsKey(j) || labNama == null) {
            ra.addFlashAttribute("err", "Jenis/laboratorium tidak dikenal.");
            return backUrl;
        }
        String stored = simpan(file, "metode-reg", ra);
        if (stored == null) return backUrl;
        for (BlimsMasterItem r : this.svc.masters("QMS_METODEREG")) {
            if (j.equalsIgnoreCase(nz(r.getCode())) && labNama.equalsIgnoreCase(nz(r.getC2()))
                    && "Y".equalsIgnoreCase(nz(r.getC6()))) {
                r.setC6("N"); r.setStatus("Superseded"); this.svc.save(r);
            }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_METODEREG")
                .code(j).c2(labNama)
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        ra.addFlashAttribute("msg", "Register " + j + " " + labNama + " (signed) diunggah. Versi lama tetap tersimpan.");
        return backUrl;
    }

    /* ================= util ================= */
    private static String simpan(MultipartFile file, String prefix, RedirectAttributes ra) {
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return null; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return null; }
        String orig = file.getOriginalFilename();
        String fn = orig == null ? "" : orig.toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx") || fn.endsWith(".doc") || fn.endsWith(".xls"))) {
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
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
