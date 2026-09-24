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
 * Records - daftar rekaman mutu & pengendalian retensi (Form & Record).
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_RECORD  : code=Nomor Dokumen, name=Nama Rekaman, c1=Jenis,
 *                 c2=Formulir Terkait, c3=Revisi, c4=No. Terbit,
 *                 c5=Tgl Terbit, c6=Media, c7=kode folder (MDC/ADK/...),
 *                 c8=Nomor Rekaman, description=keterangan,
 *                 status Active/Withdrawn, orderNo
 *
 * revisi36-24sep: rekaman dikelompokkan ke sepuluh FOLDER (FL/MDC ... FL/PRF).
 * Kode foldernya disimpan di c7. Rekaman TANPA c7 tidak akan muncul di folder
 * mana pun, jadi ada migrasi idempoten yang mengisinya untuk data lama.
 *   QMS_RECFILE : parentId, name=file asli, c1=file tersimpan, c2=tgl,
 *                 c3=Periode/keterangan, c4=oleh, c5=waktu, c6=Y, status
 *                 (berkas bukti rekaman - daftar bertambah, tidak menggantikan)
 *   QMS_RECLOG  : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG.
 */
@Controller
public class BlimsQmsRecordController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final List<String> JENIS = Arrays.asList(
            "Rekaman Pengujian", "Rekaman Kalibrasi", "Rekaman Pemeliharaan",
            "Rekaman Pelatihan", "Rekaman Sistem Mutu", "Lainnya");
    static final List<String> MEDIA = Arrays.asList("Fisik", "Digital", "Fisik & Digital");
    private static final List<String> STATUS = Arrays.asList("Active", "Withdrawn");

    /**
     * Sepuluh folder rekaman, URUTANNYA mengikuti permintaan revisi #36 dan
     * tidak boleh diubah. Kunci peta = slug URL (tanpa garis miring, supaya
     * tidak memecah path), nilai = {label tampil, keterangan, ikon}.
     */
    static final Map<String, String[]> FOLDER = new LinkedHashMap<>();
    static {
        FOLDER.put("MDC", new String[]{"FL/MDC", "Rekaman pengendalian dokumen mutu.", "menu_book"});
        FOLDER.put("ADK", new String[]{"FL/ADK", "Rekaman administrasi dan dokumen kendali.", "folder_shared"});
        FOLDER.put("CTR", new String[]{"FL/CTR", "Rekaman kontrak dan kaji ulang permintaan.", "handshake"});
        FOLDER.put("ACT", new String[]{"FL/ACT", "Rekaman kegiatan dan tindak lanjutnya.", "event_note"});
        FOLDER.put("SDM", new String[]{"FL/SDM", "Rekaman sumber daya manusia dan kompetensi.", "groups"});
        FOLDER.put("FIL", new String[]{"FL/FIL", "Rekaman kearsipan dan penyimpanan berkas.", "inventory_2"});
        FOLDER.put("ANL", new String[]{"FL/ANL", "Rekaman kegiatan analisis dan pengujian.", "science"});
        FOLDER.put("MNT", new String[]{"FL/MNT", "Rekaman pemeliharaan dan kalibrasi alat.", "build"});
        FOLDER.put("LGB", new String[]{"FL/LGB", "Logbook kegiatan laboratorium.", "history_edu"});
        FOLDER.put("PRF", new String[]{"FL/PRF", "Rekaman uji profisiensi dan uji banding.", "emoji_events"});
    }

    /** Folder baku untuk rekaman lama yang belum punya kode folder. */
    static final String FOLDER_BAKU = "MDC";

    /**
     * Konvensi B: kolom Status hanya mengenal Active/Withdrawn. Data lama
     * memakai Aktif/Diarsipkan/Dimusnahkan, jadi dipetakan saat dibaca supaya
     * tidak perlu migrasi basis data dan entri lama tetap tampil wajar.
     */
    static String statusTampil(String raw) {
        String v = nz(raw);
        if (v.isEmpty() || v.equalsIgnoreCase("Aktif") || v.equalsIgnoreCase("Active")) return "Active";
        return "Withdrawn";
    }

    /** Slug folder yang sah, atau folder baku kalau nilainya tidak dikenal. */
    static String folderSah(String raw) {
        String v = nz(raw).toUpperCase(Locale.ROOT);
        if (v.startsWith("FL/")) v = v.substring(3);
        return FOLDER.containsKey(v) ? v : FOLDER_BAKU;
    }

    private final BlimsService svc;

    public BlimsQmsRecordController(BlimsService svc) {
        this.svc = svc;
    }

    /* revisi36-24sep: Konvensi D - pengisian data hanya untuk admin. */
    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "form-record");
        model.addAttribute("canWrite", canWrite(auth));
        model.addAttribute("jenisList", JENIS);
        model.addAttribute("mediaList", MEDIA);
        model.addAttribute("statuses", STATUS);
        model.addAttribute("folderList", FOLDER);
    }

    private List<BlimsMasterItem> records() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_RECORD"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getCode()).toLowerCase()));
        return l;
    }

    /**
     * Migrasi idempoten: isi kode folder (c7) untuk rekaman lama.
     *
     * <p>Kalau nomor dokumennya sudah berawalan FL/XXX yang dikenal, folder itu
     * yang dipakai; selain itu masuk folder baku. Tanpa ini rekaman lama tidak
     * muncul di folder mana pun dan seluruh folder tampak kosong -- persis
     * jebakan yang pernah terjadi di Master Rak Inventory.
     */
    void isiFolderRekamanLama() {
        for (BlimsMasterItem d : this.svc.masters("QMS_RECORD")) {
            if (!nz(d.getC7()).isEmpty()) continue;
            String tebak = FOLDER_BAKU;
            String kode = nz(d.getCode()).toUpperCase(Locale.ROOT);
            if (kode.startsWith("FL/") && kode.length() >= 6) {
                String calon = kode.substring(3, 6);
                if (FOLDER.containsKey(calon)) tebak = calon;
            }
            d.setC7(tebak);
            this.svc.save(d);
        }
    }

    /** Rekaman pada satu folder, atau seluruhnya kalau folder null. */
    private List<BlimsMasterItem> records(String folder) {
        List<BlimsMasterItem> out = new ArrayList<>();
        for (BlimsMasterItem d : this.svc.masters("QMS_RECORD")) {
            if (folder != null && !folder.equals(folderSah(d.getC7()))) continue;
            out.add(d);
        }
        out.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getCode()).toLowerCase()));
        return out;
    }

    /* ---------------- 1. Halaman awal: sepuluh folder rekaman ---------------- */
    @GetMapping({"/qms/p/records"})
    public String index(Model model, Authentication auth) {
        shell(model, auth);
        isiFolderRekamanLama();

        List<Map<String, Object>> cards = new ArrayList<>();
        int total = 0;
        for (Map.Entry<String, String[]> f : FOLDER.entrySet()) {
            int count = records(f.getKey()).size();
            total += count;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("slug", f.getKey());
            m.put("label", f.getValue()[0]);
            m.put("ket", f.getValue()[1]);
            m.put("ikon", f.getValue()[2]);
            m.put("count", count);
            cards.add(m);
        }
        model.addAttribute("cards", cards);
        model.addAttribute("total", total);
        return "blims/qms-records";
    }

    /* ---------------- 2. Tabel rekaman di dalam satu folder ---------------- */
    @GetMapping({"/qms/records/{slug}"})
    public String folder(@PathVariable String slug, Model model, Authentication auth) {
        String k = nz(slug).toUpperCase(Locale.ROOT);
        if (!FOLDER.containsKey(k)) return "redirect:/qms/p/records";
        shell(model, auth);
        isiFolderRekamanLama();

        String[] info = FOLDER.get(k);
        model.addAttribute("folderSlug", k);
        model.addAttribute("folderLabel", info[0]);
        model.addAttribute("folderKet", info[1]);

        List<Map<String, Object>> rows = new ArrayList<>();
        int aktif = 0;
        for (BlimsMasterItem d : records(k)) {
            List<BlimsMasterItem> files = new ArrayList<>(this.svc.children("QMS_RECFILE", d.getId()));
            files.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
            BlimsMasterItem f = files.isEmpty() ? null : files.get(0);

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("no", rows.size() + 1);
            m.put("docno", blank(d.getCode()));
            m.put("recno", blank(d.getC8()));
            m.put("name", blank(d.getName()));
            m.put("rev", nz(d.getC3()).isEmpty() ? "00" : d.getC3());
            m.put("noTerbit", nz(d.getC4()).isEmpty() ? "01" : d.getC4());
            m.put("tglTerbit", blank(d.getC5()));
            m.put("ket", nz(d.getDescription()).isEmpty() ? "-" : d.getDescription());
            String st = statusTampil(d.getStatus());
            if ("Active".equals(st)) aktif++;
            m.put("status", st);
            m.put("files", files.size());
            m.put("file", f);
            rows.add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("kTotal", rows.size());
        model.addAttribute("kActive", aktif);
        model.addAttribute("kWithdrawn", rows.size() - aktif);
        return "blims/qms-records-tabel";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/qms/record/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_RECORD".equals(d.getModule())) return "redirect:/qms/p/records";
        List<BlimsMasterItem> files = new ArrayList<>(this.svc.children("QMS_RECFILE", id));
        files.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC2())).reversed());
        model.addAttribute("d", d);
        model.addAttribute("files", files);
        model.addAttribute("logs", this.svc.children("QMS_RECLOG", id));
        return "blims/qms-records-detail";
    }

    /* ---------------- buat / ubah ---------------- */
    @PostMapping({"/qms/record/save", "/qms/record/add"})
    public String save(@RequestParam(required = false) Long id,
                       @RequestParam(value = "name", required = false) String name,
                       @RequestParam(value = "judul", required = false) String judul,
                       @RequestParam(value = "code", required = false) String code,
                       @RequestParam(value = "recno", required = false) String recno,
                       @RequestParam(value = "docno", required = false) String docno,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String form,
                       @RequestParam(required = false) String retensi,
                       @RequestParam(required = false) String lokasi,
                       @RequestParam(required = false) String pic,
                       @RequestParam(required = false) String media,
                       @RequestParam(required = false) String rev,
                       @RequestParam(value = "noTerbit", required = false) String noTerbit,
                       @RequestParam(value = "terbit", required = false) String terbit,
                       @RequestParam(value = "tglTerbit", required = false) String tglTerbit,
                       @RequestParam(value = "notes", required = false) String notes,
                       @RequestParam(value = "ket", required = false) String ket,
                       @RequestParam(required = false) String status,
                       @RequestParam(value = "folder", required = false) String folder,
                       @RequestParam(value = "file", required = false) MultipartFile file,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        /* revisi36-24sep: Nomor Dokumen dan Nomor Rekaman kini DUA kolom
           berbeda -- code menyimpan Nomor Dokumen, c8 Nomor Rekaman. Dulu
           keduanya berebut kolom code yang sama. */
        String slot = folderSah(folder);
        String backUrl = "redirect:/qms/records/" + slot;
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        String recTitle = !nz(judul).isEmpty() ? judul : name;
        String recCode = !nz(docno).isEmpty() ? docno : code;
        String recTerbit = !nz(terbit).isEmpty() ? terbit : tglTerbit;
        String recKet = !nz(ket).isEmpty() ? ket : notes;

        if (nz(recTitle).isEmpty()) { ra.addFlashAttribute("err", "Nama rekaman wajib diisi."); return backUrl; }
        BlimsMasterItem d;
        boolean isNew = id == null;
        if (!isNew) {
            d = this.svc.master(id);
            if (d == null || !"QMS_RECORD".equals(d.getModule())) return "redirect:/qms/p/records";
        } else {
            int seq = this.svc.masters("QMS_RECORD").size() + 1;
            String autoCode = nz(recCode).isEmpty() ? ("REC-" + String.format("%03d", seq)) : recCode.trim();
            d = BlimsMasterItem.builder().module("QMS_RECORD").code(autoCode).orderNo(seq).status("Active").build();
        }
        if (!isNew && !nz(recCode).isEmpty()) d.setCode(recCode.trim());
        d.setName(nz(recTitle));
        d.setC1(nz(jenis)); d.setC2(nz(form));
        d.setC3(nz(rev).isEmpty() ? (!nz(retensi).isEmpty() ? retensi : "00") : rev.trim());
        d.setC4(nz(noTerbit).isEmpty() ? (!nz(lokasi).isEmpty() ? lokasi : "01") : noTerbit.trim());
        d.setC5(nz(recTerbit).isEmpty() ? (!nz(pic).isEmpty() ? pic : "") : recTerbit.trim());
        d.setC6(nz(media));
        d.setC7(slot);
        d.setC8(nz(recno));
        d.setDescription(nz(recKet));
        if (isNew) d.setStatus(statusTampil(status));
        else if (!nz(status).isEmpty()) d.setStatus(statusTampil(status));
        d = this.svc.save(d);

        // Upload berkas jika ada
        if (file != null && !file.isEmpty()) {
            simpanBerkasRec(d.getId(), file, p);
        }

        log(d.getId(), isNew ? "Create" : "Update", p, isNew ? "Rekaman didaftarkan: " + d.getName() : "Data rekaman diperbarui");
        ra.addFlashAttribute("msg", isNew ? "Rekaman " + d.getCode() + " didaftarkan." : "Data diperbarui.");
        return backUrl;
    }

    /* ---------------- ubah status (arsip / musnah) ---------------- */
    @PostMapping({"/qms/record/{id}/status"})
    public String changeStatus(@PathVariable Long id,
                               @RequestParam String status,
                               @RequestParam(required = false) String note,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/record/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_RECORD".equals(d.getModule())) return "redirect:/qms/p/records";
        if (!STATUS.contains(status)) { ra.addFlashAttribute("err", "Status tidak valid."); return "redirect:/qms/record/" + id; }
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", p, "Status: " + old + " → " + status + (nz(note).isEmpty() ? "" : " - " + note.trim()));
        ra.addFlashAttribute("msg", "Status rekaman diubah menjadi " + status + ".");
        return "redirect:/qms/record/" + id;
    }

    /* ---------------- tambah berkas bukti per baris / detail ---------------- */
    @PostMapping({"/qms/record/{id}/file", "/qms/record/entry/{id}/file"})
    public String uploadFile(@PathVariable Long id,
                             @RequestParam(required = false) String fileDate,
                             @RequestParam(required = false) String periode,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        String backUrl = kembaliKeFolder(id);
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return backUrl; }
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return backUrl; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return backUrl; }
        String err = simpanBerkasRec(id, file, p);
        if (err != null) {
            ra.addFlashAttribute("err", err);
        } else {
            ra.addFlashAttribute("msg", "Berkas rekaman berhasil diunggah.");
        }
        return backUrl;
    }

    /** Alamat folder tempat sebuah rekaman berada, untuk redirect sesudah aksi. */
    private String kembaliKeFolder(Long id) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_RECORD".equals(d.getModule())) return "redirect:/qms/p/records";
        return "redirect:/qms/records/" + folderSah(d.getC7());
    }

    private String simpanBerkasRec(Long id, MultipartFile file, Principal p) {
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx") || fn.endsWith(".doc") || fn.endsWith(".xls"))) {
            return "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.";
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String orig = file.getOriginalFilename();
            String ext = orig != null && orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "record-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            return "Gagal menyimpan berkas: " + e.getMessage();
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_RECFILE").parentId(id)
                .name(file.getOriginalFilename()).c1(stored)
                .c2(LocalDate.now().toString())
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").status("Active").build());
        log(id, "Document", p, "Berkas bukti rekaman ditambahkan");
        return null;
    }

    @PostMapping({"/qms/record/{id}/file/{fileId}/delete"})
    public String deleteFile(@PathVariable Long id, @PathVariable Long fileId,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/qms/record/" + id; }
        this.svc.deleteMaster(fileId);
        log(id, "Document", p, "Berkas bukti dihapus");
        ra.addFlashAttribute("msg", "Berkas dihapus.");
        return "redirect:/qms/record/" + id;
    }

    /* ---------------- hapus rekaman ---------------- */
    @PostMapping({"/qms/record/{id}/delete", "/qms/record/entry/{id}/delete"})
    public String deleteRecord(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String backUrl = kembaliKeFolder(id);
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus rekaman.");
            return backUrl;
        }
        BlimsMasterItem d = this.svc.master(id);
        /* modul WAJIB diperiksa: blims_master_item dipakai bersama 16+ modul,
           tanpa ini rute ini menghapus record modul mana pun yang ber-id sama */
        if (d == null || !"QMS_RECORD".equals(d.getModule())) {
            ra.addFlashAttribute("err", "Rekaman tidak ditemukan.");
            return "redirect:/qms/p/records";
        }
        for (BlimsMasterItem f : this.svc.children("QMS_RECFILE", id)) this.svc.deleteMaster(f.getId());
        for (BlimsMasterItem l : this.svc.children("QMS_RECLOG", id)) this.svc.deleteMaster(l.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Rekaman berhasil dihapus.");
        return backUrl;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_RECLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
