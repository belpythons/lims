package com.badak.laboratory.blims;

import java.io.IOException;
import java.net.URLEncoder;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Mengosongkan sementara modul Environment Control (/env) dan Library (/library) (permintaan CAA, 8 Okt 2026):
 * kartunya di pemilihan modul tetap bisa diklik, tetapi isinya berupa halaman "belum tersedia".
 *
 * <p>Kode dan DATA kedua modul tidak diubah atau dihapus -- hanya aksesnya yang dialihkan. Untuk
 * menyalakan kembali cukup setel {@code blims.modul.env.aktif=true} / {@code blims.modul.library.aktif=true}
 * di konfigurasi server, tanpa membangun ulang.
 *
 * <p>Berjalan SESUDAH rantai Spring Security (urutan bawaan paling akhir), jadi yang diperiksa hanya
 * pengguna yang sudah login; yang belum login tetap dilempar ke halaman login oleh Security.
 */
@Component
public class BlimsModulKosongFilter extends OncePerRequestFilter {

    public static final String HALAMAN = "/modules/belum-tersedia";

    @Value("${blims.modul.env.aktif:false}")
    private boolean envAktif;

    @Value("${blims.modul.library.aktif:false}")
    private boolean libraryAktif;

    /** nama modul yang sedang dikosongkan untuk path ini, atau null bila boleh lewat */
    String modulKosong(String path) {
        if (cocok(path, "/env")) return this.envAktif ? null : "Environment Control";
        if (cocok(path, "/library")) return this.libraryAktif ? null : "Library";
        return null;
    }

    private static boolean cocok(String path, String awalan) {
        return path != null && (path.equals(awalan) || path.startsWith(awalan + "/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String nama = modulKosong(request.getServletPath());
        if (nama != null) {
            response.sendRedirect(request.getContextPath() + HALAMAN + "?nama=" + URLEncoder.encode(nama, "UTF-8"));
            return;
        }
        chain.doFilter(request, response);
    }
}
