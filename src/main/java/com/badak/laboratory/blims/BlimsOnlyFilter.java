/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.blims;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@ConditionalOnProperty(name={"app.blims-only"}, havingValue="true")
public class BlimsOnlyFilter
extends OncePerRequestFilter {
    // Tahap 2b: "/admin" untuk layar administrasi (user/role/page/menu/parameter/
    // katalog/log/job) milik pustaka com.badaklng:platform, plus "/vendor/" dan
    // "/image/" -- dua folder static milik platform yang dipakai layout admin
    // (bootstrap, datatables, ikon, logo). Tanpa keduanya halaman admin tampil
    // tanpa gaya sama sekali.
    // Akses /admin tetap dijaga SecurityConfig: antMatchers("/admin/**").hasRole("ADMIN").
    //
    // "/profile" milik platform SENGAJA tidak dibuka: halamannya menulis ke
    // app_user, sedangkan sumber kebenaran login aplikasi ini adalah tabel
    // users. Ganti sandi di situ tidak akan mengubah sandi login yang sebenarnya.
    //
    // Fase C: baris pertama dulu cukup satu "" karena doFilterInternal() masih
    // memakai getRequestURI() (path LENGKAP termasuk context-path) -- context-path
    // waktu itu masih "" jadi "" adalah literal yang ditulis di depan setiap
    // @RequestMapping module ini sendiri. Sekarang context-path SUDAH "" dan
    // filter ini memakai getServletPath() (path SETELAH context-path dibuang, sama
    // seperti PageAccessInterceptor) -- akibatnya "" tidak pernah lagi muncul
    // di awal path yang dicek di sini (context-path yang menyediakannya, bukan
    // mapping-nya sendiri). Baris ini harus diganti daftar tiap segmen tingkat-1
    // yang dipakai module ini sendiri (paket com.badak.laboratory.blims) SUPAYA
    // TETAP SAMA CAKUPANNYA -- salah satu prinsipnya, kalau menambah module baru
    // di paket blims, tambahkan juga segmennya di sini.
    private static final String[] ALLOWED_PREFIXES = new String[]{
            "/account", "/allocation", "/api", "/approval", "/attachment",
            "/chat", "/configuration", "/contact-person", "/env", "/inv",
            "/inventory", "/items", "/lab-layout",
            "/lab-management", "/laboratory", "/library", "/maintenance", "/master",
            "/media", "/media-file", "/media-slot", "/mnt", "/modules",
            "/modules-select", "/mps", "/my-dashboard", "/notifications",
            "/preparation", "/qms", "/reception", "/register", "/report",
            "/reporting", "/result-entry", "/runsheets", "/sample", "/shift-report",
            "/stock",
            "/test-attachment", "/trending", "/validation", "/access",
            "/admin", "/vendor/", "/image/", "/css/", "/js/", "/img/", "/webjars/",
            "/error", "/favicon", "/logout", "/h2-console",
            "/wet-laboratory", "/lng-laboratory", "/gas-laboratory", "/oil-laboratory"};
    private static final String[] ANONYMOUS_ALLOWED = new String[]{"/", "/login", "/feedback"};
    /**
     * Dua halaman lama yang kebetulan juga berawalan "/admin" tapi MILIK APLIKASI
     * INI, bukan platform: CmsController ("/admin/cms", master data area/plant)
     * dan UserSettingsController ("/admin/user-settings", manajemen pengguna
     * versi lama). Keduanya sudah tidak bisa dibuka di produksi sejak
     * app.blims-only dinyalakan, dan tetap dibiarkan tertutup: manajemen
     * pengguna sekarang ada di "/admin/user" milik platform, dan master data
     * tidak boleh punya dua pintu masuk. Daftar ini diperiksa LEBIH DULU
     * daripada ALLOWED_PREFIXES supaya awalan "/admin" tidak ikut membukanya.
     *
     * Fase C: TIDAK diubah. CmsController/UserSettingsController tidak pernah
     * berawalan /blims (paket controller lama, bukan paket blims), jadi
     * getServletPath()-nya tetap "/admin/cms" / "/admin/user-settings" apa
     * adanya sebelum maupun sesudah context-path pindah.
     */
    private static final String[] BLOCKED_PREFIXES = new String[]{"/admin/cms", "/admin/user-settings"};

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        // Fase C: getServletPath() (path SETELAH context-path /blims dibuang), bukan
        // getRequestURI() (path LENGKAP). Sejak context-path universal mencakup
        // SELURUH aplikasi ini (termasuk paket controller lama yang sengaja ditutup
        // filter ini), getRequestURI() akan SELALU berawalan "" untuk request
        // apa pun yang sampai ke filter ini -- membuat seluruh pemeriksaan di bawah
        // jadi tidak berarti (semua request akan "lolos" lewat cocokan trivial itu,
        // termasuk yang harusnya diblokir). getServletPath() memulihkan makna
        // aslinya: path RELATIF terhadap aplikasi ini, sama seperti sebelum
        // context-path dipasang.
        String path = request.getServletPath();
        if (!this.isAllowed(path)) {
            // Fase C: context-path sekarang /blims, jadi getContextPath() saja sudah
            // persis "" -- dulu di sini ditulis eksplisit karena context-path
            // masih "" (root). sendRedirect() bukan konvensi "redirect:" Spring MVC,
            // path "/" tidak otomatis diprefiks context-path, harus manual di sini.
            response.sendRedirect(request.getContextPath());
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isAllowed(String path) {
        for (String p : BLOCKED_PREFIXES) {
            if (!path.startsWith(p)) continue;
            return false;
        }
        // Halaman landing module ini sendiri: BlimsLandingController memetakan
        // {"","/"} -- setelah context-path dibuang, getServletPath()
        // untuk keduanya jadi "" dan "/" (bukan diawali segmen apa pun di
        // ALLOWED_PREFIXES, jadi perlu dicek eksplisit di sini).
        if (path.isEmpty() || path.equals("/")) {
            return true;
        }
        for (String p : ALLOWED_PREFIXES) {
            if (!path.startsWith(p)) continue;
            return true;
        }
        if (!this.isAuthenticated()) {
            for (String p : ANONYMOUS_ALLOWED) {
                if (!path.equals(p)) continue;
                return true;
            }
        }
        return false;
    }

    private boolean isAuthenticated() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        return a != null && a.isAuthenticated() && !(a instanceof AnonymousAuthenticationToken);
    }
}

