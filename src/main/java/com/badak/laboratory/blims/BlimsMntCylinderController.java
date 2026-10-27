package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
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
 * Bomb Cylinder Monitoring (26 Okt 2026) - menu ke-5 Maintenance &amp; Calibration.
 *
 * <p>Katalog bergambar seperti Register Alat; di detail tiap silinder ada riwayat
 * inspeksi ketebalan dinding mengikuti lembar kerja Lab (S1-S3 titik A-D, ketebalan
 * minimum, ketebalan brosur Swagelok, Thickness Result, Shell, boroscope, Final
 * Result) ditambah Tanggal dan unggah report.
 *
 * <p>TANPA tabel baru - blims_master_item:
 * <pre>
 *   MNT_CYL     : code=Unique Number, name=Cylinder Number, c1=Volume,
 *                 c2=Rating Pressure, c3=Brand, c4=Jenis Sample, c5=Fluida,
 *                 description=keterangan
 *   MNT_CYLINSP : parentId=silinder, c1=tanggal (yyyy-MM-dd), c2=12 ketebalan
 *                 "S1A;S1B;..;S3D" (mm, titik desimal), num1=ketebalan brosur (mm),
 *                 c3=Shell (Good/Not Good), c4=hasil boroscope, description=catatan
 *   MNT_FILE    : code=CYL c2=FOTO (foto silinder) | code=CYLINSP (report inspeksi)
 * </pre>
 * Berkas disajikan lewat /mnt/file/{id} milik {@link BlimsMntController}.
 */
@Controller
public class BlimsMntCylinderController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/mnt/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    static final String M_CYL = "MNT_CYL";
    static final String M_INSP = "MNT_CYLINSP";
    static final String M_FILE = BlimsMntController.M_FILE;

    /** Urutan titik ukur, sama dengan kolom lembar kerja Lab. */
    static final List<String> TITIK = Arrays.asList(
            "S1 A", "S1 B", "S1 C", "S1 D",
            "S2 A", "S2 B", "S2 C", "S2 D",
            "S3 A", "S3 B", "S3 C", "S3 D");
    static final List<String> HASIL = Arrays.asList("Good", "Not Good");

    private final BlimsService svc;

    public BlimsMntCylinderController(BlimsService svc) {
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
        model.addAttribute("activeCat", "maintenance-manpower");
        model.addAttribute("active", "cylinder");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("titik", TITIK);
        model.addAttribute("hasilOpsi", HASIL);
    }

    /* ==================================================================
       data
       ================================================================== */

    private List<BlimsMasterItem> silinder() {
        List<BlimsMasterItem> out = new ArrayList<>(this.svc.masters(M_CYL));
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getCode()).toUpperCase(Locale.ROOT)));
        return out;
    }

    /** inspeksi satu silinder, terbaru di atas */
    private List<BlimsMasterItem> inspeksi(Long cylId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem r : this.svc.masters(M_INSP))
            if (cylId.equals(r.getParentId())) out.add(r);
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC1()))
                .thenComparing(x -> x.getId() == null ? 0L : x.getId()).reversed());
        return out;
    }

    private List<BlimsMasterItem> berkas(String jenis, Long indukId) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : this.svc.masters(M_FILE)) {
            if (!jenis.equalsIgnoreCase(nz(f.getCode()))) continue;
            if (!indukId.equals(f.getParentId())) continue;
            out.add(f);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    private BlimsMasterItem foto(Long cylId) {
        for (BlimsMasterItem f : berkas("CYL", cylId))
            if ("FOTO".equalsIgnoreCase(nz(f.getC2()))) return f;
        return null;
    }

    /* ==================================================================
       perhitungan (lembar kerja Lab)
       ================================================================== */

    /** "2,5" / "2.5" -> 2.5; kosong/tak terbaca -> null */
    static Double angka(String s) {
        String v = nz(s).replace(',', '.');
        if (v.isEmpty()) return null;
        try { return Double.valueOf(v); } catch (NumberFormatException e) { return null; }
    }

    /** 2.50 -> "2.5", 2.0 -> "2" (tampilan seperti lembar kerja) */
    static String fmt(Double d) {
        if (d == null) return "";
        String s = String.format(Locale.ROOT, "%.3f", d);
        s = s.replaceAll("0+$", "");
        return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
    }

    /** 12 nilai ketebalan dari c2; slot kosong = null */
    static List<Double> nilai(String c2) {
        String[] b = nz(c2).split(";", -1);
        List<Double> out = new ArrayList<>();
        for (int i = 0; i < TITIK.size(); i++) out.add(i < b.length ? angka(b[i]) : null);
        return out;
    }

    /** Minimal Thickness = nilai terkecil dari titik yang terisi */
    static Double minimum(List<Double> v) {
        Double m = null;
        for (Double d : v) if (d != null && (m == null || d < m)) m = d;
        return m;
    }

    /**
     * Thickness Result: Good bila ketebalan minimum MELEBIHI ketebalan brosur.
     * Sama dengan dibatas (2,4 vs 2,4) = Not Good, sesuai contoh lembar kerja Lab.
     */
    static String hasilTebal(Double min, Double brosur) {
        if (min == null || brosur == null) return "";
        return min > brosur ? "Good" : "Not Good";
    }

    /** Final Result: Good hanya bila Thickness Result DAN Shell sama-sama Good. */
    static String hasilAkhir(String tebal, String shell) {
        if (nz(tebal).isEmpty() || nz(shell).isEmpty()) return "";
        return "Good".equalsIgnoreCase(tebal) && "Good".equalsIgnoreCase(nz(shell)) ? "Good" : "Not Good";
    }

    private Map<String, Object> barisInspeksi(BlimsMasterItem r) {
        Map<String, Object> m = new LinkedHashMap<>();
        List<Double> v = nilai(r.getC2());
        List<String> tampil = new ArrayList<>();
        for (Double d : v) tampil.add(fmt(d));
        Double min = minimum(v);
        String tebal = hasilTebal(min, r.getNum1());
        m.put("id", r.getId());
        m.put("tgl", nz(r.getC1()));
        m.put("nilai", tampil);
        m.put("nilaiMentah", nz(r.getC2()));
        m.put("min", fmt(min));
        m.put("brosur", fmt(r.getNum1()));
        m.put("tebal", tebal);
        m.put("shell", nz(r.getC3()));
        m.put("boroscope", nz(r.getC4()));
        m.put("akhir", hasilAkhir(tebal, r.getC3()));
        m.put("catatan", nz(r.getDescription()));
        List<BlimsMasterItem> rep = berkas("CYLINSP", r.getId());
        m.put("report", rep.isEmpty() ? null : rep.get(0));
        return m;
    }

    private Map<String, Object> ringkas(BlimsMasterItem c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("unik", nz(c.getCode()));
        m.put("nomor", nz(c.getName()));
        m.put("volume", nz(c.getC1()));
        m.put("rating", nz(c.getC2()));
        m.put("brand", nz(c.getC3()));
        m.put("jenis", nz(c.getC4()));
        m.put("fluida", nz(c.getC5()));
        m.put("ket", nz(c.getDescription()));
        BlimsMasterItem f = foto(c.getId());
        m.put("fotoId", f == null ? null : f.getId());
        List<BlimsMasterItem> ins = inspeksi(c.getId());
        Map<String, Object> akhir = ins.isEmpty() ? null : barisInspeksi(ins.get(0));
        m.put("jumlahInspeksi", ins.size());
        m.put("tglInspeksi", akhir == null ? "" : akhir.get("tgl"));
        String hasil = akhir == null ? "" : String.valueOf(akhir.get("akhir"));
        m.put("hasil", hasil.isEmpty() ? "Belum Diinspeksi" : hasil);
        return m;
    }

    /* ==================================================================
       katalog
       ================================================================== */

    @GetMapping({"/mnt/cylinder"})
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(required = false) String hasil,
                       @RequestParam(required = false) Long edit,
                       Model model, Authentication auth) {
        shell(model, auth);
        String cari = nz(q).toLowerCase(Locale.ROOT);
        List<Map<String, Object>> rows = new ArrayList<>();
        BlimsMasterItem sedangEdit = null;
        List<BlimsMasterItem> semua = silinder();
        for (BlimsMasterItem c : semua) {
            if (edit != null && edit.equals(c.getId())) sedangEdit = c;
            if (!cari.isEmpty()) {
                String gabung = (nz(c.getCode()) + " " + nz(c.getName()) + " " + nz(c.getC3()) + " "
                        + nz(c.getC4()) + " " + nz(c.getC5())).toLowerCase(Locale.ROOT);
                if (!gabung.contains(cari)) continue;
            }
            Map<String, Object> r = ringkas(c);
            if (!nz(hasil).isEmpty() && !nz(hasil).equalsIgnoreCase(String.valueOf(r.get("hasil")))) continue;
            rows.add(r);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("q", nz(q));
        model.addAttribute("hasil", nz(hasil));
        model.addAttribute("hasilFilter", Arrays.asList("Good", "Not Good", "Belum Diinspeksi"));
        model.addAttribute("total", semua.size());
        model.addAttribute("edit", sedangEdit);
        return "blims/mnt-cylinder";
    }

    @GetMapping({"/mnt/cylinder/{id}"})
    public String detail(@PathVariable Long id, @RequestParam(required = false) Long ubah,
                         Model model, Authentication auth) {
        BlimsMasterItem c = this.svc.master(id);
        if (c == null || !M_CYL.equals(c.getModule())) return "redirect:/mnt/cylinder";
        shell(model, auth);
        model.addAttribute("c", ringkas(c));
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Object> sedangUbah = null;
        for (BlimsMasterItem r : inspeksi(id)) {
            Map<String, Object> b = barisInspeksi(r);
            if (ubah != null && ubah.equals(r.getId())) sedangUbah = b;
            rows.add(b);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("ubah", sedangUbah);
        model.addAttribute("hariIni", java.time.LocalDate.now().toString());
        /* brosur terakhir dipakai sebagai nilai awal formulir - biasanya sama */
        model.addAttribute("brosurAwal", rows.isEmpty() ? "" : rows.get(0).get("brosur"));
        return "blims/mnt-cylinder-detail";
    }

    /* ==================================================================
       simpan / hapus silinder
       ================================================================== */

    @PostMapping({"/mnt/cylinder/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String unik,
                       @RequestParam(required = false) String nomor,
                       @RequestParam(required = false) String volume,
                       @RequestParam(required = false) String rating,
                       @RequestParam(required = false) String brand,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String fluida,
                       @RequestParam(required = false) String ket,
                       Authentication auth, RedirectAttributes ra) {
        String daftar = "redirect:/mnt/cylinder";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return daftar; }
        if (nz(unik).isEmpty()) { ra.addFlashAttribute("err", "Unique Number wajib diisi."); return daftar; }
        for (BlimsMasterItem x : silinder()) {
            if (nz(unik).equalsIgnoreCase(nz(x.getCode())) && !x.getId().equals(id)) {
                ra.addFlashAttribute("err", "Unique Number " + nz(unik) + " sudah terdaftar.");
                return daftar;
            }
        }
        BlimsMasterItem c;
        if (id != null) {
            c = this.svc.master(id);
            if (c == null || !M_CYL.equals(c.getModule())) {
                ra.addFlashAttribute("err", "Silinder tidak ditemukan.");
                return daftar;
            }
        } else {
            c = BlimsMasterItem.builder().module(M_CYL).status("Active").build();
        }
        c.setCode(nz(unik));
        c.setName(nz(nomor));
        c.setC1(nz(volume));
        c.setC2(nz(rating));
        c.setC3(nz(brand));
        c.setC4(nz(jenis));
        c.setC5(nz(fluida));
        c.setDescription(nz(ket));
        BlimsMasterItem tersimpan = this.svc.save(c);
        ra.addFlashAttribute("msg", id != null
                ? "Silinder " + nz(unik) + " diperbarui."
                : "Silinder " + nz(unik) + " ditambahkan.");
        return tersimpan != null ? "redirect:/mnt/cylinder/" + tersimpan.getId() : daftar;
    }

    @PostMapping({"/mnt/cylinder/{id}/delete"})
    public String delete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String daftar = "redirect:/mnt/cylinder";
        BlimsMasterItem c = this.svc.master(id);
        if (c == null || !M_CYL.equals(c.getModule())) return daftar;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return daftar; }
        for (BlimsMasterItem r : inspeksi(id)) {
            for (BlimsMasterItem f : berkas("CYLINSP", r.getId())) this.svc.deleteMaster(f.getId());
            this.svc.deleteMaster(r.getId());
        }
        for (BlimsMasterItem f : berkas("CYL", id)) this.svc.deleteMaster(f.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Silinder " + nz(c.getCode()) + " beserta riwayat inspeksinya dihapus.");
        return daftar;
    }

    /** Foto silinder; back=detail kembali ke halaman detail, selain itu ke katalog */
    @PostMapping({"/mnt/cylinder/{id}/foto"})
    public String foto(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                       @RequestParam(required = false) String back,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem c = this.svc.master(id);
        if (c == null || !M_CYL.equals(c.getModule())) return "redirect:/mnt/cylinder";
        String kembali = "detail".equals(back) ? "redirect:/mnt/cylinder/" + id : "redirect:/mnt/cylinder#cyl-" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return kembali; }
        if (!gambar(file)) { ra.addFlashAttribute("err", "Foto harus berupa JPG atau PNG."); return kembali; }
        String stored = simpan(file, "mnt-cyl", ra);
        if (stored == null) return kembali;
        catatBerkas(id, "CYL", "FOTO", file, stored, p);
        ra.addFlashAttribute("msg", "Foto silinder diunggah.");
        return kembali;
    }

    /* ==================================================================
       inspeksi
       ================================================================== */

    @PostMapping({"/mnt/cylinder/{id}/inspeksi/save"})
    public String inspeksiSave(@PathVariable Long id,
                               @RequestParam(required = false) Long inspId,
                               @RequestParam(required = false) String tgl,
                               @RequestParam(required = false) List<String> t,
                               @RequestParam(required = false) String brosur,
                               @RequestParam(required = false) String shell,
                               @RequestParam(required = false) String boroscope,
                               @RequestParam(required = false) String catatan,
                               @RequestParam(value = "file", required = false) MultipartFile file,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem c = this.svc.master(id);
        if (c == null || !M_CYL.equals(c.getModule())) return "redirect:/mnt/cylinder";
        String kembali = "redirect:/mnt/cylinder/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return kembali; }
        if (BlimsMntController.tgl(tgl) == null || BlimsMntController.tanggalSalah(tgl)) {
            ra.addFlashAttribute("err", "Tanggal inspeksi wajib diisi dengan benar.");
            return kembali;
        }
        List<String> isi = new ArrayList<>();
        boolean adaNilai = false;
        for (int i = 0; i < TITIK.size(); i++) {
            String mentah = t != null && i < t.size() ? nz(t.get(i)) : "";
            Double d = angka(mentah);
            if (!mentah.isEmpty() && d == null) {
                ra.addFlashAttribute("err", "Nilai " + TITIK.get(i) + " bukan angka: " + mentah);
                return kembali;
            }
            if (d != null) adaNilai = true;
            isi.add(fmt(d));
        }
        if (!adaNilai) { ra.addFlashAttribute("err", "Isi minimal satu nilai ketebalan."); return kembali; }
        Double br = angka(brosur);
        if (!nz(brosur).isEmpty() && br == null) {
            ra.addFlashAttribute("err", "Ketebalan brosur bukan angka: " + nz(brosur));
            return kembali;
        }
        if (file != null && !file.isEmpty() && !dokumen(file)) {
            ra.addFlashAttribute("err", "Report harus PDF, DOC(X), XLS(X), JPG, atau PNG.");
            return kembali;
        }
        BlimsMasterItem r;
        if (inspId != null) {
            r = this.svc.master(inspId);
            if (r == null || !M_INSP.equals(r.getModule()) || !id.equals(r.getParentId())) {
                ra.addFlashAttribute("err", "Data inspeksi tidak ditemukan.");
                return kembali;
            }
        } else {
            r = BlimsMasterItem.builder().module(M_INSP).parentId(id).status("Active").build();
        }
        r.setC1(BlimsMntController.tgl(tgl).toString());
        r.setC2(String.join(";", isi));
        r.setNum1(br);
        r.setC3(HASIL.contains(nz(shell)) ? nz(shell) : "");
        r.setC4(nz(boroscope));
        r.setDescription(nz(catatan));
        BlimsMasterItem tersimpan = this.svc.save(r);
        String pesan = inspId != null ? "Data inspeksi diperbarui." : "Data inspeksi ditambahkan.";
        if (file != null && !file.isEmpty() && tersimpan != null) {
            String stored = simpan(file, "mnt-cylinsp", ra);
            if (stored == null) return kembali;
            catatBerkas(tersimpan.getId(), "CYLINSP", "REPORT", file, stored, p);
            pesan += " Report diunggah.";
        }
        ra.addFlashAttribute("msg", pesan);
        return kembali;
    }

    @PostMapping({"/mnt/cylinder/inspeksi/{iid}/report"})
    public String report(@PathVariable Long iid, @RequestParam("file") MultipartFile file,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem r = this.svc.master(iid);
        if (r == null || !M_INSP.equals(r.getModule())) return "redirect:/mnt/cylinder";
        String kembali = "redirect:/mnt/cylinder/" + r.getParentId();
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return kembali; }
        if (!dokumen(file)) {
            ra.addFlashAttribute("err", "Report harus PDF, DOC(X), XLS(X), JPG, atau PNG.");
            return kembali;
        }
        String stored = simpan(file, "mnt-cylinsp", ra);
        if (stored == null) return kembali;
        catatBerkas(iid, "CYLINSP", "REPORT", file, stored, p);
        ra.addFlashAttribute("msg", "Report inspeksi diunggah.");
        return kembali;
    }

    @PostMapping({"/mnt/cylinder/inspeksi/{iid}/delete"})
    public String inspeksiDelete(@PathVariable Long iid, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem r = this.svc.master(iid);
        if (r == null || !M_INSP.equals(r.getModule())) return "redirect:/mnt/cylinder";
        String kembali = "redirect:/mnt/cylinder/" + r.getParentId();
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return kembali; }
        for (BlimsMasterItem f : berkas("CYLINSP", iid)) this.svc.deleteMaster(f.getId());
        this.svc.deleteMaster(iid);
        ra.addFlashAttribute("msg", "Data inspeksi dihapus.");
        return kembali;
    }

    /** Hapus report inspeksi (berkas CYLINSP saja; foto dihapus dengan mengganti). */
    @PostMapping({"/mnt/cylinder/file/{fid}/delete"})
    public String fileDelete(@PathVariable Long fid, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem f = this.svc.master(fid);
        if (f == null || !M_FILE.equals(f.getModule()) || !"CYLINSP".equalsIgnoreCase(nz(f.getCode())))
            return "redirect:/mnt/cylinder";
        BlimsMasterItem r = f.getParentId() == null ? null : this.svc.master(f.getParentId());
        String kembali = r == null ? "redirect:/mnt/cylinder" : "redirect:/mnt/cylinder/" + r.getParentId();
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return kembali; }
        this.svc.deleteMaster(fid);
        ra.addFlashAttribute("msg", "Report dihapus.");
        return kembali;
    }

    /* ==================================================================
       util berkas
       ================================================================== */

    private void catatBerkas(Long indukId, String jenis, String sub, MultipartFile file, String stored, Principal p) {
        this.svc.save(BlimsMasterItem.builder()
                .module(M_FILE).parentId(indukId).code(jenis).c2(sub)
                .name(file.getOriginalFilename()).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(STAMP))
                .status("Active").build());
    }

    private static String ekstensi(MultipartFile f) {
        String n = f == null || f.getOriginalFilename() == null ? "" : f.getOriginalFilename().toLowerCase(Locale.ROOT);
        return n.contains(".") ? n.substring(n.lastIndexOf('.')) : "";
    }

    private static boolean gambar(MultipartFile f) {
        return Arrays.asList(".jpg", ".jpeg", ".png").contains(ekstensi(f));
    }

    private static boolean dokumen(MultipartFile f) {
        return Arrays.asList(".pdf", ".doc", ".docx", ".xls", ".xlsx", ".jpg", ".jpeg", ".png").contains(ekstensi(f));
    }

    private static String simpan(MultipartFile file, String prefix, RedirectAttributes ra) {
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return null; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return null; }
        try {
            Files.createDirectories(Paths.get(DIR));
            String stored = prefix + "-" + System.currentTimeMillis() + ekstensi(file).replaceAll("[^a-z0-9.]", "");
            file.transferTo(new File(DIR + stored));
            return stored;
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return null;
        }
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
