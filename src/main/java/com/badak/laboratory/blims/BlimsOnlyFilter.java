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
    private static final String[] ALLOWED_PREFIXES = new String[]{"/blims", "/admin", "/vendor/", "/image/", "/css/", "/js/", "/img/", "/webjars/", "/error", "/favicon", "/logout", "/h2-console", "/wet-laboratory", "/lng-laboratory", "/gas-laboratory", "/oil-laboratory"};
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
     */
    private static final String[] BLOCKED_PREFIXES = new String[]{"/admin/cms", "/admin/user-settings"};

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!this.isAllowed(path)) {
            response.sendRedirect(request.getContextPath() + "/blims");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean isAllowed(String path) {
        for (String p : BLOCKED_PREFIXES) {
            if (!path.startsWith(p)) continue;
            return false;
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

