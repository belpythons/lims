package com.badak.laboratory.blims;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Pengalihan alamat LAMA module Laboratory Data ke alamat barunya.
 *
 * <p>Sampai 3 Agustus 2026 Laboratory Data menempati akar {@code /blims/...}
 * (mis. {@code /blims/register}); sekarang ada di {@code /blims/laboratory/...}.
 * Tanpa kelas ini, setiap bookmark, tautan yang sudah tersebar, atau tab yang
 * masih terbuka milik staf lab akan langsung mati dengan 404 — di aplikasi yang
 * dipakai bergilir tiap shift, itu mengganggu pekerjaan yang sedang berjalan.
 *
 * <p>Hanya GET yang dialihkan (yang dipakai bookmark/tautan). POST dari halaman
 * lama yang masih terbuka sengaja TIDAK dialihkan: mengalihkan POST akan
 * kehilangan body-nya dan berpotensi menyimpan data setengah jadi tanpa disadari
 * — lebih baik gagal terang-terangan lalu pengguna memuat ulang halamannya.
 *
 * <p><b>Ini kelas sementara.</b> Kalau suatu saat dipastikan tidak ada lagi
 * tautan lama yang beredar, seluruh berkas ini boleh dihapus tanpa menyentuh
 * apa pun yang lain.
 */
@Controller
public class BlimsLegacyRedirectController {

    /**
     * Semua segmen tingkat-1 yang DULU milik Laboratory Data. Sengaja didaftar
     * satu per satu, bukan pola sapu-jagat {@code /blims/**}: pola itu akan ikut
     * menangkap module lain ({@code /blims/qms}, {@code /blims/mps}, …) dan
     * halaman akar bersama ({@code /blims/account}, {@code /blims/modules-select}).
     *
     * <p>Perhatikan {@code "/blims/modules"} TIDAK menangkap
     * {@code "/blims/modules-select"} karena pola Spring mencocokkan per segmen
     * path, bukan per awalan teks.
     */
    @GetMapping(value = {
        "/blims/register",        "/blims/register/**",
        "/blims/reception",       "/blims/reception/**",
        "/blims/preparation",     "/blims/preparation/**",
        "/blims/runsheets",       "/blims/runsheets/**",
        "/blims/result-entry",    "/blims/result-entry/**",
        "/blims/validation",      "/blims/validation/**",
        "/blims/approval",        "/blims/approval/**",
        "/blims/report",          "/blims/report/**",
        "/blims/reporting",       "/blims/reporting/**",
        "/blims/lab-management",  "/blims/lab-management/**",
        "/blims/trending",        "/blims/trending/**",
        "/blims/my-dashboard",    "/blims/my-dashboard/**",
        "/blims/modules",         "/blims/modules/**",
        "/blims/contact-person",  "/blims/contact-person/**",
        "/blims/lab-layout",      "/blims/lab-layout/**",
        "/blims/maintenance",     "/blims/maintenance/**",
        "/blims/configuration",   "/blims/configuration/**",
        "/blims/notifications",   "/blims/notifications/**",
        "/blims/shift-report",    "/blims/shift-report/**",
        "/blims/api",             "/blims/api/**",
        "/blims/allocation/**",
        "/blims/sample/**",
        "/blims/master/**",
        "/blims/attachment/**",
        "/blims/test-attachment/**",
        "/blims/access",          "/blims/access/**"
    })
    public String alamatLama(HttpServletRequest req) {
        String path = req.getRequestURI();
        String ctx = req.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }
        // "/blims/register" -> "/register"
        String sisa = path.substring("/blims".length());

        // Data Karyawan (HR) tidak ikut ke Laboratory Data — pindahnya ke Media Center.
        String tujuan = sisa.equals("/access/hr") || sisa.startsWith("/access/hr/")
                ? "/blims/media/hr"
                : "/blims/laboratory" + sisa;

        String q = req.getQueryString();
        return "redirect:" + tujuan + (q != null && !q.isEmpty() ? "?" + q : "");
    }
}
