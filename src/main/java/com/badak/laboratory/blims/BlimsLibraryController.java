package com.badak.laboratory.blims;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.Principal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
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
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Module Library (Perpustakaan) -- permintaan client 31 Jul 2026: tempat mengoleksi
 * buku fisik, mencari soft file digital, dan fitur umum perpustakaan lain (kategori,
 * peminjaman/pengembalian), dengan dashboard yang mempermudah pencarian.
 *
 * Berdiri sendiri seperti QMS/MPS/Environment/Maintenance/Inventory: bar atas + nav
 * sendiri (lib-layout.html). Kartunya di Module Selection sudah punya slot "Library"
 * (sebelumnya badge TBC) -- diaktifkan lewat BlimsLandingData.
 *
 * Kelola koleksi (tambah/ubah/hapus buku, unggah soft file, kelola kategori) HANYA
 * admin -- pola sama seperti Media Center. Cari/lihat/pinjam/kembalikan buku milik
 * sendiri bisa oleh SEMUA pengguna yang login (perpustakaan bersama).
 *
 * TANPA tabel baru -- memakai blims_master_item:
 *   LIB_CATEGORY : name=nama kategori, description=keterangan, status=Active
 *   LIB_BOOK     : code=kode/ISBN (opsional), name=judul, description=sinopsis,
 *                  c1=penulis, c2=penerbit, c3=tahun terbit, c4=lokasi rak,
 *                  c5=nama file sampul tersimpan (opsional), num1=total eksemplar,
 *                  num2=eksemplar tersedia, parentId=kategori, status=Active|Archived
 *   LIB_FILE     : code=opsional, name=judul, description=deskripsi,
 *                  c1=nama file tersimpan, c2=nama file asli, c3=tipe/ekstensi,
 *                  c4=diunggah oleh, num1=ukuran (bytes), parentId=kategori, status=Active
 *   LIB_LOAN     : parentId=bookId, name=nama peminjam, c1=username peminjam,
 *                  c2=tanggal pinjam (ISO yyyy-MM-dd), c3=jatuh tempo (ISO),
 *                  c4=tanggal kembali (ISO, kosong bila masih dipinjam),
 *                  status=Active|Returned
 *
 * Semua koleksi mulai KOSONG -- data buku/file/kategori milik client, tidak ada satu
 * baris contoh pun dibuat sendiri di sini.
 */
@Controller
public class BlimsLibraryController {

    private static final String DIR = System.getProperty("user.home") + "/labcore/uploads/blims/library/";
    private static final long MAX_COVER_BYTES = 8L * 1024 * 1024;
    private static final long MAX_FILE_BYTES = 60L * 1024 * 1024;
    private static final int LOAN_DAYS = 14;

    static final String M_CATEGORY = "LIB_CATEGORY";
    static final String M_BOOK = "LIB_BOOK";
    static final String M_FILE = "LIB_FILE";
    static final String M_LOAN = "LIB_LOAN";

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;

    private final BlimsService svc;

    public BlimsLibraryController(BlimsService svc) {
        this.svc = svc;
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void shell(Model model, Authentication auth, Principal p, String active) {
        model.addAttribute("active", active);
        model.addAttribute("isAdmin", isAdmin(auth));
        model.addAttribute("displayName", p != null ? p.getName() : "Pengguna");
    }

    private static String nz(String s) { return s == null ? "" : s.trim(); }
    private static String blank(String s) { return s == null ? "" : s; }

    /* ==================================================================
       data dasar
       ================================================================== */

    private List<BlimsMasterItem> categories() {
        List<BlimsMasterItem> c = new ArrayList<>(this.svc.masters(M_CATEGORY));
        c.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase(Locale.ROOT)));
        return c;
    }

    private Map<Long, String> categoryNames() {
        Map<Long, String> m = new LinkedHashMap<>();
        for (BlimsMasterItem c : categories()) m.put(c.getId(), blank(c.getName()));
        return m;
    }

    private List<BlimsMasterItem> allBooks() {
        List<BlimsMasterItem> b = new ArrayList<>(this.svc.masters(M_BOOK));
        b.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase(Locale.ROOT)));
        return b;
    }

    private List<BlimsMasterItem> allFiles() {
        List<BlimsMasterItem> f = new ArrayList<>(this.svc.masters(M_FILE));
        f.sort(Comparator.comparing((BlimsMasterItem x) -> nz(x.getName()).toLowerCase(Locale.ROOT)));
        return f;
    }

    private List<BlimsMasterItem> allLoans() {
        return new ArrayList<>(this.svc.masters(M_LOAN));
    }

    private BlimsMasterItem activeLoanOf(Long bookId) {
        for (BlimsMasterItem l : allLoans()) {
            if (bookId.equals(l.getParentId()) && "Active".equalsIgnoreCase(nz(l.getStatus()))) return l;
        }
        return null;
    }

    private boolean matches(BlimsMasterItem it, String q) {
        if (q == null || q.isBlank()) return true;
        String needle = q.trim().toLowerCase(Locale.ROOT);
        return nz(it.getName()).toLowerCase(Locale.ROOT).contains(needle)
                || nz(it.getDescription()).toLowerCase(Locale.ROOT).contains(needle)
                || nz(it.getC1()).toLowerCase(Locale.ROOT).contains(needle)
                || nz(it.getCode()).toLowerCase(Locale.ROOT).contains(needle);
    }

    private Map<String, Object> bookMap(BlimsMasterItem b, Map<Long, String> catNames) {
        Map<String, Object> m = new LinkedHashMap<>();
        BlimsMasterItem loan = activeLoanOf(b.getId());
        int total = b.getNum1() == null ? 0 : b.getNum1().intValue();
        int avail = b.getNum2() == null ? 0 : b.getNum2().intValue();
        m.put("id", b.getId());
        m.put("code", blank(b.getCode()));
        m.put("title", blank(b.getName()));
        m.put("description", blank(b.getDescription()));
        m.put("author", blank(b.getC1()));
        m.put("publisher", blank(b.getC2()));
        m.put("year", blank(b.getC3()));
        m.put("shelf", blank(b.getC4()));
        m.put("cover", nz(b.getC5()).isEmpty() ? null : "/blims/library/file-cover/" + b.getC5());
        m.put("categoryId", b.getParentId());
        m.put("categoryName", b.getParentId() != null ? catNames.getOrDefault(b.getParentId(), "-") : "-");
        m.put("totalCopies", total);
        m.put("availableCopies", avail);
        m.put("borrowed", avail <= 0);
        m.put("status", blank(b.getStatus()));
        m.put("activeLoan", loan);
        return m;
    }

    private Map<String, Object> fileMap(BlimsMasterItem f, Map<Long, String> catNames) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", f.getId());
        m.put("title", blank(f.getName()));
        m.put("description", blank(f.getDescription()));
        m.put("type", blank(f.getC3()).toUpperCase(Locale.ROOT));
        m.put("uploadedBy", blank(f.getC4()));
        m.put("sizeKb", f.getNum1() == null ? 0 : Math.round(f.getNum1() / 1024.0));
        m.put("categoryId", f.getParentId());
        m.put("categoryName", f.getParentId() != null ? catNames.getOrDefault(f.getParentId(), "-") : "-");
        m.put("url", "/blims/library/file/" + f.getId());
        return m;
    }

    /* ==================================================================
       Dashboard -- KPI + pencarian gabungan (buku & soft file sekaligus)
       ================================================================== */
    @GetMapping({"/blims/library", "/blims/library/"})
    public String dashboard(@RequestParam(required = false) String q, Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "dashboard");
        Map<Long, String> catNames = categoryNames();
        List<BlimsMasterItem> books = allBooks();
        List<BlimsMasterItem> files = allFiles();
        List<BlimsMasterItem> loans = allLoans();

        int totalBooks = books.size();
        int totalCopies = 0, availCopies = 0;
        for (BlimsMasterItem b : books) {
            totalCopies += b.getNum1() == null ? 0 : b.getNum1().intValue();
            availCopies += b.getNum2() == null ? 0 : b.getNum2().intValue();
        }
        int activeLoanCount = 0, overdueCount = 0;
        LocalDate today = LocalDate.now();
        for (BlimsMasterItem l : loans) {
            if (!"Active".equalsIgnoreCase(nz(l.getStatus()))) continue;
            activeLoanCount++;
            LocalDate due = parseDate(l.getC3());
            if (due != null && due.isBefore(today)) overdueCount++;
        }

        model.addAttribute("totalBooks", totalBooks);
        model.addAttribute("totalCopies", totalCopies);
        model.addAttribute("availCopies", availCopies);
        model.addAttribute("totalFiles", files.size());
        model.addAttribute("activeLoanCount", activeLoanCount);
        model.addAttribute("overdueCount", overdueCount);
        model.addAttribute("categories", categories());

        List<BlimsMasterItem> recentBooks = new ArrayList<>(books);
        java.util.Collections.reverse(recentBooks);
        List<Map<String, Object>> recent = new ArrayList<>();
        for (BlimsMasterItem b : recentBooks.subList(0, Math.min(6, recentBooks.size()))) {
            recent.add(bookMap(b, catNames));
        }
        model.addAttribute("recentBooks", recent);

        model.addAttribute("q", nz(q));
        List<Map<String, Object>> results = new ArrayList<>();
        List<Map<String, Object>> pageResults = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            for (BlimsMasterItem b : books) if (matches(b, q)) results.add(bookMap(b, catNames));
            for (BlimsMasterItem f : files) if (matches(f, q)) results.add(fileMap(f, catNames));
            pageResults = BlimsSiteIndex.search(q, isAdmin(auth));
        }
        model.addAttribute("results", results);
        model.addAttribute("pageResults", pageResults);
        return "blims/library-dashboard";
    }

    /** Saran pencarian langsung sambil mengetik (dropdown di kotak cari dashboard) --
        gabungan halaman/fitur BLIMS + buku + soft file, dibatasi supaya ringkas. */
    @GetMapping(value = {"/blims/library/api/suggest"}, produces = "application/json")
    @ResponseBody
    public List<Map<String, Object>> suggest(@RequestParam(name = "q", required = false) String q, Authentication auth) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (q == null || q.isBlank()) return out;

        int n = 0;
        for (Map<String, Object> pr : BlimsSiteIndex.search(q, isAdmin(auth))) {
            if (n >= 5) break;
            out.add(suggestion("page", (String) pr.get("title"), (String) pr.get("module"),
                    (String) pr.get("url"), (String) pr.get("icon")));
            n++;
        }
        n = 0;
        for (BlimsMasterItem b : allBooks()) {
            if (n >= 3) break;
            if ("Archived".equalsIgnoreCase(nz(b.getStatus())) || !matches(b, q)) continue;
            out.add(suggestion("book", blank(b.getName()),
                    nz(b.getC1()).isEmpty() ? "Buku" : "Buku · " + b.getC1(),
                    "/blims/library/books/" + b.getId(), "menu_book"));
            n++;
        }
        n = 0;
        for (BlimsMasterItem f : allFiles()) {
            if (n >= 2) break;
            if (!matches(f, q)) continue;
            out.add(suggestion("file", blank(f.getName()), "Soft File",
                    "/blims/library/files", "description"));
            n++;
        }
        return out;
    }

    private static Map<String, Object> suggestion(String type, String title, String subtitle, String url, String icon) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("type", type);
        m.put("title", title);
        m.put("subtitle", subtitle);
        m.put("url", url);
        m.put("icon", icon);
        return m;
    }

    /* ==================================================================
       Katalog buku
       ================================================================== */
    @GetMapping({"/blims/library/books"})
    public String books(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Long cat,
                         @RequestParam(required = false) String avail,
                         Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "books");
        Map<Long, String> catNames = categoryNames();
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsMasterItem b : allBooks()) {
            if ("Archived".equalsIgnoreCase(nz(b.getStatus()))) continue;
            if (!matches(b, q)) continue;
            if (cat != null && !cat.equals(b.getParentId())) continue;
            Map<String, Object> mp = bookMap(b, catNames);
            if ("1".equals(avail) && (Boolean) mp.get("borrowed")) continue;
            out.add(mp);
        }
        model.addAttribute("books", out);
        model.addAttribute("categories", categories());
        model.addAttribute("q", nz(q));
        model.addAttribute("cat", cat);
        model.addAttribute("avail", nz(avail));
        return "blims/library-books";
    }

    @GetMapping({"/blims/library/books/{id}"})
    public String bookDetail(@PathVariable Long id, Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "books");
        BlimsMasterItem b = this.svc.master(id);
        if (b == null || !M_BOOK.equals(b.getModule())) return "redirect:/blims/library/books";
        Map<Long, String> catNames = categoryNames();
        model.addAttribute("book", bookMap(b, catNames));
        model.addAttribute("categories", categories());

        List<BlimsMasterItem> history = new ArrayList<>();
        for (BlimsMasterItem l : allLoans()) if (id.equals(l.getParentId())) history.add(l);
        history.sort((a, c) -> nz(c.getC2()).compareTo(nz(a.getC2())));
        model.addAttribute("history", history);

        String me = p != null ? p.getName() : null;
        boolean myActiveLoan = history.stream().anyMatch(l ->
                "Active".equalsIgnoreCase(nz(l.getStatus())) && nz(l.getC1()).equals(me));
        model.addAttribute("myActiveLoan", myActiveLoan);
        return "blims/library-book-detail";
    }

    @PostMapping({"/blims/library/books/save"})
    public String bookSave(@RequestParam(required = false) Long id,
                            @RequestParam String title,
                            @RequestParam(required = false) String code,
                            @RequestParam(required = false) String author,
                            @RequestParam(required = false) String publisher,
                            @RequestParam(required = false) String year,
                            @RequestParam(required = false) String shelf,
                            @RequestParam(required = false) String description,
                            @RequestParam(required = false) Long categoryId,
                            @RequestParam(required = false) Integer totalCopies,
                            @RequestParam(required = false) MultipartFile cover,
                            Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/blims/library/books";
        if (title == null || title.trim().isEmpty()) {
            ra.addFlashAttribute("err", "Judul buku wajib diisi.");
            return "redirect:/blims/library/books";
        }
        boolean isNew = id == null;
        BlimsMasterItem b = isNew ? null : this.svc.master(id);
        int newTotal = totalCopies == null || totalCopies < 1 ? 1 : totalCopies;
        if (b == null || !M_BOOK.equals(b.getModule())) {
            b = BlimsMasterItem.builder().module(M_BOOK).status("Active")
                    .num1((double) newTotal).num2((double) newTotal).build();
        } else {
            int oldTotal = b.getNum1() == null ? 0 : b.getNum1().intValue();
            int oldAvail = b.getNum2() == null ? 0 : b.getNum2().intValue();
            int diff = newTotal - oldTotal;
            b.setNum1((double) newTotal);
            b.setNum2((double) Math.max(0, oldAvail + diff));
        }
        b.setName(title.trim());
        b.setCode(nz(code));
        b.setC1(nz(author));
        b.setC2(nz(publisher));
        b.setC3(nz(year));
        b.setC4(nz(shelf));
        b.setDescription(nz(description));
        b.setParentId(categoryId);
        if (cover != null && !cover.isEmpty()) {
            String err = validateImage(cover, MAX_COVER_BYTES);
            if (err != null) { ra.addFlashAttribute("err", err); return "redirect:/blims/library/books"; }
            try {
                String old = b.getC5();
                b.setC5(store(cover, "covers"));
                if (old != null && !old.isEmpty()) {
                    try { Files.deleteIfExists(Paths.get(DIR + "covers/" + old)); } catch (IOException ignored) { }
                }
            } catch (IOException e) {
                ra.addFlashAttribute("err", "Gagal menyimpan sampul: " + e.getMessage());
                return "redirect:/blims/library/books";
            }
        }
        this.svc.save(b);
        ra.addFlashAttribute("msg", "Buku '" + title.trim() + "' " + (isNew ? "ditambahkan." : "diperbarui."));
        return "redirect:/blims/library/books";
    }

    @PostMapping({"/blims/library/books/{id}/delete"})
    public String bookDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/blims/library/books";
        BlimsMasterItem b = this.svc.master(id);
        if (b == null || !M_BOOK.equals(b.getModule())) return "redirect:/blims/library/books";
        if (activeLoanOf(id) != null) {
            ra.addFlashAttribute("err", "Buku sedang dipinjam, tidak bisa dihapus.");
            return "redirect:/blims/library/books";
        }
        if (b.getC5() != null && !b.getC5().isEmpty()) {
            try { Files.deleteIfExists(Paths.get(DIR + "covers/" + b.getC5())); } catch (IOException ignored) { }
        }
        String title = b.getName();
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Buku '" + title + "' dihapus.");
        return "redirect:/blims/library/books";
    }

    /* ---------------- pinjam / kembalikan (self-service semua pengguna) ---------------- */
    @PostMapping({"/blims/library/books/{id}/borrow"})
    public String borrow(@PathVariable Long id, Authentication auth, Principal p, RedirectAttributes ra) {
        if (auth == null || p == null) return "redirect:/blims/library/books";
        BlimsMasterItem b = this.svc.master(id);
        if (b == null || !M_BOOK.equals(b.getModule())) return "redirect:/blims/library/books";
        int avail = b.getNum2() == null ? 0 : b.getNum2().intValue();
        if (avail <= 0) {
            ra.addFlashAttribute("err", "Semua eksemplar buku ini sedang dipinjam.");
            return "redirect:/blims/library/books/" + id;
        }
        String me = p.getName();
        for (BlimsMasterItem l : allLoans()) {
            if (id.equals(l.getParentId()) && "Active".equalsIgnoreCase(nz(l.getStatus())) && me.equals(nz(l.getC1()))) {
                ra.addFlashAttribute("err", "Anda sudah meminjam buku ini.");
                return "redirect:/blims/library/books/" + id;
            }
        }
        LocalDate today = LocalDate.now();
        this.svc.save(BlimsMasterItem.builder()
                .module(M_LOAN).parentId(id).name(me)
                .c1(me).c2(today.format(ISO)).c3(today.plusDays(LOAN_DAYS).format(ISO))
                .status("Active").build());
        b.setNum2((double) (avail - 1));
        this.svc.save(b);
        ra.addFlashAttribute("msg", "Buku '" + b.getName() + "' berhasil dipinjam. Jatuh tempo "
                + today.plusDays(LOAN_DAYS).format(ISO) + ".");
        return "redirect:/blims/library/books/" + id;
    }

    @PostMapping({"/blims/library/loans/{loanId}/return"})
    public String returnLoan(@PathVariable Long loanId, Authentication auth, Principal p, RedirectAttributes ra) {
        if (auth == null || p == null) return "redirect:/blims/library/loans";
        BlimsMasterItem l = this.svc.master(loanId);
        if (l == null || !M_LOAN.equals(l.getModule())) return "redirect:/blims/library/loans";
        boolean owner = nz(l.getC1()).equals(p.getName());
        if (!owner && !isAdmin(auth)) return "redirect:/blims/library/loans";
        if (!"Active".equalsIgnoreCase(nz(l.getStatus()))) return "redirect:/blims/library/loans";
        l.setStatus("Returned");
        l.setC4(LocalDate.now().format(ISO));
        this.svc.save(l);
        BlimsMasterItem b = this.svc.master(l.getParentId());
        if (b != null && M_BOOK.equals(b.getModule())) {
            int avail = b.getNum2() == null ? 0 : b.getNum2().intValue();
            int total = b.getNum1() == null ? 0 : b.getNum1().intValue();
            b.setNum2((double) Math.min(total, avail + 1));
            this.svc.save(b);
        }
        ra.addFlashAttribute("msg", "Buku dikembalikan. Terima kasih.");
        return "redirect:/blims/library/loans";
    }

    /* ==================================================================
       Pinjaman -- "Pinjaman Saya" (semua pengguna) + "Semua Pinjaman Aktif" (admin)
       ================================================================== */
    @GetMapping({"/blims/library/loans"})
    public String loans(Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "loans");
        Map<Long, String> bookTitles = new LinkedHashMap<>();
        for (BlimsMasterItem b : allBooks()) bookTitles.put(b.getId(), blank(b.getName()));

        String me = p != null ? p.getName() : null;
        LocalDate today = LocalDate.now();
        List<Map<String, Object>> mine = new ArrayList<>();
        List<Map<String, Object>> allActive = new ArrayList<>();
        List<BlimsMasterItem> loanList = new ArrayList<>(allLoans());
        loanList.sort((a, c) -> nz(c.getC2()).compareTo(nz(a.getC2())));
        for (BlimsMasterItem l : loanList) {
            Map<String, Object> mp = new LinkedHashMap<>();
            mp.put("id", l.getId());
            mp.put("bookId", l.getParentId());
            mp.put("bookTitle", bookTitles.getOrDefault(l.getParentId(), "(buku dihapus)"));
            mp.put("borrower", blank(l.getC1()));
            mp.put("borrowDate", blank(l.getC2()));
            mp.put("dueDate", blank(l.getC3()));
            mp.put("returnDate", blank(l.getC4()));
            mp.put("status", blank(l.getStatus()));
            LocalDate due = parseDate(l.getC3());
            boolean overdue = "Active".equalsIgnoreCase(nz(l.getStatus())) && due != null && due.isBefore(today);
            mp.put("overdue", overdue);
            if (me != null && me.equals(nz(l.getC1()))) mine.add(mp);
            if ("Active".equalsIgnoreCase(nz(l.getStatus()))) allActive.add(mp);
        }
        model.addAttribute("myLoans", mine);
        model.addAttribute("activeLoans", allActive);
        return "blims/library-loans";
    }

    /* ==================================================================
       Soft file (dokumen digital)
       ================================================================== */
    @GetMapping({"/blims/library/files"})
    public String files(@RequestParam(required = false) String q,
                         @RequestParam(required = false) Long cat,
                         Model model, Authentication auth, Principal p) {
        shell(model, auth, p, "files");
        Map<Long, String> catNames = categoryNames();
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsMasterItem f : allFiles()) {
            if (!matches(f, q)) continue;
            if (cat != null && !cat.equals(f.getParentId())) continue;
            out.add(fileMap(f, catNames));
        }
        model.addAttribute("files", out);
        model.addAttribute("categories", categories());
        model.addAttribute("q", nz(q));
        model.addAttribute("cat", cat);
        return "blims/library-files";
    }

    @PostMapping({"/blims/library/files/save"})
    public String fileSave(@RequestParam String title,
                            @RequestParam(required = false) String description,
                            @RequestParam(required = false) Long categoryId,
                            @RequestParam("file") MultipartFile file,
                            Authentication auth, Principal p, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/blims/library/files";
        if (title == null || title.trim().isEmpty()) {
            ra.addFlashAttribute("err", "Judul soft file wajib diisi.");
            return "redirect:/blims/library/files";
        }
        if (file == null || file.isEmpty()) {
            ra.addFlashAttribute("err", "Berkas wajib dipilih.");
            return "redirect:/blims/library/files";
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            ra.addFlashAttribute("err", "Ukuran berkas melebihi 60 MB.");
            return "redirect:/blims/library/files";
        }
        String orig = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.') + 1) : "";
        try {
            String stored = store(file, "files");
            this.svc.save(BlimsMasterItem.builder()
                    .module(M_FILE).name(title.trim()).description(nz(description))
                    .c1(stored).c2(orig).c3(ext.toLowerCase(Locale.ROOT))
                    .c4(p != null ? p.getName() : "system")
                    .num1((double) file.getSize())
                    .parentId(categoryId).status("Active").build());
        } catch (IOException e) {
            ra.addFlashAttribute("err", "Gagal menyimpan berkas: " + e.getMessage());
            return "redirect:/blims/library/files";
        }
        ra.addFlashAttribute("msg", "Soft file '" + title.trim() + "' diunggah.");
        return "redirect:/blims/library/files";
    }

    @PostMapping({"/blims/library/files/{id}/delete"})
    public String fileDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/blims/library/files";
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FILE.equals(f.getModule())) return "redirect:/blims/library/files";
        if (f.getC1() != null && !f.getC1().isEmpty()) {
            try { Files.deleteIfExists(Paths.get(DIR + "files/" + f.getC1())); } catch (IOException ignored) { }
        }
        String title = f.getName();
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Soft file '" + title + "' dihapus.");
        return "redirect:/blims/library/files";
    }

    /** unduh soft file -- BUTUH LOGIN (bukan publik seperti Media Center), lewat
        Spring Security default (/blims/** perlu autentikasi) tanpa perlu permitAll. */
    @GetMapping({"/blims/library/file/{id}"})
    public ResponseEntity<?> downloadFile(@PathVariable Long id) {
        BlimsMasterItem f = this.svc.master(id);
        if (f == null || !M_FILE.equals(f.getModule()) || f.getC1() == null || f.getC1().isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        Path base = Paths.get(DIR + "files/").normalize();
        Path p = base.resolve(f.getC1()).normalize();
        if (!p.startsWith(base) || !Files.exists(p)) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nz(f.getC2()) + "\"")
                .body(new FileSystemResource(p.toFile()));
    }

    /** sampul buku -- gambar, aman ditampilkan inline, tetap butuh login. */
    @GetMapping({"/blims/library/file-cover/{filename}"})
    public ResponseEntity<?> cover(@PathVariable String filename) {
        Path base = Paths.get(DIR + "covers/").normalize();
        Path p = base.resolve(filename).normalize();
        if (!p.startsWith(base) || !Files.exists(p)) return ResponseEntity.notFound().build();
        String low = p.getFileName().toString().toLowerCase(Locale.ROOT);
        MediaType mt = low.endsWith(".png") ? MediaType.IMAGE_PNG
                : low.endsWith(".webp") ? MediaType.parseMediaType("image/webp")
                : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(mt)
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=86400")
                .body(new FileSystemResource(p.toFile()));
    }

    /* ==================================================================
       Kategori -- admin
       ================================================================== */
    @GetMapping({"/blims/library/categories"})
    public String categoriesPage(Model model, Authentication auth, Principal p) {
        if (!isAdmin(auth)) return "redirect:/blims/library";
        shell(model, auth, p, "categories");
        List<BlimsMasterItem> cats = categories();
        List<BlimsMasterItem> books = allBooks();
        List<BlimsMasterItem> files = allFiles();
        List<Map<String, Object>> out = new ArrayList<>();
        for (BlimsMasterItem c : cats) {
            long bookCount = books.stream().filter(b -> c.getId().equals(b.getParentId())).count();
            long fileCount = files.stream().filter(f -> c.getId().equals(f.getParentId())).count();
            Map<String, Object> mp = new LinkedHashMap<>();
            mp.put("id", c.getId());
            mp.put("name", blank(c.getName()));
            mp.put("description", blank(c.getDescription()));
            mp.put("bookCount", bookCount);
            mp.put("fileCount", fileCount);
            out.add(mp);
        }
        model.addAttribute("categories", out);
        return "blims/library-categories";
    }

    @PostMapping({"/blims/library/categories/save"})
    public String categorySave(@RequestParam(required = false) Long id,
                                @RequestParam String name,
                                @RequestParam(required = false) String description,
                                Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/blims/library";
        if (name == null || name.trim().isEmpty()) {
            ra.addFlashAttribute("err", "Nama kategori wajib diisi.");
            return "redirect:/blims/library/categories";
        }
        BlimsMasterItem c = id != null ? this.svc.master(id) : null;
        if (c == null || !M_CATEGORY.equals(c.getModule())) {
            c = BlimsMasterItem.builder().module(M_CATEGORY).status("Active").build();
        }
        c.setName(name.trim());
        c.setDescription(nz(description));
        this.svc.save(c);
        ra.addFlashAttribute("msg", "Kategori '" + name.trim() + "' disimpan.");
        return "redirect:/blims/library/categories";
    }

    @PostMapping({"/blims/library/categories/{id}/delete"})
    public String categoryDelete(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
        if (!isAdmin(auth)) return "redirect:/blims/library";
        boolean used = allBooks().stream().anyMatch(b -> id.equals(b.getParentId()))
                || allFiles().stream().anyMatch(f -> id.equals(f.getParentId()));
        if (used) {
            ra.addFlashAttribute("err", "Kategori masih dipakai buku/soft file, tidak bisa dihapus.");
            return "redirect:/blims/library/categories";
        }
        this.svc.deleteMaster(id);
        ra.addFlashAttribute("msg", "Kategori dihapus.");
        return "redirect:/blims/library/categories";
    }

    /* ---------------- util ---------------- */
    private static LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try { return LocalDate.parse(s.trim(), ISO); } catch (DateTimeParseException e) { return null; }
    }

    private String validateImage(MultipartFile file, long maxBytes) {
        if (file.getSize() > maxBytes) return "Ukuran gambar melebihi batas.";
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
        String safe = "lib-" + System.currentTimeMillis() + "-" + Math.abs(orig.hashCode() % 10000) + ext;
        Files.createDirectories(Paths.get(DIR + sub + "/"));
        file.transferTo(new File(DIR + sub + "/" + safe));
        return safe;
    }
}
