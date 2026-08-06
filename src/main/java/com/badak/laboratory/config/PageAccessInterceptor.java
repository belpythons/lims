package com.badak.laboratory.config;

import java.util.Collections;
import java.util.Set;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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
 * dipasang di satu tempat, sehingga tidak ada URL yang terlewat dan bisa
 * dimatikan lagi tanpa menyentuh controller mana pun.
 *
 * PENCOCOKAN: RUAS TERPANJANG, bukan sama persis
 *
 * URL dicocokkan dengan menaiki ruas-nya sampai ketemu halaman terdaftar:
 *
 *     /blims/qms/docs/12/revision  ->  /blims/qms/docs/12  ->  /blims/qms/docs
 *                                                              ^ terdaftar
 *
 * Ini menutup tiga lubang yang tidak tertutup kalau hanya URL persis:
 *   - halaman berparameter, mis. /blims/qms/docs/{id}
 *   - endpoint data (/api, /export, /download) yang sengaja tidak didaftarkan
 *     sebagai halaman, tetapi isinya milik halaman induknya
 *   - permintaan tulis (POST/PUT/DELETE/PATCH) ke halaman yang sama
 *
 * Pencocokan sadar-ruas: "/blims/media-file/9" TIDAK dianggap milik halaman
 * "/blims/media", karena "media-file" ruas yang berbeda.
 *
 * Untuk permintaan tulis, yang diperiksa baru hak akses HALAMAN-nya. Pemisahan
 * per aksi (CREATE / UPDATE / DELETE / SUBMIT lewat requireAction) menunggu
 * keputusan client soal siapa boleh melakukan apa di dalam satu halaman.
 *
 * ATURAN LAIN — supaya tidak mungkin mengunci orang tanpa sengaja:
 *
 * 1. URL yang tidak berada di bawah halaman terdaftar mana pun dilewatkan.
 * 2. Pengguna anonim dilewatkan; yang mengurus login tetap Spring Security.
 * 3. Pengguna yang belum punya baris app_user disinkronkan dulu (orang dept lain
 *    yang baru pertama login lewat LDAP baru dibuatkan barisnya saat itu juga).
 *    Kalau tetap tidak ada, permintaannya DILEWATKAN, bukan ditolak.
 * 4. Baru setelah itu app_role_page yang menentukan.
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

    /** Akar yang tidak pernah dinaiki lebih jauh saat mencari halaman induk. */
    private static final String ROOT = "/blims";

    private final PageAccessGuard guard;
    private final PlatformRbacBridge bridge;
    private final boolean enforce;

    private volatile Set<String> registeredPages = Collections.emptySet();
    private volatile long loadedAt = 0L;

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
        if (!enforce) {
            return true;
        }
        String uri = request.getRequestURI();
        if (uri == null || !uri.startsWith(ROOT)) {
            return true;
        }
        String pageUrl = findPage(loadRegisteredPages(), uri);
        if (pageUrl == null) {
            return true;
        }
        String username = currentUsername();
        if (username == null) {
            return true;
        }
        if (!bridge.ensureUser(username)) {
            log.warn("[PageAccessInterceptor] {} tidak punya baris app_user — {} dilewatkan",
                    username, uri);
            return true;
        }
        // Melempar AccessDeniedException kalau tidak ada satu pun aksi yang dihibahkan.
        // Spring Security yang mengubahnya jadi 403 lewat ExceptionTranslationFilter,
        // dan halamannya dirender templates/error/403.html.
        guard.require(pageUrl);
        return true;
    }

    /**
     * Halaman terdaftar terdekat yang menaungi URL ini, atau null kalau tidak ada.
     * Menaiki satu ruas sekaligus supaya "/blims/media-file" tidak pernah dikira
     * bagian dari "/blims/media".
     */
    static String findPage(Set<String> registeredPages, String uri) {
        if (uri == null || registeredPages.isEmpty()) {
            return null;
        }
        String kandidat = uri;
        while (kandidat.length() > 1 && kandidat.endsWith("/")) {
            kandidat = kandidat.substring(0, kandidat.length() - 1);
        }
        while (kandidat.length() >= ROOT.length()) {
            if (registeredPages.contains(kandidat)) {
                return kandidat;
            }
            int potong = kandidat.lastIndexOf('/');
            if (potong <= 0) {
                return null;
            }
            kandidat = kandidat.substring(0, potong);
        }
        return null;
    }

    private Set<String> loadRegisteredPages() {
        long sekarang = System.currentTimeMillis();
        if (sekarang - loadedAt > CACHE_MS) {
            try {
                registeredPages = bridge.registeredPageUrls();
            } catch (Exception e) {
                // Gagal membaca daftar = jangan menolak siapa pun.
                log.warn("[PageAccessInterceptor] gagal membaca app_page: {}", e.getMessage());
                registeredPages = Collections.emptySet();
            }
            loadedAt = sekarang;
        }
        return registeredPages;
    }

    private static String currentUsername() {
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
    public void clearCache() {
        loadedAt = 0L;
    }
}
