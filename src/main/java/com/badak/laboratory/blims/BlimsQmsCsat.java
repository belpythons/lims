package com.badak.laboratory.blims;

import java.security.Principal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;

/**
 * Mesin hitung Survei Kepuasan Pelanggan (Customer Satisfaction) - tanpa rute.
 *
 * <p>Dipakai tiga pihak: {@code BlimsQmsFeedbackController} (halaman Customer
 * Related), {@code BlimsQmsCsatController} (aksi impor/entri), dan tab
 * "Kepuasan Pelanggan" pada dashboard QMS lewat {@link #indeksTerkini}.
 *
 * <p><b>Skala Likert.</b> Dua keluarga label dipakai berdampingan pada kuesioner
 * client: parameter <i>Kesesuaian Layanan</i> dan <i>Keandalan Peralatan</i>
 * memakai "Sesuai", sisanya "Setuju". Keduanya dipetakan ke 1..5 yang sama.
 *
 * <p><b>Catatan penting soal legenda.</b> Laporan resmi 2025 halaman 2 mencetak
 * legenda TERBALIK ({@code 1: Sangat Setuju ... 5: Sangat Kurang Setuju})
 * padahal skor akhirnya 4,51 dan disebut <i>Excellent</i>. Legenda itu salah
 * tulis; pemetaan yang benar - dan yang mereproduksi angka resminya - adalah
 * <b>Sangat Setuju = 5</b>.
 *
 * <p><b>Skor publikasi vs skor terhitung.</b> Hitung ulang dari berkas jawaban
 * yang diserahkan client menghasilkan 4,5165 (laporan: 4,51) dengan selisih
 * seperseratusan pada tiap parameter - laporan tampaknya dibangun dari cuplikan
 * data yang sedikit berbeda. Karena itu angka resmi TIDAK ditanam di kode:
 * disimpan sebagai kolom terpisah ({@code QMS_SURVEY.num1}) dan ditampilkan
 * berdampingan dengan yang terhitung.
 */
@Component
public class BlimsQmsCsat {

    /** Skala Likert -> 1..5. Kunci sudah huruf kecil. Label tak dikenal -> 0. */
    static final Map<String, Integer> LIKERT = new LinkedHashMap<String, Integer>();
    static {
        LIKERT.put("sangat setuju", Integer.valueOf(5));
        LIKERT.put("setuju", Integer.valueOf(4));
        LIKERT.put("cukup setuju", Integer.valueOf(3));
        LIKERT.put("tidak setuju", Integer.valueOf(2));
        LIKERT.put("sangat tidak setuju", Integer.valueOf(1));
        LIKERT.put("sangat sesuai", Integer.valueOf(5));
        LIKERT.put("sesuai", Integer.valueOf(4));
        LIKERT.put("cukup sesuai", Integer.valueOf(3));
        LIKERT.put("tidak sesuai", Integer.valueOf(2));
        LIKERT.put("sangat tidak sesuai", Integer.valueOf(1));
    }

    /** Skor tertinggi pada skala ini. */
    static final double SKALA = 5.0d;

    private final BlimsService svc;

    public BlimsQmsCsat(BlimsService svc) {
        this.svc = svc;
    }

    /* ============================================================== hitung */

    /** Nilai satu jawaban; 0 bila kosong atau labelnya tidak dikenal. */
    static int nilai(String jawaban) {
        if (jawaban == null) {
            return 0;
        }
        Integer v = LIKERT.get(jawaban.trim().toLowerCase(Locale.ROOT));
        return v == null ? 0 : v.intValue();
    }

    /** Kategori mutu sesuai GAMBAR 7.
     *  revisi29b-26sep: nama kategori di-Indonesia-kan (permintaan CAA).
     *  Dulu "Excellent/Good/Moderate/Poor"; template pembanding di
     *  qms-feedback.html & qms-cr-years.html ikut disesuaikan. */
    static String kategori(double skor) {
        if (skor >= 4.00d) {
            return "Sangat Baik";
        }
        if (skor >= 3.00d) {
            return "Baik";
        }
        if (skor >= 2.00d) {
            return "Cukup";
        }
        return "Kurang";
    }

    /** Helper hasil klasifikasi otomatis per responden. */
    public static class AutoKlasifikasi {
        public final String klasifikasi;
        public final String subKategori;

        public AutoKlasifikasi(String klasifikasi, String subKategori) {
            this.klasifikasi = klasifikasi;
            this.subKategori = subKategori;
        }
    }

    /**
     * Keputusan QA-06 (24 Sep 2026):
     * - rata-rata >= 3.0 dan tidak ada butir <= 2 -> Positif
     * - rata-rata < 3.0 atau ada butir <= 2 -> Korektif (sub-kategori = parameter terendah)
     */
    static AutoKlasifikasi klasifikasiResponden(int[] vek, List<BlimsMasterItem> params, List<BlimsMasterItem> questions) {
        if (vek == null || vek.length == 0) {
            return new AutoKlasifikasi("Positif", "");
        }
        int jml = 0;
        int n = 0;
        boolean hasCritical = false;
        for (int i = 0; i < vek.length; i++) {
            if (vek[i] > 0) {
                jml += vek[i];
                n++;
                if (vek[i] <= 2) {
                    hasCritical = true;
                }
            }
        }
        double mean = n == 0 ? 0.0d : (double) jml / n;
        if (mean >= 3.00d && !hasCritical) {
            return new AutoKlasifikasi("Positif", "");
        }

        // Cari parameter dengan rata-rata terendah untuk responden ini
        String lowestParam = "Lainnya";
        double minParamScore = 6.0d;
        if (params != null && questions != null) {
            Map<String, List<Integer>> paramQuestions = new LinkedHashMap<String, List<Integer>>();
            for (BlimsMasterItem q : questions) {
                String pCode = q.getC1() == null ? "" : q.getC1().trim();
                List<Integer> list = paramQuestions.get(pCode);
                if (list == null) {
                    list = new ArrayList<Integer>();
                    paramQuestions.put(pCode, list);
                }
                int ord = q.getOrderNo() == null ? 1 : q.getOrderNo().intValue();
                list.add(Integer.valueOf(ord - 1));
            }

            for (BlimsMasterItem pr : params) {
                String pCode = pr.getCode() == null ? "" : pr.getCode().trim();
                List<Integer> qIdxs = paramQuestions.get(pCode);
                if (qIdxs != null && !qIdxs.isEmpty()) {
                    double pScore = rerata(vek, qIdxs);
                    if (pScore > 0.0d && pScore < minParamScore) {
                        minParamScore = pScore;
                        String eng = pr.getC2() != null && !pr.getC2().trim().isEmpty() ? pr.getC2().trim()
                                : (pr.getC1() != null && !pr.getC1().trim().isEmpty() ? pr.getC1().trim() : pr.getName());
                        lowestParam = eng;
                    }
                }
            }
        }
        return new AutoKlasifikasi("Korektif", lowestParam);
    }

    /** Vektor jawaban "5544..." -> angka. Karakter selain 1-5 jadi 0. */
    static int[] vektor(String c7) {
        String s = c7 == null ? "" : c7.trim();
        int[] out = new int[s.length()];
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            out[i] = (ch >= '1' && ch <= '5') ? (ch - '0') : 0;
        }
        return out;
    }

    static String vektor(int[] v) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length; i++) {
            sb.append(v[i] >= 1 && v[i] <= 5 ? (char) ('0' + v[i]) : '0');
        }
        return sb.toString();
    }

    /** Rata-rata jawaban pada indeks tertentu; jawaban 0 (kosong) diabaikan. */
    static double rerata(int[] v, List<Integer> indeks) {
        int jml = 0;
        int n = 0;
        for (Integer i : indeks) {
            int k = i.intValue();
            if (k >= 0 && k < v.length && v[k] > 0) {
                jml += v[k];
                n++;
            }
        }
        return n == 0 ? 0.0d : (double) jml / n;
    }

    /* ======================================== kontrak untuk dashboard Tab 4 */

    /**
     * Indeks kepuasan survei terbaru yang sudah diterbitkan, atau {@code null}
     * bila belum ada satu pun.
     *
     * <p>Mengembalikan {@code null} - bukan angka contoh - adalah kesengajaan:
     * tab dashboard menampilkan empty state yang jujur, dan tidak ada 4,51 yang
     * ditanam di kode.
     */
    /**
     * Ringkasan indeks kepuasan untuk Tab 4 dashboard QMS.
     *
     * <p>Aturannya satu: <b>hitung dari responden kalau ada, kalau tidak pakai
     * skor publikasi {@code num1}</b>. Versi pertama fungsi ini hanya membaca
     * {@code num1}, sehingga survei yang jawabannya sudah diimpor tetapi belum
     * pernah dikalibrasi ke laporan bertandatangan tampil sebagai "Belum ada
     * survei yang diterbitkan" - padahal datanya lengkap.
     *
     * <p>Survei ditelusuri dari {@code orderNo} terbesar ke terkecil dan yang
     * dipakai adalah yang PERTAMA menghasilkan angka. Survei terbaru sering
     * masih Draft/berjalan tanpa jawaban; kalau hanya survei teratas yang
     * dilihat, dashboard ikut kosong sepanjang survei berikutnya dibuka.
     */
    static Map<String, Object> indeksTerkini(BlimsService svc) {
        List<BlimsMasterItem> daftar = new ArrayList<BlimsMasterItem>(aman(svc, "QMS_SURVEY"));
        java.util.Collections.sort(daftar, new java.util.Comparator<BlimsMasterItem>() {
            @Override
            public int compare(BlimsMasterItem a, BlimsMasterItem b) {
                int x = a.getOrderNo() == null ? 0 : a.getOrderNo().intValue();
                int y = b.getOrderNo() == null ? 0 : b.getOrderNo().intValue();
                return Integer.compare(y, x);
            }
        });
        BlimsQmsCsat hitung = new BlimsQmsCsat(svc);
        for (BlimsMasterItem s : daftar) {
            Map<String, Object> out = ringkasSurvei(svc, hitung, s);
            if (out != null) {
                return out;
            }
        }
        return null;
    }

    /** @return {@code null} bila survei ini belum punya angka sama sekali. */
    private static Map<String, Object> ringkasSurvei(BlimsService svc, BlimsQmsCsat hitung,
                                                     BlimsMasterItem survei) {
        List<BlimsMasterItem> param = svc.children("QMS_CSPARAM", survei.getId());
        if (param.isEmpty()) {
            return null;
        }
        Map<String, Double> terhitung = hitung.skorParameter(survei.getId(), true);

        int diikutkan = 0;
        for (BlimsMasterItem r : svc.children("QMS_CSRESP", survei.getId())) {
            if (!"Excluded".equalsIgnoreCase(r.getStatus() == null ? "" : r.getStatus().trim())) {
                diikutkan++;
            }
        }

        List<Map<String, Object>> params = new ArrayList<Map<String, Object>>();
        double jml = 0.0d;
        int n = 0;
        for (BlimsMasterItem pr : param) {
            Double h = terhitung.get(pr.getCode() == null ? "" : pr.getCode().trim());
            double skor = h != null && h.doubleValue() > 0.0d ? h.doubleValue()
                    : (pr.getNum1() == null ? 0.0d : pr.getNum1().doubleValue());
            if (skor <= 0.0d) {
                continue;
            }
            jml += skor;
            n++;
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            String label = pr.getC1() == null || pr.getC1().trim().isEmpty()
                    ? (pr.getName() == null ? "" : pr.getName()) : pr.getC1().trim();
            m.put("nama", label);
            m.put("skor", Double.valueOf(Math.round(skor * 100.0d) / 100.0d));
            m.put("pct", Integer.valueOf((int) Math.round(skor / SKALA * 100.0d)));
            m.put("tone", skor >= 4.0d ? "ok" : skor >= 3.0d ? "warn" : "bad");
            params.add(m);
        }
        if (n == 0) {
            return null;
        }

        /* indeks utama: terhitung bila ada respondennya, selain itu publikasi */
        double dariResponden = diikutkan > 0 ? hitung.keseluruhan(survei.getId(), true) : 0.0d;
        double publikasi = survei.getNum1() == null ? 0.0d : survei.getNum1().doubleValue();
        double indeks = dariResponden > 0.0d ? dariResponden : (publikasi > 0.0d ? publikasi : jml / n);

        Map<String, Object> out = new LinkedHashMap<String, Object>();
        out.put("judul", survei.getName() == null ? "" : survei.getName());
        out.put("periode", survei.getC2() == null ? "" : survei.getC2());
        out.put("tahun", survei.getC1() == null ? "" : survei.getC1());
        out.put("responden", Integer.valueOf(diikutkan > 0 ? diikutkan
                : (survei.getNum2() != null ? (int) survei.getNum2().doubleValue() : 0)));
        out.put("terhitung", Boolean.valueOf(dariResponden > 0.0d));
        /* skor laporan bertandatangan; null kalau belum pernah dikalibrasi */
        out.put("publikasi", publikasi > 0.0d
                ? Double.valueOf(Math.round(publikasi * 100.0d) / 100.0d) : null);
        out.put("respondenPublikasi", survei.getNum2() == null ? null
                : Integer.valueOf((int) survei.getNum2().doubleValue()));
        out.put("skala", Double.valueOf(SKALA));
        out.put("indeks", Double.valueOf(Math.round(indeks * 100.0d) / 100.0d));
        out.put("pct", Integer.valueOf((int) Math.round(indeks / SKALA * 100.0d)));
        out.put("kategori", kategori(indeks));
        out.put("params", params);
        out.put("href", "/qms/p/customer-feedback?survey=" + survei.getId());
        return out;
    }

    /* ============================================ kontrak model per halaman */

    /**
     * Mengisi seluruh atribut yang dipakai keempat tab Customer Related.
     *
     * <p>Angka kepuasan selalu disajikan BERPASANGAN: yang terhitung dari data
     * dan yang dipublikasikan pada laporan bertandatangan. Keduanya memang
     * berbeda seperseratusan pada 2025, dan menyembunyikan salah satunya berarti
     * entah mengarang metodologi, entah tidak cocok dengan dokumen resmi.
     */
    void model(org.springframework.ui.Model model, BlimsMasterItem sv) {
        if (sv == null) {
            return;
        }
        Long id = sv.getId();

        List<BlimsMasterItem> param = this.svc.children("QMS_CSPARAM", id);
        List<BlimsMasterItem> soal = this.svc.children("QMS_CSQ", id);
        List<BlimsMasterItem> semua = responden(id, false);
        List<BlimsMasterItem> ikut = responden(id, true);

        model.addAttribute("csDeptRules", deptRules());
        model.addAttribute("csQCount", Integer.valueOf(soal.size()));
        model.addAttribute("csHasData", Boolean.valueOf(!param.isEmpty()));

        /* ---- Tab 1: daftar responden ---- */
        List<Map<String, Object>> resp = new ArrayList<Map<String, Object>>();
        for (BlimsMasterItem r : semua) {
            double mean = r.getNum1() == null ? 0.0d : r.getNum1().doubleValue();
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", r.getId());
            m.put("code", nzs(r.getCode()));
            m.put("badge", nzs(r.getC2()));
            m.put("company", nzs(r.getName()));
            m.put("deptRaw", nzs(r.getC3()));
            m.put("dept", nzs(r.getC4()));
            m.put("mean", Double.valueOf(Math.round(mean * 100.0d) / 100.0d));
            m.put("excluded", Boolean.valueOf("Excluded".equalsIgnoreCase(nzs(r.getStatus()))));
            m.put("reason", nzs(r.getC8()));
            /* Ambang 2,0 hanya MENANDAI kandidat. Pengecualian otomatis tidak
               dilakukan: angka yang masuk memo bertandatangan adalah keputusan
               manusia, bukan keputusan ambang. */
            m.put("outlier", Boolean.valueOf(mean > 0.0d && mean < 2.0d));
            resp.add(m);
        }
        resp.sort(new java.util.Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                return ((Double) a.get("mean")).compareTo((Double) b.get("mean"));
            }
        });
        model.addAttribute("csResp", resp);

        /* ---- Tab 2: skor ---- */
        Map<String, Double> hitungIkut = skorParameter(id, true);
        double keseluruhanIkut = keseluruhan(id, true);
        double keseluruhanSemua = keseluruhan(id, false);

        List<Map<String, Object>> params = new ArrayList<Map<String, Object>>();
        double minSkor = 5.0d;
        for (BlimsMasterItem pr : param) {
            Double h = hitungIkut.get(nzs(pr.getCode()));
            double hitung = h == null ? 0.0d : h.doubleValue();
            double pub = pr.getNum1() == null ? 0.0d : pr.getNum1().doubleValue();
            if (hitung > 0.0d) {
                minSkor = Math.min(minSkor, hitung);
            }
            if (pub > 0.0d) {
                minSkor = Math.min(minSkor, pub);
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("code", nzs(pr.getCode()));
            m.put("label", nzs(pr.getC1()).isEmpty() ? nzs(pr.getName()) : nzs(pr.getC1()));
            m.put("nama", nzs(pr.getName()));
            m.put("inggris", nzs(pr.getC2()));
            m.put("computed", Double.valueOf(Math.round(hitung * 100.0d) / 100.0d));
            m.put("published", pub <= 0.0d ? null : Double.valueOf(Math.round(pub * 100.0d) / 100.0d));
            m.put("pct", Integer.valueOf((int) Math.round(hitung / SKALA * 100.0d)));
            m.put("tone", hitung >= 4.0d ? "ok" : hitung >= 3.0d ? "warn" : "bad");
            params.add(m);
        }
        model.addAttribute("csParams", params);

        Map<String, Object> skor = new LinkedHashMap<String, Object>();
        skor.put("computed", Double.valueOf(Math.round(keseluruhanIkut * 100.0d) / 100.0d));
        skor.put("computedAll", Double.valueOf(Math.round(keseluruhanSemua * 100.0d) / 100.0d));
        skor.put("published", sv.getNum1() == null || sv.getNum1().doubleValue() <= 0.0d
                ? null : Double.valueOf(Math.round(sv.getNum1().doubleValue() * 100.0d) / 100.0d));
        skor.put("publishedN", sv.getNum2() == null ? null
                : Integer.valueOf((int) sv.getNum2().doubleValue()));
        skor.put("kategori", kategori(keseluruhanIkut));
        skor.put("pct", Integer.valueOf((int) Math.round(keseluruhanIkut / SKALA * 100.0d)));
        skor.put("n", Integer.valueOf(semua.size()));
        skor.put("nIncluded", Integer.valueOf(ikut.size()));
        skor.put("nExcluded", Integer.valueOf(semua.size() - ikut.size()));
        model.addAttribute("csScore", skor);

        /* Sumbu grafik dimulai dari sedikit di bawah skor terendah, bukan 0 -
           tujuh nilai yang semuanya di atas 4 akan tampak rata kalau dari 0. */
        double bawah = Math.max(0.0d, Math.floor((minSkor - 0.3d) * 10.0d) / 10.0d);
        model.addAttribute("csAxisMin", Double.valueOf(params.isEmpty() ? 0.0d : bawah));

        Map<String, Integer> dept = new LinkedHashMap<String, Integer>();
        for (BlimsMasterItem r : ikut) {
            String d = nzs(r.getC4()).isEmpty() ? DEPT_LAINNYA : nzs(r.getC4());
            Integer v = dept.get(d);
            dept.put(d, Integer.valueOf(v == null ? 1 : v.intValue() + 1));
        }
        List<Map<String, Object>> deptRows = new ArrayList<Map<String, Object>>();
        for (Map.Entry<String, Integer> e : dept.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("label", e.getKey());
            m.put("count", e.getValue());
            deptRows.add(m);
        }
        deptRows.sort(new java.util.Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                return ((Integer) b.get("count")).compareTo((Integer) a.get("count"));
            }
        });
        model.addAttribute("csDept", deptRows);

        /* ---- tren lintas tahun ----
           Tahun historis boleh berupa survei TANPA responden yang hanya memuat
           skor publikasi di QMS_CSPARAM.num1. Aturannya satu: hitung dari
           responden kalau ada, kalau tidak pakai num1. Item yang belum ada pada
           suatu tahun menghasilkan null -> garisnya memang putus, dan itu yang
           benar (tiga parameter baru ada sejak 2025). */
        List<String> tahun = new ArrayList<String>();
        LinkedHashSet<String> namaItem = new LinkedHashSet<String>();
        Map<String, Map<String, Double>> perTahun = new LinkedHashMap<String, Map<String, Double>>();
        List<BlimsMasterItem> surveis = new ArrayList<BlimsMasterItem>(this.svc.masters("QMS_SURVEY"));
        surveis.sort(new java.util.Comparator<BlimsMasterItem>() {
            @Override
            public int compare(BlimsMasterItem a, BlimsMasterItem b) {
                return nzs(a.getC1()).compareTo(nzs(b.getC1()));
            }
        });
        for (BlimsMasterItem sx : surveis) {
            String th = nzs(sx.getC1());
            if (th.isEmpty()) {
                continue;
            }
            Map<String, Double> baris = perTahun.get(th);
            if (baris == null) {
                baris = new LinkedHashMap<String, Double>();
                perTahun.put(th, baris);
                tahun.add(th);
            }
            Map<String, Double> hitung = skorParameter(sx.getId(), true);
            for (BlimsMasterItem pr : this.svc.children("QMS_CSPARAM", sx.getId())) {
                /* revisi-grafikinggris-25sep: legenda tren memakai nama INGGRIS
                   (c2), mengikuti lembar laporan resmi. Jatuh balik ke label
                   Indonesia lalu ke nama penuh, supaya parameter tahun lama yang
                   c2-nya belum terisi tidak hilang dari grafik. */
                String label = nzs(pr.getC2()).isEmpty()
                        ? (nzs(pr.getC1()).isEmpty() ? nzs(pr.getName()) : nzs(pr.getC1()))
                        : nzs(pr.getC2());
                Double h = hitung.get(nzs(pr.getCode()));
                double nilai = h != null && h.doubleValue() > 0.0d ? h.doubleValue()
                        : (pr.getNum1() == null ? 0.0d : pr.getNum1().doubleValue());
                if (nilai <= 0.0d) {
                    continue;
                }
                namaItem.add(label);
                baris.put(label, Double.valueOf(Math.round(nilai * 100.0d) / 100.0d));
            }
        }
        List<Map<String, Object>> series = new ArrayList<Map<String, Object>>();
        for (String nama : namaItem) {
            List<Double> data = new ArrayList<Double>();
            for (String th : tahun) {
                data.add(perTahun.get(th).get(nama));
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("name", nama);
            m.put("data", data);
            series.add(m);
        }
        Map<String, Object> tren = new LinkedHashMap<String, Object>();
        tren.put("years", tahun);
        tren.put("series", series);
        model.addAttribute("csTrend", tren);

        /* ---- Tab 3: umpan balik ---- */
        List<Map<String, Object>> voices = new ArrayList<Map<String, Object>>();
        int positif = 0;
        int korektif = 0;
        Map<String, Integer> sub = new LinkedHashMap<String, Integer>();
        for (String k : SUB_KOREKTIF) {
            sub.put(k, Integer.valueOf(0));
        }
        for (BlimsMasterItem v : this.svc.children("QMS_CSVOICE", id)) {
            String klas = nzs(v.getC1());
            if ("Positif".equalsIgnoreCase(klas)) {
                positif++;
            } else if ("Korektif".equalsIgnoreCase(klas)) {
                korektif++;
                String sk = nzs(v.getC2());
                if (sub.containsKey(sk)) {
                    sub.put(sk, Integer.valueOf(sub.get(sk).intValue() + 1));
                } else if (!sk.isEmpty()) {
                    sub.put(sk, Integer.valueOf(1));
                }
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", v.getId());
            m.put("code", nzs(v.getCode()));
            m.put("dept", nzs(v.getC4()));
            m.put("label", nzs(v.getName()));
            m.put("text", nzs(v.getDescription()));
            m.put("klas", klas);
            m.put("sub", nzs(v.getC2()));
            m.put("pic", nzs(v.getC3()));
            m.put("rtl", nzs(v.getC5()));
            m.put("status", nzs(v.getStatus()));
            voices.add(m);
        }
        model.addAttribute("csVoices", voices);

        int totalKlas = positif + korektif;
        Map<String, Object> klasMap = new LinkedHashMap<String, Object>();
        klasMap.put("positif", Integer.valueOf(positif));
        klasMap.put("korektif", Integer.valueOf(korektif));
        klasMap.put("belum", Integer.valueOf(voices.size() - totalKlas));
        klasMap.put("positifPct", Integer.valueOf(totalKlas == 0 ? 0
                : (int) Math.round(positif * 100.0d / totalKlas)));
        klasMap.put("korektifPct", Integer.valueOf(totalKlas == 0 ? 0
                : (int) Math.round(korektif * 100.0d / totalKlas)));
        model.addAttribute("csKlas", klasMap);

        List<Map<String, Object>> subRows = new ArrayList<Map<String, Object>>();
        for (Map.Entry<String, Integer> e : sub.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("label", e.getKey());
            m.put("count", e.getValue());
            m.put("pct", Integer.valueOf(totalKlas == 0 ? 0
                    : (int) Math.round(e.getValue().intValue() * 100.0d / totalKlas)));
            subRows.add(m);
        }
        model.addAttribute("csKorektif", subRows);
        model.addAttribute("csSubKorektif", SUB_KOREKTIF);
        model.addAttribute("csRtl", this.svc.children("QMS_CSRTL", id));

        /* ---- Tab 4: arsip laporan lintas tahun ---- */
        Map<Long, BlimsMasterItem> svById = new LinkedHashMap<Long, BlimsMasterItem>();
        for (BlimsMasterItem sx : surveis) {
            svById.put(sx.getId(), sx);
        }
        List<Map<String, Object>> reports = new ArrayList<Map<String, Object>>();
        for (BlimsMasterItem r : this.svc.masters("QMS_SURVEYREPORT")) {
            BlimsMasterItem induk = svById.get(r.getParentId());
            if (induk == null) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", r.getId());
            m.put("year", nzs(induk.getC1()));
            m.put("surveyId", induk.getId());
            m.put("surveyCode", nzs(induk.getCode()));
            m.put("file", nzs(r.getName()));
            m.put("memoNo", nzs(r.getC5()));
            m.put("memoDate", nzs(r.getC2()));
            m.put("from", nzs(r.getC7()));
            m.put("to", nzs(r.getC8()));
            m.put("subject", nzs(r.getDescription()));
            m.put("active", Boolean.valueOf("Y".equalsIgnoreCase(nzs(r.getC6()))));
            reports.add(m);
        }
        reports.sort(new java.util.Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                return String.valueOf(b.get("year")).compareTo(String.valueOf(a.get("year")));
            }
        });
        model.addAttribute("csReports", reports);
    }

    /** Sub-kategori umpan balik korektif, mengikuti Gambar-3 laporan 2025. */
    static final List<String> SUB_KOREKTIF = java.util.Arrays.asList(
            "Reporting", "Communication", "Timely Service", "Sampling",
            "Equipment & Tool", "Response", "Pelaporan", "Komunikasi",
            "Peralatan & Perkakas", "Manpower", "Lainnya");

    /* ====================================================== normalisasi dept */

    /**
     * Aturan bawaan normalisasi departemen, di-seed ke {@code QMS_CSDEPT} saat
     * pertama kali dipakai lalu DAPAT DISUNTING tanpa deploy.
     *
     * <p>Kenapa data, bukan konstanta: ekspor Google Form 2025 berisi
     * <b>45 string berbeda untuk 59 jawaban</b> ("Operation/Trains",
     * "Operations / Utilities", "OPR/UTL", "Opeation", "operation"...), dan
     * sampah baru datang setiap tahun. Pemetaan {@code Technology -> Sustainability}
     * bahkan jelas keputusan editorial, bukan algoritma.
     *
     * <p>Diuji terhadap data sungguhan: 59/59 terpetakan, menghasilkan persis
     * tujuh kelompok pada laporan resmi (Operation 31, Technical 10,
     * Maintenance 8, Supply Chain 4, Surveyor 3, Sustainability 2, EMT 1).
     *
     * {orderNo prioritas, pola, grup}
     */
    static final String[][] DEPT_DEFAULT = {
        {"10",  "supplychain", "Supply Chain"},
        {"20",  "warehouse",   "Supply Chain"},
        {"30",  "maint",       "Maintenance"},
        {"40",  "technical",   "Technical"},
        {"50",  "surveyor",    "Surveyor"},
        {"60",  "sustainab",   "Sustainability"},
        {"70",  "technology",  "Sustainability"},
        {"80",  "emt",         "EMT"},
        {"90",  "oper",        "Operation"},
        {"100", "opeation",    "Operation"},
        {"110", "opr",         "Operation"},
        {"120", "trains",      "Operation"},
        {"130", "utilit",      "Operation"},
    };

    /** Grup untuk departemen yang belum punya aturan - TIDAK dibuang diam-diam. */
    static final String DEPT_LAINNYA = "Lainnya";

    void seedDeptRules() {
        if (!this.svc.masters("QMS_CSDEPT").isEmpty()) {
            return;
        }
        for (String[] r : DEPT_DEFAULT) {
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_CSDEPT")
                    .code(r[1]).name(r[2])
                    .orderNo(Integer.valueOf(Integer.parseInt(r[0])))
                    .status("Active").build());
        }
    }

    List<BlimsMasterItem> deptRules() {
        seedDeptRules();
        List<BlimsMasterItem> l = new ArrayList<BlimsMasterItem>(this.svc.masters("QMS_CSDEPT"));
        l.sort(new java.util.Comparator<BlimsMasterItem>() {
            @Override
            public int compare(BlimsMasterItem a, BlimsMasterItem b) {
                int x = a.getOrderNo() == null ? 0 : a.getOrderNo().intValue();
                int y = b.getOrderNo() == null ? 0 : b.getOrderNo().intValue();
                return Integer.compare(x, y);
            }
        });
        return l;
    }

    /** Pola pertama yang cocok menang; urutannya ditentukan {@code orderNo}. */
    static String normalizeDept(String raw, List<BlimsMasterItem> rules) {
        String t = raw == null ? "" : raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
        if (t.isEmpty()) {
            return DEPT_LAINNYA;
        }
        for (BlimsMasterItem r : rules) {
            String pola = r.getCode() == null ? "" : r.getCode().trim().toLowerCase(Locale.ROOT);
            if (!pola.isEmpty() && t.contains(pola)) {
                return r.getName() == null ? DEPT_LAINNYA : r.getName().trim();
            }
        }
        return DEPT_LAINNYA;
    }

    /* ============================================================== impor */

    /**
     * Mengimpor satu berkas jawaban ke dalam struktur QMS_CS*.
     *
     * <p><b>Keadaan hasil tinjauan dipotret dulu, lalu dipulihkan.</b> Penandaan
     * responden pencilan dan klasifikasi komentar adalah pekerjaan manusia;
     * impor ulang berkas yang sama tidak boleh menghapusnya. Kuncinya
     * {@code timestamp|badge}.
     *
     * <p><b>Fallback wajib.</b> Kolom rating dikenali dari awalan
     * {@code " ["} pada header (format Google Form). Kalau tidak ada satu pun,
     * setiap kolom yang seluruh isinya angka 1..5 atau label Likert
     * diperlakukan sebagai parameter satu-pertanyaan. Tanpa ini, berkas CSV
     * buatan seeder demo (kolom numerik polos) menghasilkan tab yang kosong
     * total di setiap lingkungan percobaan.
     */
    Map<String, Object> importSheet(Long surveyId, Long sheetId, Principal p) {
        Map<String, Object> hasil = new LinkedHashMap<String, Object>();
        hasil.put("ok", Boolean.FALSE);

        BlimsMasterItem survey = this.svc.master(surveyId);
        if (survey == null || !"QMS_SURVEY".equals(survey.getModule())) {
            hasil.put("msg", "Survei tidak ditemukan.");
            return hasil;
        }
        BlimsMasterItem sheet = null;
        for (BlimsMasterItem sh : this.svc.children("QMS_SURVEYSHEET", surveyId)) {
            if (sheetId != null && sheetId.equals(sh.getId())) {
                sheet = sh;
                break;
            }
            if (sheetId == null && "Y".equalsIgnoreCase(nzs(sh.getC6()))) {
                sheet = sh;
            }
        }
        if (sheet == null) {
            hasil.put("msg", "Belum ada berkas jawaban yang diunggah pada survei ini.");
            return hasil;
        }

        BlimsQmsSurveyController.Sheet2 data;
        try {
            java.nio.file.Path path = java.nio.file.Paths
                    .get(System.getProperty("user.home") + "/labcore/uploads/blims/qms/")
                    .resolve(nzs(sheet.getC1()));
            data = BlimsQmsSurveyController.readSpreadsheet(path, nzs(sheet.getName()));
        } catch (Exception e) {
            hasil.put("msg", "Berkas jawaban tidak bisa dibaca: " + e.getMessage());
            return hasil;
        }

        /* --- 1. potret keadaan tinjauan --- */
        Map<String, String[]> potretResp = new LinkedHashMap<String, String[]>();
        for (BlimsMasterItem r : this.svc.children("QMS_CSRESP", surveyId)) {
            potretResp.put(nzs(r.getC1()) + "|" + nzs(r.getC2()),
                    new String[]{nzs(r.getStatus()), nzs(r.getC8())});
        }
        Map<String, String[]> potretVoice = new LinkedHashMap<String, String[]>();
        for (BlimsMasterItem v : this.svc.children("QMS_CSVOICE", surveyId)) {
            potretVoice.put(nzs(v.getCode()) + "|" + nzs(v.getName()),
                    new String[]{nzs(v.getC1()), nzs(v.getC2()), nzs(v.getC3()),
                                 nzs(v.getC5()), nzs(v.getStatus())});
            // juga simpan dengan kunci kode saja untuk fallback
            if (!nzs(v.getCode()).isEmpty()) {
                potretVoice.put(nzs(v.getCode()),
                        new String[]{nzs(v.getC1()), nzs(v.getC2()), nzs(v.getC3()),
                                     nzs(v.getC5()), nzs(v.getStatus())});
            }
        }
        Map<String, Double> potretPub = new LinkedHashMap<String, Double>();
        for (BlimsMasterItem pr : this.svc.children("QMS_CSPARAM", surveyId)) {
            if (pr.getNum1() != null) {
                potretPub.put(nzs(pr.getName()), pr.getNum1());
            }
        }

        /* --- 2. bersihkan anak lama (QMS_CSRTL TIDAK disentuh) --- */
        for (String mod : new String[]{"QMS_CSQ", "QMS_CSPARAM", "QMS_CSRESP", "QMS_CSVOICE"}) {
            for (BlimsMasterItem x : this.svc.children(mod, surveyId)) {
                this.svc.deleteMaster(x.getId());
            }
        }

        /* --- 3. kenali kolom rating --- */
        List<Integer> ratingIdx = new ArrayList<Integer>();
        for (int i = 0; i < data.headers.size(); i++) {
            if (data.headers.get(i) != null && data.headers.get(i).contains(" [")) {
                ratingIdx.add(Integer.valueOf(i));
            }
        }
        boolean fallback = ratingIdx.isEmpty();
        if (fallback) {
            for (int i = 0; i < data.headers.size(); i++) {
                String h = nzs(data.headers.get(i));
                if (h.isEmpty()) {
                    continue;
                }
                boolean semuaSkala = true;
                boolean adaIsi = false;
                for (Map<String, String> row : data.rows) {
                    String v = nzs(row.get(h));
                    if (v.isEmpty()) {
                        continue;
                    }
                    adaIsi = true;
                    if (nilai(v) == 0 && !(v.length() == 1 && v.charAt(0) >= '1' && v.charAt(0) <= '5')) {
                        semuaSkala = false;
                        break;
                    }
                }
                if (adaIsi && semuaSkala) {
                    ratingIdx.add(Integer.valueOf(i));
                }
            }
        }
        if (ratingIdx.isEmpty()) {
            hasil.put("msg", "Tidak ada kolom penilaian yang dikenali pada berkas ini.");
            return hasil;
        }

        /* --- 4. parameter + pertanyaan --- */
        LinkedHashMap<String, List<Integer>> grup = new LinkedHashMap<String, List<Integer>>();
        for (Integer i : ratingIdx) {
            String h = nzs(data.headers.get(i.intValue()));
            String nama = fallback ? h : h.substring(0, h.indexOf(" ["));
            List<Integer> l = grup.get(nama);
            if (l == null) {
                l = new ArrayList<Integer>();
                grup.put(nama, l);
            }
            l.add(i);
        }

        Map<String, String> kodeParam = new LinkedHashMap<String, String>();
        List<BlimsMasterItem> savedParams = new ArrayList<BlimsMasterItem>();
        int pn = 1;
        for (Map.Entry<String, List<Integer>> e : grup.entrySet()) {
            String kode = "P" + pn;
            kodeParam.put(e.getKey(), kode);
            String nama = e.getKey();
            String pendek = nama;
            String inggris = "";
            int kur = nama.indexOf(" (");
            if (kur > 0 && nama.endsWith(")")) {
                pendek = nama.substring(0, kur).trim();
                inggris = nama.substring(kur + 2, nama.length() - 1).trim();
            }
            Double pub = potretPub.get(nama);
            BlimsMasterItem sp = this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_CSPARAM").parentId(surveyId)
                    .code(kode).name(cut(nama, 250))
                    .c1(cut(pendek, 255)).c2(cut(inggris, 255))
                    .num1(pub)
                    .orderNo(Integer.valueOf(pn))
                    .status("Active").build());
            savedParams.add(sp);
            pn++;
        }

        int vi = 1;
        Map<Integer, Integer> kolomKeVektor = new LinkedHashMap<Integer, Integer>();
        List<BlimsMasterItem> savedQuestions = new ArrayList<BlimsMasterItem>();
        for (Map.Entry<String, List<Integer>> e : grup.entrySet()) {
            for (Integer i : e.getValue()) {
                String h = nzs(data.headers.get(i.intValue()));
                String teks = fallback ? h
                        : h.substring(h.indexOf(" [") + 2, h.endsWith("]") ? h.length() - 1 : h.length());
                String keluarga = "setuju";
                for (Map<String, String> row : data.rows) {
                    String v = nzs(row.get(h)).toLowerCase(Locale.ROOT);
                    if (v.endsWith("sesuai")) {
                        keluarga = "sesuai";
                        break;
                    }
                }
                BlimsMasterItem sq = this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_CSQ").parentId(surveyId)
                        .name(cut(teks, 250)).description(cut(h, 1000))
                        .c1(kodeParam.get(e.getKey())).c2(keluarga)
                        .orderNo(Integer.valueOf(vi))
                        .status("Active").build());
                savedQuestions.add(sq);
                kolomKeVektor.put(i, Integer.valueOf(vi));
                vi++;
            }
        }
        int panjang = vi - 1;

        /* --- 5. kolom identitas --- */
        int iTs = cariKolom(data.headers, "timestamp");
        int iPerusahaan = cariKolom(data.headers, "perusahaan", "company");
        int iBadge = cariKolom(data.headers, "badge", "name /");
        int iDept = cariKolom(data.headers, "department", "section", "departemen");
        int iFreq = cariKolom(data.headers, "sering", "frekuensi");
        int iLayanan = cariKolom(data.headers, "jenis layanan");
        int iVisi = cariKolom(data.headers, "visi");

        List<BlimsMasterItem> rules = deptRules();
        LinkedHashSet<String> takDikenal = new LinkedHashSet<String>();
        LinkedHashSet<String> takTerpetakan = new LinkedHashSet<String>();

        int nomor = 1;
        int dipulihkan = 0;
        for (Map<String, String> row : data.rows) {
            int[] vek = new int[panjang];
            int terjawab = 0;
            int jml = 0;
            for (Map.Entry<Integer, Integer> km : kolomKeVektor.entrySet()) {
                String h = nzs(data.headers.get(km.getKey().intValue()));
                String v = nzs(row.get(h));
                if (v.isEmpty()) {
                    continue;
                }
                int n = nilai(v);
                if (n == 0 && v.length() == 1 && v.charAt(0) >= '1' && v.charAt(0) <= '5') {
                    n = v.charAt(0) - '0';
                }
                if (n == 0) {
                    takDikenal.add(v);
                    continue;
                }
                vek[km.getValue().intValue() - 1] = n;
                terjawab++;
                jml += n;
            }

            String ts = iTs < 0 ? "" : nzs(row.get(data.headers.get(iTs)));
            String badge = iBadge < 0 ? "" : nzs(row.get(data.headers.get(iBadge)));
            String deptRaw = iDept < 0 ? "" : nzs(row.get(data.headers.get(iDept)));
            String dept = normalizeDept(deptRaw, rules);
            if (DEPT_LAINNYA.equals(dept) && !deptRaw.isEmpty()) {
                takTerpetakan.add(deptRaw);
            }

            String kunci = ts + "|" + badge;
            String[] potret = potretResp.get(kunci);
            if (potret != null && "Excluded".equalsIgnoreCase(potret[0])) {
                dipulihkan++;
            }

            BlimsMasterItem resp = this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_CSRESP").parentId(surveyId)
                    .code(String.format("R%03d", Integer.valueOf(nomor)))
                    .name(cut(iPerusahaan < 0 ? "" : nzs(row.get(data.headers.get(iPerusahaan))), 250))
                    .c1(cut(ts, 255)).c2(cut(badge, 255))
                    .c3(cut(deptRaw, 255)).c4(cut(dept, 255))
                    .c5(cut(iFreq < 0 ? "" : nzs(row.get(data.headers.get(iFreq))), 255))
                    .c6(cut(iVisi < 0 ? "" : nzs(row.get(data.headers.get(iVisi))), 255))
                    .c7(vektor(vek))
                    .c8(potret == null ? "" : cut(potret[1], 255))
                    .description(cut(iLayanan < 0 ? "" : nzs(row.get(data.headers.get(iLayanan))), 1000))
                    .num1(Double.valueOf(terjawab == 0 ? 0.0d : (double) jml / terjawab))
                    .num2(Double.valueOf(terjawab))
                    .orderNo(Integer.valueOf(nomor))
                    .status(potret == null ? "Included" : potret[0])
                    .build());

            /* Klasifikasi otomatis per responden (Positif vs Korektif) */
            AutoKlasifikasi autoKlas = klasifikasiResponden(vek, savedParams, savedQuestions);

            /* setiap kolom non-rating dan non-identitas jadi aliran suara / saran */
            int voiceCount = 0;
            for (int i = 0; i < data.headers.size(); i++) {
                if (kolomKeVektor.containsKey(Integer.valueOf(i))
                        || i == iTs || i == iPerusahaan || i == iBadge || i == iDept
                        || i == iFreq || i == iLayanan || i == iVisi) {
                    continue;
                }
                String h = nzs(data.headers.get(i));
                String isi = nzs(row.get(h));
                if (isi.isEmpty() || h.isEmpty()) {
                    continue;
                }
                String kv = nzs(resp.getCode()) + "|" + cut(h, 250);
                String[] pv = potretVoice.get(kv);
                if (pv == null) {
                    pv = potretVoice.get(nzs(resp.getCode()));
                }
                boolean isManual = pv != null && "Manual".equalsIgnoreCase(pv[4]);

                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_CSVOICE").parentId(surveyId)
                        .code(nzs(resp.getCode())).name(cut(h, 250))
                        .description(cut(isi, 1000))
                        .c1(isManual ? pv[0] : autoKlas.klasifikasi)
                        .c2(isManual ? pv[1] : autoKlas.subKategori)
                        .c3(isManual ? pv[2] : "")
                        .c4(cut(dept, 255))
                        .c5(isManual ? pv[3] : "")
                        .status(isManual ? "Manual" : "Auto")
                        .build());
                voiceCount++;
            }

            /* Jika responden tidak menulis teks di kolom saran, tetap buat satu CSVOICE agar ikut klasifikasi */
            if (voiceCount == 0) {
                String kv = nzs(resp.getCode());
                String[] pv = potretVoice.get(kv);
                boolean isManual = pv != null && "Manual".equalsIgnoreCase(pv[4]);

                this.svc.save(BlimsMasterItem.builder()
                        .module("QMS_CSVOICE").parentId(surveyId)
                        .code(nzs(resp.getCode())).name("Responden " + nzs(resp.getCode()))
                        .description("(Hasil kuesioner)")
                        .c1(isManual ? pv[0] : autoKlas.klasifikasi)
                        .c2(isManual ? pv[1] : autoKlas.subKategori)
                        .c3(isManual ? pv[2] : "")
                        .c4(cut(dept, 255))
                        .c5(isManual ? pv[3] : "")
                        .status(isManual ? "Manual" : "Auto")
                        .build());
            }
            nomor++;
        }

        seedRtl(surveyId);

        hasil.put("ok", Boolean.TRUE);
        hasil.put("rows", Integer.valueOf(nomor - 1));
        hasil.put("params", Integer.valueOf(grup.size()));
        hasil.put("questions", Integer.valueOf(panjang));
        hasil.put("restored", Integer.valueOf(dipulihkan));
        hasil.put("unknownLabels", new ArrayList<String>(takDikenal));
        hasil.put("unmappedDepts", new ArrayList<String>(takTerpetakan));
        hasil.put("fallback", Boolean.valueOf(fallback));
        hasil.put("msg", (nomor - 1) + " responden diimpor, " + grup.size() + " parameter, "
                + panjang + " pertanyaan."
                + (dipulihkan > 0 ? " " + dipulihkan + " penandaan pencilan dipulihkan." : ""));
        return hasil;
    }

    private static int cariKolom(List<String> headers, String... kunci) {
        for (int i = 0; i < headers.size(); i++) {
            String h = headers.get(i) == null ? "" : headers.get(i).toLowerCase(Locale.ROOT);
            for (String k : kunci) {
                if (h.contains(k)) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** Tujuh respon manajemen resmi dari laporan 2025 halaman 5. */
    private static final String[] RTL_DEFAULT = {
        "Penguatan komunikasi dan sosialisasi peran serta kapabilitas laboratorium.",
        "Penguatan strategi promosi layanan laboratorium kepada pihak eksternal.",
        "Pembaruan sarana dan peralatan pendukung agar layanan semakin efektif dan andal.",
        "Seluruh kegiatan sampling dilakukan langsung oleh personel Laboratory & EC.",
        "Pemetaan prioritas permintaan customer.",
        "Peningkatan sistem pelaporan hasil uji agar lebih cepat, terstandar, dan terintegrasi.",
        "Penerapan teknik sampling yang aman khususnya terkait flushing hidrokarbon.",
    };

    void seedRtl(Long surveyId) {
        if (!this.svc.children("QMS_CSRTL", surveyId).isEmpty()) {
            return;
        }
        for (int i = 0; i < RTL_DEFAULT.length; i++) {
            this.svc.save(BlimsMasterItem.builder()
                    .module("QMS_CSRTL").parentId(surveyId)
                    .code("RTL-" + (i + 1))
                    .name(cut(RTL_DEFAULT[i], 250))
                    .orderNo(Integer.valueOf(i + 1))
                    .status("Baru").build());
        }
    }

    /* ========================================================= agregat */

    List<BlimsMasterItem> responden(Long surveyId, boolean hanyaDiikutkan) {
        List<BlimsMasterItem> out = new ArrayList<BlimsMasterItem>();
        for (BlimsMasterItem r : this.svc.children("QMS_CSRESP", surveyId)) {
            if (hanyaDiikutkan && "Excluded".equalsIgnoreCase(nzs(r.getStatus()))) {
                continue;
            }
            out.add(r);
        }
        return out;
    }

    /** Indeks per parameter (kode P1..Pn) dari vektor jawaban. */
    Map<String, Double> skorParameter(Long surveyId, boolean hanyaDiikutkan) {
        Map<String, List<Integer>> idx = new LinkedHashMap<String, List<Integer>>();
        for (BlimsMasterItem q : this.svc.children("QMS_CSQ", surveyId)) {
            String kode = nzs(q.getC1());
            List<Integer> l = idx.get(kode);
            if (l == null) {
                l = new ArrayList<Integer>();
                idx.put(kode, l);
            }
            l.add(Integer.valueOf((q.getOrderNo() == null ? 1 : q.getOrderNo().intValue()) - 1));
        }
        Map<String, int[]> akum = new LinkedHashMap<String, int[]>();
        for (BlimsMasterItem r : responden(surveyId, hanyaDiikutkan)) {
            int[] v = vektor(r.getC7());
            for (Map.Entry<String, List<Integer>> e : idx.entrySet()) {
                int[] a = akum.get(e.getKey());
                if (a == null) {
                    a = new int[2];
                    akum.put(e.getKey(), a);
                }
                for (Integer i : e.getValue()) {
                    int k = i.intValue();
                    if (k >= 0 && k < v.length && v[k] > 0) {
                        a[0] += v[k];
                        a[1]++;
                    }
                }
            }
        }
        Map<String, Double> out = new LinkedHashMap<String, Double>();
        for (Map.Entry<String, int[]> e : akum.entrySet()) {
            int[] a = e.getValue();
            out.put(e.getKey(), Double.valueOf(a[1] == 0 ? 0.0d : (double) a[0] / a[1]));
        }
        return out;
    }

    double keseluruhan(Long surveyId, boolean hanyaDiikutkan) {
        int jml = 0;
        int n = 0;
        for (BlimsMasterItem r : responden(surveyId, hanyaDiikutkan)) {
            int[] v = vektor(r.getC7());
            for (int i = 0; i < v.length; i++) {
                if (v[i] > 0) {
                    jml += v[i];
                    n++;
                }
            }
        }
        return n == 0 ? 0.0d : (double) jml / n;
    }

    /** Memotong teks agar muat pada batas kolom - bukan membiarkannya gagal simpan. */
    static String cut(String s, int n) {
        String t = s == null ? "" : s.trim();
        return t.length() <= n ? t : t.substring(0, n);
    }

    private static String nzs(String s) {
        return s == null ? "" : s.trim();
    }

    private static List<BlimsMasterItem> aman(BlimsService svc, String module) {
        try {
            List<BlimsMasterItem> l = svc.masters(module);
            return l == null ? new ArrayList<BlimsMasterItem>() : l;
        } catch (Exception e) {
            return new ArrayList<BlimsMasterItem>();
        }
    }
}
