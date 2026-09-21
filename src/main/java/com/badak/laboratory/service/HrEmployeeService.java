/*
 * Decompiled with CFR 0.152.
 */
package com.badak.laboratory.service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.util.Collections;

@Service
public class HrEmployeeService {
    private static final Logger log = LoggerFactory.getLogger(HrEmployeeService.class);
    private final JdbcTemplate hr;
    private static final String COLS = "empl_id, empl_name, email, dept_desc, section_desc, pos_desc";

    public HrEmployeeService(@Qualifier(value="hrJdbcTemplate") JdbcTemplate hrJdbcTemplate) {
        this.hr = hrJdbcTemplate;
    }

    private Map<String, String> map(ResultSet rs) throws SQLException {
        LinkedHashMap<String, String> m = new LinkedHashMap<String, String>();
        m.put("nik", rs.getString("empl_id"));
        m.put("name", rs.getString("empl_name"));
        m.put("dept", this.nz(rs.getString("dept_desc")));
        m.put("section", this.nz(rs.getString("section_desc")));
        m.put("jabatan", this.nz(rs.getString("pos_desc")));
        m.put("email", this.nz(rs.getString("email")));
        return m;
    }

    public List<Map<String, String>> searchByName(String keyword) {
        if (keyword == null || keyword.trim().length() < 2) {
            return Collections.emptyList();
        }
        try {
            // Cari lintas kolom: Employee Number (empl_id), Nama, Department,
            // Section, dan Position - memperbaiki bug pencarian yang dulu hanya
            // cocok pada nama sehingga cari-per-Employee-Number tidak menemukan apa pun.
            String like = "%" + keyword.trim() + "%";
            String sql = "SELECT empl_id, empl_name, email, dept_desc, section_desc, pos_desc FROM (  SELECT empl_id, empl_name, email, dept_desc, section_desc, pos_desc FROM HR_USER.PS_EMPL_ACTV_SIMPLE_V  WHERE UPPER(empl_id) LIKE UPPER(?) OR UPPER(empl_name) LIKE UPPER(?) OR UPPER(dept_desc) LIKE UPPER(?) OR UPPER(section_desc) LIKE UPPER(?) OR UPPER(pos_desc) LIKE UPPER(?) ORDER BY empl_name) WHERE ROWNUM <= 20";
            return this.hr.query(sql, (rs, i) -> this.map(rs), like, like, like, like, like);
        }
        catch (Exception e) {
            log.warn("HR searchByName failed: {}", (Object)e.toString());
            return Collections.emptyList();
        }
    }

    public List<Map<String, String>> findAll(int offset, int limit) {
        try {
            String sql = "SELECT empl_id, empl_name, email, dept_desc, section_desc, pos_desc FROM (  SELECT a.*, ROWNUM rn FROM (    SELECT empl_id, empl_name, email, dept_desc, section_desc, pos_desc FROM HR_USER.PS_EMPL_ACTV_SIMPLE_V ORDER BY empl_name  ) a WHERE ROWNUM <= ?) WHERE rn > ?";
            return this.hr.query(sql, (rs, i) -> this.map(rs), offset + limit, offset);
        }
        catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public List<Map<String, String>> findAllSearch(String keyword, int offset, int limit) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return this.findAll(offset, limit);
        }
        try {
            String like = "%" + keyword.trim() + "%";
            String sql = "SELECT empl_id, empl_name, email, dept_desc, section_desc, pos_desc FROM (  SELECT a.*, ROWNUM rn FROM (    SELECT empl_id, empl_name, email, dept_desc, section_desc, pos_desc FROM HR_USER.PS_EMPL_ACTV_SIMPLE_V    WHERE UPPER(empl_id) LIKE UPPER(?) OR UPPER(empl_name) LIKE UPPER(?) OR UPPER(dept_desc) LIKE UPPER(?) OR UPPER(section_desc) LIKE UPPER(?) OR UPPER(pos_desc) LIKE UPPER(?) ORDER BY empl_name  ) a WHERE ROWNUM <= ?) WHERE rn > ?";
            return this.hr.query(sql, (rs, i) -> this.map(rs), like, like, like, like, like, offset + limit, offset);
        }
        catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public int count(String keyword) {
        try {
            if (keyword == null || keyword.trim().isEmpty()) {
                Integer c = this.hr.queryForObject("SELECT COUNT(*) FROM HR_USER.PS_EMPL_ACTV_SIMPLE_V", Integer.class);
                return c != null ? c : 0;
            }
            String like = "%" + keyword.trim() + "%";
            Integer c = this.hr.queryForObject("SELECT COUNT(*) FROM HR_USER.PS_EMPL_ACTV_SIMPLE_V WHERE UPPER(empl_id) LIKE UPPER(?) OR UPPER(empl_name) LIKE UPPER(?) OR UPPER(dept_desc) LIKE UPPER(?) OR UPPER(section_desc) LIKE UPPER(?) OR UPPER(pos_desc) LIKE UPPER(?)", Integer.class, like, like, like, like, like);
            return c != null ? c : 0;
        }
        catch (Exception e) {
            return 0;
        }
    }

    /* ==================================================================
       Pencarian ATASAN, dipakai alur persetujuan Register Sample.

       Sumbernya kolom POS_REPORT_TO di view HR: setiap karyawan punya POS_ID
       (kode jabatannya) dan POS_REPORT_TO (kode jabatan atasannya). Jadi atasan
       seseorang = karyawan yang POS_ID-nya sama dengan POS_REPORT_TO miliknya.
       Diperiksa 2026-08-19 terhadap 577 karyawan: POS_REPORT_TO dan EMAIL terisi
       100%, dan rantainya benar (Analyst -> Supervisor Shift -> Manager Lab &
       Env Control -> Senior Manager Technical).

       CATATAN PENTING: hasilnya bisa LEBIH DARI SATU orang. Ada jabatan yang
       untuk sementara dipegang dua orang (mis. "SUPERVISOR, SHIFT A LABORATORY"
       terisi AGUS SUPRIYANTO dan MUHAMAD YUSUF SOLIHIN sekaligus), sehingga
       method ini mengembalikan List, bukan satu Map. Pemanggilnya yang memutuskan
       mau pakai yang pertama atau menawarkan pilihan.

       Kolom POS_ID/POS_REPORT_TO sengaja TIDAK ditambahkan ke COLS/map() yang
       dipakai pencarian karyawan biasa - supaya perilaku pemilih submitter dan
       analis tidak ikut berubah.
       ================================================================== */

    private static final String COLS_ATASAN =
            "empl_id, empl_name, email, dept_desc, section_desc, pos_desc";

    /** Data satu karyawan berdasarkan Employee Number. Kosong kalau tidak ada. */
    public Map<String, String> cariNik(String nik) {
        if (nik == null || nik.trim().isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<Map<String, String>> l = this.hr.query(
                    "SELECT " + COLS_ATASAN + ", pos_id, pos_report_to"
                  + " FROM HR_USER.PS_EMPL_ACTV_SIMPLE_V WHERE UPPER(empl_id) = UPPER(?)",
                    (rs, i) -> {
                        Map<String, String> m = this.map(rs);
                        m.put("posId", this.nz(rs.getString("pos_id")));
                        m.put("posReportTo", this.nz(rs.getString("pos_report_to")));
                        return m;
                    }, nik.trim());
            return l.isEmpty() ? Collections.emptyMap() : l.get(0);
        }
        catch (Exception e) {
            log.warn("HR cariNik({}) gagal: {}", nik, e.toString());
            return Collections.emptyMap();
        }
    }

    /** Sama seperti {@link #cariNik} tapi berdasarkan nama persis, untuk data lama yang tidak menyimpan NIK. */
    public Map<String, String> cariNamaPersis(String nama) {
        if (nama == null || nama.trim().isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<Map<String, String>> l = this.hr.query(
                    "SELECT " + COLS_ATASAN + ", pos_id, pos_report_to"
                  + " FROM HR_USER.PS_EMPL_ACTV_SIMPLE_V WHERE UPPER(empl_name) = UPPER(?)",
                    (rs, i) -> {
                        Map<String, String> m = this.map(rs);
                        m.put("posId", this.nz(rs.getString("pos_id")));
                        m.put("posReportTo", this.nz(rs.getString("pos_report_to")));
                        return m;
                    }, nama.trim());
            return l.isEmpty() ? Collections.emptyMap() : l.get(0);
        }
        catch (Exception e) {
            log.warn("HR cariNamaPersis({}) gagal: {}", nama, e.toString());
            return Collections.emptyMap();
        }
    }

    /**
     * Atasan langsung seseorang. Terima NIK atau nama; nama dipakai sebagai
     * cadangan untuk sample lama yang belum menyimpan NIK submitter.
     * Mengembalikan daftar kosong kalau HR tidak terjangkau atau orangnya
     * tidak punya atasan (mis. jabatan tertinggi).
     */
    public List<Map<String, String>> atasanDari(String nik, String namaCadangan) {
        Map<String, String> orang = this.cariNik(nik);
        if (orang.isEmpty()) {
            orang = this.cariNamaPersis(namaCadangan);
        }
        String reportTo = orang.get("posReportTo");
        if (reportTo == null || reportTo.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return this.hr.query(
                    "SELECT " + COLS_ATASAN + ", pos_id, pos_report_to"
                  + " FROM HR_USER.PS_EMPL_ACTV_SIMPLE_V WHERE pos_id = ? ORDER BY empl_name",
                    (rs, i) -> {
                        Map<String, String> m = this.map(rs);
                        m.put("posId", this.nz(rs.getString("pos_id")));
                        m.put("posReportTo", this.nz(rs.getString("pos_report_to")));
                        return m;
                    }, reportTo.trim());
        }
        catch (Exception e) {
            log.warn("HR atasanDari({}) gagal: {}", nik, e.toString());
            return Collections.emptyList();
        }
    }

    /**
     * Menelusuri rantai atasan KE ATAS sampai menemukan jabatan yang mengandung
     * kata kunci tertentu (mis. "MANAGER").
     *
     * <p>Dipakai untuk approval akhir, yang penyetujunya bukan atasan langsung
     * si pendaftar melainkan manajer laboratorium di atasnya. Rantainya ditarik
     * dari data HR yang sungguhan lewat POS_REPORT_TO bertingkat, BUKAN dari
     * daftar nama yang ditulis di kode -- jabatan dan orangnya berubah dari
     * waktu ke waktu, dan menuliskannya di kode berarti approval akan menggantung
     * pada orang yang mungkin sudah pindah.
     *
     * <p>Mengembalikan SEMUA pemegang jabatan itu (satu jabatan bisa dipegang
     * lebih dari satu orang), dan daftar kosong kalau sampai batas langkah tidak
     * ketemu -- pemanggilnya yang memutuskan mau apa, bukan diam-diam memakai
     * orang yang salah.
     *
     * @param jejak diisi keterangan tiap langkah, untuk ditampilkan/dicatat
     */
    public List<Map<String, String>> atasanBerjabatan(String nik, String namaCadangan,
                                                      String kataKunci, int maksLangkah,
                                                      List<String> jejak) {
        Map<String, String> orang = this.cariNik(nik);
        if (orang.isEmpty()) {
            orang = this.cariNamaPersis(namaCadangan);
        }
        if (orang.isEmpty()) {
            if (jejak != null) {
                jejak.add("orang tidak ketemu di HR: " + nz(nik) + " / " + nz(namaCadangan));
            }
            return Collections.emptyList();
        }
        String kunci = kataKunci == null ? "MANAGER" : kataKunci.trim().toUpperCase();
        for (int langkah = 0; langkah < Math.max(1, maksLangkah); langkah++) {
            String reportTo = orang.get("posReportTo");
            if (reportTo == null || reportTo.trim().isEmpty()) {
                if (jejak != null) {
                    jejak.add("berhenti di " + nz(orang.get("name")) + " (" + nz(orang.get("jabatan"))
                            + ") -- tidak punya atasan lagi");
                }
                return Collections.emptyList();
            }
            List<Map<String, String>> atas;
            try {
                atas = this.hr.query(
                        "SELECT " + COLS_ATASAN + ", pos_id, pos_report_to"
                      + " FROM HR_USER.PS_EMPL_ACTV_SIMPLE_V WHERE pos_id = ? ORDER BY empl_name",
                        (rs, i) -> {
                            Map<String, String> m = this.map(rs);
                            m.put("posId", this.nz(rs.getString("pos_id")));
                            m.put("posReportTo", this.nz(rs.getString("pos_report_to")));
                            return m;
                        }, reportTo.trim());
            }
            catch (Exception e) {
                log.warn("HR atasanBerjabatan({}) gagal: {}", nik, e.toString());
                return Collections.emptyList();
            }
            if (atas.isEmpty()) {
                if (jejak != null) {
                    jejak.add("atasan dengan pos_id " + reportTo + " tidak ada di HR");
                }
                return Collections.emptyList();
            }
            List<Map<String, String>> cocok = new java.util.ArrayList<>();
            for (Map<String, String> a : atas) {
                String jab = a.get("jabatan");
                if (jab != null && jab.toUpperCase().contains(kunci)) {
                    cocok.add(a);
                }
            }
            if (jejak != null) {
                jejak.add("naik ke " + nz(atas.get(0).get("name")) + " (" + nz(atas.get(0).get("jabatan")) + ")");
            }
            if (!cocok.isEmpty()) {
                return cocok;
            }
            orang = atas.get(0);
        }
        if (jejak != null) {
            jejak.add("sampai batas " + maksLangkah + " langkah, jabatan mengandung \"" + kunci + "\" tidak ketemu");
        }
        return Collections.emptyList();
    }

    public boolean isAvailable() {
        try {
            this.hr.queryForObject("SELECT 1 FROM DUAL", Integer.class);
            return true;
        }
        catch (Exception e) {
            Throwable root = e;
            while (root.getCause() != null) {
                root = root.getCause();
            }
            log.warn("HR isAvailable() failed: {} | root: {}", (Object)e.toString(), (Object)root.toString());
            return false;
        }
    }

    private String nz(String s) {
        return s == null ? "" : s;
    }
}

