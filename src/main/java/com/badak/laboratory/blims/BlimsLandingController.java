package com.badak.laboratory.blims;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Halaman publik detail area laboratorium + halaman Module Selection setelah login.
 * TIDAK menyentuh login/auth/session/role. Hanya menambah view baru.
 */
@Controller
public class BlimsLandingController {

    private final BlimsLandingData data;

    public BlimsLandingController(BlimsLandingData data) {
        this.data = data;
    }

    /** Halaman publik: /wet-laboratory, /lng-laboratory, /gas-laboratory, /oil-laboratory */
    @GetMapping(value={"/wet-laboratory", "/lng-laboratory", "/gas-laboratory", "/oil-laboratory"})
    public String labArea(HttpServletRequest req, Model model) {
        String uri = req.getRequestURI();
        String slug = uri.startsWith("/") ? uri.substring(1) : uri;
        Map<String, Object> area = this.data.labArea(slug);
        if (area == null) {
            return "redirect:/login";
        }
        model.addAttribute("area", area);
        model.addAttribute("labAreas", this.data.labAreas());
        return "lab-area";
    }

    /**
     * Pintu depan BLIMS.
     *
     * <p>Sampai 3 Agu 2026 alamat ini adalah dashboard module Laboratory Data,
     * sehingga Laboratory Data terlihat sebagai INDUK dari module lain
     * (bandingkan {@code /blims/qms}, {@code /blims/mps}, …) padahal seharusnya
     * sejajar. Sekarang Laboratory Data punya foldernya sendiri
     * ({@code /blims/laboratory}) dan alamat ini jadi pintu masuk aplikasi.
     *
     * <p>Sengaja mengarah ke Module Selection, BUKAN langsung ke {@code /login}:
     * {@code /login} tidak diizinkan bagi pengguna yang SUDAH login
     * ({@code BlimsOnlyFilter.ANONYMOUS_ALLOWED}), dan filter itu melempar semua
     * request tak diizinkan kembali ke {@code /blims} — mengarahkan langsung ke
     * {@code /login} akan membuat pengguna yang sudah login terjebak putaran
     * tanpa henti. Lewat Module Selection, Spring Security sendiri yang melempar
     * pengguna yang BELUM login ke halaman login, jadi hasilnya tetap sama:
     * ketik {@code /blims} sebelum login → mendarat di halaman login.
     */
    @GetMapping(value={"/blims", "/blims/"})
    public String blimsRoot() {
        return "redirect:/blims/modules-select";
    }

    /** Module selection — di bawah /blims sehingga tetap wajib login (aturan security existing). */
    @GetMapping(value={"/blims/modules-select"})
    public String modulesSelect(Model model, Authentication auth, java.security.Principal principal) {
        model.addAttribute("modules", this.data.modules());
        model.addAttribute("displayName", principal != null ? principal.getName() : "Pengguna");
        /* kartu Media Center HANYA muncul untuk ROLE_ADMIN (permintaan client 31 Jul 2026) */
        boolean isAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        model.addAttribute("isAdmin", isAdmin);
        return "blims/modules-select";
    }
}
