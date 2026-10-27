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
 * Result) ditambah Tanggal, unggah report, dan foto boroscope.
 *
 * <p>27-10: kolom mengikuti "Bomb Cylinder.xlsx" Lab (termasuk kolom E-G yang
 * sebelumnya tersembunyi). Cylinder Number = kunci (unik, 1..205); Unique Number
 * (cap DOT) boleh kembar antar silinder. Isi awal dari {@link BlimsMntCylinderSeeder}.
 *
 * <p>TANPA tabel baru - blims_master_item:
 * <pre>
 *   MNT_CYL     : name=Cylinder Number (kunci), code=Unique Number (cap DOT),
 *                 c1=Volume, c2=Rating Pressure, c3=Brand, c4=Jenis Sample, c5=Fluida,
 *                 c6=Unique Number (pendek), c7=Kode Unik Final,
 *                 c8=Thickness Inspection, c9=Boroscope Inspection (Done/kosong),
 *                 description=Keterangan (lokasi)
 *   MNT_CYLINSP : parentId=silinder, c1=tanggal (yyyy-MM-dd; kosong = dari Excel),
 *                 c2=12 ketebalan "S1A;S1B;..;S3D" (mm, titik desimal),
 *                 num1=ketebalan brosur (mm), c3=Shell (Good/Bulging/Dent/Not Good),
 *                 c4=tautan boroscope lama (Excel), c5=Thickness Result manual,
 *                 c6=Final Result salinan Excel, c7=sumber ("EXCEL"), description=catatan
 *   MNT_FILE    : code=CYL c2=FOTO (foto silinder)
 *                 code=CYLINSP c2=REPORT (report inspeksi) | c2=BOROSCOPE (foto boroscope)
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
    /** Shell sesuai isi Excel Lab; selain Good berarti Final Result Not Good. */
    static final List<String> SHELL = Arrays.asList("Good", "Bulging", "Dent", "Not Good");
    static final List<String> STATUS = Arrays.asList("Done");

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
        model.addAttribute("shellOpsi", SHELL);
        model.addAttribute("statusOpsi", STATUS);
    }

    /* ==================================================================
       data
       ================================================================== */

    private List<BlimsMasterItem> silinder() {
        List<BlimsMasterItem> out = new ArrayList<>(this.svc.masters(M_CYL));
        out.sort(Comparator.comparing((BlimsMasterItem x) -> urutNomor(x.getName()))
                .thenComparing(x -> nz(x.getName()).toUpperCase(Locale.ROOT)));
        return out;
    }

    /** "12" -> 12; nomor bukan angka di belakang */
    static long urutNomor(String s) {
        try { return Long.parseLong(nz(s)); } catch (NumberFormatException e) { return Long.MAX_VALUE; }
    }

    /** inspeksi satu silinder, terbaru di atas */
    private List<BlimsMasterItem> inspeksi(Long cylId) {
        return inspeksi(cylId, this.svc.masters(M_INSP));
    }

    private static List<BlimsMasterItem> inspeksi(Long cylId, List<BlimsMasterItem> semua) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem r : semua)
            if (cylId.equals(r.getParentId())) out.add(r);
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC1()))
                .thenComparing(x -> x.getId() == null ? 0L : x.getId()).reversed());
        return out;
    }

    private List<BlimsMasterItem> berkas(String jenis, Long indukId) {
        return berkas(jenis, indukId, this.svc.masters(M_FILE));
    }

    private static List<BlimsMasterItem> berkas(String jenis, Long indukId, List<BlimsMasterItem> semua) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem f : semua) {
            if (!jenis.equalsIgnoreCase(nz(f.getCode()))) continue;
            if (!indukId.equals(f.getParentId())) continue;
            out.add(f);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return out;
    }

    private static BlimsMasterItem foto(Long cylId, List<BlimsMasterItem> semuaBerkas) {
        for (BlimsMasterItem f : berkas("CYL", cylId, semuaBerkas))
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

    /** nilai hitungan bila bisa dihitung; bila tidak, nilai tersimpan (manual / Excel) */
    static String atau(String hitung, String simpan) {
        return !nz(hitung).isEmpty() ? hitung : (HASIL.contains(nz(simpan)) ? nz(simpan) : "");
    }

    private static Map<String, Object> barisInspeksi(BlimsMasterItem r, List<BlimsMasterItem> semuaBerkas) {
        Map<String, Object> m = new LinkedHashMap<>();
        List<Double> v = nilai(r.getC2());
        List<String> tampil = new ArrayList<>();
        for (Double d : v) tampil.add(fmt(d));
        Double min = minimum(v);
        String tebal = atau(hasilTebal(min, r.getNum1()), r.getC5());
        m.put("id", r.getId());
        m.put("tgl", nz(r.getC1()));
        m.put("nilai", tampil);
        m.put("nilaiMentah", nz(r.getC2()));
        m.put("min", fmt(min));
        m.put("brosur", fmt(r.getNum1()));
        m.put("tebal", tebal);
        m.put("shell", nz(r.getC3()));
        m.put("tebalManual", nz(r.getC5()));
        String link = nz(r.getC4());
        boolean url = link.startsWith("http://") || link.startsWith("https://");
        m.put("boroLink", url ? link : "");
        m.put("boroscope", url ? "" : link);
        m.put("akhir", atau(hasilAkhir(tebal, r.getC3()), r.getC6()));
        m.put("excel", "EXCEL".equals(nz(r.getC7())));
        m.put("catatan", nz(r.getDescription()));
        BlimsMasterItem report = null;
        List<BlimsMasterItem> boro = new ArrayList<>();
        for (BlimsMasterItem f : berkas("CYLINSP", r.getId(), semuaBerkas)) {
            if ("BOROSCOPE".equalsIgnoreCase(nz(f.getC2()))) boro.add(f);
            else if (report == null) report = f;
        }
        m.put("report", report);
        m.put("boroFoto", boro);
        return m;
    }

    private static Map<String, Object> ringkas(BlimsMasterItem c, List<BlimsMasterItem> semuaInsp,
                                               List<BlimsMasterItem> semuaBerkas) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("unik", nz(c.getCode()));
        m.put("nomor", nz(c.getName()));
        m.put("unik2", nz(c.getC6()));
        m.put("kodeFinal", nz(c.getC7()));
        m.put("insTebal", nz(c.getC8()));
        m.put("insBoro", nz(c.getC9()));
        /* judul kartu: nomor silinder + kode yang dipakai Lab sehari-hari */
        String kode = !nz(c.getC7()).isEmpty() ? nz(c.getC7()) : nz(c.getC6());
        m.put("judul", "No. " + (nz(c.getName()).isEmpty() ? "-" : nz(c.getName()))
                + (kode.isEmpty() ? "" : " - " + kode));
        m.put("volume", nz(c.getC1()));
        m.put("rating", nz(c.getC2()));
        m.put("brand", nz(c.getC3()));
        m.put("jenis", nz(c.getC4()));
        m.put("fluida", nz(c.getC5()));
        m.put("ket", nz(c.getDescription()));
        BlimsMasterItem f = foto(c.getId(), semuaBerkas);
        m.put("fotoId", f == null ? null : f.getId());
        List<BlimsMasterItem> ins = inspeksi(c.getId(), semuaInsp);
        Map<String, Object> akhir = ins.isEmpty() ? null : barisInspeksi(ins.get(0), semuaBerkas);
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
        /* sekali ambil untuk semua kartu - katalog berisi ratusan silinder */
        List<BlimsMasterItem> semuaInsp = this.svc.masters(M_INSP);
        List<BlimsMasterItem> semuaBerkas = this.svc.masters(M_FILE);
        for (BlimsMasterItem c : semua) {
            if (edit != null && edit.equals(c.getId())) sedangEdit = c;
            if (!cari.isEmpty()) {
                String gabung = (nz(c.getCode()) + " " + nz(c.getName()) + " " + nz(c.getC1()) + " "
                        + nz(c.getC3()) + " " + nz(c.getC4()) + " " + nz(c.getC5()) + " " + nz(c.getC6()) + " "
                        + nz(c.getC7()) + " " + nz(c.getDescription())).toLowerCase(Locale.ROOT);
                if (!gabung.contains(cari)) continue;
            }
            Map<String, Object> r = ringkas(c, semuaInsp, semuaBerkas);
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
        List<BlimsMasterItem> semuaInsp = this.svc.masters(M_INSP);
        List<BlimsMasterItem> semuaBerkas = this.svc.masters(M_FILE);
        model.addAttribute("c", ringkas(c, semuaInsp, semuaBerkas));
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Object> sedangUbah = null;
        for (BlimsMasterItem r : inspeksi(id, semuaInsp)) {
            Map<String, Object> b = barisInspeksi(r, semuaBerkas);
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
                       @RequestParam String nomor,
                       @RequestParam(required = false) String unik,
                       @RequestParam(required = false) String unik2,
                       @RequestParam(required = false) String kodeFinal,
                       @RequestParam(required = false) String insTebal,
                       @RequestParam(required = false) String insBoro,
                       @RequestParam(required = false) String volume,
                       @RequestParam(required = false) String rating,
                       @RequestParam(required = false) String brand,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String fluida,
                       @RequestParam(required = false) String ket,
                       Authentication auth, RedirectAttributes ra) {
        String daftar = "redirect:/mnt/cylinder";
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return daftar; }
        if (nz(nomor).isEmpty()) { ra.addFlashAttribute("err", "Cylinder Number wajib diisi."); return daftar; }
        for (BlimsMasterItem x : silinder()) {
            if (nz(nomor).equalsIgnoreCase(nz(x.getName())) && !x.getId().equals(id)) {
                ra.addFlashAttribute("err", "Cylinder Number " + nz(nomor) + " sudah terdaftar.");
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
        c.setC6(nz(unik2));
        c.setC7(nz(kodeFinal));
        c.setC8(STATUS.contains(nz(insTebal)) ? nz(insTebal) : "");
        c.setC9(STATUS.contains(nz(insBoro)) ? nz(insBoro) : "");
        c.setDescription(nz(ket));
        BlimsMasterItem tersimpan = this.svc.save(c);
        ra.addFlashAttribute("msg", id != null
                ? "Silinder No. " + nz(nomor) + " diperbarui."
                : "Silinder No. " + nz(nomor) + " ditambahkan.");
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
        ra.addFlashAttribute("msg", "Silinder No. " + nz(c.getName()) + " beserta riwayat inspeksinya dihapus.");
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
                               @RequestParam(required = false) String tebalManual,
                               @RequestParam(required = false) String catatan,
                               @RequestParam(value = "file", required = false) MultipartFile file,
                               @RequestParam(value = "boro", required = false) List<MultipartFile> boro,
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
        /* data Excel lama boleh tanpa ketebalan (hanya boroscope), jadi syarat ini hanya untuk data baru */
        if (!adaNilai && inspId == null) { ra.addFlashAttribute("err", "Isi minimal satu nilai ketebalan."); return kembali; }
        Double br = angka(brosur);
        if (!nz(brosur).isEmpty() && br == null) {
            ra.addFlashAttribute("err", "Ketebalan brosur bukan angka: " + nz(brosur));
            return kembali;
        }
        if (file != null && !file.isEmpty() && !dokumen(file)) {
            ra.addFlashAttribute("err", "Report harus PDF, DOC(X), XLS(X), JPG, atau PNG.");
            return kembali;
        }
        List<MultipartFile> fotoBoro = terisi(boro);
        for (MultipartFile b : fotoBoro) {
            if (!gambar(b)) { ra.addFlashAttribute("err", "Foto boroscope harus JPG atau PNG."); return kembali; }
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
        r.setC3(SHELL.contains(nz(shell)) ? nz(shell) : "");
        r.setC5(HASIL.contains(nz(tebalManual)) ? nz(tebalManual) : "");
        r.setDescription(nz(catatan));
        BlimsMasterItem tersimpan = this.svc.save(r);
        String pesan = inspId != null ? "Data inspeksi diperbarui." : "Data inspeksi ditambahkan.";
        if (file != null && !file.isEmpty() && tersimpan != null) {
            String stored = simpan(file, "mnt-cylinsp", ra);
            if (stored == null) return kembali;
            catatBerkas(tersimpan.getId(), "CYLINSP", "REPORT", file, stored, p);
            pesan += " Report diunggah.";
        }
        if (!fotoBoro.isEmpty() && tersimpan != null) {
            for (MultipartFile b : fotoBoro) {
                String stored = simpan(b, "mnt-cylboro", ra);
                if (stored == null) return kembali;
                catatBerkas(tersimpan.getId(), "CYLINSP", "BOROSCOPE", b, stored, p);
            }
            pesan += " " + fotoBoro.size() + " foto boroscope diunggah.";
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

    /** Tambah foto boroscope ke inspeksi yang sudah ada (boleh beberapa sekaligus). */
    @PostMapping({"/mnt/cylinder/inspeksi/{iid}/boroscope"})
    public String boroscope(@PathVariable Long iid,
                            @RequestParam(value = "boro", required = false) List<MultipartFile> boro,
                            Principal p, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem r = this.svc.master(iid);
        if (r == null || !M_INSP.equals(r.getModule())) return "redirect:/mnt/cylinder";
        String kembali = "redirect:/mnt/cylinder/" + r.getParentId();
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return kembali; }
        List<MultipartFile> fotoBoro = terisi(boro);
        if (fotoBoro.isEmpty()) { ra.addFlashAttribute("err", "Pilih foto boroscope."); return kembali; }
        for (MultipartFile b : fotoBoro) {
            if (!gambar(b)) { ra.addFlashAttribute("err", "Foto boroscope harus JPG atau PNG."); return kembali; }
        }
        for (MultipartFile b : fotoBoro) {
            String stored = simpan(b, "mnt-cylboro", ra);
            if (stored == null) return kembali;
            catatBerkas(iid, "CYLINSP", "BOROSCOPE", b, stored, p);
        }
        ra.addFlashAttribute("msg", fotoBoro.size() + " foto boroscope diunggah.");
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

    /** Hapus report / foto boroscope inspeksi (berkas CYLINSP saja; foto silinder dihapus dengan mengganti). */
    @PostMapping({"/mnt/cylinder/file/{fid}/delete"})
    public String fileDelete(@PathVariable Long fid, Authentication auth, RedirectAttributes ra) {
        BlimsMasterItem f = this.svc.master(fid);
        if (f == null || !M_FILE.equals(f.getModule()) || !"CYLINSP".equalsIgnoreCase(nz(f.getCode())))
            return "redirect:/mnt/cylinder";
        BlimsMasterItem r = f.getParentId() == null ? null : this.svc.master(f.getParentId());
        String kembali = r == null ? "redirect:/mnt/cylinder" : "redirect:/mnt/cylinder/" + r.getParentId();
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return kembali; }
        this.svc.deleteMaster(fid);
        ra.addFlashAttribute("msg", "BOROSCOPE".equalsIgnoreCase(nz(f.getC2())) ? "Foto boroscope dihapus." : "Report dihapus.");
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

    private static List<MultipartFile> terisi(List<MultipartFile> l) {
        List<MultipartFile> out = new ArrayList<>();
        if (l != null) for (MultipartFile f : l) if (f != null && !f.isEmpty()) out.add(f);
        return out;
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
