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
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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

/**
 * Vendor Document Tracking - Pelacakan dokumen vendor yang telah disubmit
 * dari tahun ke tahun (SOW, Invoice, Berita Acara, PDF Vendor Evaluation, Kontrak/PO, dll).
 *
 * Menggunakan blims_master_item (tanpa tabel baru):
 *   QMS_VENDORDOC:
 *     c1          = Tahun (mis. 2026, 2025, 2024...)
 *     c2          = Nama Perusahaan / Vendor
 *     name        = Nama / Judul Dokumen (mis. SOW Kalibrasi Alat, Invoice Reagen, Berita Acara, Vendor Evaluation 2025)
 *     c3          = Jenis Dokumen (SOW, Invoice, Berita Acara, Vendor Evaluation, Surat Penawaran, Kontrak / PO, Sertifikat, Lainnya)
 *     code        = Nomor Dokumen / Referensi (mis. SOW-2026-001)
 *     c4          = Nama File Asli
 *     c5          = Nama File Tersimpan di DIR
 *     c6          = Tanggal Dokumen / Submit
 *     c7          = Diunggah oleh
 *     c8          = Waktu Unggah (yyyy-MM-dd HH:mm)
 *     description = Catatan / Keterangan
 *     status      = Status (Submitted, Verified, Active, Archived)
 *     orderNo     = Sequence / Sort
 *
 *   QMS_VENDORDOCLOG:
 *     parentId    = id dokumen
 *     name        = aksi
 *     c1          = oleh
 *     c2          = waktu
 *     description = catatan aksi
 */
@Controller
public class BlimsQmsVendorController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    /* revisi40-24sep: daftar jenis mengikuti sepuluh jenis dokumen kelengkapan
       Sub Kontrak, ditambah Vendor Evaluation dan beberapa jenis unggahan
       manual. Tanpa ini enam jenis baru dari Sub Kontrak jatuh ke "Lainnya". */
    static final List<String> JENIS_DOKUMEN = Arrays.asList(
            "SOW", "Memo", "Analisis Resiko", "TRA", "Quotation", "Estimasi Biaya",
            "Garansi", "Service Report", "Invoice", "Berita Acara",
            "Vendor Evaluation", "Surat Penawaran", "Kontrak / PO", "Sertifikat", "Lainnya");

    /**
     * Nama jenis dokumen untuk sebuah slot berkas Sub Kontrak.
     *
     * <p>Dibaca langsung dari {@link BlimsQmsSubkController#SLOTS} supaya
     * menambah jenis dokumen di Sub Kontrak otomatis ikut terlacak di sini,
     * tanpa perlu menyalin daftarnya untuk kedua kalinya.
     */
    static String jenisUntukSlot(String slot) {
        String k = slot == null ? "" : slot.trim();
        if ("eval".equalsIgnoreCase(k)) return "Vendor Evaluation";
        for (String[] sl : BlimsQmsSubkController.SLOTS) {
            if (sl[0].equalsIgnoreCase(k)) return sl[1];
        }
        return "Lainnya";
    }
    static final List<String> STATUS_LIST = Arrays.asList("Submitted", "Verified", "Active", "Archived");

    private final BlimsService svc;

    public BlimsQmsVendorController(BlimsService svc) {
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
        model.addAttribute("activeCat", "external-lab");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> docs() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_VENDORDOC"));
        l.sort((a, b) -> {
            int y1 = parseYear(a.getC1());
            int y2 = parseYear(b.getC1());
            if (y1 != y2) return Integer.compare(y2, y1); // tahun terbaru di atas
            long id1 = a.getId() == null ? 0L : a.getId();
            long id2 = b.getId() == null ? 0L : b.getId();
            return Long.compare(id2, id1);
        });
        return l;
    }

    private static int parseYear(String s) {
        if (s == null || s.trim().isEmpty()) return 0;
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    /* ---------------- daftar tracking dokumen vendor ---------------- */
    @GetMapping({"/qms/p/vendor-document-tracking", "/qms/p/vendor-evaluation"})
    public String list(@RequestParam(required = false) String tahun,
                       @RequestParam(required = false) String perusahaan,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String q,
                       Model model, Authentication auth) {
        shell(model, auth);

        int currentYear = LocalDate.now().getYear();
        String currentYearStr = String.valueOf(currentYear);

        List<Map<String, Object>> rows = new ArrayList<>();
        Set<String> tahunSet = new LinkedHashSet<>();
        // Pastikan tahun sekarang dan 3 tahun terakhir ada di filter
        for (int y = currentYear + 1; y >= currentYear - 4; y--) {
            tahunSet.add(String.valueOf(y));
        }
        Set<String> perusahaanSet = new LinkedHashSet<>();
        int total = 0, thisYearCount = 0, hasFileCount = 0;

        // 1. Dokumen dari QMS_VENDORDOC (Input manual)
        for (BlimsMasterItem d : docs()) {
            String docYear = nz(d.getC1());
            String vendorName = nz(d.getC2());
            String docType = nz(d.getC3());
            String docTitle = nz(d.getName());
            String docCode = nz(d.getCode());
            String fileName = nz(d.getC4());
            String storedFile = nz(d.getC5());

            if (!docYear.isEmpty()) tahunSet.add(docYear);
            if (!vendorName.isEmpty()) perusahaanSet.add(vendorName);

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("fileId", d.getId());
            m.put("source", "Manual");
            m.put("subkRowId", null);
            m.put("tahun", docYear.isEmpty() ? "-" : docYear);
            m.put("perusahaan", vendorName.isEmpty() ? "-" : vendorName);
            m.put("namaDokumen", docTitle.isEmpty() ? "-" : docTitle);
            m.put("jenisDokumen", docType.isEmpty() ? "Lainnya" : docType);
            m.put("nomorDokumen", docCode);
            m.put("fileName", fileName);
            m.put("hasFile", !storedFile.isEmpty());
            m.put("fileUrl", "/qms/docs/file/" + d.getId());
            m.put("tanggalDokumen", nz(d.getC6()).isEmpty() ? "-" : d.getC6());
            m.put("uploadedBy", nz(d.getC7()).isEmpty() ? "-" : d.getC7());
            m.put("uploadTime", nz(d.getC8()));
            m.put("status", nz(d.getStatus()).isEmpty() ? "Submitted" : d.getStatus());
            m.put("catatan", nz(d.getDescription()));
            rows.add(m);
        }

        // 2. Dokumen otomatis dari Laboratorium Subkontrak (QMS_SUBKFILE & QMS_SUBKEVAL)
        for (BlimsMasterItem y : this.svc.masters("QMS_SUBK")) {
            String yearVal = nz(y.getC1());
            if (!yearVal.isEmpty()) tahunSet.add(yearVal);

            for (BlimsMasterItem r : this.svc.children("QMS_SUBKROW", y.getId())) {
                String vendorName = nz(r.getC1());
                if (!vendorName.isEmpty()) perusahaanSet.add(vendorName);

                // Tarik file SOW, Invoice, Berita Acara, Eval
                List<BlimsMasterItem> subkFiles = this.svc.children("QMS_SUBKFILE", r.getId());
                boolean hasEvalFile = false;
                for (BlimsMasterItem f : subkFiles) {
                    /* revisi40-24sep: satu jenis dokumen kini boleh memuat banyak
                       berkas, jadi yang disaring hanya berkas yang sudah ditandai
                       usang -- bukan "hanya yang bertanda Y". */
                    if ("N".equalsIgnoreCase(nz(f.getC6()))) continue;
                    String slot = nz(f.getCode()).toLowerCase(Locale.ROOT);
                    if ("eval".equals(slot)) hasEvalFile = true;

                    String docType = jenisUntukSlot(slot);
                    String docTitle = "Vendor Evaluation".equals(docType)
                            ? "Vendor Evaluation (FL/CTR.03)" : docType;

                    String docDate = nz(f.getC4());
                    if (docDate.length() >= 10) docDate = docDate.substring(0, 10);

                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", f.getId());
                    m.put("fileId", f.getId());
                    m.put("source", "Subkontrak");
                    m.put("subkRowId", r.getId());
                    m.put("tahun", yearVal.isEmpty() ? "-" : yearVal);
                    m.put("perusahaan", vendorName.isEmpty() ? "-" : vendorName);
                    m.put("namaDokumen", docTitle);
                    m.put("jenisDokumen", docType);
                    m.put("nomorDokumen", "");
                    m.put("fileName", nz(f.getName()));
                    m.put("hasFile", true);
                    m.put("fileUrl", "/qms/docs/file/" + f.getId());
                    m.put("tanggalDokumen", docDate.isEmpty() ? "-" : docDate);
                    m.put("uploadedBy", nz(f.getC3()).isEmpty() ? "-" : f.getC3());
                    m.put("uploadTime", nz(f.getC4()));
                    m.put("status", "Active");
                    m.put("catatan", "Tersinkronisasi dari Subkontrak Tahun " + yearVal);
                    rows.add(m);
                }

                // Jika ada evaluasi tetapi belum ada file PDF bertanda tangan diunggah
                List<BlimsMasterItem> evals = this.svc.children("QMS_SUBKEVAL", r.getId());
                if (!hasEvalFile && !evals.isEmpty()) {
                    BlimsMasterItem ev = evals.get(0);
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", ev.getId());
                    m.put("fileId", null);
                    m.put("source", "Subkontrak");
                    m.put("subkRowId", r.getId());
                    m.put("tahun", yearVal.isEmpty() ? "-" : yearVal);
                    m.put("perusahaan", vendorName.isEmpty() ? "-" : vendorName);
                    m.put("namaDokumen", "Vendor Evaluation (FL/CTR.03)");
                    m.put("jenisDokumen", "Vendor Evaluation");
                    m.put("nomorDokumen", nz(ev.getCode()));
                    m.put("fileName", "-");
                    m.put("hasFile", false);
                    m.put("fileUrl", null);
                    m.put("tanggalDokumen", nz(ev.getC1()).isEmpty() ? "-" : ev.getC1());
                    m.put("uploadedBy", "-");
                    m.put("uploadTime", "");
                    m.put("status", "Belum diunggah");
                    m.put("catatan", "Evaluasi sudah dinilai. Berkas bertanda tangan belum diunggah.");
                    rows.add(m);
                }
            }
        }

        // Urutkan rows: tahun terbaru di atas, lalu perusahaan A-Z
        rows.sort((a, b) -> {
            int y1 = parseYear((String) a.get("tahun"));
            int y2 = parseYear((String) b.get("tahun"));
            if (y1 != y2) return Integer.compare(y2, y1);
            String p1 = String.valueOf(a.get("perusahaan"));
            String p2 = String.valueOf(b.get("perusahaan"));
            return p1.compareToIgnoreCase(p2);
        });

        // Filter rows
        String needle = q == null ? "" : q.trim().toLowerCase(Locale.ROOT);
        List<Map<String, Object>> filteredRows = new ArrayList<>();

        for (Map<String, Object> r : rows) {
            total++;
            String docYear = (String) r.get("tahun");
            String vendorName = (String) r.get("perusahaan");
            String docType = (String) r.get("jenisDokumen");
            String docTitle = (String) r.get("namaDokumen");
            String docCode = (String) r.get("nomorDokumen");
            String fileName = (String) r.get("fileName");
            boolean hasFile = (Boolean) r.get("hasFile");

            if (currentYearStr.equals(docYear)) thisYearCount++;
            if (hasFile) hasFileCount++;

            // Filtering
            if (tahun != null && !tahun.trim().isEmpty() && !tahun.trim().equals(docYear)) continue;
            if (perusahaan != null && !perusahaan.trim().isEmpty() && !perusahaan.trim().equalsIgnoreCase(vendorName)) continue;
            if (jenis != null && !jenis.trim().isEmpty() && !jenis.trim().equalsIgnoreCase(docType)) continue;
            if (!needle.isEmpty()) {
                boolean match = docTitle.toLowerCase(Locale.ROOT).contains(needle)
                        || vendorName.toLowerCase(Locale.ROOT).contains(needle)
                        || docCode.toLowerCase(Locale.ROOT).contains(needle)
                        || docType.toLowerCase(Locale.ROOT).contains(needle)
                        || fileName.toLowerCase(Locale.ROOT).contains(needle)
                        || String.valueOf(r.get("catatan")).toLowerCase(Locale.ROOT).contains(needle);
                if (!match) continue;
            }

            filteredRows.add(r);
        }

        List<String> sortedTahunList = new ArrayList<>(tahunSet);
        sortedTahunList.sort((a, b) -> Integer.compare(parseYear(b), parseYear(a)));

        List<String> sortedPerusahaanList = new ArrayList<>(perusahaanSet);
        sortedPerusahaanList.sort(String.CASE_INSENSITIVE_ORDER);

        model.addAttribute("rows", filteredRows);
        model.addAttribute("tahunList", sortedTahunList);
        model.addAttribute("perusahaanList", sortedPerusahaanList);
        model.addAttribute("jenisList", JENIS_DOKUMEN);
        model.addAttribute("statusList", STATUS_LIST);

        model.addAttribute("fTahun", tahun == null ? "" : tahun.trim());
        model.addAttribute("fPerusahaan", perusahaan == null ? "" : perusahaan.trim());
        model.addAttribute("fJenis", jenis == null ? "" : jenis.trim());
        model.addAttribute("q", q == null ? "" : q.trim());

        model.addAttribute("kTotal", total);
        model.addAttribute("kVendors", perusahaanSet.size());
        model.addAttribute("kThisYear", thisYearCount);
        model.addAttribute("kHasFile", hasFileCount);
        model.addAttribute("currentYear", currentYearStr);

        return "blims/qms-vendor";
    }

    /* ---------------- simpan dokumen tracking baru ---------------- */
    @PostMapping({"/qms/vendor-document/save"})
    public String save(@RequestParam String tahun,
                       @RequestParam String perusahaan,
                       @RequestParam String namaDokumen,
                       @RequestParam(required = false) String jenisDokumen,
                       @RequestParam(required = false) String nomorDokumen,
                       @RequestParam(required = false) String tanggalDokumen,
                       @RequestParam(required = false) String status,
                       @RequestParam(required = false) String catatan,
                       @RequestParam(value = "file", required = false) MultipartFile file,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menambah dokumen vendor.");
            return "redirect:/qms/p/vendor-document-tracking";
        }
        if (nz(tahun).isEmpty() || nz(perusahaan).isEmpty() || nz(namaDokumen).isEmpty()) {
            ra.addFlashAttribute("err", "Tahun, Nama Perusahaan, dan Nama Dokumen wajib diisi.");
            return "redirect:/qms/p/vendor-document-tracking";
        }

        String stored = "";
        String origName = "";
        if (file != null && !file.isEmpty()) {
            if (file.getSize() > MAX_BYTES) {
                ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB.");
                return "redirect:/qms/p/vendor-document-tracking";
            }
            try {
                Files.createDirectories(Paths.get(DIR));
                origName = file.getOriginalFilename() == null ? "dokumen" : file.getOriginalFilename();
                String ext = origName.contains(".") ? origName.substring(origName.lastIndexOf('.')) : "";
                ext = ext.replaceAll("[^A-Za-z0-9.]", "");
                stored = "vdoc-" + System.currentTimeMillis() + ext;
                file.transferTo(new File(DIR + stored));
            } catch (IOException e) {
                ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
                return "redirect:/qms/p/vendor-document-tracking";
            }
        }

        int count = this.svc.masters("QMS_VENDORDOC").size() + 1;
        String autoCode = nz(nomorDokumen).isEmpty()
                ? ("VD-" + nz(tahun) + "-" + String.format("%03d", count))
                : nomorDokumen.trim();

        BlimsMasterItem item = BlimsMasterItem.builder()
                .module("QMS_VENDORDOC")
                .code(autoCode)
                .name(namaDokumen.trim())
                .c1(tahun.trim())
                .c2(perusahaan.trim())
                .c3(nz(jenisDokumen).isEmpty() ? "Lainnya" : jenisDokumen.trim())
                .c4(origName)
                .c5(stored)
                .c6(nz(tanggalDokumen).isEmpty() ? LocalDate.now().toString() : tanggalDokumen.trim())
                .c7(p != null ? p.getName() : "system")
                .c8(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(nz(catatan))
                .status(nz(status).isEmpty() ? "Submitted" : status.trim())
                .orderNo(count)
                .build();

        item = this.svc.save(item);
        log(item.getId(), "Create", p, "Dokumen vendor ditambahkan: " + item.getName() + " (" + item.getC2() + ")");
        ra.addFlashAttribute("msg", "Dokumen '" + item.getName() + "' untuk " + item.getC2() + " berhasil ditambahkan.");
        return "redirect:/qms/p/vendor-document-tracking";
    }

    /* ---------------- ubah data dokumen tracking ---------------- */
    @PostMapping({"/qms/vendor-document/{id}/update"})
    public String update(@PathVariable Long id,
                         @RequestParam String tahun,
                         @RequestParam String perusahaan,
                         @RequestParam String namaDokumen,
                         @RequestParam(required = false) String jenisDokumen,
                         @RequestParam(required = false) String nomorDokumen,
                         @RequestParam(required = false) String tanggalDokumen,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String catatan,
                         @RequestParam(value = "file", required = false) MultipartFile file,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah dokumen.");
            return "redirect:/qms/p/vendor-document-tracking";
        }
        BlimsMasterItem item = this.svc.master(id);
        if (item == null || !"QMS_VENDORDOC".equals(item.getModule())) {
            ra.addFlashAttribute("err", "Dokumen tidak ditemukan.");
            return "redirect:/qms/p/vendor-document-tracking";
        }
        if (nz(tahun).isEmpty() || nz(perusahaan).isEmpty() || nz(namaDokumen).isEmpty()) {
            ra.addFlashAttribute("err", "Tahun, Nama Perusahaan, dan Nama Dokumen wajib diisi.");
            return "redirect:/qms/p/vendor-document-tracking";
        }

        item.setC1(tahun.trim());
        item.setC2(perusahaan.trim());
        item.setName(namaDokumen.trim());
        if (!nz(jenisDokumen).isEmpty()) item.setC3(jenisDokumen.trim());
        if (!nz(nomorDokumen).isEmpty()) item.setCode(nomorDokumen.trim());
        if (!nz(tanggalDokumen).isEmpty()) item.setC6(tanggalDokumen.trim());
        if (!nz(status).isEmpty()) item.setStatus(status.trim());
        item.setDescription(nz(catatan));

        if (file != null && !file.isEmpty()) {
            if (file.getSize() > MAX_BYTES) {
                ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB.");
                return "redirect:/qms/p/vendor-document-tracking";
            }
            try {
                Files.createDirectories(Paths.get(DIR));
                String origName = file.getOriginalFilename() == null ? "dokumen" : file.getOriginalFilename();
                String ext = origName.contains(".") ? origName.substring(origName.lastIndexOf('.')) : "";
                ext = ext.replaceAll("[^A-Za-z0-9.]", "");
                String stored = "vdoc-" + System.currentTimeMillis() + ext;
                file.transferTo(new File(DIR + stored));
                item.setC4(origName);
                item.setC5(stored);
            } catch (IOException e) {
                ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
                return "redirect:/qms/p/vendor-document-tracking";
            }
        }

        this.svc.save(item);
        log(item.getId(), "Update", p, "Data dokumen diperbarui: " + item.getName());
        ra.addFlashAttribute("msg", "Dokumen '" + item.getName() + "' berhasil diperbarui.");
        return "redirect:/qms/p/vendor-document-tracking";
    }

    /* ---------------- hapus dokumen tracking ---------------- */
    @PostMapping({"/qms/vendor-document/{id}/delete"})
    public String delete(@PathVariable Long id,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus dokumen.");
            return "redirect:/qms/p/vendor-document-tracking";
        }
        BlimsMasterItem item = this.svc.master(id);
        if (item == null || !"QMS_VENDORDOC".equals(item.getModule())) {
            ra.addFlashAttribute("err", "Dokumen tidak ditemukan.");
            return "redirect:/qms/p/vendor-document-tracking";
        }

        // Hapus file fisik jika ada
        if (!nz(item.getC5()).isEmpty()) {
            try {
                Path pth = Paths.get(DIR).resolve(item.getC5());
                Files.deleteIfExists(pth);
            } catch (Exception ignored) { }
        }

        for (BlimsMasterItem l : this.svc.children("QMS_VENDORDOCLOG", id)) {
            this.svc.deleteMaster(l.getId());
        }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Dokumen '" + item.getName() + "' berhasil dihapus.");
        return "redirect:/qms/p/vendor-document-tracking";
    }

    /* ---------------- download/preview berkas langsung ---------------- */
    @GetMapping({"/qms/vendor-document/file/{id}"})
    public ResponseEntity<?> file(@PathVariable Long id,
                                  @RequestParam(required = false, defaultValue = "false") boolean download,
                                  Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).build();
        BlimsMasterItem item = this.svc.master(id);
        if (item == null || !"QMS_VENDORDOC".equals(item.getModule()) || nz(item.getC5()).isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        Path p = Paths.get(DIR).resolve(item.getC5()).normalize();
        if (!p.startsWith(Paths.get(DIR).normalize()) || !Files.exists(p)) {
            return ResponseEntity.notFound().build();
        }

        String fn = nz(item.getC4()).isEmpty() ? p.getFileName().toString() : item.getC4();
        MediaType mt = fn.toLowerCase(Locale.ROOT).endsWith(".pdf")
                ? MediaType.APPLICATION_PDF : MediaType.APPLICATION_OCTET_STREAM;
        String disp = (download ? "attachment" : "inline") + "; filename=\"" + fn.replace("\"", "") + "\"";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disp)
                .contentType(mt)
                .body(new FileSystemResource(p.toFile()));
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_VENDORDOCLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
