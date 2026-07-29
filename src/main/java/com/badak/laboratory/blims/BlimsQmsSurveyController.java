package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Survey Kepuasan Pelanggan — Quality Assurance / Customer Related.
 *
 * TANPA tabel baru — memakai blims_master_item:
 *   QMS_SURVEY       : code=No., name=Judul survei, c1=tahun, c2=periode,
 *                       c3=link Google Form, description=catatan,
 *                       status (Draft/Berjalan/Selesai), orderNo=tahun*100+urut
 *   QMS_SURVEYSHEET  : parentId=survey, spreadsheet respons (versi) — name=nama
 *                       file asli, c1=file tersimpan, c3=diunggah oleh, c4=waktu,
 *                       c5=jumlah baris data, c6=Y/N versi aktif, status
 *   QMS_SURVEYREPORT : parentId=survey, laporan hasil survei (versi) — name=nama
 *                       file asli, c1=file tersimpan, c3=diunggah oleh, c4=waktu,
 *                       c6=Y/N versi aktif, status
 *   QMS_SURVEYLOG    : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG. Visualisasi dihitung ulang dari berkas spreadsheet yang
 * tersimpan setiap kali halaman detail dibuka — respons pelanggan TIDAK
 * diduplikasi baris-per-baris ke blims_master_item, hanya berkas asli yang
 * disimpan (dan dibaca ulang saat perlu).
 */
@Controller
public class BlimsQmsSurveyController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;
    private static final List<String> STATUS = List.of("Draft", "Berjalan", "Selesai");
    /** kolom dengan lebih dari ini jumlah nilai berbeda dianggap teks bebas — tidak divisualisasikan */
    private static final int MAX_DISTINCT = 20;
    /** baris mentah maksimum yang ditampilkan sebagai tabel di halaman detail */
    private static final int MAX_PREVIEW_ROWS = 300;

    private final BlimsService svc;

    public BlimsQmsSurveyController(BlimsService svc) {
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
        model.addAttribute("activeCat", "qa");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> surveys() {
        List<BlimsMasterItem> l = new ArrayList<>(this.svc.masters("QMS_SURVEY"));
        l.sort(Comparator.comparing((BlimsMasterItem x) -> x.getOrderNo() == null ? 0 : x.getOrderNo()).reversed());
        return l;
    }

    private BlimsMasterItem currentFile(Long parentId, String module) {
        BlimsMasterItem best = null;
        for (BlimsMasterItem f : this.svc.children(module, parentId)) {
            if ("Y".equalsIgnoreCase(nz(f.getC6()))) return f;
            if (best == null) best = f;
        }
        return best;
    }

    /* ---------------- daftar (kartu per tahun) ---------------- */
    @GetMapping({"/blims/qms/p/customer-survey"})
    public String list(@RequestParam(required = false) String year,
                       @RequestParam(required = false) String status,
                       Model model, Authentication auth) {
        shell(model, auth);
        LinkedHashSet<String> years = new LinkedHashSet<>();
        List<Map<String, Object>> rows = new ArrayList<>();
        int totSurvey = 0, totActive = 0;

        for (BlimsMasterItem d : surveys()) {
            if (!nz(d.getC1()).isEmpty()) years.add(nz(d.getC1()));
            totSurvey++;
            if (!"Selesai".equalsIgnoreCase(nz(d.getStatus()))) totActive++;

            if (year != null && !year.isEmpty() && !year.equals(nz(d.getC1()))) continue;
            if (status != null && !status.isEmpty() && !status.equalsIgnoreCase(nz(d.getStatus()))) continue;

            BlimsMasterItem sheetRow = currentFile(d.getId(), "QMS_SURVEYSHEET");

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("code", blank(d.getCode()));
            m.put("title", blank(d.getName()));
            m.put("year", blank(d.getC1()));
            m.put("period", blank(d.getC2()));
            m.put("status", blank(d.getStatus()));
            m.put("hasForm", !nz(d.getC3()).isEmpty());
            m.put("hasSheet", sheetRow != null);
            m.put("hasReport", currentFile(d.getId(), "QMS_SURVEYREPORT") != null);
            m.put("responses", sheetRow == null ? 0 : parseInt(sheetRow.getC5()));
            rows.add(m);
        }

        LinkedHashMap<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        for (Map<String, Object> m : rows) {
            String y = (String) m.get("year");
            groups.computeIfAbsent(y.isEmpty() ? "-" : y, k -> new ArrayList<>()).add(m);
        }

        model.addAttribute("rows", rows);
        model.addAttribute("groups", groups);
        model.addAttribute("years", years);
        model.addAttribute("fYear", year == null ? "" : year);
        model.addAttribute("fStatus", status == null ? "" : status);
        model.addAttribute("statuses", STATUS);
        model.addAttribute("nextYear", LocalDate.now().getYear());
        model.addAttribute("kTotal", totSurvey);
        model.addAttribute("kActive", totActive);
        return "blims/qms-survey";
    }

    /* ---------------- buat survei ---------------- */
    @PostMapping({"/blims/qms/survey/create"})
    public String create(@RequestParam(required = false) String code,
                         @RequestParam String title,
                         @RequestParam(required = false) String year,
                         @RequestParam(required = false) String period,
                         @RequestParam(required = false) String notes,
                         Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/p/customer-survey"; }
        if (nz(title).isEmpty()) { ra.addFlashAttribute("err", "Judul survei wajib diisi."); return "redirect:/blims/qms/p/customer-survey"; }
        int y = LocalDate.now().getYear();
        try { if (!nz(year).isEmpty()) y = Integer.parseInt(year.trim()); } catch (Exception ignored) { }

        int urut = 0;
        for (BlimsMasterItem s : this.svc.masters("QMS_SURVEY")) if (y == parseInt(s.getC1())) urut++;

        String c = nz(code);
        if (c.isEmpty()) c = "SVY-" + y + "-" + String.format("%02d", urut + 1);

        BlimsMasterItem it = BlimsMasterItem.builder()
                .module("QMS_SURVEY").code(c).name(nz(title))
                .c1(String.valueOf(y)).c2(nz(period))
                .description(nz(notes)).status("Draft")
                .orderNo(y * 100 + urut + 1)
                .build();
        this.svc.save(it);
        ra.addFlashAttribute("msg", "Survei \"" + it.getName() + "\" dibuat.");
        return "redirect:/blims/qms/survey/" + it.getId();
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/blims/qms/survey/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_SURVEY".equals(d.getModule())) return "redirect:/blims/qms/p/customer-survey";

        BlimsMasterItem sheet = currentFile(id, "QMS_SURVEYSHEET");
        BlimsMasterItem report = currentFile(id, "QMS_SURVEYREPORT");

        model.addAttribute("d", d);
        model.addAttribute("sheet", sheet);
        model.addAttribute("report", report);
        model.addAttribute("sheets", this.svc.children("QMS_SURVEYSHEET", id));
        model.addAttribute("reports", this.svc.children("QMS_SURVEYREPORT", id));
        model.addAttribute("statuses", STATUS);
        model.addAttribute("logs", this.svc.children("QMS_SURVEYLOG", id));

        if (sheet != null) {
            try {
                Sheet2 s2 = readSpreadsheet(Paths.get(DIR).resolve(nz(sheet.getC1())), sheet.getName());
                model.addAttribute("sheetHeaders", s2.headers);
                List<Map<String, String>> preview = s2.rows.size() > MAX_PREVIEW_ROWS
                        ? s2.rows.subList(0, MAX_PREVIEW_ROWS) : s2.rows;
                model.addAttribute("sheetRows", preview);
                model.addAttribute("sheetTotal", s2.rows.size());
                model.addAttribute("sheetTruncated", s2.rows.size() > MAX_PREVIEW_ROWS);
            } catch (Exception e) {
                model.addAttribute("sheetError", "Berkas tidak dapat dibaca ulang: " + e.getMessage());
            }
        }
        return "blims/qms-survey-detail";
    }

    /* ---------------- data grafik (dipanggil via fetch() dari halaman detail) ---------------- */
    @GetMapping({"/blims/qms/survey/{id}/chart-data"})
    @ResponseBody
    public Map<String, Object> chartData(@PathVariable Long id, Authentication auth) {
        if (auth == null) return new LinkedHashMap<>();
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_SURVEY".equals(d.getModule())) return new LinkedHashMap<>();
        BlimsMasterItem sheet = currentFile(id, "QMS_SURVEYSHEET");
        if (sheet == null) return new LinkedHashMap<>();
        try {
            Sheet2 s2 = readSpreadsheet(Paths.get(DIR).resolve(nz(sheet.getC1())), sheet.getName());
            return buildCharts(s2);
        } catch (Exception e) {
            return new LinkedHashMap<>();
        }
    }

    /* ---------------- status ---------------- */
    @PostMapping({"/blims/qms/survey/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/survey/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_SURVEY".equals(d.getModule())) return "redirect:/blims/qms/p/customer-survey";
        d.setStatus(nz(status));
        this.svc.save(d);
        log(id, "Status", p, "Status diubah menjadi " + status);
        ra.addFlashAttribute("msg", "Status diperbarui.");
        return "redirect:/blims/qms/survey/" + id;
    }

    /* ---------------- link Google Form (kartu Form) ---------------- */
    @PostMapping({"/blims/qms/survey/{id}/form-link"})
    public String saveFormLink(@PathVariable Long id, @RequestParam(required = false) String link,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/survey/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_SURVEY".equals(d.getModule())) return "redirect:/blims/qms/p/customer-survey";
        String l = nz(link);
        if (!l.isEmpty() && !(l.startsWith("http://") || l.startsWith("https://"))) {
            ra.addFlashAttribute("err", "Link harus diawali http:// atau https://");
            return "redirect:/blims/qms/survey/" + id;
        }
        d.setC3(l);
        this.svc.save(d);
        log(id, "Form", p, l.isEmpty() ? "Link Google Form dihapus" : "Link Google Form disimpan");
        ra.addFlashAttribute("msg", "Link Google Form disimpan.");
        return "redirect:/blims/qms/survey/" + id;
    }

    /* ---------------- unggah spreadsheet respons (kartu Form) ---------------- */
    @PostMapping({"/blims/qms/survey/{id}/sheet"})
    public String uploadSheet(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                              Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/survey/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_SURVEY".equals(d.getModule())) return "redirect:/blims/qms/p/customer-survey";
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/blims/qms/survey/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/qms/survey/" + id; }
        String orig = file.getOriginalFilename();
        String fn = orig == null ? "" : orig.toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".xlsx") || fn.endsWith(".xls") || fn.endsWith(".csv"))) {
            ra.addFlashAttribute("err", "Format tidak didukung. Gunakan Excel (.xlsx/.xls) atau CSV.");
            return "redirect:/blims/qms/survey/" + id;
        }

        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "survey-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/qms/survey/" + id;
        }

        int rowCount;
        try {
            Sheet2 s2 = readSpreadsheet(Paths.get(DIR).resolve(stored), orig);
            rowCount = s2.rows.size();
        } catch (Exception e) {
            new File(DIR + stored).delete();
            ra.addFlashAttribute("err", "Berkas tidak dapat dibaca: " + e.getMessage());
            return "redirect:/blims/qms/survey/" + id;
        }

        for (BlimsMasterItem f : this.svc.children("QMS_SURVEYSHEET", id)) {
            if ("Y".equalsIgnoreCase(nz(f.getC6()))) { f.setC6("N"); f.setStatus("Superseded"); this.svc.save(f); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_SURVEYSHEET").parentId(id)
                .name(orig).c1(stored)
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c5(String.valueOf(rowCount))
                .c6("Y").status("Active").build());
        log(id, "Sheet", p, "Spreadsheet respons diunggah (" + rowCount + " baris)");
        ra.addFlashAttribute("msg", "Spreadsheet diunggah: " + rowCount + " baris data. Versi sebelumnya tetap tersimpan.");
        return "redirect:/blims/qms/survey/" + id;
    }

    /* ---------------- unggah laporan hasil survei (kartu Laporan) ---------------- */
    @PostMapping({"/blims/qms/survey/{id}/report"})
    public String uploadReport(@PathVariable Long id, @RequestParam(required = false) String notes,
                               @RequestParam("file") MultipartFile file,
                               Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin."); return "redirect:/blims/qms/survey/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_SURVEY".equals(d.getModule())) return "redirect:/blims/qms/p/customer-survey";
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas wajib dipilih."); return "redirect:/blims/qms/survey/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/blims/qms/survey/" + id; }
        String orig = file.getOriginalFilename();
        String fn = orig == null ? "" : orig.toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx"))) {
            ra.addFlashAttribute("err", "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.");
            return "redirect:/blims/qms/survey/" + id;
        }
        String stored;
        try {
            Files.createDirectories(Paths.get(DIR));
            String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
            ext = ext.replaceAll("[^A-Za-z0-9.]", "");
            stored = "surveyrpt-" + System.currentTimeMillis() + ext;
            file.transferTo(new File(DIR + stored));
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/qms/survey/" + id;
        }
        for (BlimsMasterItem f : this.svc.children("QMS_SURVEYREPORT", id)) {
            if ("Y".equalsIgnoreCase(nz(f.getC6()))) { f.setC6("N"); f.setStatus("Superseded"); this.svc.save(f); }
        }
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_SURVEYREPORT").parentId(id)
                .name(orig).c1(stored)
                .c2(LocalDate.now().toString())
                .c3(p != null ? p.getName() : "system")
                .c4(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").description(nz(notes)).status("Active").build());
        log(id, "Report", p, "Laporan survei diunggah");
        ra.addFlashAttribute("msg", "Laporan diunggah. Versi sebelumnya tetap tersimpan.");
        return "redirect:/blims/qms/survey/" + id;
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_SURVEYLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    /* ---------------- baca spreadsheet (xlsx/xls via POI, csv manual) ---------------- */

    private static final class Sheet2 {
        List<String> headers = new ArrayList<>();
        List<Map<String, String>> rows = new ArrayList<>();
    }

    private static Sheet2 readSpreadsheet(Path p, String filename) throws Exception {
        Sheet2 s = new Sheet2();
        String fn = (filename == null ? "" : filename).toLowerCase(Locale.ROOT);
        if (fn.endsWith(".csv")) {
            List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
            if (lines.isEmpty()) throw new IllegalStateException("Berkas kosong.");
            s.headers.addAll(parseCsvLine(lines.get(0)));
            for (int i = 1; i < lines.size(); i++) {
                if (lines.get(i).isBlank()) continue;
                List<String> cells = parseCsvLine(lines.get(i));
                Map<String, String> m = new LinkedHashMap<>();
                boolean any = false;
                for (int c = 0; c < s.headers.size(); c++) {
                    String v = c < cells.size() ? cells.get(c).trim() : "";
                    m.put(s.headers.get(c), v);
                    if (!v.isEmpty()) any = true;
                }
                if (any) s.rows.add(m);
            }
        } else {
            try (InputStream in = Files.newInputStream(p); Workbook wb = WorkbookFactory.create(in)) {
                Sheet sh = wb.getSheetAt(0);
                Row head = sh.getRow(sh.getFirstRowNum());
                if (head == null) throw new IllegalStateException("Berkas kosong.");
                for (int c = 0; c < head.getLastCellNum(); c++) s.headers.add(cell(head.getCell(c)));
                for (int r = sh.getFirstRowNum() + 1; r <= sh.getLastRowNum(); r++) {
                    Row row = sh.getRow(r);
                    if (row == null) continue;
                    Map<String, String> m = new LinkedHashMap<>();
                    boolean any = false;
                    for (int c = 0; c < s.headers.size(); c++) {
                        String v = cell(row.getCell(c));
                        m.put(s.headers.get(c), v);
                        if (!v.isEmpty()) any = true;
                    }
                    if (any) s.rows.add(m);
                }
            }
        }
        return s;
    }

    private static List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean q = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (q) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') { cur.append('"'); i++; }
                    else q = false;
                } else cur.append(ch);
            } else {
                if (ch == '"') q = true;
                else if (ch == ',') { out.add(cur.toString()); cur.setLength(0); }
                else cur.append(ch);
            }
        }
        out.add(cur.toString());
        return out;
    }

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

    private static Map<String, Object> buildCharts(Sheet2 s) {
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();
        for (String h : s.headers) {
            LinkedHashMap<String, Long> counts = new LinkedHashMap<>();
            for (Map<String, String> row : s.rows) {
                String v = row.getOrDefault(h, "");
                v = (v == null || v.trim().isEmpty()) ? "(kosong)" : v.trim();
                counts.merge(v, 1L, Long::sum);
            }
            if (counts.size() <= MAX_DISTINCT) out.put(h, counts);
        }
        return out;
    }

    private static int parseInt(String s) {
        try { return Integer.parseInt(nz(s)); } catch (Exception e) { return 0; }
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
