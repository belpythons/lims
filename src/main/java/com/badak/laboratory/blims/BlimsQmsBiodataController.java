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
import java.util.LinkedHashSet;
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
 * Biodata Personil Laboratorium - pusat data personil (Personnel & Competency).
 *
 * Identitas personil TIDAK diduplikasi: dibaca dari MPS_PERSON milik
 * Manpower & Schedule. Halaman detail merangkum training, kompetensi, dan
 * otorisasi personil dari modul QMS terkait, ditambah profil pelengkap QMS
 * (pendidikan, sertifikat kompetensi personel) yang dimiliki QMS.
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   MPS_PERSON  : (dibaca) name=nama, code=employeeNo, c1=posisi, c2=perusahaan,
 *                 c5=unit/area, c6=supervisor, status
 *   QMS_BIOEXT  : parentId=id personel, c1=Pendidikan, c2=Jurusan,
 *                 c3=Tgl Bergabung Lab, c4=Jabatan Fungsional/Golongan,
 *                 c5=No. Sertifikat Kompetensi Personel, c6=Email/Telp,
 *                 description=catatan  (profil pelengkap milik QMS)
 *
 * Data profil pelengkap mulai KOSONG.
 */
@Controller
public class BlimsQmsBiodataController {

    private final BlimsService svc;
    /* revisi42-24sep: dipakai untuk menentukan baris mana yang DRHS-nya boleh
       dibuka pengguna ini. Tautan DRHS tidak ditampilkan kalau memang akan
       ditolak -- lebih jujur daripada membiarkannya diklik lalu memantul. */
    private final BlimsQmsDrhsController drhs;

    public BlimsQmsBiodataController(BlimsService svc, BlimsQmsDrhsController drhs) {
        this.svc = svc;
        this.drhs = drhs;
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
        model.addAttribute("activeCat", "personnel");
        model.addAttribute("canWrite", canWrite(auth));
        /* revisi42-25sep: tautan ke kumpulan seluruh DRHS. SENGAJA isAdmin, bukan
           canWrite: canWrite juga mencakup MANAGER dan REVIEWER, sedangkan
           halaman itu merangkum data pribadi seluruh personel dan memang hanya
           untuk Administrator. Penjagaan sebenarnya tetap di controllernya. */
        model.addAttribute("isAdmin", BlimsQmsDrhsController.isAdmin(auth));
    }

    private List<BlimsMasterItem> people() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("MPS_PERSON"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));
        return l;
    }

    private BlimsMasterItem ext(Long personId) {
        List<BlimsMasterItem> l = this.svc.children("QMS_BIOEXT", personId);
        return l.isEmpty() ? null : l.get(0);
    }

    /* ---------------- roster ---------------- */
    @GetMapping({"/qms/p/biodata"})
    public String list(@RequestParam(required = false) String unit,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String q,
                       Model model, Authentication auth) {
        shell(model, auth);
        List<BlimsMasterItem> persons = people();
        String needle = q == null ? "" : q.trim().toLowerCase();

        // index employeeNo yang punya penilaian kompetensi & otorisasi
        LinkedHashSet<String> compEmp = new LinkedHashSet<>();
        for (BlimsMasterItem a : this.svc.masters("QMS_COMPASSESS")) compEmp.add(nz(a.getC1()));
        LinkedHashSet<String> authEmp = new LinkedHashSet<>();
        for (BlimsMasterItem a : this.svc.masters("QMS_AUTH")) authEmp.add(nz(a.getC1()));

        List<Map<String, Object>> rows = new ArrayList<>();
        LinkedHashSet<String> units = new LinkedHashSet<>();
        int total = 0, active = 0, profiled = 0;

        for (BlimsMasterItem person : persons) {
            total++;
            if ("Active".equalsIgnoreCase(nz(person.getStatus())) || "Aktif".equalsIgnoreCase(nz(person.getStatus()))) active++;
            boolean hasExt = ext(person.getId()) != null;
            if (hasExt) profiled++;
            if (!nz(person.getC5()).isEmpty()) units.add(person.getC5().trim());

            if (unit != null && !unit.isEmpty() && !unit.equals(nz(person.getC5()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(person.getStatus()))) continue;
            if (!needle.isEmpty()
                    && !nz(person.getName()).toLowerCase().contains(needle)
                    && !nz(person.getCode()).toLowerCase().contains(needle)) continue;

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", person.getId());
            m.put("name", blank(person.getName()));
            m.put("emp", blank(person.getCode()));
            m.put("posisi", blank(person.getC1()));
            m.put("company", blank(person.getC2()));
            m.put("unit", blank(person.getC5()));
            m.put("supervisor", blank(person.getC6()));
            m.put("status", blank(person.getStatus()));
            m.put("hasExt", hasExt);
            m.put("hasComp", compEmp.contains(nz(person.getCode())));
            m.put("hasAuth", authEmp.contains(nz(person.getCode())));
            BlimsMasterItem dr = this.drhs.drhs(person.getId());
            m.put("hasDrhs", dr != null);
            m.put("canDrhs", this.drhs.bolehLihat(person, dr, auth));
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("unitList", units);
        model.addAttribute("fUnit", unit == null ? "" : unit);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("kTotal", total);
        model.addAttribute("kActive", active);
        model.addAttribute("kProfiled", profiled);
        return "blims/qms-biodata";
    }

    /* ---------------- detail (pusat data personil) ---------------- */
    @GetMapping({"/qms/biodata/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem person = this.svc.master(id);
        if (person == null || !"MPS_PERSON".equals(person.getModule())) return "redirect:/qms/p/biodata";
        String emp = nz(person.getCode());
        String name = nz(person.getName());

        // kompetensi personil
        Map<Long, BlimsMasterItem> compMap = new LinkedHashMap<>();
        for (BlimsMasterItem c : this.svc.masters("QMS_COMPETENCY")) compMap.put(c.getId(), c);
        List<Map<String, Object>> comps = new ArrayList<>();
        for (BlimsMasterItem a : this.svc.masters("QMS_COMPASSESS")) {
            if (!emp.equals(nz(a.getC1()))) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            BlimsMasterItem c = null;
            try { c = compMap.get(Long.valueOf(nz(a.getC3()))); } catch (Exception ignore) { }
            m.put("comp", c != null ? nz(c.getName()) : ("#" + nz(a.getC3())));
            m.put("kategori", c != null ? nz(c.getC1()) : "");
            m.put("level", nz(a.getC4()));
            m.put("cls", levelClass(a.getC4()));
            m.put("date", nz(a.getC5()));
            m.put("review", nz(a.getC6()));
            m.put("assessor", nz(a.getCode()));
            comps.add(m);
        }

        // otorisasi personil
        List<Map<String, Object>> auths = new ArrayList<>();
        for (BlimsMasterItem a : this.svc.masters("QMS_AUTH")) {
            if (!emp.equals(nz(a.getC1()))) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("code", nz(a.getCode()));
            m.put("jenis", nz(a.getC3()));
            m.put("scope", nz(a.getC2()));
            m.put("eff", nz(a.getC5()));
            m.put("review", nz(a.getC6()));
            m.put("status", nz(a.getStatus()));
            auths.add(m);
        }

        // training personil (cocokkan employeeNo pada code, atau nama pada c1)
        List<Map<String, Object>> trainings = new ArrayList<>();
        for (BlimsMasterItem t : this.svc.masters("QMS_TRAINING")) {
            boolean match = (!emp.isEmpty() && emp.equalsIgnoreCase(nz(t.getCode())))
                    || (!name.isEmpty() && name.equalsIgnoreCase(nz(t.getC1())));
            if (!match) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("title", nz(t.getName()));
            m.put("topic", nz(t.getC2()));
            m.put("plan", nz(t.getC3()));
            m.put("priority", nz(t.getC4()));
            m.put("status", nz(t.getStatus()));
            trainings.add(m);
        }

        model.addAttribute("d", person);
        model.addAttribute("ext", ext(id));
        model.addAttribute("comps", comps);
        model.addAttribute("auths", auths);
        model.addAttribute("trainings", trainings);
        model.addAttribute("certs", certRows(id));
        model.addAttribute("certJenis", CERT_JENIS);
        return "blims/qms-biodata-detail";
    }

    /* ---------------- simpan profil pelengkap QMS ---------------- */
    @PostMapping({"/qms/biodata/{id}/ext"})
    public String saveExt(@PathVariable Long id,
                          @RequestParam(required = false) String edu,
                          @RequestParam(required = false) String major,
                          @RequestParam(required = false) String joined,
                          @RequestParam(required = false) String grade,
                          @RequestParam(required = false) String certNo,
                          @RequestParam(required = false) String contact,
                          @RequestParam(required = false) String notes,
                          Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/biodata/" + id; }
        BlimsMasterItem person = this.svc.master(id);
        if (person == null || !"MPS_PERSON".equals(person.getModule())) return "redirect:/qms/p/biodata";
        BlimsMasterItem e = ext(id);
        if (e == null) {
            e = BlimsMasterItem.builder().module("QMS_BIOEXT").parentId(id)
                    .name(nz(person.getName())).status("Active").build();
        }
        e.setC1(nz(edu)); e.setC2(nz(major)); e.setC3(nz(joined));
        e.setC4(nz(grade)); e.setC5(nz(certNo)); e.setC6(nz(contact));
        e.setDescription(nz(notes));
        this.svc.save(e);
        ra.addFlashAttribute("msg", "Profil pelengkap personil disimpan.");
        return "redirect:/qms/biodata/" + id;
    }

    /* ---------------- sertifikat personel (QMS_PERSONCERT) ---------------- */

    /**
     * Jenis sertifikat personel. Sebelum 23 Sep 2026 B-LIMS sama sekali tidak
     * menyimpan sertifikat personel berikut masa berlakunya: yang ada hanya
     * nomor SKP tanpa tanggal ({@code QMS_BIOEXT.c5}) dan tanggal tinjau
     * otorisasi. Module {@code QMS_PERSONCERT} menutup lubang itu dan menjadi
     * sumber tab "Kompetensi &amp; Sertifikat" pada dashboard QMS.
     *
     * <p>Peta kolom: {@code code}=nomor, {@code name}=judul, {@code c1}=jenis,
     * {@code c2}=penerbit, {@code c3}=tgl terbit, {@code c4}=tgl kedaluwarsa,
     * {@code description}=catatan, {@code status}=Aktif|Dicabut.
     * Berkasnya di anak {@code QMS_PERSONCERTFILE} ({@code c6}=Y versi aktif).
     *
     * <p>Status <b>Kadaluarsa DIHITUNG dari c4, tidak pernah disimpan</b> -
     * status kedaluwarsa yang disimpan langsung basi keesokan harinya.
     * {@code c9} sengaja tidak dipakai: itu penanda seeder UJI-MASIF.
     */
    static final List<String> CERT_JENIS =
            java.util.Arrays.asList("K3", "SKP", "Auditor", "Operasi Alat", "Lainnya");

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    private List<Map<String, Object>> certRows(Long personId) {
        List<Map<String, Object>> out = new ArrayList<>();
        LocalDate kini = LocalDate.now();
        for (BlimsMasterItem c : this.svc.children("QMS_PERSONCERT", personId)) {
            LocalDate exp = BlimsQmsController.date(c.getC4());
            String badge;
            String tone;
            if (BlimsQmsController.isAny(c.getStatus(), "Dicabut")) {
                badge = "Dicabut";
                tone = "mute";
            } else if (exp == null) {
                badge = "Tanpa masa berlaku";
                tone = "mute";
            } else if (exp.isBefore(kini)) {
                badge = "Kedaluwarsa";
                tone = "bad";
            } else if (!exp.isAfter(kini.plusDays(60L))) {
                badge = java.time.temporal.ChronoUnit.DAYS.between(kini, exp) + " hari lagi";
                tone = "warn";
            } else {
                badge = "Berlaku";
                tone = "ok";
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", c.getId());
            m.put("jenis", nz(c.getC1()));
            m.put("nomor", blank(c.getCode()));
            m.put("judul", blank(c.getName()));
            m.put("penerbit", blank(c.getC2()));
            m.put("terbit", blank(c.getC3()));
            m.put("expiry", blank(c.getC4()));
            m.put("expiryRaw", nz(c.getC4()));
            m.put("notes", nz(c.getDescription()));
            m.put("badge", badge);
            m.put("tone", tone);
            m.put("fileId", certFileId(c.getId()));
            out.add(m);
        }
        out.sort(Comparator.comparing((Map<String, Object> x) -> String.valueOf(x.get("expiry"))));
        return out;
    }

    private Long certFileId(Long certId) {
        for (BlimsMasterItem f : this.svc.children("QMS_PERSONCERTFILE", certId)) {
            if ("Y".equalsIgnoreCase(nz(f.getC6()))) {
                return f.getId();
            }
        }
        return null;
    }

    @PostMapping({"/qms/biodata/{id}/cert"})
    public String saveCert(@PathVariable Long id,
                           @RequestParam(required = false) Long certId,
                           @RequestParam(required = false) String jenis,
                           @RequestParam String nomor,
                           @RequestParam(required = false) String judul,
                           @RequestParam(required = false) String penerbit,
                           @RequestParam(required = false) String terbit,
                           @RequestParam(required = false) String expiry,
                           @RequestParam(required = false) String notes,
                           @RequestParam(value = "file", required = false) MultipartFile file,
                           Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/biodata/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        BlimsMasterItem person = this.svc.master(id);
        if (person == null || !"MPS_PERSON".equals(person.getModule())) { return "redirect:/qms/p/biodata"; }
        if (nz(nomor).isEmpty()) { ra.addFlashAttribute("err", "Nomor sertifikat wajib diisi."); return back; }

        BlimsMasterItem c = certId == null ? null : this.svc.master(certId);
        if (c != null && !"QMS_PERSONCERT".equals(c.getModule())) { c = null; }
        if (c == null) {
            c = BlimsMasterItem.builder().module("QMS_PERSONCERT").parentId(id).status("Aktif").build();
        }
        c.setCode(nz(nomor));
        c.setName(nz(judul).isEmpty() ? nz(nomor) : nz(judul));
        c.setC1(nz(jenis).isEmpty() ? CERT_JENIS.get(0) : nz(jenis));
        c.setC2(nz(penerbit));
        c.setC3(nz(terbit));
        c.setC4(nz(expiry));
        c.setDescription(nz(notes));
        c = this.svc.save(c);

        if (file != null && !file.isEmpty()) {
            String err = simpanCertFile(c.getId(), file, p);
            if (err != null) { ra.addFlashAttribute("err", err); return back; }
        }
        ra.addFlashAttribute("msg", "Sertifikat personel tersimpan.");
        return back;
    }

    @PostMapping({"/qms/biodata/{id}/cert/{certId}/delete"})
    public String deleteCert(@PathVariable Long id, @PathVariable Long certId,
                             Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/biodata/" + id;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return back; }
        BlimsMasterItem c = this.svc.master(certId);
        if (c != null && "QMS_PERSONCERT".equals(c.getModule())) {
            /* berkas anaknya dihapus lebih dulu - parentId bukan foreign key,
               jadi tidak ada cascade yang mengurusnya. */
            for (BlimsMasterItem f : this.svc.children("QMS_PERSONCERTFILE", certId)) {
                this.svc.deleteMaster(f.getId());
            }
            this.svc.deleteMaster(certId);
            ra.addFlashAttribute("msg", "Sertifikat dihapus.");
        }
        return back;
    }

    /** Menyimpan berkas sertifikat; mengembalikan pesan galat, atau null bila berhasil. */
    private String simpanCertFile(Long certId, MultipartFile file, Principal p) {
        if (file.getSize() > MAX_BYTES) {
            return "Ukuran berkas melebihi 25 MB.";
        }
        String orig = file.getOriginalFilename();
        String fn = orig == null ? "" : orig.toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".png"))) {
            return "Tipe berkas tidak didukung. Gunakan PDF atau gambar.";
        }
        try {
            Files.createDirectories(Paths.get(DIR));
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            String stored = "cert-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
            for (BlimsMasterItem f : this.svc.children("QMS_PERSONCERTFILE", certId)) {
                if ("Y".equalsIgnoreCase(nz(f.getC6()))) {
                    f.setC6("N");
                    f.setStatus("Superseded");
                    this.svc.save(f);
                }
            }
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_PERSONCERTFILE").parentId(certId)
                    .name(orig).c1(stored)
                    .c4(p != null ? p.getName() : "system")
                    .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                    .c6("Y").status("Active").build());
            return null;
        } catch (IOException e) {
            return "Gagal menyimpan berkas: " + e.getMessage();
        }
    }

    private String levelClass(String label) {
        String l = nz(label);
        if (l.equalsIgnoreCase("Belum Kompeten")) return "cm-l0";
        if (l.equalsIgnoreCase("Dalam Pelatihan")) return "cm-l1";
        if (l.equalsIgnoreCase("Kompeten (Diawasi)")) return "cm-l2";
        if (l.equalsIgnoreCase("Mandiri")) return "cm-l3";
        if (l.equalsIgnoreCase("Dapat Melatih")) return "cm-l4";
        return "cm-none";
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
