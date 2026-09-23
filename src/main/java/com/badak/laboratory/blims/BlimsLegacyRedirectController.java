package com.badak.laboratory.blims;

import javax.servlet.http.HttpServletRequest;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Pengalihan alamat LAMA module Laboratory Data ke alamat barunya.
 *
 * <p>Sampai 3 Agustus 2026 Laboratory Data menempati akar {@code /blims/...}
 * (mis. {@code /blims/register}); sekarang ada di {@code /blims/laboratory/...}.
 * Tanpa kelas ini, setiap bookmark, tautan yang sudah tersebar, atau tab yang
 * masih terbuka milik staf lab akan langsung mati dengan 404 - di aplikasi yang
 * dipakai bergilir tiap shift, itu mengganggu pekerjaan yang sedang berjalan.
 *
 * <p>Hanya GET yang dialihkan (yang dipakai bookmark/tautan). POST dari halaman
 * lama yang masih terbuka sengaja TIDAK dialihkan: mengalihkan POST akan
 * kehilangan body-nya dan berpotensi menyimpan data setengah jadi tanpa disadari
 * - lebih baik gagal terang-terangan lalu pengguna memuat ulang halamannya.
 *
 * <p><b>Ini kelas sementara.</b> Kalau suatu saat dipastikan tidak ada lagi
 * tautan lama yang beredar, seluruh berkas ini boleh dihapus tanpa menyentuh
 * apa pun yang lain.
 */
@Controller
public class BlimsLegacyRedirectController {

    /**
     * Semua segmen tingkat-1 yang DULU milik Laboratory Data. Sengaja didaftar
     * satu per satu, bukan pola sapu-jagat {@code /**}: pola itu akan ikut
     * menangkap module lain ({@code /qms}, {@code /mps}, …) dan halaman akar
     * bersama ({@code /account}, {@code /modules-select}) - pola di sini
     * context-path-relatif (context-path {@code /blims} menyediakan awalannya).
     *
     * <p>Perhatikan {@code "/modules"} TIDAK menangkap {@code "/modules-select"}
     * karena pola Spring mencocokkan per segmen path, bukan per awalan teks.
     */
    @GetMapping(value = {
        "/register",        "/register/**",
        "/reception",       "/reception/**",
        "/preparation",     "/preparation/**",
        "/runsheets",       "/runsheets/**",
        "/result-entry",    "/result-entry/**",
        "/validation",      "/validation/**",
        "/approval",        "/approval/**",
        "/report",          "/report/**",
        "/reporting",       "/reporting/**",
        "/lab-management",  "/lab-management/**",
        "/trending",        "/trending/**",
        "/my-dashboard",    "/my-dashboard/**",
        "/modules",         "/modules/**",
        "/contact-person",  "/contact-person/**",
        "/lab-layout",      "/lab-layout/**",
        "/maintenance",     "/maintenance/**",
        "/configuration",   "/configuration/**",
        "/notifications",   "/notifications/**",
        "/shift-report",    "/shift-report/**",
        "/api",             "/api/**",
        "/allocation/**",
        "/sample/**",
        "/master/**",
        "/attachment/**",
        "/test-attachment/**",
        "/access",          "/access/**"
    })
    public String alamatLama(HttpServletRequest req) {
        String path = req.getRequestURI();
        String ctx = req.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }
        // Fase C: context-path (/blims) sudah dibuang lewat ctx-strip di atas, jadi
        // path di sini SUDAH "/register" dkk -- tidak ada lagi "" tersisa untuk
        // dibuang kedua kalinya (dulu perlu, waktu context-path masih "" dan ""
        // masih bagian dari pola @GetMapping itu sendiri, bukan dari context-path).
        String sisa = path;

        // Data Karyawan (HR) DICABUT 26 Agu 2026. Tautan lamanya diantar ke Media
        // Center, bukan dibiarkan jadi 404 putih yang tidak menjelaskan apa pun.
        // "redirect:" Spring MVC otomatis menambahkan context-path (/blims), jadi
        String tujuan;
        if (sisa.equals("/access/hr") || sisa.startsWith("/access/hr/")) {
            tujuan = "/media";
        } else if (sisa.equals("/access") || sisa.equals("/access/")) {
            tujuan = "/laboratory/access/change-system";
        } else {
            tujuan = "/laboratory" + sisa;
        }

        String q = req.getQueryString();
        return "redirect:" + tujuan + (q != null && !q.isEmpty() ? "?" + q : "");
    }

    /**
     * Alamat LAMA modul Laboratory Inventory ({@code /inv/...}).
     *
     * <p>Sampai 23 September 2026 modul ini memakai akar {@code /inv} dengan
     * model data generik {@code blims_master_item}. Modul itu digantikan
     * salinan dari aplikasi referensi {@code 10.10.1.190:8094}, yang memakai
     * tabel relasional dan alamat {@code /inventory}, {@code /items},
     * {@code /stock}, dan {@code /chat}. Sumber lamanya diarsipkan ke
     * {@code legacy-archive/}.
     *
     * <p>Alamat detail bahan lama ({@code /inv/item/{id}}) diantar ke daftar
     * barang, BUKAN ke {@code /items/view/{id}}: id pada skema lama berasal
     * dari tabel generik dan tidak menunjuk barang yang sama di skema baru,
     * sehingga meneruskan id-nya justru akan membuka barang yang keliru.
     */
    @GetMapping(value = {"/inv", "/inv/", "/inv/**"})
    public String alamatInventoryLama(HttpServletRequest req) {
        String path = req.getRequestURI();
        String ctx = req.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }

        String tujuan;
        if (path.startsWith("/inv/stock-in")) {
            tujuan = "/stock/in";
        } else if (path.startsWith("/inv/stock-out")) {
            tujuan = "/stock/out";
        } else if (path.startsWith("/inv/trx")) {
            tujuan = "/stock/history";
        } else if (path.startsWith("/inv/low-stock")) {
            tujuan = "/items/low-stock";
        } else if (path.startsWith("/inv/partner")) {
            tujuan = "/items/suppliers";
        } else if (path.startsWith("/inv/rak")) {
            tujuan = "/items/racks";
        } else if (path.startsWith("/inv/chat")) {
            tujuan = "/chat";
        } else if (path.startsWith("/inv/item") || path.startsWith("/inv/stock")
                || path.startsWith("/inv/scan") || path.startsWith("/inv/batch")) {
            tujuan = "/items";
        } else {
            tujuan = "/inventory/dashboard";
        }

        // Kueri lama (mis. ?q=, ?kelas=) sengaja TIDAK diteruskan: parameternya
        // milik controller lama dan tidak dikenali layar baru.
        return "redirect:" + tujuan;
    }

    /**
     * {@code /media/hr} - halaman Data Karyawan (HR) yang DICABUT 26 Agu
     * 2026 bersama seluruh data Oracle HR.
     *
     * <p>Diantar ke Media Center, bukan dibiarkan jadi 404 putih: alamatnya
     * pernah ada di menu dan mungkin masih tersimpan di bookmark orang, dan
     * 404 tidak memberi tahu apa pun tentang apa yang terjadi.
     */
    @GetMapping(value = {"/media/hr", "/media/hr/**"})
    public String dataKaryawanDicabut(RedirectAttributes ra) {
        ra.addFlashAttribute("flashError",
                "Halaman Data Karyawan (HR) sudah dicabut dari B-LIMS beserta seluruh"
                + " data Oracle HR-nya.");
        return "redirect:/media";
    }
}
