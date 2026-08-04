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
import java.util.Arrays;

/**
 * Daftar Standar Eksternal — kategori Method &amp; Standard.
 *
 * Ini daftar KENDALI dokumen yang berasal dari luar (standar/metode terbitan
 * badan lain) sebagaimana diminta ISO/IEC 17025: nomor standar, edisi, status
 * keberlakuan, kapan terakhir diperiksa masih edisi terbaru, di mana disimpan,
 * dan siapa penanggung jawabnya. Berbeda peran dengan Standar Acuan yang
 * menyimpan berkas standarnya per badan penerbit.
 *
 * Daftarnya mulai KOSONG — isinya milik laboratorium, tidak diisi contoh.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_EXTSTD     : code=No. Standar, name=Judul, c1=badan penerbit,
 *                    c2=edisi/tahun, c3=status keberlakuan,
 *                    c4=tanggal verifikasi terakhir, c5=lokasi simpan,
 *                    c6=penanggung jawab, description=keterangan.
 *   QMS_EXTSTDFILE : berkas. parentId=id baris, c1=berkas tersimpan,
 *                    name=berkas asli, c3=diunggah oleh, c4=waktu.
 */
@Controller
public class BlimsQmsExtStdController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;
    private static final String MOD = "QMS_EXTSTD";
    private static final String MOD_FILE = "QMS_EXTSTDFILE";

    /** status keberlakuan yang dipakai (urutan tampil) */
    static final List<String> STATUS = Arrays.asList("Berlaku", "Digantikan", "Ditarik");

    private final BlimsService svc;

    public BlimsQmsExtStdController(BlimsService svc) {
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

    private List<BlimsMasterItem> files(Long recId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.masters(MOD_FILE)) {
            if (recId != null && !recId.equals(f.getParentId())) continue;
            out.add(f);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    /* ================= daftar ================= */
    @GetMapping({"/blims/qms/p/standar-eksternal"})
    public String index(@RequestParam(required = false) String q,
                        @RequestParam(required = false) String status,
                        @RequestParam(required = false) Long edit,
                        Model model, Authentication auth) {
        shell(model, auth);
        String cari = nz(q).toLowerCase(Locale.ROOT);
        String fStatus = nz(status);

        List<BlimsMasterItem> semua = new ArrayList<>(this.svc.masters(MOD));
        semua.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC1()) + " " + nz(x.getCode())));

        int berlaku = 0, tidak = 0;
        List<Map<String, Object>> rows = new ArrayList<>();
        BlimsMasterItem sedangEdit = null;
        for (BlimsMasterItem r : semua) {
            if ("Berlaku".equalsIgnoreCase(nz(r.getC3()))) berlaku++; else tidak++;
            if (edit != null && edit.equals(r.getId())) sedangEdit = r;
            if (!fStatus.isEmpty() && !fStatus.equalsIgnoreCase(nz(r.getC3()))) continue;
            if (!cari.isEmpty()
                    && !nz(r.getCode()).toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(r.getName()).toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(r.getC1()).toLowerCase(Locale.ROOT).contains(cari)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("nomor", nz(r.getCode()));
            m.put("judul", nz(r.getName()));
            m.put("badan", nz(r.getC1()));
            m.put("edisi", nz(r.getC2()));
            m.put("status", nz(r.getC3()));
            m.put("verifikasi", nz(r.getC4()));
            m.put("lokasi", nz(r.getC5()));
            m.put("pic", nz(r.getC6()));
            m.put("ket", nz(r.getDescription()));
            m.put("berkas", files(r.getId()));
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("status", fStatus);
        model.addAttribute("statusOpsi", STATUS);
        model.addAttribute("badanOpsi", new ArrayList<>(BlimsQmsAcuanController.BADAN.keySet()));
        model.addAttribute("total", semua.size());
        model.addAttribute("berlaku", berlaku);
        model.addAttribute("tidakBerlaku", tidak);
        model.addAttribute("edit", sedangEdit);
        return "blims/qms-extstd";
    }

    /* ================= simpan (tambah / ubah) ================= */
    @PostMapping({"/blims/qms/extstd/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String nomor,
                       @RequestParam(required = false) String judul,
                       @RequestParam(required = false) String badan,
                       @RequestParam(required = false) String edisi,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String verifikasi,
                       @RequestParam(required = false) String lokasi,
                       @RequestParam(required = false) String pic,
                       @RequestParam(required = false) String ket,
                       Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/blims/qms/p/standar-eksternal";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        if (nz(nomor).isEmpty()) {
            ra.addFlashAttribute("err", "No. Standar wajib diisi.");
            return backUrl;
        }
        BlimsMasterItem r;
        if (id != null) {
            r = this.svc.master(id);
            if (r == null || !MOD.equals(r.getModule())) {
                ra.addFlashAttribute("err", "Data tidak ditemukan.");
                return backUrl;
            }
        } else {
            r = BlimsMasterItem.builder().module(MOD).status("Active").build();
        }
        r.setCode(nz(nomor));
        r.setName(nz(judul));
        r.setC1(nz(badan));
        r.setC2(nz(edisi));
        r.setC3(nz(status).isEmpty() ? "Berlaku" : nz(status));
        r.setC4(nz(verifikasi));
        r.setC5(nz(lokasi));
        r.setC6(nz(pic));
        r.setDescription(nz(ket));
        this.svc.save(r);
        ra.addFlashAttribute("msg", id != null
                ? "Standar " + nz(nomor) + " diperbarui."
                : "Standar " + nz(nomor) + " ditambahkan ke daftar.");
        return backUrl;
    }

    @PostMapping({"/blims/qms/extstd/{id}/delete"})
    public String delete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/blims/qms/p/standar-eksternal";
        BlimsMasterItem r = this.svc.master(id);
        if (r == null || !MOD.equals(r.getModule())) return backUrl;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        for (BlimsMasterItem f : files(id)) this.svc.deleteMaster(f.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Standar dihapus dari daftar.");
        return backUrl;
    }

    /* ================= berkas ================= */
    @PostMapping({"/blims/qms/extstd/{id}/file"})
    public String upload(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                        Principal p, Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/blims/qms/p/standar-eksternal";
        BlimsMasterItem r = this.svc.master(id);
        if (r == null || !MOD.equals(r.getModule())) return backUrl;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        String stored = simpan(file, "extstd", ra);
        if (stored == null) return backUrl;
        this.svc.save(BlimsMasterItem.builder()
                .module(MOD_FILE).parentId(id).code(nz(r.getCode()))
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Berkas standar diunggah.");
        return backUrl;
    }

    @PostMapping({"/blims/qms/extstd/file/{id}/delete"})
    public String deleteFile(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/blims/qms/p/standar-eksternal";
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !MOD_FILE.equals(f.getModule())) return backUrl;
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
