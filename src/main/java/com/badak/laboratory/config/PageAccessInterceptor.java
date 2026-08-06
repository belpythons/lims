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
 * Pencocokan sadar-ruas: "/media-file/9" TIDAK dianggap milik halaman
 * "/media", karena "media-file" ruas yang berbeda.
 *
 * Contoh di atas pakai URL seperti yang terlihat di browser (termasuk "").
 * Yang sungguh dicocokkan preHandle()/findPage() adalah getServletPath(), yaitu
 * URL itu TANPA "" (context-path yang menyediakannya sejak Fase C) --
 * page_url yang tersimpan di app_page (lewat registeredPageUrls()) juga sudah
 * dalam bentuk tanpa "" itu, jadi keduanya tetap sama persis bentuknya.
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
        // Fase C: getServletPath() (path SETELAH context-path /blims dibuang), sama
        // seperti page_url yang sekarang disimpan bridge.registeredPageUrls() --
        // dulu keduanya sama-sama berawalan literal "" (context-path masih
        // ""), sekarang keduanya sama-sama TANPA "" (context-path yang
        // menyediakannya). getRequestURI() (path lengkap) akan SELALU berawalan
        // "" untuk request apa pun yang sampai ke sini, tidak lagi berguna
        // untuk memfilter mana yang termasuk halaman module.
        //
        // Pemeriksaan "apakah di bawah /blims" yang dulu ada di sini (return true
        // kalau tidak) juga dihapus, bukan diganti: WebMvcConfig sekarang memasang
        // interceptor ini di "/**" (dulu "/**", tidak berarti lagi dengan
        // alasan yang sama seperti di atas), jadi request ke /admin, /css, /login,
        // dst juga lewat sini -- tapi findPage() di bawah akan mengembalikan null
        // untuk semuanya (tidak pernah ada di registeredPageUrls(), lihat
        // PlatformRbacBridge) sehingga tetap dilewatkan lewat cabang "pageUrl ==
        // null" persis seperti sebelumnya, tanpa perlu filter awalan terpisah.
        String uri = request.getServletPath();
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
     * Menaiki satu ruas sekaligus supaya "/media-file" tidak pernah dikira
     * bagian dari "/media".
     */
    static String findPage(Set<String> registeredPages, String uri) {
        if (uri == null || registeredPages.isEmpty()) {
            return null;
        }
        String kandidat = uri;
        while (kandidat.length() > 1 && kandidat.endsWith("/")) {
            kandidat = kandidat.substring(0, kandidat.length() - 1);
        }
        // Fase C: dulu batasnya ROOT.length() ("".length()=6) -- sejak halaman
        // module tidak lagi berawalan "" (context-path yang menyediakannya),
        // itu diam-diam membuat SETIAP halaman terdaftar yang lebih pendek dari 6
        // karakter (mis. "/qms", "/mps", "/env", semuanya 4 karakter) TIDAK PERNAH
        // bisa ketemu sama sekali -- while-nya tidak pernah masuk badannya. Batas 1
        // di sini cuma jaga-jaga longitudinal (berhenti sebelum string kosong);
        // "potong <= 0" di bawah sudah menghentikan pendakian secara alami begitu
        // tidak ada lagi "/" untuk dipotong.
        while (kandidat.length() >= 1) {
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
