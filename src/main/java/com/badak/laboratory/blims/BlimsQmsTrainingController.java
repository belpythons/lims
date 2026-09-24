package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.servlet.http.HttpSession;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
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
 * Training Record + proses import yang AMAN (Quality Management System).
 *
 * Alur import sesuai kesepakatan:
 *   1. Upload  -> berkas Excel (.xlsx/.xls)
 *   2. Preview -> isi berkas ditampilkan apa adanya
 *   3. Mapping -> kolom berkas dipetakan ke field sistem
 *   4. Validasi-> baris tanpa NO.PEK / judul / priority ditandai
 *   5. Duplikat-> dibandingkan dengan data yang SUDAH ada di sistem
 *   6. Konfirmasi -> tidak ada yang tersimpan sampai user menekan tombol
 *   7. Hasil import -> jumlah tersimpan / dilewati
 *   8. Audit log -> siapa, kapan, berkas apa, berapa baris
 *
 * Tidak ada data yang masuk otomatis. Berkas asli tidak diubah.
 * Memakai Apache POI yang SUDAH tersedia di aplikasi (tanpa package baru).
 *
 * Penyimpanan memakai tabel generik blims_master_item:
 *   QMS_TRAINING : code=no.pek, name=course title, c1=nama, c2=course topic,
 *                  c3=rencana pelaksanaan, c4=priority, c5=departemen, c6=seksi,
 *                  c7=tanggal pelaksanaan, c8=penyelenggara,
 *                  c9=jejak tarik HRIS ("HRIS|yyyy-MM-dd HH:mm"),
 *                  description=jabatan, status=Selesai|Akan Datang
 *   QMS_TRAINCERT: parentId=id training, name=nama berkas asli, c1=berkas tersimpan,
 *                  c2=nomor sertifikat, c3=diunggah oleh, c4=waktu unggah, status
 *
 * revisi44-24sep: c7/c8 dan QMS_TRAINCERT ditambahkan supaya training yang SUDAH
 * diikuti bisa dibedakan dari yang AKAN DATANG, dan sertifikatnya bisa dilampirkan
 * dari LIMS pada baris yang ditarik dari HRIS maupun dari import Excel.
 *   QMS_IMPORTLOG: name=nama berkas, c1=user, c2=waktu, c3=total baris,
 *                  c4=tersimpan, c5=dilewati, description=catatan
 */
@Controller
public class BlimsQmsTrainingController {

    private static final String SESSION_KEY = "qmsTnaPreview";
    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    private final BlimsService svc;
    private final HrisPersonelClient hris;

    public BlimsQmsTrainingController(BlimsService svc, HrisPersonelClient hris) {
        this.svc = svc;
        this.hris = hris;
    }

    /* revisi44-24sep: Konvensi D - pengisian data hanya untuk admin. */
    static boolean isAdmin(Authentication auth) {
        if (auth == null) return false;
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    /**
     * Status training: hanya "Selesai" atau "Akan Datang".
     *
     * <p>Data lama dari import Excel memakai "Planned"; itu dipetakan saat
     * dibaca. Baris yang sudah punya tanggal pelaksanaan dianggap selesai walau
     * statusnya belum diperbarui -- tanggal terisi adalah bukti yang lebih kuat
     * daripada status yang lupa diubah.
     */
    static String statusTampil(String raw, String tglPelaksanaan) {
        String v = nz(raw);
        if (v.equalsIgnoreCase("Selesai") || v.equalsIgnoreCase("Completed")
                || v.equalsIgnoreCase("Done")) return "Selesai";
        if (!nz(tglPelaksanaan).isEmpty()) return "Selesai";
        return "Akan Datang";
    }

    /* kolom yang diharapkan; dipakai untuk mapping + ditampilkan ke user */
    private static final String[][] MAP = {
            {"NO.PEK.",             "code",        "Nomor pekerja"},
            {"NAMA",                "c1",          "Nama personel"},
            {"DEPARTEMEN",          "c5",          "Departemen"},
            {"SEKSI",               "c6",          "Seksi"},
            {"JABATAN",             "description", "Jabatan"},
            {"PRIORITY",            "c4",          "Priority"},
            {"COURSE TITLE",        "name",        "Nama training"},
            {"COURSE TOPIC",        "c2",          "Topik / kode kursus"},
            {"RENCANA PELAKSANAAN", "c3",          "Rencana pelaksanaan"},
    };

    private void shell(Model model) {
        model.addAttribute("menu", BlimsQmsController.menu());
        model.addAttribute("activeCat", "personnel");
    }

    private void shell(Model model, Authentication auth) {
        shell(model);
        model.addAttribute("canWrite", isAdmin(auth));
        model.addAttribute("hrisSiap", this.hris.tersedia());
        model.addAttribute("hrisKeterangan", this.hris.keterangan());
    }

    /** Sertifikat terlampir pada satu baris training, terbaru di atas. */
    private List<BlimsMasterItem> sertifikat(Long trainingId) {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.children("QMS_TRAINCERT", trainingId));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC4())).reversed());
        return l;
    }

    /* ---------------- Training Record ---------------- */
    @GetMapping({"/qms/p/training-record"})
    public String list(Model model, Authentication auth) {
        shell(model, auth);
        List<Map<String, Object>> rows = new ArrayList<>();
        int selesai = 0;
        java.util.LinkedHashSet<String> pekerja = new java.util.LinkedHashSet<>();
        for (BlimsMasterItem m : this.svc.masters("QMS_TRAINING")) {
            List<BlimsMasterItem> certs = sertifikat(m.getId());
            String st = statusTampil(m.getStatus(), m.getC7());
            if ("Selesai".equals(st)) selesai++;
            String kunci = nz(m.getCode()).isEmpty() ? nz(m.getC1()) : nz(m.getCode());
            if (!kunci.isEmpty()) pekerja.add(kunci.toLowerCase(Locale.ROOT));

            Map<String, Object> r = new LinkedHashMap<>();
            r.put("id", m.getId());
            r.put("nopek", nz(m.getCode()));
            r.put("nama", nz(m.getC1()));
            r.put("dep", nz(m.getC5()));
            r.put("seksi", nz(m.getC6()));
            r.put("jabatan", nz(m.getDescription()));
            r.put("priority", nz(m.getC4()));
            r.put("title", nz(m.getName()));
            r.put("topic", nz(m.getC2()));
            r.put("rencana", nz(m.getC3()));
            r.put("pelaksanaan", nz(m.getC7()));
            r.put("penyelenggara", nz(m.getC8()));
            r.put("status", st);
            r.put("certs", certs);
            r.put("adaCert", !certs.isEmpty());
            rows.add(r);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("kTotal", rows.size());
        model.addAttribute("kSelesai", selesai);
        model.addAttribute("kAkanDatang", rows.size() - selesai);
        model.addAttribute("kPekerja", pekerja.size());
        model.addAttribute("logs", this.svc.masters("QMS_IMPORTLOG"));
        model.addAttribute("mapping", MAP);
        return "blims/qms-training-record";
    }

    /* ---------------- tambah / ubah satu baris training ---------------- */
    @PostMapping({"/qms/training/save"})
    public String simpan(@RequestParam(required = false) Long id,
                         @RequestParam(required = false) String nopek,
                         @RequestParam(required = false) String nama,
                         @RequestParam(required = false) String dep,
                         @RequestParam(required = false) String seksi,
                         @RequestParam(required = false) String jabatan,
                         @RequestParam(required = false) String priority,
                         @RequestParam String title,
                         @RequestParam(required = false) String topic,
                         @RequestParam(required = false) String rencana,
                         @RequestParam(required = false) String pelaksanaan,
                         @RequestParam(required = false) String penyelenggara,
                         @RequestParam(required = false) String status,
                         Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/p/training-record";
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengubah training record.");
            return back;
        }
        if (nz(title).isEmpty()) {
            ra.addFlashAttribute("err", "Nama training (Course Title) wajib diisi.");
            return back;
        }
        BlimsMasterItem m;
        if (id != null) {
            m = this.svc.master(id);
            /* modul WAJIB diperiksa: blims_master_item dipakai bersama 16+ modul */
            if (m == null || !"QMS_TRAINING".equals(m.getModule())) {
                ra.addFlashAttribute("err", "Data training tidak ditemukan.");
                return back;
            }
        } else {
            m = BlimsMasterItem.builder().module("QMS_TRAINING").build();
        }
        m.setCode(nz(nopek)); m.setC1(nz(nama)); m.setC5(nz(dep)); m.setC6(nz(seksi));
        m.setDescription(nz(jabatan)); m.setC4(nz(priority));
        m.setName(nz(title)); m.setC2(nz(topic)); m.setC3(nz(rencana));
        m.setC7(nz(pelaksanaan)); m.setC8(nz(penyelenggara));
        m.setStatus(statusTampil(status, pelaksanaan));
        this.svc.save(m);
        ra.addFlashAttribute("msg", id != null ? "Data training diperbarui."
                : "Data training ditambahkan.");
        return back;
    }

    @PostMapping({"/qms/training/{id}/delete"})
    public String hapus(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/p/training-record";
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menghapus training record.");
            return back;
        }
        BlimsMasterItem m = this.svc.master(id);
        if (m == null || !"QMS_TRAINING".equals(m.getModule())) {
            ra.addFlashAttribute("err", "Data training tidak ditemukan.");
            return back;
        }
        for (BlimsMasterItem c : sertifikat(id)) this.svc.deleteMaster(c.getId());
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Data training dihapus.");
        return back;
    }

    /* ---------------- sertifikat pelatihan ---------------- */
    @PostMapping({"/qms/training/{id}/cert"})
    public String unggahSertifikat(@PathVariable Long id,
                                   @RequestParam(required = false) String certNo,
                                   @RequestParam("file") MultipartFile file,
                                   Principal p, Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/p/training-record";
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin mengunggah sertifikat.");
            return back;
        }
        BlimsMasterItem m = this.svc.master(id);
        if (m == null || !"QMS_TRAINING".equals(m.getModule())) {
            ra.addFlashAttribute("err", "Data training tidak ditemukan.");
            return back;
        }
        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("err", "Berkas sertifikat wajib dipilih.");
            return back;
        }
        if (file.getSize() > MAX_BYTES) {
            ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB.");
            return back;
        }
        String fn = file.getOriginalFilename() == null ? ""
                : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".jpg") || fn.endsWith(".jpeg")
                || fn.endsWith(".png") || fn.endsWith(".docx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau gambar.");
            return back;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String ext = fn.contains(".") ? fn.substring(fn.lastIndexOf('.'))
                    .replaceAll("[^a-z0-9.]", "") : "";
            stored = "traincert-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return back;
        }
        /* sertifikat DITAMBAHKAN, bukan menggantikan: satu training bisa punya
           sertifikat kehadiran dan sertifikat kompetensi sekaligus */
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_TRAINCERT").parentId(id)
                .name(file.getOriginalFilename()).c1(stored).c2(nz(certNo))
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .status("Active").build());
        ra.addFlashAttribute("msg", "Sertifikat pelatihan diunggah.");
        return back;
    }

    @PostMapping({"/qms/training/{id}/cert/{certId}/delete"})
    public String hapusSertifikat(@PathVariable Long id, @PathVariable Long certId,
                                  Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/p/training-record";
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menghapus sertifikat.");
            return back;
        }
        BlimsMasterItem c = this.svc.master(certId);
        /* sertifikat WAJIB milik baris training ini: tanpa pemeriksaan itu sebuah
           id acak bisa menghapus lampiran baris mana pun */
        if (c == null || !"QMS_TRAINCERT".equals(c.getModule())
                || !id.equals(c.getParentId())) {
            ra.addFlashAttribute("err", "Sertifikat tidak ditemukan pada baris training ini.");
            return back;
        }
        this.svc.deleteMaster(certId);
        ra.addFlashAttribute("msg", "Sertifikat dihapus.");
        return back;
    }

    /* ---------------- Update from HRIS ---------------- */
    @PostMapping({"/qms/p/training-record/hris"})
    public String tarikHris(Authentication auth, RedirectAttributes ra) {
        String back = "redirect:/qms/p/training-record";
        if (!isAdmin(auth)) {
            ra.addFlashAttribute("err", "Hanya Administrator yang memiliki izin menarik data HRIS.");
            return back;
        }
        if (!this.hris.tersedia()) {
            ra.addFlashAttribute("err", this.hris.keterangan());
            return back;
        }
        List<BlimsMasterItem> ada = new ArrayList<>(this.svc.masters("QMS_TRAINING"));
        int baru = 0;
        String jejak = "HRIS|" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        for (BlimsMasterItem person : this.svc.masters("MPS_PERSON")) {
            HrisPersonelClient.Personel p = this.hris.ambil(nz(person.getCode()));
            if (p == null) continue;
            for (HrisPersonelClient.Riwayat r : p.riwayat) {
                if (r == null || !"Pelatihan".equalsIgnoreCase(nz(r.bagian))) continue;
                if (nz(r.uraian).isEmpty()) continue;
                boolean sudah = false;
                for (BlimsMasterItem m : ada) {
                    if (nz(m.getCode()).equalsIgnoreCase(nz(person.getCode()))
                            && nz(m.getName()).equalsIgnoreCase(nz(r.uraian))) { sudah = true; break; }
                }
                if (sudah) continue;   /* idempoten: menarik dua kali tidak menggandakan */
                BlimsMasterItem m = this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_TRAINING")
                        .code(nz(person.getCode())).c1(nz(person.getName()))
                        .c5(nz(person.getC2())).c6(nz(person.getC5()))
                        .description(nz(person.getC1()))
                        .name(nz(r.uraian)).c2(nz(r.keterangan))
                        .c3(nz(r.mulai)).c7(nz(r.selesai)).c8(nz(r.institusi))
                        .c9(jejak)
                        .status(statusTampil(null, r.selesai))
                        .build());
                ada.add(m);
                baru++;
            }
        }
        ra.addFlashAttribute("msg", "Training record diperbarui dari HRIS. " + baru
                + " baris baru ditambahkan; baris yang sudah ada tidak digandakan "
                + "dan sertifikat yang sudah dilampirkan di LIMS tetap utuh.");
        return back;
    }

    /* ---------------- 1-5. Upload -> preview + validasi + duplikat ---------------- */
    @PostMapping({"/qms/p/training-record/upload"})
    public String upload(@RequestParam("file") MultipartFile file,
                         HttpSession session, Model model, RedirectAttributes ra) {
        shell(model);
        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("err", "Berkas belum dipilih.");
            return "redirect:/qms/p/training-record";
        }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!fn.endsWith(".xlsx") && !fn.endsWith(".xls")) {
            ra.addFlashAttribute("err", "Format tidak didukung. Gunakan berkas Excel (.xlsx atau .xls). "
                    + "Aplikasi belum memiliki pembaca PDF.");
            return "redirect:/qms/p/training-record";
        }

        List<Map<String, String>> rows = new ArrayList<>();
        List<String> headers = new ArrayList<>();
        try (InputStream in = file.getInputStream(); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sh = wb.getSheetAt(0);
            Row head = sh.getRow(sh.getFirstRowNum());
            if (head == null) throw new IllegalStateException("Berkas kosong.");
            for (int c = 0; c < head.getLastCellNum(); c++) headers.add(cell(head.getCell(c)));

            for (int r = sh.getFirstRowNum() + 1; r <= sh.getLastRowNum(); r++) {
                Row row = sh.getRow(r);
                if (row == null) continue;
                Map<String, String> m = new LinkedHashMap<>();
                boolean any = false;
                for (int c = 0; c < headers.size(); c++) {
                    String v = cell(row.getCell(c));
                    m.put(headers.get(c), v);
                    if (!v.isEmpty()) any = true;
                }
                if (any) rows.add(m);
            }
        } catch (Exception e) {
            ra.addFlashAttribute("err", "Berkas tidak dapat dibaca: " + e.getMessage());
            return "redirect:/qms/p/training-record";
        }

        /* kunci data yang sudah ada -> deteksi duplikat */
        LinkedHashSet<String> existing = new LinkedHashSet<>();
        for (BlimsMasterItem m : this.svc.masters("QMS_TRAINING")) {
            existing.add(key(m.getCode(), m.getName()));
        }

        /* petakan kolom berkas -> kolom yang diharapkan (toleran beda titik/spasi/huruf) */
        Map<String, String> col = new LinkedHashMap<>();
        List<String[]> mapRows = new ArrayList<>();
        for (String[] mp : MAP) {
            String actual = resolve(headers, mp[0]);
            if (actual != null) col.put(mp[0], actual);
            mapRows.add(new String[]{mp[0], mp[1], mp[2],
                    actual == null ? "Tidak ada" : "Ada", actual == null ? "-" : actual});
        }

        int ok = 0, bad = 0, dup = 0;
        List<Map<String, Object>> preview = new ArrayList<>();
        LinkedHashSet<String> seenInFile = new LinkedHashSet<>();
        for (Map<String, String> m : rows) {
            String nopek = val(m, col, "NO.PEK.");
            String title = val(m, col, "COURSE TITLE");
            String prio = val(m, col, "PRIORITY");

            List<String> problems = new ArrayList<>();
            if (nopek.isEmpty()) problems.add("NO.PEK kosong");
            if (title.isEmpty()) problems.add("COURSE TITLE kosong");
            if (!prio.isEmpty() && !prio.matches("[123]")) problems.add("PRIORITY harus 1/2/3");

            String k = key(nopek, title);
            boolean isDupDb = existing.contains(k);
            boolean isDupFile = !seenInFile.add(k);
            if (isDupDb) problems.add("sudah ada di sistem");
            if (isDupFile) problems.add("ganda di dalam berkas");

            Map<String, Object> p = new LinkedHashMap<>(m);
            /* nilai kanonik disimpan terpisah (berawalan #) supaya tahap konfirmasi
               tidak bergantung pada penulisan header di berkas */
            for (String[] mp : MAP) p.put("#" + mp[0], val(m, col, mp[0]));
            p.put("_problems", String.join("; ", problems));
            boolean skip = !problems.isEmpty();
            p.put("_skip", skip);
            preview.add(p);

            if (skip) { if (isDupDb || isDupFile) dup++; else bad++; } else ok++;
        }

        session.setAttribute(SESSION_KEY, preview);
        session.setAttribute(SESSION_KEY + "File", file.getOriginalFilename());

        model.addAttribute("headers", headers);
        model.addAttribute("preview", preview);
        model.addAttribute("mapRows", mapRows);
        model.addAttribute("fileName", file.getOriginalFilename());
        model.addAttribute("cOk", ok);
        model.addAttribute("cBad", bad);
        model.addAttribute("cDup", dup);
        model.addAttribute("cTotal", preview.size());
        return "blims/qms-training-import";
    }

    /* ---------------- 6-8. Konfirmasi -> simpan + audit log ---------------- */
    @PostMapping({"/qms/p/training-record/confirm"})
    @SuppressWarnings("unchecked")
    public String confirm(HttpSession session, Principal principal, RedirectAttributes ra) {
        List<Map<String, Object>> preview = (List<Map<String, Object>>) session.getAttribute(SESSION_KEY);
        String fileName = (String) session.getAttribute(SESSION_KEY + "File");
        if (preview == null || preview.isEmpty()) {
            ra.addFlashAttribute("err", "Tidak ada data preview. Silakan unggah berkas lagi.");
            return "redirect:/qms/p/training-record";
        }

        int saved = 0, skipped = 0;
        for (Map<String, Object> p : preview) {
            if (Boolean.TRUE.equals(p.get("_skip"))) { skipped++; continue; }
            BlimsMasterItem it = BlimsMasterItem.builder()
                    .module("QMS_TRAINING")
                    .code(s(p, "#NO.PEK."))
                    .name(s(p, "#COURSE TITLE"))
                    .c1(s(p, "#NAMA"))
                    .c2(s(p, "#COURSE TOPIC"))
                    .c3(s(p, "#RENCANA PELAKSANAAN"))
                    .c4(s(p, "#PRIORITY"))
                    .c5(s(p, "#DEPARTEMEN"))
                    .c6(s(p, "#SEKSI"))
                    .description(s(p, "#JABATAN"))
                    .status("Planned")
                    .build();
            this.svc.save(it);
            saved++;
        }

        /* audit log: jejak siapa mengimpor apa dan kapan */
        String who = principal != null ? principal.getName() : "unknown";
        String when = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"));
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_IMPORTLOG")
                .name(fileName == null ? "(tanpa nama)" : fileName)
                .c1(who).c2(when)
                .c3(String.valueOf(preview.size()))
                .c4(String.valueOf(saved))
                .c5(String.valueOf(skipped))
                .description("Import Training Record (TNA)")
                .status("Completed")
                .build());

        session.removeAttribute(SESSION_KEY);
        session.removeAttribute(SESSION_KEY + "File");
        ra.addFlashAttribute("msg", "Import selesai: " + saved + " tersimpan, " + skipped + " dilewati.");
        return "redirect:/qms/p/training-record";
    }

    @PostMapping({"/qms/p/training-record/cancel"})
    public String cancel(HttpSession session, RedirectAttributes ra) {
        session.removeAttribute(SESSION_KEY);
        session.removeAttribute(SESSION_KEY + "File");
        ra.addFlashAttribute("msg", "Import dibatalkan. Tidak ada data yang disimpan.");
        return "redirect:/qms/p/training-record";
    }

    /* ---------------- util ---------------- */
    private static String cell(Cell c) {
        if (c == null) return "";
        try {
            switch (c.getCellType()) {
                case STRING:  return c.getStringCellValue().trim();
                case NUMERIC: {
                    double d = c.getNumericCellValue();
                    return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
                }
                case BOOLEAN: return String.valueOf(c.getBooleanCellValue());
                case FORMULA: return c.getCellFormula();
                default: return "";
            }
        } catch (Exception e) { return ""; }
    }
    /** Samakan bentuk header agar beda titik/spasi/huruf besar tidak menggagalkan import.
     *  Contoh: "NO.PEK." , "No Pek" , "no.pek" -> semuanya jadi "NO PEK". */
    private static String norm(String s) {
        if (s == null) return "";
        return s.toUpperCase(Locale.ROOT).replace(".", " ").replace("_", " ")
                .replaceAll(" +", " ").trim();
    }
    /** Cari nama kolom asli pada berkas yang cocok dengan kolom yang diharapkan. */
    private static String resolve(List<String> headers, String expected) {
        String want = norm(expected);
        for (String h : headers) if (norm(h).equals(want)) return h;
        return null;
    }
    private static String get(Map<String, String> m, String k) {
        String v = m.get(k);
        return v == null ? "" : v.trim();
    }
    private static String s(Map<String, Object> m, String k) {
        Object v = m.get(k);
        return v == null ? "" : String.valueOf(v).trim();
    }
    /** ambil nilai kolom yang diharapkan dari satu baris berkas */
    private static String val(Map<String, String> row, Map<String, String> col, String expected) {
        String actual = col.get(expected);
        return actual == null ? "" : get(row, actual);
    }
    private static String key(String nopek, String title) {
        return (nz(nopek) + "|" + nz(title)).toLowerCase(Locale.ROOT);
    }
    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
