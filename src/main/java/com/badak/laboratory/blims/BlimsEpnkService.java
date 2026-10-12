package com.badak.laboratory.blims;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * PO Pembelian Nilai Kecil (PNK) dari aplikasi ePNK - HANYA BACA (epnk-12okt).
 *
 * <p>ePNK sendiri butuh login (form terenkripsi RSA), tetapi PO yang sudah terbit di ePNK
 * di-interface ke EBS dengan nomor {@code PNK…} dan komentar
 * {@code [EPNK PO No=PNK260472][RFQ No=26PNQ100012]}. Data EBS itu disalin Airbyte ke DWH
 * ClickHouse procurement ({@code SCM.EBSRO_PTB_PO_HEADER_V2} + {@code SCM.EBSRO_PTB_PO_ITEM_V}),
 * jadi modul inventory membacanya dari sana lewat HTTP 8123. Tidak ada operasi tulis.
 *
 * <p>Yang TIDAK tersedia di sumber ini: permintaan/RFQ PNK yang belum jadi PO, peminta/departemen,
 * kuantitas per baris, dan tautan PO ke PR. Pencocokan ke bahan lab karena itu lewat nomor PNK
 * yang dicatat di tindak lanjut, atau kemiripan nama bahan dengan deskripsi item PO.
 *
 * <p>Tabel item dari Airbyte berisi baris kembar (per sinkron) - diringkas per PO_LINE_ID.
 * Hasil di-cache {@link #CACHE_MENIT} menit; bila kueri gagal, cache lama tetap dipakai.
 */
@Service
public class BlimsEpnkService {

    private static final Logger log = LoggerFactory.getLogger(BlimsEpnkService.class);
    static final int CACHE_MENIT = 10;

    private final ObjectMapper json = new ObjectMapper();

    @Value("${blims.epnk.enabled:true}")
    private boolean aktif;
    @Value("${blims.epnk.clickhouse.url:http://10.10.1.200:8123/}")
    private String url;
    @Value("${blims.epnk.clickhouse.user:default}")
    private String user;
    @Value("${blims.epnk.clickhouse.password:}")
    private String password;
    /** PO yang dibaca: sejak 1 Januari (tahun ini - sejakTahun) */
    @Value("${blims.epnk.since-years:1}")
    private int sejakTahun;

    private volatile List<Map<String, Object>> cache = Collections.emptyList();
    private volatile LocalDateTime diambil;
    private volatile String galat;

    /** status untuk ditampilkan: kapan terakhir diambil, galat terakhir, sumber */
    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("aktif", aktif && !password.isEmpty());
        m.put("diambil", diambil == null ? "" : diambil.toString().replace('T', ' ').substring(0, 16));
        m.put("galat", galat == null ? "" : galat);
        m.put("baris", cache.size());
        m.put("sejak", (LocalDate.now().getYear() - sejakTahun) + "-01-01");
        return m;
    }

    /**
     * Seluruh baris item PO PNK (satu map per baris PO), terbaru dulu. Kunci: no, tgl, status,
     * vendor, nilai, mu, buyer, rfq, janji, batal, kode, des, harga, sat.
     */
    public List<Map<String, Object>> baris() {
        if (!aktif || password.isEmpty()) return Collections.emptyList();
        if (diambil == null) {
            synchronized (this) {                    /* pertama kali: tunggu (~4 dtk, ±20 rb baris) */
                if (diambil == null) segarkan();
            }
        } else if (diambil.plusMinutes(CACHE_MENIT).isBefore(LocalDateTime.now()) && !menyegarkan) {
            /* sesudahnya: halaman langsung memakai cache lama, pembaruan jalan di belakang */
            menyegarkan = true;
            Thread t = new Thread(() -> {
                try { segarkan(); } finally { menyegarkan = false; }
            }, "epnk-segarkan");
            t.setDaemon(true);
            t.start();
        }
        return cache;
    }

    private volatile boolean menyegarkan;

    private synchronized void segarkan() {
        try {
            cache = Collections.unmodifiableList(ambil());
            galat = null;
        } catch (Exception e) {
            galat = e.getClass().getSimpleName() + ": " + e.getMessage();
            log.warn("ePNK: gagal membaca PO PNK dari ClickHouse - {}", galat);
        }
        diambil = LocalDateTime.now();       /* gagal pun ditunda CACHE_MENIT, supaya halaman tidak lambat */
    }

    private List<Map<String, Object>> ambil() throws Exception {
        String sejak = (LocalDate.now().getYear() - Math.max(0, sejakTahun)) + "-01-01";
        String sql = "SELECT h.PO_NUMBER AS no, substring(ifNull(h.PO_CREATION_DATE,''),1,10) AS tgl,"
                + " ifNull(h.PO_STATUS,'') AS status, ifNull(h.VENDOR_NAME,'') AS vendor,"
                + " toFloat64(ifNull(h.PO_AMOUNT,0)) AS nilai, ifNull(h.CURRENCY_CODE,'') AS mu,"
                + " ifNull(h.PO_BUYER_NAME,'') AS buyer,"
                + " extract(ifNull(h.PO_COMMENTS,''), 'RFQ No=([^\\\\]]+)') AS rfq,"
                + " substring(ifNull(h.LATEST_PROM_DEL,''),1,10) AS janji, ifNull(h.CANCEL_FLAG,'') AS batal,"
                + " ifNull(i.kode,'') AS kode, ifNull(i.des,'') AS des, toFloat64(ifNull(i.harga,0)) AS harga,"
                + " ifNull(i.sat,'') AS sat"
                + " FROM (SELECT PO_HEADER_ID, PO_NUMBER, PO_CREATION_DATE, PO_STATUS, VENDOR_NAME, PO_AMOUNT,"
                + "   CURRENCY_CODE, PO_BUYER_NAME, PO_COMMENTS, LATEST_PROM_DEL, CANCEL_FLAG"
                + "   FROM SCM.EBSRO_PTB_PO_HEADER_V2 FINAL"
                + "   WHERE PO_NUMBER LIKE 'PNK%' AND PO_CREATION_DATE >= '" + sejak + "') h"
                + " LEFT JOIN (SELECT PO_HEADER_ID, PO_LINE_ID, any(ITEM_CODE) AS kode, any(ITEM_DESCRIPTION) AS des,"
                + "   any(UNIT_PRICE) AS harga, any(UNIT_MEAS_LOOKUP_CODE) AS sat"
                + "   FROM SCM.EBSRO_PTB_PO_ITEM_V WHERE PO_NO LIKE 'PNK%' AND ifNull(CANCEL_FLAG,'N') != 'Y'"
                + "   GROUP BY PO_HEADER_ID, PO_LINE_ID) i ON i.PO_HEADER_ID = h.PO_HEADER_ID"
                + " ORDER BY tgl DESC, no DESC, i.PO_LINE_ID"
                + " FORMAT JSONEachRow";
        List<Map<String, Object>> out = new ArrayList<>();
        for (JsonNode n : kueri(sql)) {
            Map<String, Object> m = new LinkedHashMap<>();
            for (String k : new String[]{"no", "tgl", "status", "vendor", "mu", "buyer", "rfq", "janji", "batal",
                    "kode", "des", "sat"}) {
                m.put(k, n.path(k).asText(""));
            }
            m.put("nilai", n.path("nilai").asDouble(0d));
            m.put("harga", n.path("harga").asDouble(0d));
            m.put("_n", normal(n.path("kode").asText("") + " " + n.path("des").asText("")));   /* untuk pencarian cepat */
            out.add(m);
        }
        log.info("ePNK: {} baris item PO PNK sejak {} dibaca dari ClickHouse", out.size(), sejak);
        return out;
    }

    /** jalankan satu SELECT ... FORMAT JSONEachRow di DWH ClickHouse (hanya-baca) */
    List<JsonNode> kueri(String sql) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(5000);
        c.setReadTimeout(30000);
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setRequestProperty("Authorization", "Basic " + Base64.getEncoder()
                .encodeToString((user + ":" + password).getBytes(StandardCharsets.UTF_8)));
        c.setRequestProperty("X-ClickHouse-Format", "JSONEachRow");
        try (OutputStream o = c.getOutputStream()) {
            o.write(sql.getBytes(StandardCharsets.UTF_8));
        }
        int kode = c.getResponseCode();
        String isi = baca(kode >= 400 ? c.getErrorStream() : c.getInputStream());
        if (kode != 200) {
            throw new IllegalStateException("HTTP " + kode + " " + isi.substring(0, Math.min(200, isi.length())));
        }
        List<JsonNode> out = new ArrayList<>();
        for (String baris : isi.split("\n")) {
            if (!baris.trim().isEmpty()) out.add(json.readTree(baris));
        }
        return out;
    }

    /* ==================================================================
       pegawai-hcm-12okt: data pegawai HCM (HCS_MST_EMPL_V) dari DWH yang sama.
       Dipakai Stock Out / Return bila nomor pekerja tidak ada di Manpower maupun
       LDAP (hanya 405 dari 1.009 akun LDAP yang berisi badgeUser).
       ================================================================== */
    private volatile Map<String, Map<String, String>> pegawai = Collections.emptyMap();
    private volatile LocalDateTime pegawaiDiambil;

    /** nama & jabatan dari nomor pegawai (EMPL_ID); null bila tidak ada / DWH tidak terjangkau */
    public Map<String, String> pegawai(String no) {
        String k = no == null ? "" : no.trim();
        if (k.isEmpty() || !aktif || password.isEmpty()) return null;
        synchronized (this) {
            boolean basi = pegawaiDiambil == null || pegawaiDiambil.plusHours(6).isBefore(LocalDateTime.now())
                    || (!pegawai.containsKey(k) && pegawaiDiambil.plusMinutes(CACHE_MENIT).isBefore(LocalDateTime.now()));
            if (basi) {
                try {
                    Map<String, Map<String, String>> baru = new java.util.HashMap<>();
                    for (JsonNode n : kueri("SELECT toString(EMPL_ID) AS id, any(EMPL_NAME) AS nama,"
                            + " any(POS_TITLE) AS jabatan, any(SECTION_DESC) AS seksi"
                            + " FROM HCM.HCS_MST_EMPL_V GROUP BY id FORMAT JSONEachRow")) {
                        Map<String, String> m = new LinkedHashMap<>();
                        m.put("nama", n.path("nama").asText(""));
                        m.put("jabatan", n.path("jabatan").asText(""));
                        m.put("seksi", n.path("seksi").asText(""));
                        baru.put(n.path("id").asText(""), m);
                    }
                    pegawai = baru;
                    log.info("HCM: {} pegawai dibaca dari ClickHouse", baru.size());
                } catch (Exception e) {
                    log.warn("HCM: gagal membaca pegawai dari ClickHouse - {}", e.getMessage());
                }
                pegawaiDiambil = LocalDateTime.now();
            }
        }
        return pegawai.get(k);
    }

    private static String baca(InputStream in) throws java.io.IOException {
        if (in == null) return "";
        try (InputStream i = in) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = i.read(buf)) > 0) b.write(buf, 0, n);
            return new String(b.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /* ==================================================================
       pencocokan ke bahan lab
       ================================================================== */

    /** huruf kecil + hanya huruf/angka; "1,10-Phenanthroline" -> "110phenanthroline" */
    static String normal(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char ch : s.toLowerCase(Locale.ROOT).toCharArray()) {
            if (Character.isLetterOrDigit(ch)) b.append(ch);
        }
        return b.toString();
    }

    /** nomor PO PNK di dalam teks tindak lanjut, mis. "PNK260330" atau "pnk 260330" -> PNK260330 */
    static List<String> nomorPnk(String teks) {
        List<String> out = new ArrayList<>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)PNK\\s*-?\\s*(\\d{6,})").matcher(teks == null ? "" : teks);
        while (m.find()) out.add("PNK" + m.group(1));
        return out;
    }

    /**
     * Baris PO yang cocok dengan satu bahan. Pasti: nomor PNK yang dicatat di tindak lanjut
     * bahan itu. Kemungkinan: nama bahan (min. 6 huruf/angka) termuat di deskripsi item PO.
     * Setiap hasil diberi kunci "cocok" = "PNK" atau "Nama".
     */
    public List<Map<String, Object>> cocokkan(String namaBahan, String catatanPnk, List<Map<String, Object>> semua) {
        List<String> nomor = nomorPnk(catatanPnk);
        String nama = normal(namaBahan);
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : semua) {
            String alasan = null;
            if (nomor.contains(String.valueOf(r.get("no")).toUpperCase(Locale.ROOT))) alasan = "PNK";
            else if (nama.length() >= 6 && String.valueOf(r.get("_n")).contains(nama)) alasan = "Nama";
            if (alasan == null) continue;
            Map<String, Object> m = tampil(r);
            m.put("cocok", alasan);
            out.add(m);
        }
        return out;
    }

    /** salinan baris tanpa kunci internal */
    static Map<String, Object> tampil(Map<String, Object> r) {
        Map<String, Object> m = new LinkedHashMap<>(r);
        m.remove("_n");
        return m;
    }

    /** pencarian bebas (no PO, RFQ, vendor, kode/deskripsi item), maksimal {@code batas} baris */
    public List<Map<String, Object>> cari(String q, int batas) {
        String[] kata = q == null ? new String[0] : q.trim().toLowerCase(Locale.ROOT).split("\\s+");
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> r : baris()) {
            String teks = String.valueOf(r.get("_n")) + " " + normal(String.valueOf(r.get("no")) + " "
                    + r.get("rfq") + " " + r.get("vendor"));
            boolean ok = true;
            for (String k : kata) {
                String kn = normal(k);
                if (!kn.isEmpty() && !teks.contains(kn)) { ok = false; break; }
            }
            if (!ok) continue;
            out.add(tampil(r));
            if (out.size() >= batas) break;
        }
        return out;
    }
}
