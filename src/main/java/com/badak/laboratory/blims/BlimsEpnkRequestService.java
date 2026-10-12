package com.badak.laboratory.blims;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * PNK Request dari ePNK - HANYA BACA (pnk-request-12okt).
 *
 * <p>Sumber: view {@code EPNK_RO.EP_PNK_REQUEST_LAB_V} di Oracle ELLPRD (akun read-only
 * {@code epnk_ro} dari pemilik ePNK). View ini sudah dibatasi untuk seksi
 * Laboratory &amp; Environment Control - isinya sama dengan layar "PNK Request"
 * (pa010list.do) di ePNK. Modul inventory hanya menampilkan; membuat/menyetujui PNK
 * tetap di ePNK.
 *
 * <p>Seluruh view kecil (±1.000 baris), jadi dibaca utuh dan di-cache
 * {@link #CACHE_MENIT} menit; penyaringan dilakukan di aplikasi. Bila ELLPRD tidak
 * terjangkau, cache lama tetap dipakai dan galatnya ditampilkan.
 *
 * <p>JEBAKAN: driver thin wajib {@code oracle.jdbc.timezoneAsRegion=false}, kalau tidak
 * login ELLPRD gagal ORA-01882 (timezone region not found).
 */
@Service
public class BlimsEpnkRequestService {

    private static final Logger log = LoggerFactory.getLogger(BlimsEpnkRequestService.class);
    static final int CACHE_MENIT = 5;
    static final String VIEW = "EPNK_RO.EP_PNK_REQUEST_LAB_V";

    @Value("${blims.epnk.ora.url:jdbc:oracle:thin:@10.10.217.252:1521:ELLPRD}")
    private String url;
    @Value("${blims.epnk.ora.user:epnk_ro}")
    private String user;
    @Value("${blims.epnk.ora.password:}")
    private String password;

    private volatile List<Map<String, Object>> cache = Collections.emptyList();
    private volatile LocalDateTime diambil;
    private volatile String galat;

    public boolean aktif() {
        return !password.isEmpty();
    }

    public Map<String, Object> status() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("aktif", aktif());
        m.put("diambil", diambil == null ? "" : diambil.toString().replace('T', ' ').substring(0, 16));
        m.put("galat", galat == null ? "" : galat);
        m.put("baris", cache.size());
        return m;
    }

    /** seluruh baris view, terbaru dulu; kunci = nama kolom view (huruf besar) */
    public synchronized List<Map<String, Object>> semua() {
        if (!aktif()) return Collections.emptyList();
        if (diambil != null && diambil.plusMinutes(CACHE_MENIT).isAfter(LocalDateTime.now())) return cache;
        try {
            cache = Collections.unmodifiableList(ambil());
            galat = null;
        } catch (Exception e) {
            galat = e.getClass().getSimpleName() + ": " + e.getMessage();
            log.warn("ePNK request: gagal membaca {} - {}", VIEW, galat);
        }
        diambil = LocalDateTime.now();
        return cache;
    }

    private List<Map<String, Object>> ambil() throws Exception {
        Properties p = new Properties();
        p.setProperty("user", user);
        p.setProperty("password", password);
        p.setProperty("oracle.jdbc.timezoneAsRegion", "false");
        p.setProperty("oracle.net.CONNECT_TIMEOUT", "8000");
        p.setProperty("oracle.jdbc.ReadTimeout", "30000");
        List<Map<String, Object>> out = new ArrayList<>();
        try (Connection c = DriverManager.getConnection(url, p)) {
            c.setReadOnly(true);
            try (Statement st = c.createStatement();
                 ResultSet r = st.executeQuery("SELECT * FROM " + VIEW + " ORDER BY CREATE_DATE DESC, PNR_REF DESC")) {
                ResultSetMetaData md = r.getMetaData();
                while (r.next()) {
                    Map<String, Object> m = new LinkedHashMap<>();
                    for (int i = 1; i <= md.getColumnCount(); i++) {
                        Object v = r.getObject(i);
                        if (v instanceof Timestamp) v = ((Timestamp) v).toLocalDateTime();
                        else if (v != null && !(v instanceof Number)) v = String.valueOf(v).trim();
                        m.put(md.getColumnLabel(i).toUpperCase(Locale.ROOT), v);
                    }
                    out.add(m);
                }
            }
        }
        log.info("ePNK request: {} baris dibaca dari {}", out.size(), VIEW);
        return out;
    }
}
