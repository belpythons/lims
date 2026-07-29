package com.badak.laboratory.blims;

import java.io.InputStream;
import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import jakarta.servlet.http.HttpSession;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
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
 *                  description=jabatan, status=Planned
 *   QMS_IMPORTLOG: name=nama berkas, c1=user, c2=waktu, c3=total baris,
 *                  c4=tersimpan, c5=dilewati, description=catatan
 */
@Controller
public class BlimsQmsTrainingController {

    private static final String SESSION_KEY = "qmsTnaPreview";

    private final BlimsService svc;

    public BlimsQmsTrainingController(BlimsService svc) {
        this.svc = svc;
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

    /* ---------------- Training Record ---------------- */
    @GetMapping({"/blims/qms/p/training-record"})
    public String list(Model model) {
        shell(model);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (BlimsMasterItem m : this.svc.masters("QMS_TRAINING")) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("nopek", nz(m.getCode()));
            r.put("nama", nz(m.getC1()));
            r.put("dep", nz(m.getC5()));
            r.put("seksi", nz(m.getC6()));
            r.put("jabatan", nz(m.getDescription()));
            r.put("priority", nz(m.getC4()));
            r.put("title", nz(m.getName()));
            r.put("topic", nz(m.getC2()));
            r.put("rencana", nz(m.getC3()));
            r.put("status", nz(m.getStatus()));
            rows.add(r);
        }
        model.addAttribute("rows", rows);
        model.addAttribute("logs", this.svc.masters("QMS_IMPORTLOG"));
        model.addAttribute("mapping", MAP);
        return "blims/qms-training-record";
    }

    /* ---------------- 1-5. Upload -> preview + validasi + duplikat ---------------- */
    @PostMapping({"/blims/qms/p/training-record/upload"})
    public String upload(@RequestParam("file") MultipartFile file,
                         HttpSession session, Model model, RedirectAttributes ra) {
        shell(model);
        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("err", "Berkas belum dipilih.");
            return "redirect:/blims/qms/p/training-record";
        }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!fn.endsWith(".xlsx") && !fn.endsWith(".xls")) {
            ra.addFlashAttribute("err", "Format tidak didukung. Gunakan berkas Excel (.xlsx atau .xls). "
                    + "Aplikasi belum memiliki pembaca PDF.");
            return "redirect:/blims/qms/p/training-record";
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
            return "redirect:/blims/qms/p/training-record";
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
                    actual == null ? "Tidak ada" : "Ada", actual == null ? "—" : actual});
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
    @PostMapping({"/blims/qms/p/training-record/confirm"})
    @SuppressWarnings("unchecked")
    public String confirm(HttpSession session, Principal principal, RedirectAttributes ra) {
        List<Map<String, Object>> preview = (List<Map<String, Object>>) session.getAttribute(SESSION_KEY);
        String fileName = (String) session.getAttribute(SESSION_KEY + "File");
        if (preview == null || preview.isEmpty()) {
            ra.addFlashAttribute("err", "Tidak ada data preview. Silakan unggah berkas lagi.");
            return "redirect:/blims/qms/p/training-record";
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
        return "redirect:/blims/qms/p/training-record";
    }

    @PostMapping({"/blims/qms/p/training-record/cancel"})
    public String cancel(HttpSession session, RedirectAttributes ra) {
        session.removeAttribute(SESSION_KEY);
        session.removeAttribute(SESSION_KEY + "File");
        ra.addFlashAttribute("msg", "Import dibatalkan. Tidak ada data yang disimpan.");
        return "redirect:/blims/qms/p/training-record";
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
                .replaceAll("\s+", " ").trim();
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
