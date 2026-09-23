package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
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
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Arrays;

/**
 * Monthly Report - laporan bulanan laboratorium, per (tahun, bulan).
 *
 * Tampilan utama: grid 12 bulan per tahun + persentase kelengkapan pelaporan.
 * Satu laporan resmi per bulan; pembaruan dilakukan lewat Upload Revisi
 * (versi lama tidak dihapus).
 *
 * TANPA tabel baru - memakai blims_master_item:
 *   QMS_MREPORT    : code=No. Laporan, name=Judul, c1=tahun, c2=bulan(1-12),
 *                    c3=Jenis Laporan, c4=Penyusun/Bagian, c5=Source URL,
 *                    description=ringkasan, status, orderNo=tahun*100+bulan
 *   QMS_MREPORTVER : parentId, code=No. Revisi, name=file asli, c1=file tersimpan,
 *                    c2=tgl terbit, c3=tgl berlaku, c4=oleh, c5=waktu,
 *                    c6=Y/N versi aktif, description=catatan, status
 *   QMS_MREPORTLOG : parentId, name=aksi, c1=oleh, c2=waktu, description
 *
 * Data mulai KOSONG - diisi lewat unggah manual (tidak ada laporan dibuat-buat).
 */
@Controller
public class BlimsQmsMreportController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/qms/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final String[] MONTHS = {"Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"};

    private static final List<String> STATUSES = Arrays.asList("Draft", "Final", "Approved", "Ditarik");

    private final BlimsService svc;

    public BlimsQmsMreportController(BlimsService svc) {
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
        model.addAttribute("activeCat", "governance");
        model.addAttribute("canWrite", canWrite(auth));
    }

    private List<BlimsMasterItem> reports() { return this.svc.masters("QMS_MREPORT"); }

    private List<BlimsMasterItem> versions(Long id) {
        List<BlimsMasterItem> v = new ArrayList<>(this.svc.children("QMS_MREPORTVER", id));
        v.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getC5())).reversed());
        return v;
    }

    private BlimsMasterItem currentVersion(Long id) {
        for (BlimsMasterItem v : versions(id)) if ("Y".equalsIgnoreCase(nz(v.getC6()))) return v;
        List<BlimsMasterItem> all = versions(id);
        return all.isEmpty() ? null : all.get(0);
    }

    /* ---- Isi laporan "tulis langsung" ----
       Konten HTML dari editor bisa jauh melebihi batas kolom DB (description=1000,
       c*=255), maka disimpan sebagai BERKAS .html di disk (mekanisme sama dgn upload),
       dengan satu record penunjuk QMS_MREPORTBODY (c1=nama berkas, c4=oleh, c5=waktu).
       Tanpa tabel baru, tanpa ubah skema. */
    private BlimsMasterItem bodyItem(Long id) {
        List<BlimsMasterItem> b = this.svc.children("QMS_MREPORTBODY", id);
        return b.isEmpty() ? null : b.get(0);
    }

    private String readBody(Long id) {
        BlimsMasterItem b = bodyItem(id);
        if (b == null || nz(b.getC1()).isEmpty()) return "";
        try {
            File f = new File(DIR + b.getC1());
            if (!f.exists()) return "";
            return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) { return ""; }
    }

    private String persistBody(Long id, String html, Principal p) throws IOException {
        Files.createDirectories(Paths.get(DIR));
        String fname = "mreport-body-" + id + ".html";
        Files.write(Paths.get(DIR + fname),
                (html == null ? "" : html).getBytes(StandardCharsets.UTF_8));
        String now = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        BlimsMasterItem b = bodyItem(id);
        if (b == null) {
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_MREPORTBODY").parentId(id).name("Isi Laporan")
                    .c1(fname).c4(p != null ? p.getName() : "system").c5(now)
                    .status("Active").build());
        } else {
            b.setC1(fname);
            b.setC4(p != null ? p.getName() : "system");
            b.setC5(now);
            this.svc.save(b);
        }
        return now;
    }

    private static String monthName(String m) {
        try { int i = Integer.parseInt(nz(m)); if (i >= 1 && i <= 12) return MONTHS[i - 1]; }
        catch (Exception e) { /* abaikan */ }
        return "-";
    }

    /* ---------------- daftar per tahun (grid 12 bulan) ---------------- */
    @GetMapping({"/qms/p/monthly-report"})
    public String list(@RequestParam(required = false) Integer year, Model model, Authentication auth) {
        shell(model, auth);
        LinkedHashSet<Integer> years = new LinkedHashSet<>();
        for (BlimsMasterItem d : reports()) {
            try { years.add(Integer.parseInt(nz(d.getC1()))); } catch (Exception ignore) { }
        }
        for (BlimsMasterItem y : this.svc.masters("QMS_MRYEAR")) {
            try { years.add(Integer.parseInt(nz(y.getC1()))); } catch (Exception ignore) { }
        }
        int now = LocalDate.now().getYear();
        years.add(now);
        List<Integer> yearList = new ArrayList<>(years);
        yearList.sort(Comparator.reverseOrder());
        int selYear = year == null ? yearList.get(0) : year;

        /* petakan bulan -> laporan untuk tahun terpilih */
        Map<Integer, BlimsMasterItem> byMonth = new LinkedHashMap<>();
        for (BlimsMasterItem d : reports()) {
            if (!String.valueOf(selYear).equals(nz(d.getC1()))) continue;
            try { byMonth.put(Integer.parseInt(nz(d.getC2())), d); } catch (Exception ignore) { }
        }

        List<Map<String, Object>> months = new ArrayList<>();
        int reported = 0;
        for (int m = 1; m <= 12; m++) {
            BlimsMasterItem d = byMonth.get(m);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("month", m);
            row.put("name", MONTHS[m - 1]);
            row.put("has", d != null);
            if (d != null) {
                reported++;
                BlimsMasterItem v = currentVersion(d.getId());
                row.put("id", d.getId());
                row.put("title", blank(d.getName()));
                row.put("code", blank(d.getCode()));
                row.put("status", blank(d.getStatus()));
                /* nilai mentah (bukan blank()) untuk mengisi form "Salin Laporan" -
                   "-" placeholder tidak boleh ikut tersalin sebagai judul/kode sungguhan */
                row.put("rTitle", nz(d.getName()));
                row.put("rCode", nz(d.getCode()));
                row.put("rJenis", nz(d.getC3()));
                row.put("rPenyusun", nz(d.getC4()));
                row.put("verId", v == null ? null : v.getId());
                row.put("hasBody", bodyItem(d.getId()) != null);
            }
            months.add(row);
        }

        /* Daftar Laporan - TANPA parameter year tampilkan SELURUH tahun.
           Grid 12 bulan di atas tetap per-tahun (memang bentuknya begitu, lengkap
           dengan persentase kelengkapan); pil tahun yang sama dipakai untuk
           mempersempit daftar, dan pil "Semua Tahun" mengembalikannya. */
        boolean allYears = (year == null);
        List<Map<String, Object>> rows = new ArrayList<>();
        List<BlimsMasterItem> yr = new ArrayList<>();
        for (BlimsMasterItem d : reports()) {
            if (allYears || String.valueOf(selYear).equals(nz(d.getC1()))) yr.add(d);
        }
        /* tahun terbaru di atas, bulan menaik di dalam tahunnya */
        yr.sort((a, b) -> {
            int ya = intOr(a.getC1(), 0), yb = intOr(b.getC1(), 0);
            if (ya != yb) return Integer.compare(yb, ya);
            return Integer.compare(intOr(a.getC2(), 0), intOr(b.getC2(), 0));
        });
        for (BlimsMasterItem d : yr) {
            BlimsMasterItem v = currentVersion(d.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", d.getId());
            m.put("year", blank(d.getC1()));
            m.put("month", monthName(d.getC2()));
            m.put("code", blank(d.getCode()));
            m.put("title", blank(d.getName()));
            m.put("jenis", blank(d.getC3()));
            m.put("by", blank(d.getC4()));
            m.put("status", blank(d.getStatus()));
            m.put("rev", v == null || nz(v.getCode()).isEmpty() ? "-" : v.getCode());
            m.put("verId", v == null ? null : v.getId());
            m.put("hasBody", bodyItem(d.getId()) != null);
            rows.add(m);
        }

        model.addAttribute("months", months);
        model.addAttribute("rows", rows);
        model.addAttribute("years", yearList);
        model.addAttribute("selYear", selYear);
        model.addAttribute("allYears", allYears);
        model.addAttribute("reported", reported);
        model.addAttribute("complete", (int) Math.round(reported * 100.0 / 12));
        model.addAttribute("statuses", STATUSES);
        model.addAttribute("monthNames", MONTHS);
        return "blims/qms-mreport";
    }

    /* ---------------- detail ---------------- */
    @GetMapping({"/qms/mreport/{id}"})
    public String detail(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_MREPORT".equals(d.getModule())) return "redirect:/qms/p/monthly-report";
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

        BlimsMasterItem body = bodyItem(id);
        boolean signed = cur != null && "Signed".equalsIgnoreCase(nz(cur.getStatus()));
        model.addAttribute("d", d);
        model.addAttribute("monthLabel", monthName(d.getC2()));
        model.addAttribute("cur", cur);
        model.addAttribute("curId", cur == null ? null : cur.getId());
        model.addAttribute("signed", signed);
        model.addAttribute("signedNote", signed ? blank(cur.getDescription()) : null);
        model.addAttribute("signedAt", signed ? blank(cur.getC5()) : null);
        model.addAttribute("hist", hist);
        model.addAttribute("logs", this.svc.children("QMS_MREPORTLOG", id));
        model.addAttribute("statuses", STATUSES);
        model.addAttribute("hasBody", body != null);
        model.addAttribute("bodyContent", readBody(id));
        model.addAttribute("bodyBy", body == null ? null : blank(body.getC4()));
        model.addAttribute("bodyAt", body == null ? null : blank(body.getC5()));
        return "blims/qms-mreport-detail";
    }

    /* ---------------- tambah tahun (agar tab tahun muncul walau belum ada laporan) ---------------- */
    @PostMapping({"/qms/mreport/add-year"})
    public String addYear(@RequestParam String year, Authentication auth, RedirectAttributes ra) {
        int yv = safeYear(year);
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menambah tahun."); return "redirect:/qms/p/monthly-report?year=" + yv; }
        try { if (Integer.parseInt(nz(year)) < 2000 || Integer.parseInt(nz(year)) > 2100) throw new NumberFormatException(); }
        catch (Exception e) { ra.addFlashAttribute("err", "Tahun tidak valid."); return "redirect:/qms/p/monthly-report"; }
        boolean exists = false;
        for (BlimsMasterItem y : this.svc.masters("QMS_MRYEAR")) if (nz(year).equals(nz(y.getC1()))) { exists = true; break; }
        for (BlimsMasterItem d : reports()) if (nz(year).equals(nz(d.getC1()))) { exists = true; break; }
        if (!exists) {
            this.svc.save(BlimsMasterItem.builder().module("QMS_MRYEAR").name(nz(year))
                    .c1(nz(year)).status("Active").orderNo(yv).build());
        }
        ra.addFlashAttribute("msg", "Tahun " + year + " ditambahkan.");
        return "redirect:/qms/p/monthly-report?year=" + yv;
    }

    /* ---------------- buat laporan (versi pertama) ---------------- */
    @PostMapping({"/qms/mreport/upload"})
    public String upload(@RequestParam String year, @RequestParam String month,
                         @RequestParam String title,
                         @RequestParam(required = false) String code,
                         @RequestParam(required = false) String jenis,
                         @RequestParam(required = false) String penyusun,
                         @RequestParam(required = false) String rev,
                         @RequestParam(required = false) String issueDate,
                         @RequestParam(required = false) String status,
                         @RequestParam(required = false) String description,
                         @RequestParam(required = false) String sourceUrl,
                         @RequestParam(required = false) String notes,
                         @RequestParam("file") MultipartFile file,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        int back = safeYear(year);
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menambah laporan."); return "redirect:/qms/p/monthly-report?year=" + back; }
        String err = validate(title, month, file);
        if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/qms/p/monthly-report?year=" + back; }
        /* satu laporan resmi per (tahun, bulan) */
        for (BlimsMasterItem d : reports()) {
            if (nz(year).equals(nz(d.getC1())) && nz(month).equals(nz(d.getC2()))) {
                ra.addFlashAttribute("err", "Laporan " + monthName(month) + " " + year
                        + " sudah ada. Gunakan Upload Revisi pada laporan tersebut.");
                return "redirect:/qms/p/monthly-report?year=" + back;
            }
        }
        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/qms/p/monthly-report?year=" + back; }

        int ord;
        try { ord = Integer.parseInt(nz(year)) * 100 + Integer.parseInt(nz(month)); } catch (Exception e) { ord = 0; }
        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_MREPORT").code(nz(code)).name(title.trim())
                .c1(nz(year)).c2(nz(month)).c3(nz(jenis)).c4(nz(penyusun)).c5(nz(sourceUrl))
                .description(nz(description))
                .status(status == null || status.isEmpty() ? "Draft" : status)
                .orderNo(ord).build());
        saveVersion(d.getId(), rev, file.getOriginalFilename(), stored, issueDate, p, notes, true);
        log(d.getId(), "Create", p, "Laporan dibuat: " + monthName(month) + " " + year);
        ra.addFlashAttribute("msg", "Laporan " + monthName(month) + " " + year + " berhasil ditambahkan.");
        return "redirect:/qms/mreport/" + d.getId();
    }

    /* ---------------- upload revisi ---------------- */
    @PostMapping({"/qms/mreport/{id}/revision"})
    public String revision(@PathVariable Long id,
                           @RequestParam(required = false) String rev,
                           @RequestParam(required = false) String issueDate,
                           @RequestParam(required = false) String notes,
                           @RequestParam("file") MultipartFile file,
                           Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah revisi."); return "redirect:/qms/mreport/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/qms/p/monthly-report";
        String err = validate(d.getName(), d.getC2(), file);
        if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/qms/mreport/" + id; }
        for (BlimsMasterItem v : versions(id)) {
            if (!nz(rev).isEmpty() && nz(v.getCode()).equalsIgnoreCase(nz(rev))) {
                ra.addFlashAttribute("err", "Revisi '" + rev + "' sudah ada pada laporan ini.");
                return "redirect:/qms/mreport/" + id;
            }
        }
        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/qms/mreport/" + id; }
        for (BlimsMasterItem v : versions(id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        saveVersion(id, rev, file.getOriginalFilename(), stored, issueDate, p, notes, true);
        log(id, "Revision", p, "Revisi baru diunggah: " + (nz(rev).isEmpty() ? "-" : rev));
        ra.addFlashAttribute("msg", "Revisi berhasil diunggah. Versi sebelumnya ditandai Superseded dan tetap dapat dibuka.");
        return "redirect:/qms/mreport/" + id;
    }

    /* ---------------- ubah status ---------------- */
    @PostMapping({"/qms/mreport/{id}/status"})
    public String status(@PathVariable Long id, @RequestParam String status,
                         Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengubah status."); return "redirect:/qms/mreport/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/qms/p/monthly-report";
        String old = nz(d.getStatus());
        d.setStatus(status);
        this.svc.save(d);
        log(id, "Status", p, "Status: " + old + " -> " + status);
        ra.addFlashAttribute("msg", "Status laporan diubah menjadi " + status + ".");
        return "redirect:/qms/mreport/" + id;
    }

    /* ================= TULIS LANGSUNG (editor + PDF) ================= */

    /* editor WYSIWYG untuk laporan yang sudah ada */
    @GetMapping({"/qms/mreport/{id}/editor"})
    public String editor(@PathVariable Long id, Model model, Authentication auth) {
        shell(model, auth);
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_MREPORT".equals(d.getModule())) return "redirect:/qms/p/monthly-report";
        BlimsMasterItem b = bodyItem(id);
        model.addAttribute("d", d);
        model.addAttribute("monthLabel", monthName(d.getC2()));
        model.addAttribute("content", readBody(id));
        model.addAttribute("bodyBy", b == null ? null : blank(b.getC4()));
        model.addAttribute("bodyAt", b == null ? null : blank(b.getC5()));
        model.addAttribute("statuses", STATUSES);
        return "blims/qms-mreport-editor";
    }

    /* simpan isi (tombol Simpan) */
    @PostMapping({"/qms/mreport/{id}/content"})
    public String saveContent(@PathVariable Long id,
                              @RequestParam(required = false) String content,
                              @RequestParam(required = false) String status,
                              Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menyunting laporan."); return "redirect:/qms/mreport/" + id + "/editor"; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null) return "redirect:/qms/p/monthly-report";
        try { persistBody(id, content, p); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan isi: " + e.getMessage()); return "redirect:/qms/mreport/" + id + "/editor"; }
        if (status != null && !status.isEmpty() && !status.equals(nz(d.getStatus()))) {
            String old = nz(d.getStatus()); d.setStatus(status); this.svc.save(d);
            log(id, "Status", p, "Status: " + old + " -> " + status);
        }
        log(id, "Edit Isi", p, "Isi laporan diperbarui (tulis langsung).");
        ra.addFlashAttribute("msg", "Isi laporan tersimpan.");
        return "redirect:/qms/mreport/" + id + "/editor";
    }

    /* autosave (fetch) - mengembalikan teks polos, bukan halaman */
    @PostMapping({"/qms/mreport/{id}/autosave"})
    @ResponseBody
    public String autosave(@PathVariable Long id,
                           @RequestParam(required = false) String content,
                           Principal p, Authentication auth) {
        if (!canWrite(auth)) return "FORBIDDEN";
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_MREPORT".equals(d.getModule())) return "NOTFOUND";
        try { return "OK " + persistBody(id, content, p); }
        catch (IOException e) { return "ERR"; }
    }

    /**
     * Salin laporan ke bulan/tahun baru. Hanya menyalin METADATA (judul, no.
     * laporan, jenis, penyusun) dari laporan SUMBER ({@code src}, module
     * QMS_MREPORT) - bukan dari versinya - dan boleh ditimpa lewat parameter
     * title/code/jenis/penyusun (dari form "Salin Laporan" di frontend, yang
     * sudah pre-filled dari data sumber). Tidak membuat versi/berkas sama
     * sekali: sesuai keputusan "Option A - fresh upload" di dokumen planning,
     * berkas yang sebenarnya diunggah belakangan lewat "Upload Revisi" pada
     * halaman detail laporan baru (endpoint yang sudah ada, tidak diubah).
     */
    @PostMapping({"/qms/mreport/{id}/copy"})
    public String copy(@PathVariable Long id,
                       @RequestParam String year, @RequestParam String month,
                       @RequestParam(required = false) String title,
                       @RequestParam(required = false) String code,
                       @RequestParam(required = false) String jenis,
                       @RequestParam(required = false) String penyusun,
                       Principal p, Authentication auth, RedirectAttributes ra) {
        int back = safeYear(year);
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin menyalin laporan."); return "redirect:/qms/p/monthly-report?year=" + back; }
        BlimsMasterItem src = this.svc.master(id);
        if (src == null || !"QMS_MREPORT".equals(src.getModule())) { ra.addFlashAttribute("err", "Laporan sumber tidak ditemukan."); return "redirect:/qms/p/monthly-report"; }
        try { int m = Integer.parseInt(nz(month)); if (m < 1 || m > 12) throw new NumberFormatException(); }
        catch (Exception e) { ra.addFlashAttribute("err", "Bulan tidak valid."); return "redirect:/qms/mreport/" + id; }
        /* validasi: target bulan/tahun sudah ada? */
        for (BlimsMasterItem d : reports()) {
            if (nz(year).equals(nz(d.getC1())) && nz(month).equals(nz(d.getC2()))) {
                ra.addFlashAttribute("err", "Laporan " + monthName(month) + " " + year + " sudah ada. Gunakan revisi pada laporan tersebut.");
                return "redirect:/qms/mreport/" + id;
            }
        }
        /* isian form menang; kosong -> jatuh ke nilai laporan sumber */
        String fTitle = nz(title).isEmpty() ? nz(src.getName()) : nz(title);
        String fCode = nz(code).isEmpty() ? nz(src.getCode()) : nz(code);
        String fJenis = nz(jenis).isEmpty() ? nz(src.getC3()) : nz(jenis);
        String fPenyusun = nz(penyusun).isEmpty() ? nz(src.getC4()) : nz(penyusun);

        int ord; try { ord = Integer.parseInt(nz(year)) * 100 + Integer.parseInt(nz(month)); } catch (Exception e) { ord = 0; }
        BlimsMasterItem dst = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_MREPORT").code(fCode).name(fTitle)
                .c1(nz(year)).c2(nz(month)).c3(fJenis).c4(fPenyusun).c5("")
                .description("").status("Draft").orderNo(ord).build());
        log(dst.getId(), "Copy", p, "Laporan disalin dari " + monthName(src.getC2()) + " " + nz(src.getC1()) + " ke " + monthName(month) + " " + year);
        ra.addFlashAttribute("msg", "Laporan " + monthName(month) + " " + year + " dibuat (disalin dari " + monthName(src.getC2()) + " " + nz(src.getC1()) + "). Unggah berkasnya lewat \"Upload Revisi\".");
        return "redirect:/qms/mreport/" + dst.getId();
    }

    /* buat laporan kosong lalu langsung ke editor (tanpa upload berkas) */
    @PostMapping({"/qms/mreport/create-blank"})
    public String createBlank(@RequestParam String year, @RequestParam String month,
                              @RequestParam(required = false) String title,
                              @RequestParam(required = false) String jenis,
                              @RequestParam(required = false) String penyusun,
                              @RequestParam(required = false) String code,
                              Principal p, Authentication auth, RedirectAttributes ra) {
        int back = safeYear(year);
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin membuat laporan."); return "redirect:/qms/p/monthly-report?year=" + back; }
        try { int m = Integer.parseInt(nz(month)); if (m < 1 || m > 12) throw new NumberFormatException(); }
        catch (Exception e) { ra.addFlashAttribute("err", "Bulan tidak valid."); return "redirect:/qms/p/monthly-report?year=" + back; }
        for (BlimsMasterItem d : reports()) {
            if (nz(year).equals(nz(d.getC1())) && nz(month).equals(nz(d.getC2()))) {
                ra.addFlashAttribute("err", "Laporan " + monthName(month) + " " + year + " sudah ada.");
                return "redirect:/qms/mreport/" + d.getId() + "/editor";
            }
        }
        int ord; try { ord = Integer.parseInt(nz(year)) * 100 + Integer.parseInt(nz(month)); } catch (Exception e) { ord = 0; }
        String t = (title == null || title.trim().isEmpty())
                ? ("Laporan Bulanan Laboratorium - " + monthName(month) + " " + year) : title.trim();
        BlimsMasterItem d = this.svc.save(BlimsMasterItem.builder()
                .module("QMS_MREPORT").code(nz(code)).name(t)
                .c1(nz(year)).c2(nz(month)).c3(nz(jenis)).c4(nz(penyusun)).c5("")
                .description("").status("Draft").orderNo(ord).build());
        log(d.getId(), "Create", p, "Laporan dibuat (tulis langsung): " + monthName(month) + " " + year);
        ra.addFlashAttribute("msg", "Laporan " + monthName(month) + " " + year + " dibuat. Silakan tulis isinya.");
        return "redirect:/qms/mreport/" + d.getId() + "/editor";
    }

    /* unggah PDF hasil tanda tangan B-Sign -> jadi versi aktif + status Approved.
       Alur: tulis isi -> Unduh PDF -> tanda tangan di B-Sign -> unggah di sini. */
    @PostMapping({"/qms/mreport/{id}/sign-upload"})
    public String signUpload(@PathVariable Long id,
                             @RequestParam(required = false) String signer,
                             @RequestParam(required = false) String rev,
                             @RequestParam(required = false) String notes,
                             @RequestParam("file") MultipartFile file,
                             Principal p, Authentication auth, RedirectAttributes ra) {
        if (!canWrite(auth)) { ra.addFlashAttribute("err", "Anda tidak memiliki izin mengunggah dokumen bertanda tangan."); return "redirect:/qms/mreport/" + id; }
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_MREPORT".equals(d.getModule())) return "redirect:/qms/p/monthly-report";
        if (file == null || file.isEmpty()) { ra.addFlashAttribute("err", "Berkas PDF bertanda tangan wajib dipilih."); return "redirect:/qms/mreport/" + id; }
        if (file.getSize() > MAX_BYTES) { ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB."); return "redirect:/qms/mreport/" + id; }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!fn.endsWith(".pdf")) { ra.addFlashAttribute("err", "Dokumen bertanda tangan harus berformat PDF."); return "redirect:/qms/mreport/" + id; }
        String stored;
        try { stored = store(file); }
        catch (IOException e) { ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage()); return "redirect:/qms/mreport/" + id; }
        /* versi aktif lama -> superseded (tidak dihapus) */
        for (BlimsMasterItem v : versions(id)) {
            if ("Y".equalsIgnoreCase(nz(v.getC6()))) { v.setC6("N"); v.setStatus("Superseded"); this.svc.save(v); }
        }
        String who = (signer == null || signer.trim().isEmpty()) ? (p != null ? p.getName() : "system") : signer.trim();
        String note = "Ditandatangani oleh " + who + " via B-Sign."
                + (notes == null || notes.trim().isEmpty() ? "" : (" " + notes.trim()));
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_MREPORTVER").parentId(id)
                .code(nz(rev)).name(file.getOriginalFilename() == null ? "" : file.getOriginalFilename())
                .c1(stored).c2(LocalDate.now().toString())
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6("Y").description(note).status("Signed").build());
        String old = nz(d.getStatus());
        d.setStatus("Approved"); this.svc.save(d);
        log(id, "Signed", p, "PDF bertanda tangan (B-Sign) diunggah; status: " + old + " -> Approved.");
        ra.addFlashAttribute("msg", "Dokumen bertanda tangan berhasil diunggah dan ditetapkan sebagai berkas utama. Status laporan menjadi Approved.");
        return "redirect:/qms/mreport/" + id;
    }

    /* tampilan cetak A4 -> pengguna simpan sebagai PDF lewat dialog cetak browser */
    @GetMapping({"/qms/mreport/{id}/print"})
    public String print(@PathVariable Long id, Model model) {
        BlimsMasterItem d = this.svc.master(id);
        if (d == null || !"QMS_MREPORT".equals(d.getModule())) return "redirect:/qms/p/monthly-report";
        BlimsMasterItem cur = currentVersion(id);
        model.addAttribute("d", d);
        model.addAttribute("monthLabel", monthName(d.getC2()));
        model.addAttribute("content", readBody(id));
        model.addAttribute("revCode", cur == null || nz(cur.getCode()).isEmpty() ? "-" : cur.getCode());
        return "blims/qms-mreport-print";
    }

    /* ---------------- hapus laporan ----------------
       Pola sama dengan hapus entri register Metode Uji (/qms/metode/entry/{id}/delete):
       satu form POST + confirm() di layar, record anak dibereskan lebih dulu supaya
       tidak ada yatim, dan BERKAS DI DISK tidak ikut dihapus - perlakuan yang sama
       dengan /qms/metode/file/{id}/delete. Tanpa tabel maupun kolom baru. */
    @PostMapping({"/qms/mreport/{id}/delete"})
    public String deleteReport(@PathVariable Long id,
                               @RequestParam(required = false) Integer back,
                               Authentication auth, RedirectAttributes ra) {
        String to = back == null ? "redirect:/qms/p/monthly-report"
                : "redirect:/qms/p/monthly-report?year=" + back;
        if (!canWrite(auth)) {
            ra.addFlashAttribute("err", "Anda tidak memiliki izin menghapus laporan.");
            return to;
        }
        BlimsMasterItem d = this.svc.master(id);
        /* dijaga ketat: hanya record Monthly Report yang boleh lewat endpoint ini,
           sehingga id modul lain tidak bisa ikut terhapus lewat alamat ini */
        if (d == null || !"QMS_MREPORT".equals(d.getModule())) {
            ra.addFlashAttribute("err", "Laporan tidak ditemukan atau sudah dihapus.");
            return to;
        }
        String label = monthName(d.getC2()) + " " + blank(d.getC1());
        try {
            for (BlimsMasterItem v : this.svc.children("QMS_MREPORTVER", id)) this.svc.deleteMaster(v.getId());
            for (BlimsMasterItem b : this.svc.children("QMS_MREPORTBODY", id)) this.svc.deleteMaster(b.getId());
            for (BlimsMasterItem l : this.svc.children("QMS_MREPORTLOG", id)) this.svc.deleteMaster(l.getId());
            this.svc.deleteMaster(id);
            ra.addFlashAttribute("msg", "Laporan " + label + " dihapus.");
        } catch (Exception e) {
            ra.addFlashAttribute("err", "Gagal menghapus laporan " + label + ": " + e.getMessage());
        }
        return to;
    }

    /* ---------------- util ---------------- */
    private static int intOr(String s, int fallback) {
        try { return Integer.parseInt(nz(s)); } catch (Exception e) { return fallback; }
    }

    private static int safeYear(String year) {
        try { return Integer.parseInt(nz(year)); } catch (Exception e) { return LocalDate.now().getYear(); }
    }

    private String validate(String title, String month, MultipartFile file) {
        if (title == null || title.trim().isEmpty()) return "Judul laporan wajib diisi.";
        try { int m = Integer.parseInt(nz(month)); if (m < 1 || m > 12) return "Bulan tidak valid."; }
        catch (Exception e) { return "Bulan wajib dipilih."; }
        if (file == null || file.isEmpty()) return "Berkas wajib dipilih.";
        if (file.getSize() > MAX_BYTES) return "Ukuran berkas melebihi 25 MB.";
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".pdf") || fn.endsWith(".docx") || fn.endsWith(".xlsx")))
            return "Tipe berkas tidak didukung. Gunakan PDF, DOCX, atau XLSX.";
        return null;
    }

    private String store(MultipartFile file) throws IOException {
        Files.createDirectories(Paths.get(DIR));
        String orig = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
        ext = ext.replaceAll("[^A-Za-z0-9.]", "");
        String safe = "mreport-" + System.currentTimeMillis() + ext;
        file.transferTo(new File(DIR + safe));
        return safe;
    }

    private void saveVersion(Long id, String rev, String origName, String stored,
                             String issue, Principal p, String notes, boolean current) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_MREPORTVER").parentId(id)
                .code(nz(rev)).name(origName == null ? "" : origName)
                .c1(stored).c2(nz(issue))
                .c4(p != null ? p.getName() : "system")
                .c5(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .c6(current ? "Y" : "N").description(nz(notes))
                .status(current ? "Active" : "Superseded")
                .build());
    }

    private void log(Long id, String action, Principal p, String desc) {
        this.svc.save(BlimsMasterItem.builder()
                .module("QMS_MREPORTLOG").parentId(id).name(action)
                .c1(p != null ? p.getName() : "system")
                .c2(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .description(desc).status("Logged").build());
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return nz(s).isEmpty() ? "-" : s.trim(); }
}
