package com.badak.laboratory.blims;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

/**
 * Agregator empat tab baru pada dashboard QMS: Dokumen &amp; Governance,
 * Alat &amp; Kalibrasi, Kompetensi &amp; Sertifikat, dan Kepuasan Pelanggan.
 *
 * <p><b>Kenapa kelas terpisah, dan kenapa bukan {@code @Controller}.</b>
 * {@link BlimsQmsController} sudah 450+ baris dan memegang {@code MENU} - sumber
 * tunggal navigasi, stub, dan pencarian QMS. Menambahkan ~400 baris agregasi di
 * sana membuatnya sulit dibaca. Kelas ini {@code @Component} murni tanpa satu pun
 * {@code @RequestMapping}, jadi tidak mungkin bentrok rute dengan controller mana
 * pun; {@code BlimsQmsController} hanya memanggilnya.
 *
 * <p><b>Hanya tab aktif yang dihitung.</b> Pemilihan tab dilakukan di server lewat
 * {@code ?tab=}, sehingga membuka tab Alat tidak ikut membaca 12 module dokumen
 * yang tidak ditampilkan.
 *
 * <p><b>Dipakai ulang, bukan ditulis ulang:</b> {@code BlimsQmsController.date()}
 * (sudah menangani keempat format tanggal tersimpan), {@code .row()} (bentuk baris
 * kartu yang dirender {@code .qms-li}), {@code .competencyAlerts()}, serta
 * {@code BlimsMntController.ringkasSemua()} dan {@code .tempo()} yang sudah
 * menghitung sisa hari kalibrasi beserta labelnya dalam bahasa Indonesia.
 */
@Component
class BlimsQmsDashboardTabs {

    /** Warna irisan donut status dokumen - dipakai langsung oleh Chart.js. */
    private static final String C_AKTIF = "#0e9384";
    private static final String C_REVIEW = "#d97706";
    private static final String C_OVERDUE = "#c02626";
    private static final String C_OBSOLETE = "#9aa8a4";

    /** Ambang "menjelang kedaluwarsa" untuk sertifikat personel (hari). */
    private static final int HORIZON_SERTIFIKAT = 60;

    private static final DateTimeFormatter F_TGL_ID =
            DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("id", "ID"));
    private static final DateTimeFormatter F_BULAN =
            DateTimeFormatter.ofPattern("MMM yyyy", new Locale("id", "ID"));

    /**
     * Pemetaan jenis dokumen mutu ke tipe pada grafik batang.
     * {@code QMS_INDUK.c1} memakai hierarki dokumen mutu; gambar acuan memakai
     * istilah Inggris. Seluruh {@code QMS_DOC} jatuh ke "Other" - itu memang
     * benar, isinya dokumen legal (akta, SK, izin), bukan hierarki mutu.
     */
    private static final String[][] JENIS_KE_TIPE = {
        {"Prosedur",          "SOP"},
        {"Instruksi Kerja",   "Instruction (IK/WI)"},
        {"Formulir",          "Form"},
        {"Manual Mutu",       "Manual"},
        {"Dokumen Eksternal", "External Document"},
        {"Standar / Acuan",   "Other"},
    };

    /** Urutan batang pada grafik tipe dokumen - tetap, supaya tidak melompat-lompat. */
    private static final String[] URUT_TIPE = {
        "SOP", "Instruction (IK/WI)", "Form", "Manual", "External Document", "Other",
    };

    private final BlimsService svc;
    private final BlimsQmsController qms;
    private final BlimsMntController mnt;

    BlimsQmsDashboardTabs(BlimsService svc, BlimsQmsController qms, BlimsMntController mnt) {
        this.svc = svc;
        this.qms = qms;
        this.mnt = mnt;
    }

    /* ==================================================================== util */

    private List<BlimsMasterItem> all(String module) {
        try {
            List<BlimsMasterItem> l = this.svc.masters(module);
            return l == null ? new ArrayList<BlimsMasterItem>() : new ArrayList<BlimsMasterItem>(l);
        } catch (Exception e) {
            return new ArrayList<BlimsMasterItem>();
        }
    }

    private static String nz(String s) {
        return BlimsQmsController.nz(s);
    }

    /**
     * Keranjang status dokumen. Keempatnya SALING LEPAS dan jumlahnya sama dengan
     * total dokumen - urutan evaluasi di bawah yang menjaminnya, jadi jangan
     * ditukar. Diekstrak {@code static} supaya bisa diuji tanpa basis data.
     */
    static String statusBucket(String module, String status, LocalDate review, LocalDate today) {
        String st = nz(status);
        boolean induk = "QMS_INDUK".equals(module);
        if (induk
                ? BlimsQmsController.isAny(st, "Kadaluarsa", "Ditarik")
                : BlimsQmsController.isAny(st, "Obsolete", "Superseded", "Expired", "Archived")) {
            return "Obsolete";
        }
        if (review != null && review.isBefore(today)) {
            return "Overdue";
        }
        if (induk
                ? BlimsQmsController.isAny(st, "Draft", "Dalam Peninjauan")
                : BlimsQmsController.isAny(st, "Draft", "Under Review")) {
            return "Under Review";
        }
        return "Active / Released";
    }

    /**
     * Keranjang jatuh tempo kaji ulang:
     * 0 = terlewat, 1 = 1-7 hari, 2 = 8-30 hari, 3 = lebih dari 30 hari,
     * -1 = belum punya tanggal. Diekstrak {@code static} supaya bisa diuji.
     */
    static int dueBucket(LocalDate review, LocalDate today) {
        if (review == null) {
            return -1;
        }
        if (review.isBefore(today)) {
            return 0;
        }
        long sisa = java.time.temporal.ChronoUnit.DAYS.between(today, review);
        if (sisa <= 7L) {
            return 1;
        }
        if (sisa <= 30L) {
            return 2;
        }
        return 3;
    }

    private static Map<String, Object> irisan(String label, int n, String warna) {
        Map<String, Object> m = new LinkedHashMap<String, Object>();
        m.put("label", label);
        m.put("count", Integer.valueOf(n));
        m.put("color", warna);
        return m;
    }

    /* ============================================= Tab 1: Dokumen & Governance */

    void dokumen(Model model, LocalDate today, String filter) {
        String f = nz(filter);

        List<BlimsMasterItem> semua = new ArrayList<BlimsMasterItem>();
        semua.addAll(all("QMS_DOC"));
        semua.addAll(all("QMS_INDUK"));

        int total = 0;
        int aktif = 0;
        int due30 = 0;
        int overdue = 0;
        int tanpaTgl = 0;
        Map<String, Integer> donut = new LinkedHashMap<String, Integer>();
        donut.put("Active / Released", Integer.valueOf(0));
        donut.put("Under Review", Integer.valueOf(0));
        donut.put("Overdue", Integer.valueOf(0));
        donut.put("Obsolete", Integer.valueOf(0));

        List<Object[]> terpilih = new ArrayList<Object[]>();   /* {item, bucketStatus, review} */

        for (BlimsMasterItem d : semua) {
            String module = "QMS_DOC".equals(d.getModule()) ? "QMS_DOC" : "QMS_INDUK";
            LocalDate review = BlimsQmsController.date(d.getC7());
            String bucket = statusBucket(module, d.getStatus(), review, today);
            total++;
            donut.put(bucket, Integer.valueOf(donut.get(bucket).intValue() + 1));
            if ("Active / Released".equals(bucket)) {
                aktif++;
            }
            /* Dokumen yang sudah mati TIDAK ikut dihitung terlambat ditinjau -
               ia memang tidak perlu ditinjau lagi. Tanpa penyaring ini, angka
               kartu KPI tidak akan sama dengan irisan donut, dan dua angka
               berbeda untuk hal yang sama di satu layar itu membingungkan. */
            int db = "Obsolete".equals(bucket) ? -2 : dueBucket(review, today);
            if (db == 0) {
                overdue++;
            } else if (db == 1 || db == 2) {
                due30++;
            } else if (db == -1) {
                tanpaTgl++;
            }

            boolean lolos = f.isEmpty()
                    || ("total".equals(f))
                    || ("aktif".equals(f) && "Active / Released".equals(bucket))
                    || ("due".equals(f) && (db == 1 || db == 2))
                    || ("overdue".equals(f) && db == 0);
            if (lolos) {
                terpilih.add(new Object[]{d, bucket, review});
            }
        }

        /* Dokumen baru bulan ini dihitung dari jejak "Create" -- blims_master_item
           tidak punya createdAt. Karena itu labelnya "ditambahkan bulan ini",
           BUKAN "vs bulan lalu": dokumen yang dibuat sebelum pencatatan jejak ada
           tidak terlihat oleh hitungan ini dan labelnya tidak boleh mengklaim
           perbandingan yang tidak bisa dipenuhi. */
        String prefixBulan = today.toString().substring(0, 7);
        int baru = 0;
        for (String logModule : new String[]{"QMS_DOCLOG", "QMS_INDUKLOG"}) {
            for (BlimsMasterItem l : all(logModule)) {
                if ("Create".equalsIgnoreCase(nz(l.getName()))
                        && nz(l.getC2()).startsWith(prefixBulan)) {
                    baru++;
                }
            }
        }

        Map<String, Object> kpi = new LinkedHashMap<String, Object>();
        kpi.put("total", Integer.valueOf(total));
        kpi.put("baru", Integer.valueOf(baru));
        kpi.put("aktif", Integer.valueOf(aktif));
        kpi.put("aktifPct", Integer.valueOf(total == 0 ? 0 : (int) Math.round(aktif * 100.0d / total)));
        kpi.put("due30", Integer.valueOf(due30));
        kpi.put("overdue", Integer.valueOf(overdue));
        kpi.put("tanpaTgl", Integer.valueOf(tanpaTgl));
        model.addAttribute("docKpi", kpi);

        /* Donut TIDAK ikut disaring: donut empat irisan yang disaring jadi satu
           irisan adalah lingkaran, bukan informasi. */
        List<Map<String, Object>> irisanList = new ArrayList<Map<String, Object>>();
        irisanList.add(irisan("Active / Released", donut.get("Active / Released").intValue(), C_AKTIF));
        irisanList.add(irisan("Under Review", donut.get("Under Review").intValue(), C_REVIEW));
        irisanList.add(irisan("Overdue", donut.get("Overdue").intValue(), C_OVERDUE));
        irisanList.add(irisan("Obsolete", donut.get("Obsolete").intValue(), C_OBSOLETE));
        model.addAttribute("docDonut", irisanList);

        /* tipe dokumen dan keranjang jatuh tempo MENGIKUTI saringan */
        Map<String, Integer> tipe = new LinkedHashMap<String, Integer>();
        for (String t : URUT_TIPE) {
            tipe.put(t, Integer.valueOf(0));
        }
        int[] bucket = new int[4];
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        for (Object[] o : terpilih) {
            BlimsMasterItem d = (BlimsMasterItem) o[0];
            String bkt = (String) o[1];
            LocalDate review = (LocalDate) o[2];
            String t = tipeDokumen(d);
            tipe.put(t, Integer.valueOf(tipe.get(t).intValue() + 1));
            int db = dueBucket(review, today);
            if (db >= 0) {
                bucket[db]++;
            }

            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", d.getId());
            m.put("code", nz(d.getCode()));
            m.put("title", nz(d.getName()));
            m.put("jenis", t);
            m.put("status", nz(d.getStatus()));
            m.put("bucket", bkt);
            m.put("review", review == null ? "" : review.format(F_TGL_ID));
            m.put("sisa", review == null ? null
                    : Long.valueOf(java.time.temporal.ChronoUnit.DAYS.between(today, review)));
            m.put("tone", "Overdue".equals(bkt) ? "bad"
                    : "Under Review".equals(bkt) ? "warn"
                    : "Obsolete".equals(bkt) ? "mute" : "ok");
            m.put("href", "QMS_DOC".equals(d.getModule())
                    ? "/qms/docs/detail/" + d.getId() : "/qms/induk/" + d.getId());
            rows.add(m);
        }
        rows.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                Long x = (Long) a.get("sisa");
                Long y = (Long) b.get("sisa");
                if (x == null && y == null) { return 0; }
                if (x == null) { return 1; }
                if (y == null) { return -1; }
                return x.compareTo(y);
            }
        });
        model.addAttribute("docTotalRows", Integer.valueOf(rows.size()));
        model.addAttribute("docRows", rows.size() > 20 ? rows.subList(0, 20) : rows);

        List<Map<String, Object>> tipeRows = new ArrayList<Map<String, Object>>();
        for (String t : URUT_TIPE) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("label", t);
            m.put("count", tipe.get(t));
            tipeRows.add(m);
        }
        model.addAttribute("docTypes", tipeRows);

        String[] labelBucket = {"Overdue", "1 - 7 hari", "8 - 30 hari", "> 30 hari"};
        String[] toneBucket = {"bad", "warn", "warn", "ok"};
        int maksBucket = 1;
        for (int i = 0; i < 4; i++) {
            maksBucket = Math.max(maksBucket, bucket[i]);
        }
        List<Map<String, Object>> bucketRows = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < 4; i++) {
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("label", labelBucket[i]);
            m.put("count", Integer.valueOf(bucket[i]));
            m.put("pct", Integer.valueOf((int) Math.round(bucket[i] * 100.0d / maksBucket)));
            m.put("tone", toneBucket[i]);
            bucketRows.add(m);
        }
        model.addAttribute("docBuckets", bucketRows);
        model.addAttribute("docFilter", f);

        model.addAttribute("docUpcoming", kegiatanTerdekat(today));
        model.addAttribute("docActivity", aktivitasTerbaru());
    }

    private static String tipeDokumen(BlimsMasterItem d) {
        if (!"QMS_INDUK".equals(d.getModule())) {
            return "Other";
        }
        String j = nz(d.getC1());
        for (String[] p : JENIS_KE_TIPE) {
            if (p[0].equalsIgnoreCase(j)) {
                return p[1];
            }
        }
        return "Other";
    }

    /**
     * Empat kegiatan mutu terdekat dari Jadwal Kegiatan.
     *
     * <p>Gambar acuan menampilkan jam dan lokasi; {@code QMS_JADWALITEM} tidak
     * menyimpan keduanya (c1=PIC, c2/c3=tanggal, c4=bulan, c5=status). Jadi yang
     * ditampilkan PIC dan referensi prosedurnya - bukan jam/tempat karangan.
     */
    private List<Map<String, Object>> kegiatanTerdekat(LocalDate today) {
        List<Object[]> buf = new ArrayList<Object[]>();
        for (BlimsMasterItem a : all("QMS_JADWALITEM")) {
            if (BlimsQmsController.isAny(a.getC5(), "Completed", "Cancelled")) {
                continue;
            }
            LocalDate d = BlimsQmsController.date(a.getC2());
            if (d == null || d.isBefore(today)) {
                continue;
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("d", String.format("%02d", Integer.valueOf(d.getDayOfMonth())));
            m.put("mon", d.format(F_BULAN));
            m.put("title", nz(a.getName()));
            m.put("pic", nz(a.getC1()));
            m.put("ref", nz(a.getCode()));
            m.put("status", nz(a.getC5()));
            m.put("tone", BlimsQmsController.isAny(a.getC5(), "Delayed") ? "bad" : "ok");
            buf.add(new Object[]{d, m});
        }
        buf.sort(new Comparator<Object[]>() {
            @Override
            public int compare(Object[] a, Object[] b) {
                return ((LocalDate) a[0]).compareTo((LocalDate) b[0]);
            }
        });
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (Object[] o : buf) {
            if (out.size() >= 4) {
                break;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> m = (Map<String, Object>) o[1];
            out.add(m);
        }
        return out;
    }

    /**
     * Jejak perubahan dokumen terbaru.
     *
     * <p>Jejak hanya pernah mencatat {@code Create}, {@code Revision},
     * {@code Status}, dan (sejak 23 Sep 2026) {@code Review}. Gambar acuan
     * menyebut "Overdue" sebagai salah satu aksi - itu keadaan TERHITUNG, bukan
     * peristiwa, jadi tempatnya di kartu keranjang jatuh tempo, bukan di linimasa.
     * Tidak ada kosakata aksi yang dikarang di sini.
     */
    private List<Map<String, Object>> aktivitasTerbaru() {
        Map<Long, BlimsMasterItem> indukDoc = new LinkedHashMap<Long, BlimsMasterItem>();
        for (BlimsMasterItem d : all("QMS_DOC")) {
            indukDoc.put(d.getId(), d);
        }
        for (BlimsMasterItem d : all("QMS_INDUK")) {
            indukDoc.put(d.getId(), d);
        }

        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        for (String logModule : new String[]{"QMS_DOCLOG", "QMS_INDUKLOG"}) {
            for (BlimsMasterItem l : all(logModule)) {
                BlimsMasterItem induk = indukDoc.get(l.getParentId());
                if (induk == null) {
                    continue;
                }
                String aksi = nz(l.getName());
                Map<String, Object> m = new LinkedHashMap<String, Object>();
                m.put("code", nz(induk.getCode()));
                m.put("title", nz(induk.getName()));
                m.put("action", "Revision".equalsIgnoreCase(aksi) ? "Revised"
                        : "Create".equalsIgnoreCase(aksi) ? "Dibuat"
                        : "Review".equalsIgnoreCase(aksi) ? "Tgl kaji ulang"
                        : aksi);
                m.put("tone", "Revision".equalsIgnoreCase(aksi) ? "warn"
                        : "Create".equalsIgnoreCase(aksi) ? "ok" : "mute");
                m.put("at", nz(l.getC2()));
                m.put("href", "QMS_DOC".equals(induk.getModule())
                        ? "/qms/docs/detail/" + induk.getId() : "/qms/induk/" + induk.getId());
                out.add(m);
            }
        }
        out.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                return String.valueOf(b.get("at")).compareTo(String.valueOf(a.get("at")));
            }
        });
        return out.size() > 8 ? out.subList(0, 8) : out;
    }

    /* ============================================== Tab 2: Alat & Kalibrasi */

    /**
     * Seluruh perhitungan jatuh tempo diambil dari
     * {@code BlimsMntController.tempo()} lewat {@code ringkasSemua()} - nol
     * aritmetika tanggal ditulis di sini, dan labelnya ("Kedaluwarsa 12 hari",
     * "23 hari lagi") sudah berbahasa Indonesia dari sana.
     */
    void alat(Model model) {
        List<Map<String, Object>> rk = this.mnt.ringkasSemua();
        int total = 0;
        int aktif = 0;
        int due30 = 0;
        int overdue = 0;
        int belum = 0;
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();

        for (Map<String, Object> r : rk) {
            total++;
            Object t = r.get("calTempo");
            String kelas = "belum";
            if (t instanceof Map) {
                kelas = String.valueOf(((Map<?, ?>) t).get("kelas"));
            }
            if ("over".equals(kelas)) {
                overdue++;
            } else if ("kritis".equals(kelas) || "segera".equals(kelas)) {
                due30++;
            } else if ("aman".equals(kelas)) {
                aktif++;
            } else {
                belum++;
            }
            rows.add(r);
        }

        rows.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                Long x = sisa(a);
                Long y = sisa(b);
                if (x == null && y == null) { return 0; }
                if (x == null) { return 1; }
                if (y == null) { return -1; }
                return x.compareTo(y);
            }

            private Long sisa(Map<String, Object> r) {
                Object t = r.get("calTempo");
                if (!(t instanceof Map)) { return null; }
                Object s = ((Map<?, ?>) t).get("sisa");
                return s instanceof Number ? Long.valueOf(((Number) s).longValue()) : null;
            }
        });

        Map<String, Object> kpi = new LinkedHashMap<String, Object>();
        kpi.put("total", Integer.valueOf(total));
        kpi.put("aktif", Integer.valueOf(aktif));
        kpi.put("due30", Integer.valueOf(due30));
        kpi.put("overdue", Integer.valueOf(overdue));
        kpi.put("belum", Integer.valueOf(belum));
        model.addAttribute("eqKpi", kpi);
        model.addAttribute("eqRows", rows.size() > 25 ? rows.subList(0, 25) : rows);
        model.addAttribute("eqTotalRows", Integer.valueOf(rows.size()));
    }

    /* ======================================= Tab 3: Kompetensi & Sertifikat */

    void personel(Model model, LocalDate today) {
        Map<Long, BlimsMasterItem> orang = new LinkedHashMap<Long, BlimsMasterItem>();
        int analis = 0;
        for (BlimsMasterItem p : all("MPS_PERSON")) {
            orang.put(p.getId(), p);
            if (BlimsQmsController.isAny(p.getStatus(), "Active", "Aktif", "")) {
                analis++;
            }
        }

        int valid = 0;
        int due60 = 0;
        int expired = 0;
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        LocalDate horizon = today.plusDays(HORIZON_SERTIFIKAT);

        for (BlimsMasterItem c : all("QMS_PERSONCERT")) {
            if (BlimsQmsController.isAny(c.getStatus(), "Dicabut")) {
                continue;
            }
            LocalDate exp = BlimsQmsController.date(c.getC4());
            String badge;
            String tone;
            Long sisa = null;
            if (exp == null) {
                badge = "Tanpa masa berlaku";
                tone = "mute";
            } else {
                sisa = Long.valueOf(java.time.temporal.ChronoUnit.DAYS.between(today, exp));
                if (exp.isBefore(today)) {
                    expired++;
                    badge = "Kedaluwarsa " + Math.abs(sisa.longValue()) + " hari";
                    tone = "bad";
                } else if (!exp.isAfter(horizon)) {
                    due60++;
                    badge = sisa.longValue() + " hari lagi";
                    tone = "warn";
                } else {
                    valid++;
                    badge = sisa.longValue() + " hari lagi";
                    tone = "ok";
                }
            }
            BlimsMasterItem pr = orang.get(c.getParentId());
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("id", c.getId());
            m.put("person", pr == null ? "(personel terhapus)" : nz(pr.getName()));
            m.put("emp", pr == null ? "" : nz(pr.getCode()));
            m.put("personId", pr == null ? null : pr.getId());
            m.put("jenis", nz(c.getC1()));
            m.put("nomor", nz(c.getCode()));
            m.put("judul", nz(c.getName()));
            m.put("penerbit", nz(c.getC2()));
            m.put("terbit", nz(c.getC3()));
            m.put("expiry", exp == null ? "" : exp.format(F_TGL_ID));
            m.put("sisa", sisa);
            m.put("badge", badge);
            m.put("tone", tone);
            rows.add(m);
        }

        rows.sort(new Comparator<Map<String, Object>>() {
            @Override
            public int compare(Map<String, Object> a, Map<String, Object> b) {
                Long x = (Long) a.get("sisa");
                Long y = (Long) b.get("sisa");
                if (x == null && y == null) { return 0; }
                if (x == null) { return 1; }
                if (y == null) { return -1; }
                return x.compareTo(y);
            }
        });

        Map<String, Object> kpi = new LinkedHashMap<String, Object>();
        kpi.put("analis", Integer.valueOf(analis));
        kpi.put("valid", Integer.valueOf(valid));
        kpi.put("due60", Integer.valueOf(due60));
        kpi.put("expired", Integer.valueOf(expired));
        kpi.put("horizon", Integer.valueOf(HORIZON_SERTIFIKAT));
        model.addAttribute("hrKpi", kpi);
        model.addAttribute("hrCerts", rows.size() > 25 ? rows.subList(0, 25) : rows);
        model.addAttribute("hrTotalCerts", Integer.valueOf(rows.size()));
        /* Otorisasi & penilaian kompetensi memakai horizon 90 hari yang sudah jadi
           standar QMS - sengaja berbeda dari 60 hari sertifikat, dan disebutkan
           pada sub-label kartunya. */
        model.addAttribute("hrAlerts", this.qms.competencyAlerts(today));
    }

    /* ======================================= Tab 4: Kepuasan Pelanggan */

    /**
     * Indeks kepuasan pelanggan. Selama modul Customer Related belum menerbitkan
     * agregatnya, tab ini menampilkan empty state - BUKAN angka contoh. Menanam
     * 4,51 di kode berarti layar yang terlihat benar padahal tidak membaca apa pun.
     */
    void pelanggan(Model model) {
        model.addAttribute("csat", BlimsQmsCsat.indeksTerkini(this.svc));
    }

    /* ================================== Ringkasan: QMS Control Center (28 Sep 2026) */

    /** Palet irisan donut/batang Control Center - urutan tetap supaya warna tidak melompat. */
    private static final String[] PALET = {
        "#0e9384", "#2563eb", "#d97706", "#c02626", "#7c3aed", "#0891b2", "#65a30d", "#9aa8a4",
    };

    private static final String[] BULAN_PENDEK = {
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des",
    };

    /**
     * Grafik Ringkasan dashboard QMS mengikuti contoh "QMS Control Center" dari
     * CAA (baris DASHBOARD pada REVISI B-LIMS.xlsx).
     *
     * <p>Setiap angka dihitung dari data yang tersimpan - sama dengan prinsip tab
     * lain. Panel contoh yang TIDAK punya sumber data di LIMS (skor "QMS
     * Readiness" dan kesiapan per klausul ISO/IEC 17025) sengaja tidak dibuat:
     * persentase karangan di dashboard mutu lebih berbahaya daripada panel
     * yang tidak ada.
     *
     * <p>Donut dokumen, status kalibrasi, dan indeks kepuasan memakai ulang
     * {@link #dokumen}, {@link #alat}, dan {@link #pelanggan} supaya angkanya
     * persis sama dengan tab rinciannya.
     */
    void kendali(Model model, LocalDate today) {
        dokumen(model, today, "");
        alat(model);
        pelanggan(model);

        Map<String, Object> cc = new LinkedHashMap<String, Object>();

        /* --- 1. Tren aktivitas QMS per bulan, tahun berjalan (dari jejak log) --- */
        int tahun = today.getYear();
        String[][] seri = {
            {"Dokumen",          "QMS_DOCLOG,QMS_INDUKLOG,QMS_FORMLOG,QMS_RECLOG"},
            {"Audit",            "QMS_AUDITLOG,QMS_EXTAUDITLOG"},
            {"Kalibrasi",        "MNT_CAL"},
            {"Survei Pelanggan", "QMS_SURVEYLOG"},
        };
        List<Map<String, Object>> tren = new ArrayList<Map<String, Object>>();
        int trenTotal = 0;
        for (int i = 0; i < seri.length; i++) {
            int[] perBulan = new int[12];
            for (String module : seri[i][1].split(",")) {
                for (BlimsMasterItem it : all(module)) {
                    /* jejak log menyimpan waktu di c2; kalibrasi menyimpan tanggal mulai di c1 */
                    LocalDate d = BlimsQmsController.date("MNT_CAL".equals(module) ? it.getC1() : it.getC2());
                    if (d != null && d.getYear() == tahun) {
                        perBulan[d.getMonthValue() - 1]++;
                        trenTotal++;
                    }
                }
            }
            List<Integer> data = new ArrayList<Integer>();
            for (int b = 0; b < today.getMonthValue(); b++) {
                data.add(Integer.valueOf(perBulan[b]));
            }
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("label", seri[i][0]);
            m.put("data", data);
            m.put("color", PALET[i]);
            tren.add(m);
        }
        List<String> bulan = new ArrayList<String>();
        for (int b = 0; b < today.getMonthValue(); b++) {
            bulan.add(BULAN_PENDEK[b]);
        }
        cc.put("tahun", Integer.valueOf(tahun));
        cc.put("bulan", bulan);
        cc.put("tren", tren);
        cc.put("trenTotal", Integer.valueOf(trenTotal));

        /* --- 2. Audit & temuan --- */
        List<Map<String, Object>> audit = new ArrayList<Map<String, Object>>();
        String[][] jenisAudit = {{"Audit Internal", "QMS_AUDIT"}, {"Audit Eksternal", "QMS_EXTAUDIT"}};
        int auditTotal = 0;
        for (String[] ja : jenisAudit) {
            int rencana = 0;
            int jalan = 0;
            int selesai = 0;
            for (BlimsMasterItem a : all(ja[1])) {
                String st = nz(a.getStatus());
                if (BlimsQmsController.isAny(st, "Completed", "Closed", "Selesai", "Done")) {
                    selesai++;
                } else if (BlimsQmsController.isAny(st, "In Progress", "Ongoing", "Berjalan")) {
                    jalan++;
                } else {
                    rencana++;
                }
            }
            auditTotal += rencana + jalan + selesai;
            Map<String, Object> m = new LinkedHashMap<String, Object>();
            m.put("label", ja[0]);
            m.put("rencana", Integer.valueOf(rencana));
            m.put("jalan", Integer.valueOf(jalan));
            m.put("selesai", Integer.valueOf(selesai));
            audit.add(m);
        }
        cc.put("audit", audit);
        cc.put("auditTotal", Integer.valueOf(auditTotal));

        /* status temuan disimpan di c4 (Open / Closed / ...), sama untuk internal & eksternal */
        Map<String, Integer> temuan = new LinkedHashMap<String, Integer>();
        for (String module : new String[]{"QMS_FINDING", "QMS_EXTFINDING"}) {
            for (BlimsMasterItem f : all(module)) {
                String st = nz(f.getC4());
                tambah(temuan, st.isEmpty() ? "Open" : st);
            }
        }
        cc.put("temuan", keIrisan(temuan, 8));

        /* --- 3. Personel & pelatihan --- */
        int personel = 0;
        for (BlimsMasterItem p : all("MPS_PERSON")) {
            if (BlimsQmsController.isAny(p.getStatus(), "Active", "Aktif", "")) {
                personel++;
            }
        }
        Map<String, Integer> pelatihan = new LinkedHashMap<String, Integer>();
        for (BlimsMasterItem t : all("QMS_TRAINING")) {
            String st = nz(t.getStatus());
            tambah(pelatihan, st.isEmpty() ? "Planned" : st);
        }
        cc.put("personel", Integer.valueOf(personel));
        cc.put("kompetensi", Integer.valueOf(all("QMS_COMPETENCY").size()));
        cc.put("pelatihan", keIrisan(pelatihan, 6));

        /* --- 4. Metode & standar: Metode Uji per jenis (c1) --- */
        Map<String, Integer> metode = new LinkedHashMap<String, Integer>();
        for (BlimsMasterItem m : all("QMS_METODE")) {
            if (BlimsQmsController.isAny(m.getStatus(), "Withdrawn", "Ditarik", "Obsolete")) {
                continue;
            }
            String j = nz(m.getC1());
            tambah(metode, j.isEmpty() ? "Lainnya" : j);
        }
        cc.put("metode", keIrisan(metode, 6));
        cc.put("acuan", Integer.valueOf(all("QMS_ACUAN").size()));
        cc.put("vv", Integer.valueOf(all("QMS_PARAMREG").size()));

        /* --- 5. Uji Banding / Uji Profisiensi: folder kategori teratas --- */
        Map<String, Integer> pt = new LinkedHashMap<String, Integer>();
        for (BlimsMasterItem f : all("QMS_PTFOLDER")) {
            if (f.getParentId() != null) {
                continue;
            }
            String j = nz(f.getC1());
            tambah(pt, "UB".equalsIgnoreCase(j) ? "Uji Banding"
                    : "UP".equalsIgnoreCase(j) ? "Uji Profisiensi" : (j.isEmpty() ? "Lainnya" : j));
        }
        cc.put("pt", keIrisan(pt, 6));
        cc.put("ptPeserta", Integer.valueOf(all("QMS_PTPESERTA").size()));

        /* --- 6. Vendor: dokumen per status --- */
        Map<String, Integer> vendor = new LinkedHashMap<String, Integer>();
        for (BlimsMasterItem d : all("QMS_VENDORDOC")) {
            String st = nz(d.getStatus());
            tambah(vendor, st.isEmpty() ? "Active" : st);
        }
        cc.put("vendorDocs", keIrisan(vendor, 6));
        cc.put("vendor", Integer.valueOf(all("QMS_VENDOR").size()));
        cc.put("subkon", Integer.valueOf(all("QMS_SUBKROW").size()));

        /* --- 7. Kaji Ulang Manajemen --- */
        Map<String, Integer> kum = new LinkedHashMap<String, Integer>();
        for (BlimsMasterItem k : all("QMS_KUM")) {
            String st = nz(k.getStatus());
            tambah(kum, st.isEmpty() ? "Draft" : st);
        }
        cc.put("kum", keIrisan(kum, 6));
        cc.put("kumAgenda", Integer.valueOf(all("QMS_KUMAGENDA").size()));

        model.addAttribute("cc", cc);
    }

    private static void tambah(Map<String, Integer> m, String k) {
        Integer n = m.get(k);
        m.put(k, Integer.valueOf(n == null ? 1 : n.intValue() + 1));
    }

    /**
     * Peta hitungan -> irisan grafik, diurutkan terbanyak dulu. Sisa di luar
     * {@code maks} digabung jadi "Lainnya" supaya donut tidak jadi pelangi
     * tipis-tipis yang tak terbaca. Diekstrak {@code static} supaya bisa diuji.
     */
    static List<Map<String, Object>> keIrisan(Map<String, Integer> hitung, int maks) {
        List<Map.Entry<String, Integer>> urut = new ArrayList<Map.Entry<String, Integer>>(hitung.entrySet());
        urut.sort(new Comparator<Map.Entry<String, Integer>>() {
            @Override
            public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) {
                return b.getValue().compareTo(a.getValue());
            }
        });
        boolean muat = urut.size() <= maks;
        List<Map<String, Object>> out = new ArrayList<Map<String, Object>>();
        int lain = 0;
        for (Map.Entry<String, Integer> e : urut) {
            if (muat || out.size() < maks - 1) {
                out.add(irisan(e.getKey(), e.getValue().intValue(), PALET[out.size() % PALET.length]));
            } else {
                lain += e.getValue().intValue();
            }
        }
        if (lain > 0) {
            out.add(irisan("Lainnya", lain, "#9aa8a4"));
        }
        return out;
    }
}
