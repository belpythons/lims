package com.badak.laboratory.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * Uji pencocokan URL ke halaman terdaftar. Murni fungsi, tanpa Spring, jadi
 * cepat dan bisa dijalankan setiap build.
 *
 * Yang dijaga di sini bukan gaya penulisan, tapi tiga kesalahan yang akibatnya
 * langsung terasa pengguna: URL berparameter jadi tak terjaga, endpoint data
 * bocor ke role yang tidak berhak, dan halaman yang namanya berawalan sama
 * ikut terseret padahal ruasnya berbeda.
 */
class PageAccessInterceptorTest {

    private static final Set<String> HALAMAN = new LinkedHashSet<String>(Arrays.asList(
            "/blims/laboratory",
            "/blims/laboratory/register",
            "/blims/laboratory/access/parameter",
            "/blims/qms",
            "/blims/qms/docs",
            "/blims/library",
            "/blims/media"));

    @Test
    void urlPersisKetemuHalamannya() {
        assertEquals("/blims/qms", PageAccessInterceptor.findPage(HALAMAN, "/blims/qms"));
        assertEquals("/blims/library", PageAccessInterceptor.findPage(HALAMAN, "/blims/library"));
    }

    @Test
    void urlBerparameterMengikutiHalamanInduknya() {
        // /blims/qms/docs/{id}/revision -- halaman berparameter tidak pernah
        // didaftarkan sendiri, jadi harus mewarisi hak akses induknya.
        assertEquals("/blims/qms/docs",
                PageAccessInterceptor.findPage(HALAMAN, "/blims/qms/docs/12/revision"));
    }

    @Test
    void endpointDataMengikutiHalamanInduknya() {
        // Kalau ini lolos tanpa penjagaan, role yang tidak boleh membuka QMS
        // tetap bisa menarik datanya lewat /api.
        assertEquals("/blims/qms", PageAccessInterceptor.findPage(HALAMAN, "/blims/qms/api/kpi"));
        assertEquals("/blims/laboratory/register",
                PageAccessInterceptor.findPage(HALAMAN, "/blims/laboratory/register/save"));
    }

    @Test
    void ruasBerbedaTidakIkutTerseret() {
        // "/blims/media-file" BUKAN bagian dari halaman "/blims/media".
        assertNull(PageAccessInterceptor.findPage(HALAMAN, "/blims/media-file/9"));
        assertNull(PageAccessInterceptor.findPage(HALAMAN, "/blims/media-slot/3"));
    }

    @Test
    void halamanYangLebihDalamMenangAtasInduknya() {
        assertEquals("/blims/laboratory/access/parameter",
                PageAccessInterceptor.findPage(HALAMAN, "/blims/laboratory/access/parameter/save"));
        assertEquals("/blims/laboratory",
                PageAccessInterceptor.findPage(HALAMAN, "/blims/laboratory/access"));
    }

    @Test
    void urlDiLuarHalamanTerdaftarDilewatkan() {
        assertNull(PageAccessInterceptor.findPage(HALAMAN, "/blims"));
        assertNull(PageAccessInterceptor.findPage(HALAMAN, "/blims/modules-select"));
        assertNull(PageAccessInterceptor.findPage(HALAMAN, "/blims/account"));
        assertNull(PageAccessInterceptor.findPage(Collections.<String>emptySet(), "/blims/qms"));
    }

    @Test
    void garisMiringDiUjungTidakMengacaukan() {
        assertEquals("/blims/library", PageAccessInterceptor.findPage(HALAMAN, "/blims/library/"));
    }

    @Test
    void halamanPendekTetapKetemu() {
        // Fase C: page_url tidak lagi berawalan "/blims" (context-path yang
        // menyediakannya) -- sebelum diperbaiki, batas pendakian di findPage()
        // masih memakai "/blims".length()=6, jadi halaman terdaftar yang lebih
        // pendek dari itu (mis. "/qms" = 4 karakter) TIDAK PERNAH ketemu sama
        // sekali, walau persis sama dengan yang terdaftar.
        Set<String> pendek = new LinkedHashSet<String>(Arrays.asList("/qms", "/mps", "/env"));
        assertEquals("/qms", PageAccessInterceptor.findPage(pendek, "/qms"));
        assertEquals("/qms", PageAccessInterceptor.findPage(pendek, "/qms/audit/5"));
        assertEquals("/mps", PageAccessInterceptor.findPage(pendek, "/mps/manpower"));
    }
}
