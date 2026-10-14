package com.badak.laboratory.blims;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Impor daftar Master Parameter dari berkas TSV (13 Okt 2026).
 *
 * <p>Lab mengirim "Master Parameter.xlsx". Isinya dibersihkan dulu di luar
 * aplikasi (kode sample point dibuat, salah ketik dibetulkan, duplikat
 * digabung) menjadi TSV dengan kolom:
 * sampleType, area, plant, train, unit, code, namaTitik, subUnit, param,
 * satuan, min, max, tat. Setiap baris lalu didaftarkan lewat
 * {@link BlimsParamAdminController#daftarkan} -- logika yang SAMA dengan tombol
 * New Register, jadi hasilnya tidak bisa berbeda dari isian manual.
 *
 * <p>Menyala hanya bila {@code blims.param-import.file} diisi; berjalan sekali
 * saat boot lalu menulis {@code <berkas>.selesai} supaya restart berikutnya tidak
 * mengulang. Aman diulang (upsert per CODE + parameter).
 *
 * <p>Kolom TSV {@code param} berisi NAMA parameter. Kodenya dicari di master
 * TEST menurut nama + satuan: satuan disimpan per parameter, jadi "Iron mg/l"
 * dan "Iron μg/l" harus jadi dua parameter. "Komposisi" dipetakan ke seluruh
 * sub-parameter induk komposisi gas (GC) bila induk itu ada.
 *
 * <p>TIDAK aktif di profil test: tes build (@SpringBootTest) ikut membaca
 * config/application.properties server, dan pada 13-10 importer sempat jalan
 * di H2 tes lalu menulis .selesai yang menahan impor sungguhan.
 */
@Component
@Profile("!test")
public class BlimsParamImporter implements ApplicationRunner {

    private final BlimsService svc;
    private final BlimsParamAdminController admin;

    @Value("${blims.param-import.file:}")
    private String berkas;

    public BlimsParamImporter(BlimsService svc, BlimsParamAdminController admin) {
        this.svc = svc;
        this.admin = admin;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (berkas == null || berkas.trim().isEmpty()) return;
        Path p = Paths.get(berkas.trim());
        Path tanda = Paths.get(berkas.trim() + ".selesai");
        if (!Files.exists(p)) {
            System.out.println("[param-import] berkas tidak ada: " + p);
            return;
        }
        if (Files.exists(tanda)) {
            System.out.println("[param-import] sudah pernah dijalankan (" + tanda + ") - dilewati");
            return;
        }
        try {
            List<String> log = impor(Files.readAllLines(p, StandardCharsets.UTF_8));
            Files.write(tanda, log, StandardCharsets.UTF_8);
            for (String s : log) System.out.println("[param-import] " + s);
        } catch (IOException | RuntimeException e) {
            System.out.println("[param-import] GAGAL: " + e);
        }
    }

    /** Mengimpor baris TSV (baris pertama = judul). Mengembalikan catatan hasil. */
    List<String> impor(List<String> baris) {
        List<String> log = new ArrayList<>();
        Map<String, Integer> kolom = new LinkedHashMap<>();
        String[] judul = baris.get(0).replace("﻿", "").split("\t", -1);
        for (int i = 0; i < judul.length; i++) kolom.put(judul[i].trim(), i);

        List<BlimsMasterItem> tests = new ArrayList<>(this.svc.masters("TEST"));
        Set<String> kodeTerpakai = new HashSet<>();
        for (BlimsMasterItem t : tests) kodeTerpakai.add(nz(t.getCode()).toUpperCase(Locale.ROOT));
        List<String> anakKomposisi = anakKomposisi(tests);

        int ok = 0, gagal = 0, paramBaru = 0;
        Set<String> titik = new HashSet<>();
        for (int n = 1; n < baris.size(); n++) {
            if (baris.get(n).trim().isEmpty()) continue;
            String[] v = baris.get(n).split("\t", -1);
            String nama = ambil(v, kolom, "param");
            String satuan = ambil(v, kolom, "satuan");
            List<String[]> target = new ArrayList<>();   // {kode, nama, satuan}
            if ("komposisi".equalsIgnoreCase(nama) && !anakKomposisi.isEmpty()) {
                for (String k : anakKomposisi) target.add(new String[]{k, "", ""});
            } else {
                BlimsMasterItem ada = cariNamaSatuan(tests, nama, satuan);
                if (ada != null) {
                    target.add(new String[]{nz(ada.getCode()), "", satuan});
                } else {
                    String kode = kodeBaru(nama, satuan, kodeTerpakai);
                    BlimsMasterItem calon = new BlimsMasterItem();
                    calon.setModule("TEST");
                    calon.setCode(kode);
                    calon.setName(nama);
                    calon.setC4(satuan.isEmpty() ? null : satuan);
                    tests.add(calon);   // baris berikutnya dengan nama+satuan sama memakai kode ini
                    target.add(new String[]{kode, nama, satuan});
                    paramBaru++;
                }
            }
            for (String[] t : target) {
                String[] pesan = new String[1];
                String err = this.admin.daftarkan(ambil(v, kolom, "sampleType"), ambil(v, kolom, "area"),
                        ambil(v, kolom, "plant"), ambil(v, kolom, "train"), ambil(v, kolom, "unit"),
                        ambil(v, kolom, "code"), ambil(v, kolom, "namaTitik"), ambil(v, kolom, "subUnit"),
                        t[0], t[1], t[2], ambil(v, kolom, "min"), ambil(v, kolom, "max"),
                        ambil(v, kolom, "tat"), "baru", pesan);
                if (err == null) {
                    ok++;
                    titik.add(ambil(v, kolom, "code").toUpperCase(Locale.ROOT));
                } else {
                    gagal++;
                    log.add("baris " + (n + 1) + " " + ambil(v, kolom, "code") + " / " + nama + ": " + err);
                }
            }
        }
        log.add(0, "SELESAI: " + titik.size() + " sample point, " + ok + " parameter terdaftar, "
                + paramBaru + " kode parameter baru, " + gagal + " gagal"
                + (anakKomposisi.isEmpty() ? " (induk komposisi GC tidak ditemukan)" : ", Komposisi = "
                + anakKomposisi.size() + " sub-parameter GC"));
        return log;
    }

    /** Kode sub-parameter induk komposisi gas (GC), urut menurut urutan/kode. */
    static List<String> anakKomposisi(List<BlimsMasterItem> tests) {
        List<String> out = new ArrayList<>();
        for (BlimsMasterItem induk : tests) {
            if (induk.getId() == null || !nz(induk.getName()).toLowerCase(Locale.ROOT).contains("komposisi")) continue;
            for (BlimsMasterItem t : tests) {
                if (induk.getId().equals(t.getParentId()) && !"Inactive".equalsIgnoreCase(nz(t.getStatus()))) {
                    out.add(nz(t.getCode()));
                }
            }
            if (!out.isEmpty()) return out;
        }
        return out;
    }

    /** Parameter dengan nama sama dan satuan sama (atau salah satunya kosong). */
    static BlimsMasterItem cariNamaSatuan(List<BlimsMasterItem> tests, String nama, String satuan) {
        BlimsMasterItem cadangan = null;
        for (BlimsMasterItem t : tests) {
            if ("Inactive".equalsIgnoreCase(nz(t.getStatus()))) continue;
            if (!nz(t.getName()).equalsIgnoreCase(nz(nama))) continue;
            String s = rapat(t.getC4());
            if (s.equals(rapat(satuan))) return t;
            if (s.isEmpty() || rapat(satuan).isEmpty()) cadangan = cadangan == null ? t : cadangan;
        }
        return cadangan;
    }

    /** Kode baru dari nama (+ satuan bila nama sudah terpakai), unik. */
    static String kodeBaru(String nama, String satuan, Set<String> terpakai) {
        String dasar = slug(nama);
        if (dasar.isEmpty()) dasar = "PARAM";
        String kode = dasar;
        if (terpakai.contains(kode) && !slug(satuan).isEmpty()) kode = dasar + "-" + slug(satuan);
        String k = kode;
        int i = 2;
        while (terpakai.contains(k)) k = kode + "-" + (i++);
        terpakai.add(k);
        return k;
    }

    static String slug(String s) {
        String x = nz(s).toUpperCase(Locale.ROOT).replace("Μ", "U").replace("µ", "U").replace("%", "PCT")
                .replaceAll("[^A-Z0-9]+", "-").replaceAll("^-+|-+$", "");
        return x.length() > 30 ? x.substring(0, 30) : x;
    }

    private static String rapat(String s) {
        return nz(s).toLowerCase(Locale.ROOT).replace(" ", "");
    }

    private static String ambil(String[] v, Map<String, Integer> kolom, String nama) {
        Integer i = kolom.get(nama);
        return i == null || i >= v.length ? "" : v[i].trim();
    }

    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }
}
