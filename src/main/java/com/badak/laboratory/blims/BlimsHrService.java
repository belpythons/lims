package com.badak.laboratory.blims;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.Collections;

/**
 * Akses data kepegawaian Oracle HR untuk module BLIMS.
 *
 * SUMBER DATA — dua hal berbeda, jangan tertukar:
 *   - LDAP  : HANYA untuk login/autentikasi karyawan.
 *   - Oracle: untuk data karyawan, jabatan, dan hierarki atasan — yang dipakai
 *             untuk hak akses, alur approval, dan penentuan pengganti.
 *   (Dikonfirmasi client 30 Juli 2026.)
 *
 * View-nya {@code HR_USER.PS_EMPL_ACTV_SIMPLE_V} (prefix PS_ = PeopleSoft),
 * berisi 577 karyawan aktif dengan kolom:
 * EMPL_ID, EMPL_NAME, DEPT_ID, DEPT_DESC, SECTION_ID, SECTION_DESC,
 * POS_ID, POS_DESC, <b>POS_REPORT_TO</b>, EMAIL.
 *
 * {@code POS_REPORT_TO} berisi POS_ID jabatan atasan — inilah kunci alur approval
 * dan penentuan pengganti, bukan sekadar daftar nama.
 *
 * KENAPA SERVICE BARU, bukan menambah ke {@code HrEmployeeService}:
 * service lama dipakai {@code UserSettingsController} dan {@code LabApiController}
 * (keduanya di luar /blims dan diblokir BlimsOnlyFilter). Dibiarkan apa adanya
 * supaya tidak ada risiko mengubah perilaku yang sudah ada; service ini hanya
 * MEMBACA, dengan kolom yang lebih lengkap.
 *
 * CATATAN KEGAGALAN SENYAP: pool Oracle disetel
 * {@code initialization-fail-timeout=-1} dan {@code minimum-idle=0}, jadi aplikasi
 * tetap start walau Oracle mati. Karena itu kelas ini TIDAK menelan error diam-diam
 * — {@link #diagnosa()} melaporkan pesan aslinya supaya bisa dibedakan antara
 * "tidak ada data" dan "koneksinya bermasalah".
 *
 * Oracle di sini 11g Express, jadi paginasi memakai pola ROWNUM bersarang
 * (tidak ada OFFSET/FETCH).
 */
@Service
public class BlimsHrService {

    private static final Logger log = LoggerFactory.getLogger(BlimsHrService.class);

    static final String VIEW = "HR_USER.PS_EMPL_ACTV_SIMPLE_V";

    /** kolom dasar + nama & jabatan atasan hasil resolusi POS_REPORT_TO */
    private static final String SELECT_KOLOM =
            "  e.empl_id, e.empl_name, e.dept_id, e.dept_desc, e.section_id, e.section_desc,\n"
          + "  e.pos_id, e.pos_desc, e.pos_report_to, e.email,\n"
          + "  (SELECT MIN(s.empl_name) FROM " + VIEW + " s WHERE s.pos_id = e.pos_report_to) AS atasan_nama,\n"
          + "  (SELECT MIN(s.pos_desc)  FROM " + VIEW + " s WHERE s.pos_id = e.pos_report_to) AS atasan_pos\n";

    private static final String WHERE_CARI =
            " WHERE UPPER(e.empl_id) LIKE UPPER(?) OR UPPER(e.empl_name) LIKE UPPER(?)"
          + " OR UPPER(e.dept_desc) LIKE UPPER(?) OR UPPER(e.section_desc) LIKE UPPER(?)"
          + " OR UPPER(e.pos_desc) LIKE UPPER(?)";

    @Value("${hr-datasource.jdbc-url:}")  private String url;
    @Value("${hr-datasource.username:}")  private String username;

    private final JdbcTemplate hr;

    public BlimsHrService(@Qualifier("hrJdbcTemplate") JdbcTemplate hrJdbcTemplate) {
        this.hr = hrJdbcTemplate;
    }

    /* ================= diagnosa ================= */

    /**
     * Status koneksi apa adanya, termasuk pesan error aslinya bila gagal.
     * Sengaja tidak menelan exception: "0 karyawan" dan "Oracle tidak bisa
     * dihubungi" harus bisa dibedakan.
     */
    public Map<String, Object> diagnosa() {
        Map<String, Object> d = new LinkedHashMap<>();
        d.put("url", nz(url));
        d.put("username", nz(username));
        d.put("view", VIEW);
        try {
            Integer satu = this.hr.queryForObject("SELECT 1 FROM DUAL", Integer.class);
            d.put("tersambung", satu != null && satu == 1);
            d.put("pesan", "");
        } catch (Exception e) {
            d.put("tersambung", false);
            d.put("pesan", akar(e));
            d.put("jumlah", 0);
            log.warn("HR diagnosa: koneksi gagal -> {}", akar(e));
            return d;
        }
        try {
            Integer n = this.hr.queryForObject("SELECT COUNT(*) FROM " + VIEW, Integer.class);
            d.put("jumlah", n == null ? 0 : n);
            d.put("pesanView", "");
        } catch (Exception e) {
            d.put("jumlah", 0);
            d.put("pesanView", akar(e));
            log.warn("HR diagnosa: view {} tidak terbaca -> {}", VIEW, akar(e));
        }
        return d;
    }

    /* ================= pencarian & daftar ================= */

    public int jumlah(String keyword) {
        try {
            if (kosong(keyword)) {
                Integer n = this.hr.queryForObject("SELECT COUNT(*) FROM " + VIEW, Integer.class);
                return n == null ? 0 : n;
            }
            String like = like(keyword);
            Integer n = this.hr.queryForObject(
                    "SELECT COUNT(*) FROM " + VIEW + " e" + WHERE_CARI,
                    Integer.class, like, like, like, like, like);
            return n == null ? 0 : n;
        } catch (Exception e) {
            log.warn("HR jumlah gagal: {}", akar(e));
            return 0;
        }
    }

    /** satu halaman karyawan; paginasi pola ROWNUM bersarang (Oracle 11g) */
    public List<Map<String, String>> cari(String keyword, int offset, int limit) {
        if (limit <= 0) limit = 25;
        if (offset < 0) offset = 0;
        String inner = "SELECT\n" + SELECT_KOLOM + " FROM " + VIEW + " e"
                + (kosong(keyword) ? "" : WHERE_CARI)
                + " ORDER BY e.empl_name";
        String sql = "SELECT * FROM ( SELECT a.*, ROWNUM rn FROM (" + inner
                + ") a WHERE ROWNUM <= ? ) WHERE rn > ?";
        try {
            List<Object> arg = new ArrayList<>();
            if (!kosong(keyword)) {
                String like = like(keyword);
                for (int i = 0; i < 5; i++) arg.add(like);
            }
            arg.add(offset + limit);
            arg.add(offset);
            return this.hr.query(sql, (rs, i) -> {
                Map<String, String> m = new LinkedHashMap<>();
                m.put("nik", nz(rs.getString("empl_id")));
                m.put("nama", nz(rs.getString("empl_name")));
                m.put("deptId", nz(rs.getString("dept_id")));
                m.put("dept", nz(rs.getString("dept_desc")));
                m.put("sectionId", nz(rs.getString("section_id")));
                m.put("section", nz(rs.getString("section_desc")));
                m.put("posId", nz(rs.getString("pos_id")));
                m.put("jabatan", nz(rs.getString("pos_desc")));
                m.put("atasanPosId", nz(rs.getString("pos_report_to")));
                m.put("atasanNama", nz(rs.getString("atasan_nama")));
                m.put("atasanJabatan", nz(rs.getString("atasan_pos")));
                m.put("email", nz(rs.getString("email")));
                return m;
            }, arg.toArray());
        } catch (Exception e) {
            log.warn("HR cari gagal: {}", akar(e));
            return Collections.emptyList();
        }
    }

    /** daftar department beserta jumlah orangnya — untuk saringan & ringkasan */
    public List<Map<String, Object>> departemen() {
        try {
            return this.hr.query(
                    "SELECT dept_desc, COUNT(*) AS n FROM " + VIEW
                            + " WHERE dept_desc IS NOT NULL GROUP BY dept_desc ORDER BY dept_desc",
                    (rs, i) -> {
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("nama", nz(rs.getString("dept_desc")));
                        m.put("jumlah", rs.getInt("n"));
                        return m;
                    });
        } catch (Exception e) {
            log.warn("HR departemen gagal: {}", akar(e));
            return Collections.emptyList();
        }
    }

    /**
     * Seluruh karyawan pada satu section, mis. laboratorium.
     *
     * Section laboratorium PT Badak NGL adalah <b>"LAB &amp; ENVIRONMENT CONT"</b>
     * di department TECHNICAL — 19 orang, dikonfirmasi client 30 Juli 2026.
     * Konstanta {@link #SECTION_LAB} dipakai supaya nilainya tidak berserakan.
     *
     * Pencocokannya LIKE pada beberapa kolom (lihat {@link #cari}), jadi kata
     * kunci harus cukup khas. Batas 500 baris cukup untuk satu section dan
     * mencegah kueri lepas kendali kalau kata kuncinya terlalu umum.
     */
    public List<Map<String, String>> personilSection(String sectionLike) {
        String kw = kosong(sectionLike) ? SECTION_LAB : sectionLike.trim();
        List<Map<String, String>> semua = cari(kw, 0, 500);
        /* cari() mencocokkan lintas kolom, jadi hasilnya disaring lagi supaya
           benar-benar hanya orang di section tersebut. */
        List<Map<String, String>> out = new ArrayList<>();
        String cocok = kw.toUpperCase();
        for (Map<String, String> m : semua) {
            String sec = nz(m.get("section")).toUpperCase();
            if (!sec.isEmpty() && sec.contains(cocok)) out.add(m);
        }
        return out;
    }

    /**
     * Kata kunci pencocokan section laboratorium di HR.
     *
     * Nama lengkapnya di kolom {@code section_desc} adalah
     * "LAB &amp; ENVIRONMENT CONT" (department TECHNICAL). Yang dipakai di sini
     * SENGAJA hanya potongan khasnya, bukan nama penuh: potongan ini sudah
     * terbukti mengembalikan tepat 19 orang, sedangkan mencocokkan nama penuh
     * rapuh terhadap beda spasi di sekitar tanda "&".
     */
    public static final String SECTION_LAB = "ENVIRONMENT CONT";

    /** nama section apa adanya, untuk ditampilkan ke pengguna */
    public static final String SECTION_LAB_NAMA = "LAB & ENVIRONMENT CONT";

    /**
     * Satu karyawan berdasarkan NIK (empl_id). Dipakai untuk menampilkan jabatan
     * dan atasan seseorang, mis. saat menentukan siapa yang berhak approve.
     */
    public Map<String, String> perNik(String nik) {
        if (kosong(nik)) return Collections.emptyMap();
        List<Map<String, String>> l = cari(nik.trim(), 0, 25);
        for (Map<String, String> m : l) {
            if (nik.trim().equalsIgnoreCase(m.get("nik"))) return m;
        }
        return Collections.emptyMap();
    }

    /* ================= util ================= */

    private static boolean kosong(String s) { return s == null || s.trim().isEmpty(); }
    private static String like(String s) { return "%" + s.trim() + "%"; }
    private static String nz(String s) { return s == null ? "" : s.trim(); }

    /** pesan penyebab paling dalam — ORA-xxxxx biasanya bersarang beberapa lapis */
    private static String akar(Throwable e) {
        Throwable r = e;
        while (r.getCause() != null) r = r.getCause();
        String m = r.getMessage();
        return (r.getClass().getSimpleName() + ": " + (m == null ? "" : m.trim()));
    }
}
