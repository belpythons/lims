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
 * Permintaan client (29 Jul 2026): lima folder menurut badan penerbit standar
 * (SNI, ASTM, SM, GPA, ISO); di dalam tiap folder cukup unggah/unduh berkas.
 * Tidak ada isi yang di-seed - daftar standar milik client, diisi sendiri.
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_ACUANFILE : code=kode badan (SNI/ASTM/SM/GPA/ISO), c2=nomor standar,
 *                   name=nama berkas asli, c1=nama berkas tersimpan,
 *                   description=judul/keterangan, c3=diunggah oleh, c4=waktu.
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
        BADAN.put("SM",   new String[]{"Standard Methods",
                "Standard Methods for the Examination of Water and Wastewater (APHA/AWWA/WEF)."});
        BADAN.put("GPA",  new String[]{"Gas Processors Association",
                "Standar GPA Midstream untuk pengujian gas dan LNG."});
        BADAN.put("ISO",  new String[]{"International Organization for Standardization",
                "Standar internasional ISO."});
    }

    private final BlimsService svc;

    public BlimsQmsAcuanController(BlimsService svc) {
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
        model.addAttribute("activeCat", "method");
        model.addAttribute("canWrite", canWrite(auth));
    }

    /** berkas satu folder, terbaru di atas */
    private List<BlimsMasterItem> files(String kode) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.masters("QMS_ACUANFILE")) {
            if (kode != null && !kode.equalsIgnoreCase(nz(f.getCode()))) continue;
            out.add(f);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    /* ================= satu tabel datar ================= */

    /**
     * Seluruh berkas standar acuan dalam SATU tabel, dengan penyaring badan
     * penerbit opsional.
     *
     * <p>Sebelum 23 Sep 2026 halaman ini berupa 5 kartu folder yang harus diklik
     * dulu sebelum daftarnya kelihatan. Permintaan client: cukup satu tabel
     * berisi nomor dokumen eksternal, nama dokumen, berkas, dan aksinya - dua
     * tingkat navigasi untuk rata-rata belasan baris per folder lebih banyak
     * menghalangi daripada menolong.
     *
     * <p>{@code kode} pada barisnya TIDAK berubah artinya (tetap badan penerbit),
     * jadi data lama langsung tampil tanpa migrasi apa pun - yang berubah hanya
     * penyajiannya.
     */
    @GetMapping({"/qms/p/standar-acuan"})
    public String index(@RequestParam(required = false) String badan,
                        @RequestParam(required = false) String q,
                        Model model, Authentication auth) {
        shell(model, auth);
        String f = nz(badan).toUpperCase(Locale.ROOT);
        if (!BADAN.containsKey(f)) {
            f = "";
        }
        String cari = nz(q).toLowerCase(Locale.ROOT);

        List<BlimsMasterItem> rows = new ArrayList<>();
        for (BlimsMasterItem x : files(f.isEmpty() ? null : f)) {
            if (!cari.isEmpty()
                    && !nz(x.getC2()).toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(x.getDescription()).toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(x.getName()).toLowerCase(Locale.ROOT).contains(cari)) {
                continue;
            }
            rows.add(x);
        }

        /* jumlah per badan dihitung TANPA penyaring supaya angkanya stabil
           waktu pengguna berpindah-pindah tab penyaring. */
        List<Map<String, Object>> badanList = new ArrayList<>();
        for (Map.Entry<String, String[]> b : BADAN.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kode", b.getKey());
            m.put("nama", b.getValue()[0]);
            m.put("ket", b.getValue()[1]);
            m.put("count", files(b.getKey()).size());
            badanList.add(m);
        }
        model.addAttribute("badanList", badanList);
        model.addAttribute("fBadan", f);
        model.addAttribute("fQ", nz(q));
        model.addAttribute("rows", rows);
        model.addAttribute("total", files(null).size());
        return "blims/qms-acuan";
    }

    /** Rute folder lama -> tabel dengan penyaring aktif, supaya bookmark tidak mati. */
    @GetMapping({"/qms/acuan/{kode}"})
    public String folder(@PathVariable String kode) {
        String k = nz(kode).toUpperCase(Locale.ROOT);
        if (!BADAN.containsKey(k)) {
            return "redirect:/qms/p/standar-acuan";
        }
        return "redirect:/qms/p/standar-acuan?badan=" + k;
    }

    /* ================= unggah / hapus berkas ================= */
    @PostMapping({"/qms/acuan/{kode}/upload"})
    public String upload(@PathVariable String kode, @RequestParam("file") MultipartFile file,
                        @RequestParam(required = false) String nomor,
                        @RequestParam(required = false) String judul,
                        Principal p, Authentication auth, RedirectAttributes ra) {
        String k = nz(kode).toUpperCase(Locale.ROOT);
        if (!BADAN.containsKey(k)) return "redirect:/qms/p/standar-acuan";
        String backUrl = "redirect:/qms/p/standar-acuan?badan=" + k;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        String stored = simpan(file, "acuan", ra);
        if (stored == null) return backUrl;
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_ACUANFILE")
                .code(k).c2(nz(nomor))
                .name(file.getOriginalFilename()).c1(stored)
                .description(nz(judul))
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Berkas standar " + k + " diunggah.");
        return backUrl;
    }

    @PostMapping({"/qms/acuan/file/{id}/delete"})
    public String delete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !"QMS_ACUANFILE".equals(f.getModule())) return "redirect:/qms/p/standar-acuan";
        String backUrl = "redirect:/qms/p/standar-acuan?badan=" + nz(f.getCode());
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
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
}
