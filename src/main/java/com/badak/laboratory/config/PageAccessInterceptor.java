package com.badak.laboratory.config;

import java.util.Collections;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.badaklng.platform.security.PageAccessGuard;

/**
 * Tahap 2c — penegakan hak akses halaman module dari database (app_role_page).
 *
 * KENAPA SATU INTERCEPTOR, BUKAN pageAccessGuard.require() DI TIAP CONTROLLER
 *
 * Aplikasi ini punya 514 pemetaan di 64 controller. Menempelkan satu baris
 * penjaga di setiap handler berarti diff raksasa pada aplikasi yang sedang
 * dipakai client, dan setiap baris yang lupa dipasang jadi lubang yang senyap.
 * Interceptor ini memakai PageAccessGuard yang sama dan tabel yang sama, hanya
 * dipasang di satu tempat, sehingga tidak ada halaman yang terlewat dan bisa
 * dimatikan lagi tanpa menyentuh controller mana pun.
 *
 * ATURAN — dibuat supaya tidak mungkin mengunci orang tanpa sengaja:
 *
 * 1. Hanya GET. Aksi tulis (POST) belum dijaga di sini; itu langkah berikutnya
 *    memakai requireAction(..., "CREATE"/"UPDATE"/"DELETE").
 * 2. Hanya URL yang PERSIS terdaftar di app_page. URL yang tidak terdaftar --
 *    termasuk seluruh halaman berparameter seperti /blims/qms/docs/{id} --
 *    dilewatkan apa adanya.
 * 3. Pengguna anonim dilewatkan; yang mengurus login tetap Spring Security.
 * 4. Pengguna yang belum punya baris app_user disinkronkan dulu (orang dept lain
 *    yang baru pertama login lewat LDAP baru dibuatkan barisnya saat itu juga).
 *    Kalau tetap tidak ada, permintaannya DILEWATKAN, bukan ditolak.
 * 5. Baru setelah itu app_role_page yang menentukan.
 *
 * Bisa dimatikan total tanpa build ulang lewat labcore/application.properties:
 *
 *     app.page-access.enforce=false
 *
 * Daftar halaman di-cache 60 detik supaya tidak ada query tambahan per
 * permintaan; perubahan dari /admin/page berlaku paling lambat satu menit.
 */
@Component
public class PageAccessInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(PageAccessInterceptor.class);

    private static final long CACHE_MS = 60_000L;

    private final PageAccessGuard guard;
    private final PlatformRbacBridge bridge;
    private final boolean enforce;

    private volatile Set<String> halaman = Collections.emptySet();
    private volatile long dimuat = 0L;

    public PageAccessInterceptor(PageAccessGuard guard, PlatformRbacBridge bridge,
            @Value("${app.page-access.enforce:true}") boolean enforce) {
        this.guard = guard;
        this.bridge = bridge;
        this.enforce = enforce;
        log.info("[PageAccessInterceptor] penegakan hak akses halaman: {}",
                enforce ? "AKTIF" : "MATI (app.page-access.enforce=false)");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!enforce || !"GET".equals(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        if (uri == null || !uri.startsWith("/blims")) {
            return true;
        }
        if (!daftarHalaman().contains(uri)) {
            return true;
        }
        String username = usernameSekarang();
        if (username == null) {
            return true;
        }
        if (!bridge.ensureUser(username)) {
            log.warn("[PageAccessInterceptor] {} tidak punya baris app_user — {} dilewatkan",
                    username, uri);
            return true;
        }
        // Melempar AccessDeniedException kalau tidak ada satu pun aksi yang dihibahkan.
        // Spring Security yang mengubahnya jadi 403 lewat ExceptionTranslationFilter.
        guard.require(uri);
        return true;
    }

    private Set<String> daftarHalaman() {
        long sekarang = System.currentTimeMillis();
        if (sekarang - dimuat > CACHE_MS) {
            try {
                halaman = bridge.registeredPageUrls();
            } catch (Exception e) {
                // Gagal membaca daftar = jangan menolak siapa pun.
                log.warn("[PageAccessInterceptor] gagal membaca app_page: {}", e.getMessage());
                halaman = Collections.emptySet();
            }
            dimuat = sekarang;
        }
        return halaman;
    }

    private static String usernameSekarang() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return auth.getName();
    }

    /** Dipakai uji: memastikan sakelarnya benar-benar terbaca dari konfigurasi. */
    public boolean isEnforcing() {
        return enforce;
    }

    /** Dipakai setelah admin mengubah halaman/hibah dan ingin langsung berlaku. */
    public void kosongkanCache() {
        dimuat = 0L;
    }
}
