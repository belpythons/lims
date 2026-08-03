package com.badak.laboratory.blims;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Data Karyawan (Oracle HR) — Administration &rarr; Data Karyawan (HR).
 *
 * Halaman ini menyambungkan module BLIMS ke sumber data kepegawaian yang
 * sebenarnya. Sebelum ini data 577 karyawan itu **tersedia tapi tidak terpakai**:
 * satu-satunya pemakai {@code HrEmployeeService} adalah
 * {@code /admin/user-settings} dan {@code /lab-data/...}, dan keduanya dialihkan
 * oleh {@code BlimsOnlyFilter} karena instance ini berjalan mode blims-only.
 * Akibatnya tidak ada satu pun halaman BLIMS yang bisa melihatnya.
 *
 * Selain daftar karyawan, halaman ini menampilkan **atasan** tiap orang hasil
 * resolusi {@code POS_REPORT_TO} — dasar untuk alur approval dan penentuan
 * pengganti nanti.
 *
 * Hanya ROLE_ADMIN, dan MURNI BACA: tidak ada satu pun operasi tulis ke Oracle
 * maupun ke database aplikasi.
 */
@Controller
public class BlimsHrController {

    private static final int PER_HALAMAN = 25;

    private final BlimsHrService hr;

    public BlimsHrController(BlimsHrService hr) {
        this.hr = hr;
    }

    private boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @GetMapping({"/blims/media/hr"})
    public String index(@RequestParam(required = false) String q,
                        @RequestParam(required = false, defaultValue = "0") int page,
                        Model model, Authentication auth) {
        if (!isAdmin(auth)) return "redirect:/blims/laboratory";
        model.addAttribute("active", "access-hr");

        Map<String, Object> d = this.hr.diagnosa();
        model.addAttribute("d", d);
        boolean ok = Boolean.TRUE.equals(d.get("tersambung"));
        model.addAttribute("ok", ok);

        String kw = q == null ? "" : q.trim();
        if (page < 0) page = 0;

        int total = ok ? this.hr.jumlah(kw) : 0;
        int halamanTerakhir = total == 0 ? 0 : (total - 1) / PER_HALAMAN;
        if (page > halamanTerakhir) page = halamanTerakhir;

        List<Map<String, String>> rows = ok
                ? this.hr.cari(kw, page * PER_HALAMAN, PER_HALAMAN)
                : List.of();

        model.addAttribute("rows", rows);
        model.addAttribute("q", kw);
        model.addAttribute("page", page);
        model.addAttribute("perHalaman", PER_HALAMAN);
        model.addAttribute("total", total);
        model.addAttribute("halamanTerakhir", halamanTerakhir);
        model.addAttribute("dari", total == 0 ? 0 : page * PER_HALAMAN + 1);
        model.addAttribute("sampai", Math.min((page + 1) * PER_HALAMAN, total));
        model.addAttribute("departemen", ok ? this.hr.departemen() : List.of());
        return "blims/access-hr";
    }
}
