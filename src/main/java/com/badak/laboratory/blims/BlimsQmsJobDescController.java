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
import java.util.Arrays;

/**
 * Job Description - uraian jabatan personil laboratorium (Personnel & Competency).
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_JOBDESC : code=No. Dokumen, name=Jabatan, c1=Departemen/Seksi,
 *                 c2=Melapor Kepada, c3=Pendidikan Minimal, c4=Pengalaman Minimal,
 *                 c5=Kompetensi Kunci, c6=Tgl Terbit, c7=Judul Dokumen,
 *                 c8=Revisi, c9=No. Terbit, description=Keterangan,
 *                 status Active/Withdrawn, orderNo
 *
 * revisi43-24sep: c7/c8/c9 ditambahkan supaya tabelnya bisa mengikuti susunan
 * versi revisi (Judul Dokumen, Revisi, No. Terbit) TANPA merebut c1-c5 yang
 * sudah dipakai halaman detail untuk persyaratan jabatan.
 *   QMS_JDITEM  : parentId, c1=Jenis (Tugas/Wewenang/Persyaratan), name=uraian, orderNo
 *   QMS_JDVER   : parentId, code=rev, name=file asli, c1=file tersimpan, c2=tgl,
 *                 c4=oleh, c5=waktu, c6=Y/N aktif, status (dokumen JD disahkan)
 *   QMS_JDLOG   : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsJobDescController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final List<String> JENIS = Arrays.asList(
            "Tugas & Tanggung Jawab", "Wewenang", "Persyaratan / Kualifikasi");
    private static final List<String> STATUS = Arrays.asList("Active", "Withdrawn");

    /** Konvensi B: Status hanya Active/Withdrawn; data lama dipetakan saat dibaca. */
    static String statusTampil(String raw) {
        String v = nz(raw);
        if (v.equalsIgnoreCase("Ditarik") || v.equalsIgnoreCase("Withdrawn")
                || v.equalsIgnoreCase("Obsolete")) return "Withdrawn";
        return "Active";
    }

    private final BlimsService svc;

    public BlimsQmsJobDescController(BlimsService svc) {
        this.svc = svc;
    }

    /* revisi43-24sep: Konvensi D - pengisian data hanya untuk admin. */
    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "personnel");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("statuses", STATUS);
    }

    private List<BlimsMasterItem> jds() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_JOBDESC"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));
        return l;
    }

    private BlimsMasterItem currentDoc(Long id) {
        for (BlimsMasterItem v : this.svc.children("QMS_JDVER", id))
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        return null;
    }

    /* ---------------- daftar ---------------- */
    @GetMapping({"/qms/p/job-description"})
    public String list(@RequestParam(required = false) String departemen,
                       @RequestParam(required = false) String status,
                       Model model, Authentication auth) {
        shell(model, auth);
        List<Map<String, Object>> rows = new ArrayList<>();
        LinkedHashSet<String> depts = new LinkedHashSet<>();
        int total = 0, berlaku = 0;
        /* Satu kueri untuk seluruh pemilik JD, bukan satu per baris: daftar ini
           sudah memanggil children() dua kali per baris (dokumen aktif dan
           butir), dan menambah yang ketiga akan melipatgandakan kuerinya. */
        Map<Long, String> pekerja = pekerjaPerJd();

        for (BlimsMasterItem d : jds()) {
            total++;
            if ("Active".equals(statusTampil(d.getStatus()))) berlaku++;
            if (!nz(d.getC1()).isEmpty()) depts.add(d.getC1().trim());

            if (departemen != null && !departemen.isEmpty() && !departemen.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty()
                    && !status.equalsIgnoreCase(statusTampil(d.getStatus()))) continue;

            BlimsMasterItem doc = currentDoc(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("no", rows.size() + 1);
            m.put("code", blank(d.getCode()));
            m.put("name", blank(d.getName()));
            /* revisi43-25sep: kolom Nama Pekerja. blank() dipakai supaya sel
               yang belum diisi tampil "-" seperti kolom lain, bukan kosong
               melompong yang membuat barisnya terlihat rusak. */
            m.put("pekerja", blank(pekerja.get(d.getId())));
            /* Judul dokumen jatuh balik ke nama jabatan kalau belum diisi,
               supaya kolomnya tidak pernah kosong untuk data lama. */
            m.put("judul", nz(d.getC7()).isEmpty() ? blank(d.getName()) : d.getC7().trim());
            m.put("rev", nz(d.getC8()).isEmpty() ? "00" : d.getC8().trim());
            m.put("noTerbit", nz(d.getC9()).isEmpty() ? "01" : d.getC9().trim());
            m.put("tglTerbit", blank(d.getC6()));
            m.put("ket", nz(d.getDescription()).isEmpty() ? "-" : d.getDescription().trim());
            m.put("dept", blank(d.getC1()));
            m.put("reportsTo", blank(d.getC2()));
            m.put("edu", blank(d.getC3()));
            m.put("eff", blank(d.getC6()));
            m.put("status", statusTampil(d.getStatus()));
            m.put("docId", doc == null ? null : doc.getId());
            /* revisi43-teks-25sep: nama berkas ikut ditampilkan. Sebelumnya
               baris hanya memuat ikon preview/unduh, jadi tidak ada cara
               mengetahui dokumen apa yang terpasang tanpa membukanya. */
            m.put("docName", doc == null ? "" : nz(doc.getName()));
            m.put("items", this.svc.children("QMS_JDITEM", d.getId()).size());
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("deptList", depts);
        /* revisi43-25sep: pilihan Nama Pekerja diambil dari roster personil yang
           sudah ada (MPS_PERSON milik Manpower & Schedule) - dibaca saja, tidak
           pernah ditulis dari sini. Kalau rosternya kosong, template jatuh ke
           isian teks biasa sesuai permintaan. */
        List<BlimsMasterItem> personel = new ArrayList<>(this.svc.masters("MPS_PERSON"));
        personel.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase()));
        model.addAttribute("personel", personel);
        model.addAttribute("fDept", departemen == null ? "" : departemen);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("kTotal", total);
        model.addAttribute("kActive", berlaku);
        model.addAttribute("kWithdrawn", Math.max(0, total - berlaku));
        return "blims/qms-jobdesc";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/qms/jobdesc/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_JOBDESC".equals(d.getModule())) return "redirect:/qms/p/job-description";

        List<BlimsMasterItem> items = new ArrayList<>(this.svc.children("QMS_JDITEM", id));
        items.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()));
        Map<String, List<BlimsMasterItem>> grouped = new LinkedHashMap<>();
        for (String j : JENIS) grouped.put(j, new ArrayList<>());
        for (BlimsMasterItem it : items) {
            String j = nz(it.getC1());
            grouped.computeIfAbsent(j.isEmpty() ? JENIS.get(0) : j, k -> new ArrayList<>()).add(it);
        }

        model.addAttribute("d", d);
        model.addAttribute("grouped", grouped);
        model.addAttribute("itemCount", items.size());
        model.addAttribute("doc", currentDoc(id));
        model.addAttribute("docs", this.svc.children("QMS_JDVER", id));
        model.addAttribute("logs", this.svc.children("QMS_JDLOG", id));
        return "blims/qms-jobdesc-detail";
    }

    /* ---------------- buat / ubah ---------------- */
    /* ============ Nama Pekerja - revisi43-25sep ============ */

    /**
     * Pemilik dokumen Job Description, satu baris {@code QMS_JDPERSON} per JD.
     *
     * <p><b>Kenapa baris anak, bukan kolom.</b> Seluruh {@code c1}-{@code c9}
     * milik {@code QMS_JOBDESC} sudah terpakai, dan menambah kolom pada
     * {@code blims_master_item} berarti migrasi Oracle untuk 16+ modul lain yang
     * ikut memakai tabel itu. Baris anak tidak menyentuh satu pun data yang sudah
     * ada - sesuai ketentuan "jangan mengubah isi dan struktur data yang sudah
     * ada".
     *
     * <p>{@code c1} menyimpan id {@code MPS_PERSON} bila pekerjanya dipilih dari
     * roster, dan kosong bila namanya diketik bebas. Keduanya diminta: nama
     * diambil dari data personil <i>bila tersedia</i>, selain itu isian teks.
     */
    private static final String MOD_PEKERJA = "QMS_JDPERSON";

    /** Nama pekerja tiap JD, diindeks menurut id JD. Satu kueri untuk semua. */
    private Map<Long, String> pekerjaPerJd() {
        Map<Long, String> hasil = new LinkedHashMap<>();
        for (BlimsMasterItem x : this.svc.masters(MOD_PEKERJA)) {
            if (x.getParentId() != null) {
                hasil.put(x.getParentId(), nz(x.getName()));
            }
        }
        return hasil;
    }

    /**
     * Menyimpan pemilik JD; mengganti yang lama, bukan menumpuk.
     *
     * <p>Bila keduanya kosong, baris pemilik yang sudah ada TIDAK dihapus -
     * formulir yang kebetulan tidak mengirim kolom ini (mis. simpan dari halaman
     * detail) tidak boleh diam-diam melepaskan pekerjanya.
     */
    private void simpanPekerja(Long jdId, String pekerja, Long personId) {
        String nama = nz(pekerja);
        if (personId != null) {
            BlimsMasterItem orang = this.svc.master(personId);
            if (orang != null && "MPS_PERSON".equals(orang.getModule())) {
                nama = nz(orang.getName());
            }
        }
        if (nama.isEmpty() && personId == null) {
            return;
        }
        BlimsMasterItem baris = null;
        for (BlimsMasterItem x : this.svc.children(MOD_PEKERJA, jdId)) {
            baris = x;
            break;
        }
        if (baris == null) {
            baris = BlimsMasterItem.builder().module(MOD_PEKERJA).parentId(jdId)
                    .status("Active").build();
        }
        baris.setName(nama);
        baris.setC1(personId == null ? "" : String.valueOf(personId));
        this.svc.save(baris);
    }

    @PostMapping({"/qms/jobdesc/save"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam String name,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String dept,
                       @RequestParam(required = false) String reportsTo,
                       @RequestParam(required = false) String edu,
                       @RequestParam(required = false) String exp,
                       @RequestParam(required = false) String keyComp,
                       @RequestParam(required = false) String eff,
                       @RequestParam(required = false) String purpose,
                       @RequestParam(required = false) String status,
                       @RequestParam(value = "judul", required = false) String judul,
                       @RequestParam(value = "rev", required = false) String rev,
                       @RequestParam(value = "noTerbit", required = false) String noTerbit,
                       @RequestParam(value = "ket", required = false) String ket,
                       @RequestParam(value = "pekerja", required = false) String pekerja,
                       @RequestParam(value = "personId", required = false) Long personId,
                       @RequestParam(value = "back", required = false) String back,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/p/job-description"; }
        if (nz(name).isEmpty()) { ra.addFlashAttribute("err", "Posisi/jabatan wajib diisi."); return "redirect:/qms/p/job-description"; }
        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_JOBDESC".equals(d.getModule())) return "redirect:/qms/p/job-description";
        } else {
            int seq = this.svc.masters("QMS_JOBDESC").size() + 1;
            String autoCode = nz(code).isEmpty() ? ("JD-" + String.format("%02d", seq)) : code.trim();
            d = BlimsMasterItem.builder().module("QMS_JOBDESC").code(autoCode).orderNo(seq).status("Active").build();
        }
        if (!isNew && !nz(code).isEmpty()) d.setCode(code.trim());
        d.setName(nz(name));
        d.setC1(nz(dept)); d.setC2(nz(reportsTo)); d.setC3(nz(edu));
        d.setC4(nz(exp)); d.setC5(nz(keyComp)); d.setC6(nz(eff));
        d.setC7(nz(judul)); d.setC8(nz(rev)); d.setC9(nz(noTerbit));
        d.setDescription(!nz(ket).isEmpty() ? nz(ket) : nz(purpose));
        if (isNew) d.setStatus(statusTampil(status));
        else if (!nz(status).isEmpty()) d.setStatus(statusTampil(status));
        d = this.svc.save(d);
        simpanPekerja(d.getId(), pekerja, personId);
        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "Job description dibuat: " + d.getName() : "Data JD diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Job description " + d.getName() + " dibuat." : "Data diperbarui.");
        /* dari halaman daftar, kembali ke daftar; dari detail, tetap ke detail */
        return "list".equals(nz(back)) ? "redirect:/qms/p/job-description"
                : "redirect:/qms/jobdesc/" + d.getId();
    }

    /* ---------------- tambah/ubah butir ---------------- */
    @PostMapping({"/qms/jobdesc/{id}/item"})
    public String saveItem(@PathVariable Long id,
                           @RequestParam(required = false) Long itemId,
                           @RequestParam String jenis,
                           @RequestParam String uraian,
                           Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/jobdesc/" + id; }
        if (nz(uraian).isEmpty()) { ra.addFlashAttribute("err", "Uraian wajib diisi."); return "redirect:/qms/jobdesc/" + id; }
        BlimsMasterItem it;
        if (itemId != null) { it = this.svc.master(itemId); if (it == null) return "redirect:/qms/jobdesc/" + id; }
        else {
            int n = this.svc.children("QMS_JDITEM", id).size();
            it = BlimsMasterItem.builder().module("QMS_JDITEM").parentId(id).orderNo(n + 1).status("Active").build();
        }
        it.setC1(nz(jenis).isEmpty() ? JENIS.get(0) : jenis);
        it.setName(nz(uraian));
        this.svc.save(it);
        log(id, "Item", p, (itemId != null ? "Butir diperbarui: " : "Butir ditambah: ") + nz(jenis));
        ra.addFlashAttribute("msg", itemId != null ? "Butir diperbarui." : "Butir ditambahkan.");
        return "redirect:/qms/jobdesc/" + id;
    }

    @PostMapping({"/qms/jobdesc/{id}/item/{itemId}/delete"})
    public String deleteItem(@PathVariable Long id, @PathVariable Long itemId,
                             Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/jobdesc/" + id; }
        this.svc.deleteMaster(itemId);
        ra.addFlashAttribute("msg", "Butir dihapus.");
        return "redirect:/qms/jobdesc/" + id;
    }

    /* ---------------- unggah dokumen JD ---------------- */
    @PostMapping({"/qms/jobdesc/{id}/doc"})
    public String uploadDoc(@PathVariable Long id,
                            @RequestParam(required = false) String docDate,
                            @RequestParam(value = "back", required = false) String back,
                            @RequestParam("file") MultipartFile file,
                            Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/jobdesc/" + id; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/qms/jobdesc/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/jobdesc/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/qms/jobdesc/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "jobdesc-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/qms/jobdesc/" + id;
        }
        int rev = this.svc.children("QMS_JDVER", id).size() + 1;
        for (BlimsMasterItem v : this.svc.children("QMS_JDVER", id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_JDVER").parentId(id)
                .code(String.valueOf(rev))
                .name(file.getOriginalFilename()).c1(stored)
                .c2(nz(docDate).isEmpty() ? LocalDate.now().toString() : docDate)
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Document", p, "Dokumen JD disahkan diunggah (rev " + rev + ")");
        ra.addFlashAttribute("msg", "Dokumen diunggah. Versi sebelumnya tetap tersimpan.");
        return "list".equals(nz(back)) ? "redirect:/qms/p/job-description"
                : "redirect:/qms/jobdesc/" + id;
    }

    /* ---------------- hapus job description (revisi43-24sep) ---------------- */
    @PostMapping({"/qms/jobdesc/{id}/delete"})
    public String deleteJd(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String backUrl = "redirect:/qms/p/job-description";
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menghapus job description.");
            return backUrl;
        }
        BlimsMasterItem d = this.svc.master(id);
        /* modul WAJIB diperiksa: blims_master_item dipakai bersama 16+ modul,
           tanpa ini rute ini bisa menghapus record modul lain yang ber-id sama */
        if (d == null || !"QMS_JOBDESC".equals(d.getModule())) {
            ra.addFlashAttribute("err", "Job description tidak ditemukan.");
            return backUrl;
        }
        for (BlimsMasterItem v : this.svc.children("QMS_JDVER", id)) this.svc.deleteMaster(v.getId());
        for (BlimsMasterItem it : this.svc.children("QMS_JDITEM", id)) this.svc.deleteMaster(it.getId());
        for (BlimsMasterItem l : this.svc.children("QMS_JDLOG", id)) this.svc.deleteMaster(l.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Job description dihapus.");
        return backUrl;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_JDLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
