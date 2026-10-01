package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
 * Akta & SK - pengelolaan dokumen legal pada Quality Management System.
 *
 * Memakai tabel generik blims_master_item yang SUDAH ada (tanpa tabel baru):
 *   QMS_DOC    : code=nomor dokumen, name=judul, c1=jenis dokumen, c2=tahun,
 *                c3=kategori (akta|sk|tdp), c4=owner, c5=source url,
 *                c6=edisi (opsional), description=deskripsi, status
 *   QMS_DOCVER : parentId=id dokumen, code=nomor revisi, name=nama file asli,
 *                c1=nama file tersimpan, c2=tanggal terbit, c3=tanggal berlaku,
 *                c4=diunggah oleh, c5=waktu unggah, c6=Y/N versi aktif,
 *                description=catatan perubahan, status=Active|Superseded
 *   QMS_DOCLOG : parentId=id dokumen, name=aksi, c1=user, c2=waktu, description=keterangan
 *
 * Versi lama TIDAK PERNAH dihapus atau ditimpa saat revisi baru diunggah.
 */
@Controller
public class BlimsQmsDocController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private BlimsPreviewKonversi konversi;
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    /** kategori Akta & SK (kode, nama, deskripsi) */
    private static final String[][] CATS = {
            {"akta", "Akta Perusahaan",       "Akta pendirian dan perubahan badan hukum perusahaan."},
            {"sk",   "Surat Keputusan / SK",  "Surat keputusan dan surat perintah manajemen."},
            {"tdp",  "Tanda Daftar Perusahaan", "Dokumen pendaftaran dan perizinan perusahaan."},
            {"all",  "Semua Dokumen",         "Seluruh dokumen legal pada Akta & SK."},
    };

    private static final List<String> STATUSES = Arrays.asList(
            "Draft", "Under Review", "Active", "Superseded", "Obsolete", "Expired", "Archived");

    private final BlimsService svc;

    public BlimsQmsDocController(BlimsService svc) {
        this.svc = svc;
    }

    /* ---------------- permission (diperiksa di BACKEND, bukan sekadar sembunyikan tombol) ---------------- */
    private boolean canWrite(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a ->
                a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER")
                        || a.getAuthority().equals("ROLE_REVIEWER"));
    }

    private void shell(Model model, Authentication auth) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "governance");
        model.addAttribute("canWrite", canWrite(auth));
    }

    /* ---------------- data ---------------- */
    private List<BlimsMasterItem> docs() { return this.svc.masters("QMS_DOC"); }

    private List<BlimsMasterItem> versions(Long docId) {
        List<BlimsMasterItem> v = new ArrayList<>(this.svc.children("QMS_DOCVER", docId));
        v.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC5())).reversed());
        return v;
    }

    private BlimsMasterItem currentVersion(Long docId) {
        for (BlimsMasterItem v : versions(docId)) if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        List<BlimsMasterItem> all = versions(docId);
        return all.isEmpty() ? null : all.get(0);
    }

    /* ---------------- halaman kategori (card) ---------------- */
    @GetMapping({"/qms/p/akta-sk"})
    public String categories(Model model, Authentication auth) {
        shell(model, auth);
        List<BlimsMasterItem> all = docs();
        List<Map<String, Object>> cards = new ArrayList<>();
        for (String[] c : CATS) {
            int n = 0; String maxYear = "-";
            for (BlimsMasterItem d : all) {
                if (isArchived(d)) continue;
                if ("all".equals(c[0]) || c[0].equalsIgnoreCase(nz(d.getC3()))) {
                    n++;
                    String y = nz(d.getC2());
                    if (!y.isEmpty() && ("-".equals(maxYear) || y.compareTo(maxYear) > 0)) maxYear = y;
                }
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("slug", c[0]); m.put("name", c[1]); m.put("desc", c[2]);
            m.put("count", n); m.put("year", maxYear);
            cards.add(m);
        }
        model.addAttribute("cards", cards);
        return "blims/qms-aktask";
    }

    private boolean isArchived(BlimsMasterItem d) { return "Archived".equalsIgnoreCase(nz(d.getStatus())); }

    /* ---------------- tabel dokumen per kategori ---------------- */
    @GetMapping({"/qms/docs/{cat}"})
    public String list(@PathVariable String cat,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false) String year,
                       @RequestParam(required = false) String type,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String rev,
                       @RequestParam(required = false, defaultValue = "year") String sort,   /* default: terbaru di atas */
                       @RequestParam(required = false, defaultValue = "1") int page,
                       Model model, Authentication auth) {
        shell(model, auth);
        String catName = "Semua Dokumen";
        for (String[] c : CATS) if (c[0].equals(cat)) catName = c[1];

        LinkedHashSet<String> years = new LinkedHashSet<>(), types = new LinkedHashSet<>(), revs = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();

        for (BlimsMasterItem d : docs()) {
            if (!"all".equals(cat) && !cat.equalsIgnoreCase(nz(d.getC3()))) continue;
            BlimsMasterItem v = currentVersion(d.getId());
            String revNo = v == null ? "" : nz(v.getCode());

            if (!nz(d.getC2()).isEmpty()) years.add(nz(d.getC2()));
            if (!nz(d.getC1()).isEmpty()) types.add(nz(d.getC1()));
            revs.add(revNo.isEmpty() ? "-" : revNo);

            if (year != null && !year.isEmpty() && !year.equals(nz(d.getC2()))) continue;
            if (type != null && !type.isEmpty() && !type.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;
            if (rev != null && !rev.isEmpty() && !rev.equals(revNo.isEmpty() ? "-" : revNo)) continue;
            if (q != null && !q.trim().isEmpty()) {
                String needle = q.trim().toLowerCase(Locale.ROOT);
                if (!nz(d.getCode()).toLowerCase(Locale.ROOT).contains(needle)
                        && !nz(d.getName()).toLowerCase(Locale.ROOT).contains(needle)) continue;
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("title", blank(d.getName()));
            m.put("type", blank(d.getC1()));
            m.put("year", blank(d.getC2()));
            /* nomor revisi tidak pernah dikarang: kosong -> "-" */
            m.put("rev", revNo.isEmpty() ? "-" : revNo);
            m.put("issue", v == null ? "-" : blank(v.getC2()));
            m.put("effective", v == null ? "-" : blank(v.getC3()));
            m.put("status", blank(d.getStatus()));
            m.put("verId", v == null ? null : v.getId());
            m.put("file", v == null ? "-" : blank(v.getName()));
            rows.add(m);
        }

        rows.sort((a, b) -> {
            String ka = String.valueOf(a.get("year".equals(sort) ? "year" : "title".equals(sort) ? "title" : "code"));
            String kb = String.valueOf(b.get("year".equals(sort) ? "year" : "title".equals(sort) ? "title" : "code"));
            return "year".equals(sort) ? kb.compareTo(ka) : ka.compareTo(kb);
        });

        int per = 10, total = rows.size();
        int pages = Math.max(1, (int) Math.ceil(total / (double) per));
        page = Math.max(1, Math.min(page, pages));
        List<Map<String, Object>> pageRows = rows.subList(Math.min((page - 1) * per, total), Math.min(page * per, total));

        model.addAttribute("cat", cat);
        model.addAttribute("catName", catName);
        model.addAttribute("rows", pageRows);
        model.addAttribute("total", total);
        model.addAttribute("page", page);
        model.addAttribute("pages", pages);
        model.addAttribute("sort", sort);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("fYear", year == null ? "" : year);
        model.addAttribute("fType", type == null ? "" : type);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("fRev", rev == null ? "" : rev);
        model.addAttribute("years", years);
        model.addAttribute("types", types);
        model.addAttribute("revs", revs);
        model.addAttribute("statuses", STATUSES);
        model.addAttribute("cats", CATS);
        return "blims/qms-doclist";
    }

    /* ---------------- detail dokumen + riwayat revisi + preview ---------------- */
    @GetMapping({"/qms/docs/detail/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_DOC".equals(d.getModule())) return "redirect:/qms/p/akta-sk";
        BlimsMasterItem cur = currentVersion(id);

        List<Map<String, Object>> hist = new ArrayList<>();
        for (BlimsMasterItem v : versions(id)) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", v.getId());
            m.put("rev", nz(v.getCode()).isEmpty() ? "-" : v.getCode());
            m.put("file", blank(v.getName()));
            m.put("issue", blank(v.getC2()));
            m.put("effective", blank(v.getC3()));
            m.put("by", blank(v.getC4()));
            m.put("at", blank(v.getC5()));
            m.put("current", "Y".equalsIgnoreCase(nz(v.getC6())));
            m.put("notes", blank(v.getDescription()));
            m.put("status", blank(v.getStatus()));
            hist.add(m);
        }

        model.addAttribute("d", d);
        model.addAttribute("cur", cur);
        model.addAttribute("curId", cur == null ? null : cur.getId());
        model.addAttribute("hist", hist);
        model.addAttribute("logs", this.svc.children("QMS_DOCLOG", id));
        model.addAttribute("statuses", STATUSES);
        return "blims/qms-docdetail";
    }

    /* ---------------- sajikan file: preview (inline) / download (attachment) ---------------- */
    @GetMapping({"/qms/docs/file/{verId}"})
    public ResponseEntity<?> file(@PathVariable Long verId,
                                  @RequestParam(required = false, defaultValue = "false") boolean download,
                                  Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).build();
        BlimsMasterItem v = this.svc.master(verId);
        /* dipakai bersama oleh seluruh modul dokumen QMS */
        if (v == null || !("QMS_DOCVER".equals(v.getModule())
                || "QMS_JADWALVER".equals(v.getModule())
                || "QMS_KUMFILE".equals(v.getModule())
                || "QMS_INDUKVER".equals(v.getModule())
                || "QMS_MREPORTVER".equals(v.getModule())
                || "QMS_AUDITVER".equals(v.getModule())
                || "QMS_EXTAUDITVER".equals(v.getModule())
                || "QMS_AUDITFILE".equals(v.getModule())
                || "QMS_EXTAUDITFILE".equals(v.getModule())
                || "QMS_SURVEYSHEET".equals(v.getModule())
                || "QMS_SURVEYREPORT".equals(v.getModule())
                || "QMS_PTCERT".equals(v.getModule())
                || "QMS_SUBLABCERT".equals(v.getModule())
                || "QMS_SUBKFILE".equals(v.getModule())
                || "QMS_AUTHVER".equals(v.getModule())
                || "QMS_JDVER".equals(v.getModule())
                || "QMS_FORMVER".equals(v.getModule())
                || "QMS_TEMPLATEVER".equals(v.getModule())
                || "QMS_RECFILE".equals(v.getModule())
                || "QMS_METODEFILE".equals(v.getModule())
                || "QMS_METODEREG".equals(v.getModule())
                || "QMS_ACUANFILE".equals(v.getModule())
                || "QMS_VVFILE".equals(v.getModule())
                || "QMS_KPFILE".equals(v.getModule())
                || "QMS_PARAMREGFILE".equals(v.getModule())
                /* QMS_KRDFILE sempat terlewat di sini: qms-krd-detail.html menautkan
                   berkasnya ke rute ini, jadi seluruh Preview/Download Kaji Ulang
                   Dokumen membalas 404 walau berkasnya tersimpan dengan benar. */
                || "QMS_KRDFILE".equals(v.getModule())
                /* bukti tindakan perbaikan atas temuan audit (alur F, 23 Sep 2026) */
                || "QMS_FINDFILE".equals(v.getModule())
                /* sertifikat personel (Tab Kompetensi & Sertifikat, 23 Sep 2026) */
                || "QMS_PERSONCERTFILE".equals(v.getModule())
                /* checklist & hasil peserta uji profisiensi/banding (alur D) */
                || "QMS_PTDOC".equals(v.getModule())
                || "QMS_PTPESERTA".equals(v.getModule())
                || "QMS_EXTSTDFILE".equals(v.getModule())
                /* tracking dokumen vendor */
                || "QMS_VENDORDOC".equals(v.getModule())))
            return ResponseEntity.notFound().build();

        String storedFile = "QMS_VENDORDOC".equals(v.getModule()) ? nz(v.getC5()) : nz(v.getC1());
        Path p = Paths.get(DIR).resolve(storedFile).normalize();
        /* jangan biarkan nama file keluar dari folder dokumen */
        if (!p.startsWith(Paths.get(DIR).normalize()) || !Files.exists(p)) return ResponseEntity.notFound().build();

        String fn = "QMS_VENDORDOC".equals(v.getModule()) && !nz(v.getC4()).isEmpty()
                ? v.getC4() : (nz(v.getName()).isEmpty() ? p.getFileName().toString() : v.getName());
        /* preview-01okt: Preview harus MENAMPILKAN berkas, bukan mengunduhnya. Sebelumnya hanya PDF yang
           bertipe benar; gambar dan lainnya octet-stream + nosniff sehingga browser mengunduhnya. Berkas
           Word/Excel dijadikan PDF dulu (LibreOffice); bila gagal, kembali ke unduhan. Tombol Download
           (download=true) tetap mengunduh berkas aslinya. */
        MediaType mt = BlimsPreviewKonversi.tipeLangsung(fn);
        Path kirim = p;
        String namaKirim = fn;
        if (!download && mt == null && this.konversi != null && BlimsPreviewKonversi.bisaDikonversi(fn)) {
            Path pdf = this.konversi.kePdf(p);
            if (pdf != null) {
                kirim = pdf;
                mt = MediaType.APPLICATION_PDF;
                int titik = fn.lastIndexOf('.');
                namaKirim = (titik > 0 ? fn.substring(0, titik) : fn) + ".pdf";
            }
        }
        boolean tampil = !download && mt != null;           /* tipe tak dikenal tidak pernah ditampilkan inline */
        if (mt == null) mt = MediaType.APPLICATION_OCTET_STREAM;
        String disp = (tampil ? "inline" : "attachment") + "; filename=\"" + namaKirim.replace("\"", "") + "\"";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disp)
                .contentType(mt)
                .body(new FileSystemResource(kirim.toFile()));
    }

    /* ---------------- tambah dokumen (versi pertama) ---------------- */
    @PostMapping({"/qms/docs/upload"})
    public String upload(@RequestParam String category,
                         @RequestParam String code,
                         @RequestParam String title,
                         @RequestParam String type,
                         @RequestParam String year,
                         @RequestParam(required = false) String rev,
                         @RequestParam(required = false) String edition,
                         @RequestParam(required = false) String issueDate,
                         @RequestParam(required = false) String effectiveDate,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String owner,
                         @RequestParam(required = false) String description,
                         @RequestParam(required = false) String sourceUrl,
                         @RequestParam(required = false) String notes,
                         @RequestParam(required = false) String reviewDate,
                         @RequestParam("file") MultipartFile file,
                         Principal principal, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menambah dokumen."); return "redirect:/qms/docs/" + category; }

        String err = validate(code, title, file);
        if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/qms/docs/" + category; }

        for (BlimsMasterItem d : docs()) {
            if (nz(d.getCode()).equalsIgnoreCase(code.trim())) {
                ra.addFlashAttribute("err", "Nomor dokumen '" + code + "' sudah ada. Gunakan Upload Revisi pada dokumen tersebut.");
                return "redirect:/qms/docs/" + category;
            }
        }

        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/qms/docs/" + category; }

        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_DOC").code(code.trim()).name(title.trim())
                .c1(nz(type)).c2(nz(year)).c3(nz(category)).c4(nz(owner))
                .c5(nz(sourceUrl)).c6(nz(edition))
                /* c7 = tgl kaji ulang berikutnya (dashboard Tab Dokumen) */
                .c7(nz(reviewDate))
                .description(nz(description))
                .status(status == null || status.isEmpty() ? "Draft" : status)
                .build());

        saveVersion(d.getId(), rev, file.getOriginalFilename(), stored, issueDate, effectiveDate,
                principal, notes, true);
        log(d.getId(), "Create", principal, "Dokumen dibuat: " + code);
        ra.addFlashAttribute("msg", "Dokumen '" + title + "' berhasil ditambahkan.");
        return "redirect:/qms/docs/" + category;
    }

    /* ---------------- upload revisi: versi lama TIDAK dihapus ---------------- */
    @PostMapping({"/qms/docs/{id}/revision"})
    public String revision(@PathVariable Long id,
                           @RequestParam(required = false) String rev,
                           @RequestParam(required = false) String issueDate,
                           @RequestParam(required = false) String effectiveDate,
                           @RequestParam(required = false) String notes,
                           @RequestParam("file") MultipartFile file,
                           Principal principal, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah revisi."); return "redirect:/qms/docs/detail/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/qms/p/akta-sk";

        String err = validate(d.getCode(), d.getName(), file);
        if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/qms/docs/detail/" + id; }

        for (BlimsMasterItem v : versions(id)) {
            if (nz(v.getCode()).equalsIgnoreCase(nz(rev)) && !nz(rev).isEmpty()) {
                ra.addFlashAttribute("err", "Revisi '" + rev + "' sudah ada pada dokumen ini.");
                return "redirect:/qms/docs/detail/" + id;
            }
        }

        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/qms/docs/detail/" + id; }

        /* versi lama ditandai Superseded - file lama tetap ada dan tetap bisa dibuka */
        for (BlimsMasterItem v : versions(id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) {
                v.setC6("N");
                v.setStatus("Superseded");
                this.svc.save(v);
            }
        }
        saveVersion(id, rev, file.getOriginalFilename(), stored, issueDate, effectiveDate, principal, notes, true);
        log(id, "Revision", principal, "Revisi baru diunggah: " + (nz(rev).isEmpty() ? "-" : rev));
        ra.addFlashAttribute("msg", "Revisi berhasil diunggah. Versi sebelumnya ditandai Superseded dan tetap dapat dilihat.");
        return "redirect:/qms/docs/detail/" + id;
    }

    /* ---------------- ubah status / arsip ---------------- */
    /**
     * Menyetel tanggal kaji ulang berikutnya ({@code c7}).
     *
     * <p>Kolom baru 23 Sep 2026 untuk tab Document Control pada dashboard QMS:
     * KPI "Due for Review" dan "Overdue" serta keempat keranjang jatuh tempo
     * membacanya. {@code c7} dipilih karena bebas di kedua module - {@code c6}
     * sudah terpakai edisi pada QMS_DOC - sehingga aturannya satu, bukan dua.
     * ({@code c9} tidak boleh dipakai: itu penanda seeder UJI-MASIF.)
     *
     * <p>Dibiarkan kosong berarti "belum ditentukan", BUKAN "tidak perlu
     * ditinjau" - dashboard menghitungnya terpisah dan menyebutkannya.
     */
    @PostMapping({"/qms/docs/{id}/review"})
    public String review(@PathVariable Long id,
                         @RequestParam(required = false) String reviewDate,
                         Principal principal, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin.");
            return "redirect:/qms/docs/detail/" + id;
        }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) {
            return "redirect:/qms/p/akta-sk";
        }
        String old = nz(d.getC7());
        d.setC7(nz(reviewDate));
        this.svc.save(d);
        log(id, "Review", principal, "Tgl kaji ulang: "
                + (old.isEmpty() ? "-" : old) + " -> "
                + (nz(reviewDate).isEmpty() ? "-" : nz(reviewDate)));
        ra.addFlashAttribute("msg", nz(reviewDate).isEmpty()
                ? "Tanggal kaji ulang dikosongkan."
                : "Tanggal kaji ulang disetel ke " + nz(reviewDate) + ".");
        return "redirect:/qms/docs/detail/" + id;
    }

    @PostMapping({"/qms/docs/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Principal principal, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah status."); return "redirect:/qms/docs/detail/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/qms/p/akta-sk";
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", principal, "Status: " + old + " -> " + status);
        ra.addFlashAttribute("msg", "Status dokumen diubah menjadi " + status + ".");
        return "redirect:/qms/docs/detail/" + id;
    }

    /* ---------------- util ---------------- */
    private String validate(String code, String title, MultipartFile file) {
        if (code == null || code.trim().isEmpty()) return "Nomor dokumen wajib diisi.";
        if (title == null || title.trim().isEmpty()) return "Judul dokumen wajib diisi.";
        if (file == null || file.isEmpty()) return "Berkas wajib dipilih.";
        if (file.getSize() > MAX_BYTES) return "Ukuran berkas melebihi 25 MB.";
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")))
            return "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.";
        return null;
    }

    /** simpan berkas dengan nama aman (nama asli tetap dicatat di database) */
    private String store(MultipartFile file) throws IOException {
        Files.createDirectories(Paths.get(DIR));
        String orig = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
        ext = ext.replaceAll("[^A-Za-z0-9.]", "");
        String safe = "doc-" + System.currentTimeMillis() + ext;
        file.transferTo(new File(DIR + safe));
        return safe;
    }

    private void saveVersion(Long docId, String rev, String origName, String stored,
                             String issue, String effective, Principal p, String notes, boolean current) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_DOCVER").parentId(docId)
                .code(nz(rev))
                .name(origName == null ? "" : origName)
                .c1(stored).c2(nz(issue)).c3(nz(effective))
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6(current ? "Y" : "N")
                .description(nz(notes))
                .status(current ? "Active" : "Superseded")
                .build());
    }

    private void log(Long docId, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_DOCLOG").parentId(docId).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
