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
 * Dua halaman kategori Method &amp; Standard yang dikelola PER PARAMETER UJI:
 *
 *   - Validasi &amp; Verifikasi Metode  (/blims/qms/p/validasi-metode, jenis "vv")
 *   - Estimasi Ketidakpastian        (/blims/qms/p/ketidakpastian,    jenis "kp")
 *
 * Keduanya berbagi bentuk yang sama — daftar parameter uji, lalu rekaman per
 * parameter — hanya kolomnya yang berbeda, jadi satu controller + satu pasang
 * template dipakai bersama dengan definisi kolom per jenis.
 *
 * Daftar parameternya BUKAN data karangan: diambil dari master parameter uji
 * yang sudah dipakai module Laboratory Data (blims_master_item, module "TEST" —
 * code, name, c4=satuan, num1/num2=batas spesifikasi). Rekamannya sendiri mulai
 * KOSONG; angka validasi/ketidakpastian hanya boleh diisi oleh laboratorium.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_VV / QMS_KP      : satu baris = satu rekaman. code=kode parameter,
 *                          name=judul/uraian, c1..c6=kolom sesuai jenis (lihat
 *                          KOLOM di bawah), description=keterangan.
 *   QMS_VVFILE/QMS_KPFILE: berkas lampiran. parentId=id rekaman, code=kode
 *                          parameter, c1=berkas tersimpan, name=berkas asli,
 *                          c3=diunggah oleh, c4=waktu.
 */
@Controller
public class BlimsQmsVvController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    /** definisi satu kolom rekaman: field c1..c6 / pilihan / lebar tabel */
    static final class Kol {
        final String field, label, opsi, lebar;
        Kol(String field, String label, String opsi, String lebar) {
            this.field = field; this.label = label; this.opsi = opsi; this.lebar = lebar;
        }
        public String getField() { return field; }
        public String getLabel() { return label; }
        /** daftar pilihan dipisah "|", kosong berarti input teks bebas */
        public String getOpsi() { return opsi; }
        public List<String> getOpsiList() {
            List<String> out = new ArrayList<>();
            if (!opsi.isEmpty()) for (String s : opsi.split("\\|")) out.add(s);
            return out;
        }
        public String getLebar() { return lebar; }
    }

    /** satu jenis halaman: slug menu, judul, module penyimpanan, kolom */
    static final class Jenis {
        final String kunci, slug, judul, sub, module, modFile;
        /** kolom yang dipakai sebagai tanggal & ringkasan di daftar parameter */
        String tglField = "c1", ringkasField = "c1";
        final List<Kol> kolom = new ArrayList<>();
        Jenis(String kunci, String slug, String judul, String sub, String module, String modFile) {
            this.kunci = kunci; this.slug = slug; this.judul = judul;
            this.sub = sub; this.module = module; this.modFile = modFile;
        }
        public String getKunci() { return kunci; }
        public String getSlug() { return slug; }
        public String getJudul() { return judul; }
        public String getSub() { return sub; }
        public List<Kol> getKolom() { return kolom; }
        /** label kolom ringkasan, untuk header tabel daftar parameter */
        public String getRingkasLabel() {
            for (Kol k : kolom) if (k.field.equals(ringkasField)) return k.label;
            return "Ringkasan";
        }
    }

    static final Map<String, Jenis> JENIS = new LinkedHashMap<>();
    static {
        Jenis vv = new Jenis("vv", "validasi-metode", "Validasi & Verifikasi Metode",
                "Rekaman validasi (metode tidak baku / modifikasi) dan verifikasi "
                        + "(metode baku) untuk tiap parameter uji.",
                "QMS_VV", "QMS_VVFILE");
        vv.kolom.add(new Kol("c1", "Jenis", "Validasi|Verifikasi", "104px"));
        vv.kolom.add(new Kol("c2", "No. Dokumen", "", "170px"));
        vv.kolom.add(new Kol("c3", "Tanggal", "", "106px"));
        vv.kolom.add(new Kol("c4", "Pelaksana", "", "140px"));
        vv.kolom.add(new Kol("c5", "Kesimpulan", "Memenuhi|Tidak Memenuhi|Dalam Proses", "128px"));
        vv.kolom.add(new Kol("c6", "Metode Acuan", "", "150px"));
        vv.tglField = "c3"; vv.ringkasField = "c5";
        JENIS.put("vv", vv);

        Jenis kp = new Jenis("kp", "ketidakpastian", "Estimasi Ketidakpastian",
                "Rekaman estimasi ketidakpastian pengukuran per parameter uji "
                        + "(ketidakpastian baku gabungan, diperluas, dan faktor cakupannya).",
                "QMS_KP", "QMS_KPFILE");
        kp.kolom.add(new Kol("c1", "Tanggal Estimasi", "", "118px"));
        kp.kolom.add(new Kol("c2", "No. Dokumen", "", "160px"));
        kp.kolom.add(new Kol("c3", "u (baku gabungan)", "", "132px"));
        kp.kolom.add(new Kol("c4", "U (diperluas)", "", "124px"));
        kp.kolom.add(new Kol("c5", "Faktor Cakupan k", "", "124px"));
        kp.kolom.add(new Kol("c6", "Satuan", "", "92px"));
        kp.tglField = "c1"; kp.ringkasField = "c4";
        JENIS.put("kp", kp);
    }

    private final BlimsService svc;

    public BlimsQmsVvController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private void shell(Model model, Authentication auth, Jenis j) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "method");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("j", j);
        model.addAttribute("kunci", j.kunci);
        model.addAttribute("slug", j.slug);
        model.addAttribute("judul", j.judul);
        model.addAttribute("subJudul", j.sub);
        model.addAttribute("kolom", j.kolom);
    }

    /** rekaman satu parameter (atau semua bila kode null), terbaru di atas */
    private List<BlimsMasterItem> recs(Jenis j, String kodeParam) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem r : this.svc.masters(j.module)) {
            if (kodeParam != null && !kodeParam.equalsIgnoreCase(nz(r.getCode()))) continue;
            out.add(r);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC3()) + nz(x.getC1())).reversed());
        return out;
    }

    private List<BlimsMasterItem> files(Jenis j, Long recId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.masters(j.modFile)) {
            if (recId != null && !recId.equals(f.getParentId())) continue;
            out.add(f);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    /* ================= daftar parameter ================= */
    @GetMapping({"/blims/qms/p/validasi-metode"})
    public String indexVv(@RequestParam(required = false) String q, Model model, Authentication auth) {
        return index(JENIS.get("vv"), q, model, auth);
    }

    @GetMapping({"/blims/qms/p/ketidakpastian"})
    public String indexKp(@RequestParam(required = false) String q, Model model, Authentication auth) {
        return index(JENIS.get("kp"), q, model, auth);
    }

    private String index(Jenis j, String q, Model model, Authentication auth) {
        shell(model, auth, j);
        String cari = nz(q).toLowerCase(Locale.ROOT);
        List<BlimsMasterItem> semua = recs(j, null);
        List<Map<String, Object>> rows = new ArrayList<>();
        int adaRekaman = 0;
        for (BlimsMasterItem t : this.svc.masters("TEST")) {
            String kode = nz(t.getCode());
            if (kode.isEmpty()) continue;
            /* Parameter yang dinonaktifkan lewat Administration > Master Parameter
               tidak ikut ditampilkan di daftar ini. Rekaman yang sudah ada TIDAK
               hilang -- halaman detailnya tetap bisa dibuka lewat kodenya. */
            if (!BlimsParamAdminController.aktif(t)) continue;
            if (!cari.isEmpty()
                    && !kode.toLowerCase(Locale.ROOT).contains(cari)
                    && !nz(t.getName()).toLowerCase(Locale.ROOT).contains(cari)) continue;
            int n = 0;
            BlimsMasterItem terbaru = null;
            for (BlimsMasterItem r : semua) {
                if (!kode.equalsIgnoreCase(nz(r.getCode()))) continue;
                n++;
                if (terbaru == null) terbaru = r;
            }
            if (n > 0) adaRekaman++;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kode", kode);
            m.put("nama", nz(t.getName()).isEmpty() ? kode : t.getName());
            m.put("satuan", nz(t.getC4()));
            m.put("jumlah", n);
            m.put("judulTerbaru", terbaru == null ? "" : nz(terbaru.getName()));
            m.put("tglTerbaru", field(terbaru, j.tglField));
            m.put("ringkas", field(terbaru, j.ringkasField));
            rows.add(m);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("totalParam", rows.size());
        model.addAttribute("totalRekaman", semua.size());
        model.addAttribute("paramBerekaman", adaRekaman);
        return "blims/qms-vv";
    }

    /* ================= rekaman satu parameter ================= */
    @GetMapping({"/blims/qms/vv/{kunci}/{kode}"})
    public String detail(@PathVariable String kunci, @PathVariable String kode,
                         @RequestParam(required = false) Long edit,
                         Model model, Authentication auth) {
        Jenis j = JENIS.get(nz(kunci).toLowerCase(Locale.ROOT));
        if (j == null) return "redirect:/blims/qms/c/method";
        String kp = nz(kode);
        BlimsMasterItem param = null;
        for (BlimsMasterItem t : this.svc.masters("TEST"))
            if (kp.equalsIgnoreCase(nz(t.getCode()))) { param = t; break; }
        if (param == null) return "redirect:/blims/qms/p/" + j.slug;

        shell(model, auth, j);
        model.addAttribute("kodeParam", nz(param.getCode()));
        model.addAttribute("namaParam", nz(param.getName()).isEmpty() ? param.getCode() : param.getName());
        model.addAttribute("satuanParam", nz(param.getC4()));

        List<Map<String, Object>> rows = new ArrayList<>();
        BlimsMasterItem sedangEdit = null;
        for (BlimsMasterItem r : recs(j, nz(param.getCode()))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("judul", nz(r.getName()));
            m.put("ket", nz(r.getDescription()));
            Map<String, String> nilai = new LinkedHashMap<>();
            nilai.put("c1", nz(r.getC1())); nilai.put("c2", nz(r.getC2()));
            nilai.put("c3", nz(r.getC3())); nilai.put("c4", nz(r.getC4()));
            nilai.put("c5", nz(r.getC5())); nilai.put("c6", nz(r.getC6()));
            m.put("nilai", nilai);
            m.put("berkas", files(j, r.getId()));
            rows.add(m);
            if (edit != null && edit.equals(r.getId())) sedangEdit = r;
        }
        model.addAttribute("rows", rows);
        model.addAttribute("edit", sedangEdit);
        Map<String, String> editNilai = new LinkedHashMap<>();
        if (sedangEdit != null) {
            editNilai.put("c1", nz(sedangEdit.getC1())); editNilai.put("c2", nz(sedangEdit.getC2()));
            editNilai.put("c3", nz(sedangEdit.getC3())); editNilai.put("c4", nz(sedangEdit.getC4()));
            editNilai.put("c5", nz(sedangEdit.getC5())); editNilai.put("c6", nz(sedangEdit.getC6()));
        }
        model.addAttribute("editNilai", editNilai);
        return "blims/qms-vv-detail";
    }

    /* ================= simpan (tambah / ubah) ================= */
    @PostMapping({"/blims/qms/vv/{kunci}/{kode}/save"})
    public String save(@PathVariable String kunci, @PathVariable String kode,
                       @RequestParam(required = false) Long id,
                       @RequestParam(required = false) String judul,
                       @RequestParam(required = false) String c1,
                       @RequestParam(required = false) String c2,
                       @RequestParam(required = false) String c3,
                       @RequestParam(required = false) String c4,
                       @RequestParam(required = false) String c5,
                       @RequestParam(required = false) String c6,
                       @RequestParam(required = false) String ket,
                       Authentication auth, RedirectAttributes ra) {
        Jenis j = JENIS.get(nz(kunci).toLowerCase(Locale.ROOT));
        if (j == null) return "redirect:/blims/qms/c/method";
        String backUrl = "redirect:/blims/qms/vv/" + j.kunci + "/" + nz(kode);
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        if (nz(judul).isEmpty()) {
            ra.addFlashAttribute("err", "Judul / uraian wajib diisi.");
            return backUrl;
        }
        BlimsMasterItem r;
        if (id != null) {
            r = this.svc.master(id);
            if (r == null || !j.module.equals(r.getModule())) {
                ra.addFlashAttribute("err", "Rekaman tidak ditemukan.");
                return backUrl;
            }
        } else {
            r = BlimsMasterItem.builder().module(j.module).code(nz(kode)).status("Active").build();
        }
        r.setName(nz(judul));
        r.setC1(nz(c1)); r.setC2(nz(c2)); r.setC3(nz(c3));
        r.setC4(nz(c4)); r.setC5(nz(c5)); r.setC6(nz(c6));
        r.setDescription(nz(ket));
        this.svc.save(r);
        ra.addFlashAttribute("msg", id != null ? "Rekaman diperbarui." : "Rekaman ditambahkan.");
        return backUrl;
    }

    @PostMapping({"/blims/qms/vv/{kunci}/rec/{id}/delete"})
    public String delete(@PathVariable String kunci, @PathVariable Long id,
                         Authentication auth, RedirectAttributes ra) {
        Jenis j = JENIS.get(nz(kunci).toLowerCase(Locale.ROOT));
        if (j == null) return "redirect:/blims/qms/c/method";
        BlimsMasterItem r = this.svc.master(id);
        if (r == null || !j.module.equals(r.getModule())) return "redirect:/blims/qms/p/" + j.slug;
        String backUrl = "redirect:/blims/qms/vv/" + j.kunci + "/" + nz(r.getCode());
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        for (BlimsMasterItem f : files(j, id)) this.svc.deleteMaster(f.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Rekaman dihapus.");
        return backUrl;
    }

    /* ================= berkas lampiran rekaman ================= */
    @PostMapping({"/blims/qms/vv/{kunci}/rec/{id}/file"})
    public String upload(@PathVariable String kunci, @PathVariable Long id,
                         @RequestParam("file") MultipartFile file,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        Jenis j = JENIS.get(nz(kunci).toLowerCase(Locale.ROOT));
        if (j == null) return "redirect:/blims/qms/c/method";
        BlimsMasterItem r = this.svc.master(id);
        if (r == null || !j.module.equals(r.getModule())) return "redirect:/blims/qms/p/" + j.slug;
        String backUrl = "redirect:/blims/qms/vv/" + j.kunci + "/" + nz(r.getCode());
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        String stored = simpan(file, j.kunci, ra);
        if (stored == null) return backUrl;
        this.svc.save(BlimsMasterItem.builder()
                .module(j.modFile).parentId(id).code(nz(r.getCode()))
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Berkas diunggah.");
        return backUrl;
    }

    @PostMapping({"/blims/qms/vv/{kunci}/file/{id}/delete"})
    public String deleteFile(@PathVariable String kunci, @PathVariable Long id,
                             Authentication auth, RedirectAttributes ra) {
        Jenis j = JENIS.get(nz(kunci).toLowerCase(Locale.ROOT));
        if (j == null) return "redirect:/blims/qms/c/method";
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !j.modFile.equals(f.getModule())) return "redirect:/blims/qms/p/" + j.slug;
        String backUrl = "redirect:/blims/qms/vv/" + j.kunci + "/" + nz(f.getCode());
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

    /** baca kolom c1..c6 berdasarkan namanya (dipakai untuk kolom ringkasan per jenis) */
    private static String field(BlimsMasterItem r, String f) {
        if (r == null) return "";
        switch (f) {
            case "c1": return nz(r.getC1());
            case "c2": return nz(r.getC2());
            case "c3": return nz(r.getC3());
            case "c4": return nz(r.getC4());
            case "c5": return nz(r.getC5());
            case "c6": return nz(r.getC6());
            default:   return "";
        }
    }
}
