package com.badak.laboratory.blims;

import com.badak.laboratory.model.NewsItem;
import com.badak.laboratory.repository.NewsItemRepository;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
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
 * Control Media Center -- admin-only, permintaan client 31 Jul 2026. Mengelola News dan Annual
 * Report yang tampil di halaman login publik (landing.html). Kartunya di Module
 * Selection HANYA muncul untuk ROLE_ADMIN (lihat BlimsLandingController), dan setiap
 * endpoint di sini mengulang pengecekan yang sama -- akses langsung lewat URL pun
 * tetap ditolak untuk non-admin.
 */
@Controller
public class BlimsMediaController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/media/";
    private static final long MAX_BYTES = 25L * 1024 * 1024;

    static final String M_SLOT = "MEDIA_SLOT";

    /* NAMA TAMPIL modul ini "Control Media Center" sejak 27 Agu 2026 (sebelumnya
       "Media Center"). Nama INTERNAL sengaja tidak ikut: rute /media, view
       media-center.html, prefiks CSS .mc-, kunci slot mod-media-center, dan
       modul master MEDIA_SLOT semuanya tetap.

       Bukan karena malas: /media sudah ada di bookmark orang dan jadi tujuan
       redirect /media/hr, sedangkan kunci slot adalah kunci BARIS BASIS DATA --
       menggantinya membuat foto yang sudah diunggah admin tidak lagi ketemu dan
       kartu module kembali kosong tanpa ada yang tahu sebabnya. */

    /** Direktori foto/media yang bisa diganti admin -- permintaan client 31 Jul 2026:
        "semua foto foto atau media, kek di card module, yang di login page, itu
        semuanya bisa diganti/diedit di Media Center". Key -> {label, nama file default
        di static/img/lab/, grup tampilan}. Logo perusahaan SENGAJA tidak dimasukkan --
        itu identitas merek, bukan "media" konten seperti yang dimaksud, dan dipakai di
        puluhan tempat lain di luar login/module-selection. */
    private static final LinkedHashMap<String, String[]> SLOTS = new LinkedHashMap<>();
    static {
        SLOTS.put("mod-laboratory-data", new String[]{"Card Module: Laboratory Data", "mod-laboratory-data.webp", "Card Module Selection"});
        SLOTS.put("mod-maintenance", new String[]{"Card Module: Maintenance & Calibration", "mod-maintenance.webp", "Card Module Selection"});
        SLOTS.put("mod-inventory", new String[]{"Card Module: Laboratory Inventory", "mod-inventory.webp", "Card Module Selection"});
        SLOTS.put("mod-environment", new String[]{"Card Module: Environment Control", "mod-environment.webp", "Card Module Selection"});
        SLOTS.put("mod-manpower", new String[]{"Card Module: Manpower & Schedule", "mod-manpower.webp", "Card Module Selection"});
        SLOTS.put("mod-qms", new String[]{"Card Module: Quality Management System", "mod-qms.webp", "Card Module Selection"});
        SLOTS.put("mod-library", new String[]{"Card Module: Library", "mod-library.webp", "Card Module Selection"});
        // Media Center dulu satu-satunya card tanpa foto (cuma gradient + ikon) sehingga
        // terlihat berbeda sendiri di antara 7 card lain. Foto default-nya kolase dari
        // foto milik situs ini sendiri -- pas karena modul inilah yang mengelolanya --
        // dan kini bisa diganti admin lewat Media Center seperti slot lainnya.
        SLOTS.put("mod-media-center", new String[]{"Card Module: Control Media Center", "mod-media-center.webp", "Card Module Selection"});

        SLOTS.put("hero-1", new String[]{"Hero Slide 1 (Fasilitas)", "hero-1-facility.webp", "Halaman Login"});
        SLOTS.put("hero-2", new String[]{"Hero Slide 2 (Pengujian)", "hero-2-testing.webp", "Halaman Login"});
        SLOTS.put("hero-3", new String[]{"Hero Slide 3 (Kendali Mutu)", "hero-3-quality.webp", "Halaman Login"});
        SLOTS.put("about-lab", new String[]{"Foto Tentang Kami", "about-lab.webp", "Halaman Login"});
        SLOTS.put("vm-vision", new String[]{"Latar Visi", "vm-vision.webp", "Halaman Login"});
        SLOTS.put("vm-mission", new String[]{"Latar Misi", "vm-mission.webp", "Halaman Login"});
        SLOTS.put("report-bg", new String[]{"Latar Section Annual Report", "report-bg-badak.webp", "Halaman Login"});
        SLOTS.put("report-cover", new String[]{"Sampul Annual Report (dipakai semua tahun)", "report-cover.webp", "Halaman Login"});

        SLOTS.put("lab-wet", new String[]{"Fasilitas: Wet Laboratory", "lab-wet.webp", "Fasilitas Laboratorium"});
        SLOTS.put("lab-lng", new String[]{"Fasilitas: LNG Laboratory", "lab-lng.webp", "Fasilitas Laboratorium"});
        SLOTS.put("lab-gas", new String[]{"Fasilitas: Gas Laboratory", "lab-gas.webp", "Fasilitas Laboratorium"});
        SLOTS.put("lab-oil", new String[]{"Fasilitas: Oil Laboratory", "lab-oil.webp", "Fasilitas Laboratorium"});
    }

    private final BlimsService svc;
    private final NewsItemRepository newsRepo;

    public BlimsMediaController(BlimsService svc, NewsItemRepository newsRepo) {
        this.svc = svc;
        this.newsRepo = newsRepo;
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    /* ================= halaman utama ================= */
    @GetMapping({"/media"})
    public String page(Model model, Authentication auth) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        List<NewsItem> news = this.newsRepo.findAllByOrderBySortOrderAscPublishedAtDesc();
        List<BlimsMasterItem> reports = new ArrayList<>(this.svc.masters(BlimsLandingData.M_REPORT));
        reports.sort((a, b) -> nz(b.getCode()).compareTo(nz(a.getCode())));
        model.addAttribute("news", news);
        model.addAttribute("reports", reports);
        model.addAttribute("slotGroups", slotGroupsForView());
        return "blims/media-center";
    }

    /* ================= Foto & Media Situs (card module + halaman login) ================= */

    private BlimsMasterItem findSlot(String key) {
        for (BlimsMasterItem it : this.svc.masters(M_SLOT)) if (key.equals(it.getCode())) return it;
        return null;
    }

    private Map<String, List<Map<String, Object>>> slotGroupsForView() {
        Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        for (Map.Entry<String, String[]> e : SLOTS.entrySet()) {
            String key = e.getKey();
            BlimsMasterItem slot = findSlot(key);
            boolean custom = slot != null && slot.getC1() != null && !slot.getC1().isEmpty();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("key", key);
            m.put("label", e.getValue()[0]);
            m.put("custom", custom);
            m.put("url", "/media-slot/" + key);
            groups.computeIfAbsent(e.getValue()[2], g -> new ArrayList<>()).add(m);
        }
        return groups;
    }

    @PostMapping({"/media/slot/{key}"})
    public String slotUpload(@PathVariable String key, @RequestParam("file") MultipartFile file,
                              Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        String[] def = SLOTS.get(key);
        if (def == null) return "redirect:/media";
        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("err", "Gambar wajib dipilih.");
            return "redirect:/media";
        }
        String err = validateImage(file);
        if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/media"; }
        BlimsMasterItem slot = findSlot(key);
        try {
            String old = slot != null ? slot.getC1() : null;
            String stored = store(file, "slots");
            if (slot == null) {
                slot = BlimsMasterItem.builder().module(M_SLOT).code(key).name(def[0]).status("Active").build();
            }
            slot.setC1(stored);
            this.svc.save(slot);
            if (old != null && !old.isEmpty()) {
                try { Files.deleteIfExists(Paths.get(DIR + "slots/" + old)); } catch (IOException ignored) { }
            }
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan gambar: " + e.getMessage());
            return "redirect:/media";
        }
        ra.addFlashAttribute("msg", "Foto '" + def[0] + "' diganti.");
        return "redirect:/media";
    }

    @PostMapping({"/media/slot/{key}/reset"})
    public String slotReset(@PathVariable String key, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        BlimsMasterItem slot = findSlot(key);
        if (slot != null && slot.getC1() != null && !slot.getC1().isEmpty()) {
            try { Files.deleteIfExists(Paths.get(DIR + "slots/" + slot.getC1())); } catch (IOException ignored) { }
            slot.setC1(null);
            this.svc.save(slot);
        }
        ra.addFlashAttribute("msg", "Dikembalikan ke foto default.");
        return "redirect:/media";
    }

    /** foto module/login -- PUBLIK tanpa login (dipakai landing.html sebelum login &
        modules-select.html). Selalu mengembalikan sesuatu: versi unggahan admin kalau
        ada, kalau tidak jatuh ke berkas default bawaan aplikasi (classpath). */
    @GetMapping({"/media-slot/{key}"})
    public ResponseEntity<?> mediaSlot(@PathVariable String key) {
        String[] def = SLOTS.get(key);
        if (def == null) return ResponseEntity.notFound().build();
        BlimsMasterItem slot = findSlot(key);
        if (slot != null && slot.getC1() != null && !slot.getC1().isEmpty()) {
            Path p = Paths.get(DIR + "slots/" + slot.getC1()).normalize();
            if (Files.exists(p)) {
                return ResponseEntity.ok().contentType(imageTypeFor(p.getFileName().toString()))
                        .header(HttpHeaders.CACHE_CONTROL, "public, max-age=3600")
                        .body(new FileSystemResource(p.toFile()));
            }
        }
        ClassPathResource res = new ClassPathResource("static/img/lab/" + def[1]);
        if (!res.exists()) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(imageTypeFor(def[1]))
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
                .body(res);
    }

    private static MediaType imageTypeFor(String filename) {
        String low = filename.toLowerCase(Locale.ROOT);
        return low.endsWith(".png") ? MediaType.IMAGE_PNG
                : low.endsWith(".webp") ? MediaType.parseMediaType("image/webp")
                : MediaType.IMAGE_JPEG;
    }

    /* ================= News: tambah/ubah (satu form, id kosong = baru) ================= */
    @PostMapping({"/media/news"})
    public String newsSave(@RequestParam(required = false) Long id,
                            @RequestParam String title,
                            @RequestParam(required = false) String summary,
                            @RequestParam(required = false) String body,
                            @RequestParam(required = false) String category,
                            @RequestParam(required = false) Integer sortOrder,
                            @RequestParam(required = false) MultipartFile image,
                            Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        if (title == null || title.trim().isEmpty()) {
            ra.addFlashAttribute("err", "Judul news wajib diisi.");
            return "redirect:/media";
        }
        boolean isNew = id == null;
        NewsItem n = isNew ? null : this.newsRepo.findById(id).orElse(null);
        if (n == null) n = new NewsItem();

        if (image != null && !image.isEmpty()) {
            String err = validateImage(image);
            if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/media"; }
            try { n.setImageUrl("/media-file/news/" + store(image, "news")); }
            catch (IOException e) {
                ra.addFlashAttribute("err", "Gagal menyimpan gambar: " + e.getMessage());
                return "redirect:/media";
            }
        }
        n.setTitle(title.trim());
        n.setSummary(summary == null ? "" : summary.trim());
        n.setBody(body == null ? "" : body.trim());
        n.setCategory(category == null || category.trim().isEmpty() ? null : category.trim());
        n.setSortOrder(sortOrder == null ? 0 : sortOrder);
        if (isNew) { n.setPublishedAt(LocalDateTime.now()); n.setActive(true); }
        this.newsRepo.save(n);
        ra.addFlashAttribute("msg", "News '" + title.trim() + "' " + (isNew ? "ditambahkan." : "diperbarui."));
        return "redirect:/media";
    }

    @PostMapping({"/media/news/{id}/toggle"})
    public String newsToggle(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        NewsItem n = this.newsRepo.findById(id).orElse(null);
        if (n == null) return "redirect:/media";
        n.setActive(!n.isActive());
        this.newsRepo.save(n);
        ra.addFlashAttribute("msg", "News " + (n.isActive() ? "ditampilkan" : "disembunyikan") + " di halaman login.");
        return "redirect:/media";
    }

    @PostMapping({"/media/news/{id}/delete"})
    public String newsDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        this.newsRepo.deleteById(id);
        ra.addFlashAttribute("msg", "News dihapus.");
        return "redirect:/media";
    }

    /* ================= Annual Report: tambah/ubah metadata ================= */
    @PostMapping({"/media/report"})
    public String reportSave(@RequestParam(required = false) Long id,
                              @RequestParam String year,
                              @RequestParam(required = false) String description,
                              Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        String y = year == null ? "" : year.trim();
        if (!y.matches("\\d{4}")) {
            ra.addFlashAttribute("err", "Tahun harus 4 digit angka, mis. 2027.");
            return "redirect:/media";
        }
        if (id == null) {
            for (BlimsMasterItem it : this.svc.masters(BlimsLandingData.M_REPORT)) {
                if (y.equals(it.getCode())) {
                    ra.addFlashAttribute("err", "Annual Report tahun " + y + " sudah ada.");
                    return "redirect:/media";
                }
            }
        }
        BlimsMasterItem it = id != null ? this.svc.master(id) : null;
        if (it == null || !BlimsLandingData.M_REPORT.equals(it.getModule())) {
            it = BlimsMasterItem.builder().module(BlimsLandingData.M_REPORT).status("Draft").build();
        }
        it.setCode(y);
        it.setName("Annual Report " + y);
        it.setDescription(description == null ? "" : description.trim());
        this.svc.save(it);
        ra.addFlashAttribute("msg", "Annual Report " + y + " disimpan.");
        return "redirect:/media";
    }

    /** unggah PDF -> otomatis jadi Published (tampil di halaman login). */
    @PostMapping({"/media/report/{id}/file"})
    public String reportFile(@PathVariable Long id, @RequestParam("file") MultipartFile file,
                              Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        BlimsMasterItem it = this.svc.master(id);
        if (it == null || !BlimsLandingData.M_REPORT.equals(it.getModule())) return "redirect:/media";
        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("err", "Berkas PDF wajib dipilih.");
            return "redirect:/media";
        }
        if (file.getSize() > MAX_BYTES) {
            ra.addFlashAttribute("err", "Ukuran berkas melebihi 25 MB.");
            return "redirect:/media";
        }
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!fn.endsWith(".pdf")) {
            ra.addFlashAttribute("err", "Berkas Annual Report harus PDF.");
            return "redirect:/media";
        }
        try {
            String old = it.getC1();
            it.setC1(store(file, "reports"));
            it.setStatus("Published");
            this.svc.save(it);
            if (old != null && !old.isEmpty()) {
                try { Files.deleteIfExists(Paths.get(DIR + "reports/" + old)); } catch (IOException ignored) { }
            }
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/media";
        }
        ra.addFlashAttribute("msg", "Berkas Annual Report " + it.getCode() + " diunggah dan otomatis tampil di halaman login.");
        return "redirect:/media";
    }

    @PostMapping({"/media/report/{id}/hide"})
    public String reportHide(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        BlimsMasterItem it = this.svc.master(id);
        if (it == null || !BlimsLandingData.M_REPORT.equals(it.getModule())) return "redirect:/media";
        boolean nowDraft = !"Draft".equalsIgnoreCase(nz(it.getStatus()));
        it.setStatus(nowDraft ? "Draft" : "Published");
        this.svc.save(it);
        ra.addFlashAttribute("msg", "Annual Report " + it.getCode() + " " + (nowDraft ? "disembunyikan" : "ditampilkan") + ".");
        return "redirect:/media";
    }

    @PostMapping({"/media/report/{id}/delete"})
    public String reportDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/modules-select";
        BlimsMasterItem it = this.svc.master(id);
        if (it == null || !BlimsLandingData.M_REPORT.equals(it.getModule())) return "redirect:/media";
        if (it.getC1() != null && !it.getC1().isEmpty()) {
            try { Files.deleteIfExists(Paths.get(DIR + "reports/" + it.getC1())); } catch (IOException ignored) { }
        }
        String y = it.getCode();
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Annual Report " + y + " dihapus.");
        return "redirect:/media";
    }

    /* ================= berkas PUBLIK (tanpa login) -- dipakai landing.html ================= */
    @GetMapping({"/media-file/{sub}/{filename}"})
    public ResponseEntity<?> file(@PathVariable String sub, @PathVariable String filename) {
        if (!sub.equals("reports") && !sub.equals("news")) return ResponseEntity.notFound().build();
        Path base = Paths.get(DIR + sub + "/").normalize();
        Path p = base.resolve(filename).normalize();
        if (!p.startsWith(base) || !Files.exists(p)) return ResponseEntity.notFound().build();
        String low = p.getFileName().toString().toLowerCase(Locale.ROOT);
        MediaType mt = low.endsWith(".pdf") ? MediaType.APPLICATION_PDF
                : low.endsWith(".png") ? MediaType.IMAGE_PNG
                : low.endsWith(".webp") ? MediaType.parseMediaType("image/webp")
                : (low.endsWith(".jpg") || low.endsWith(".jpeg")) ? MediaType.IMAGE_JPEG
                : MediaType.APPLICATION_OCTET_STREAM;
        return ResponseEntity.ok().contentType(mt)
                .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400")
                .body(new FileSystemResource(p.toFile()));
    }

    /* ---------------- util ---------------- */
    private String validateImage(MultipartFile file) {
        if (file.getSize() > MAX_BYTES) return "Ukuran gambar melebihi 25 MB.";
        String fn = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        if (!(fn.endsWith(".jpg") || fn.endsWith(".jpeg") || fn.endsWith(".png") || fn.endsWith(".webp")))
            return "Gambar harus JPG, PNG, atau WEBP.";
        return null;
    }

    private String store(MultipartFile file, String sub) throws IOException {
        Files.createDirectories(Paths.get(DIR + sub + "/"));
        String orig = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.')) : "";
        ext = ext.replaceAll("[^A-Za-z0-9.]", "");
        String safe = "media-" + System.currentTimeMillis() + ext;
        file.transferTo(new File(DIR + sub + "/" + safe));
        return safe;
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
}
