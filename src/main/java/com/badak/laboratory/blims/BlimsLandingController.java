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
