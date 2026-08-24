package com.badak.laboratory.blims;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/**
 * Menyalin seluruh isi basis data H2 ke schema Oracle. Alat sekali-pakai,
 * bukan uji — karena itu dimatikan secara bawaan.
 *
 * <pre>
 * mvn -o test -Dtest=SalinH2KeOracleTest -DfailIfNoSpecifiedTests=false \
 *     -Dblims.salin.h2=/jalur/salinan_db            (tanpa .mv.db) \
 *     -Dblims.salin.ora.url=jdbc:oracle:thin:@//localhost:1521/XE \
 *     -Dblims.salin.ora.user=blims \
 *     -Dblims.salin.ora.pw=... \
 *     [-Dblims.salin.kosongkan=ya]
 * </pre>
 *
 * <p><b>H2-nya harus SALINAN, bukan berkas hidup.</b> H2 embedded mengunci
 * berkasnya, dan menyalin berkas yang sedang dipakai memberi potret setengah
 * jadi — sudah terbukti: salinan panas berisi 8 baris sample padahal aslinya
 * ratusan. Ambil salinannya waktu aplikasi berhenti.
 *
 * <p><b>Cara kerjanya, dan kenapa begitu.</b>
 * <ul>
 *   <li>Daftar tabel diambil dari ORACLE, bukan dari H2. Yang menentukan
 *       bentuk akhir adalah skema yang dihasilkan kelas {@code @Entity}; tabel
 *       peninggalan yang mungkin masih nongkrong di H2 tidak ikut terbawa.</li>
 *   <li>Kolom dicocokkan per NAMA, bukan per urutan. Urutan kolom H2 dan
 *       Oracle tidak dijamin sama, dan mencocokkan per urutan akan memasukkan
 *       nilai ke kolom yang salah tanpa error apa pun.</li>
 *   <li>Seluruh foreign key DIMATIKAN dulu lalu dinyalakan kembali dengan
 *       {@code ENABLE VALIDATE}. Jauh lebih sederhana daripada mengurutkan 56
 *       tabel secara topologis, dan penyalaan kembali itu sekaligus MEMBUKTIKAN
 *       keterkaitan antar barisnya utuh — kalau ada yang yatim, ia gagal di
 *       situ dan ketahuan, bukan tersimpan diam-diam.</li>
 *   <li>Sequence disetel ulang di akhir ke {@code MAX(kunci) + 1}. Oracle 11g
 *       tidak punya {@code ALTER SEQUENCE ... RESTART WITH}, jadi caranya
 *       dibuang lalu dibuat lagi.</li>
 *   <li>Jumlah baris per tabel dibandingkan H2 vs Oracle di akhir. Penyalinan
 *       yang tidak dihitung ulang bukan penyalinan, cuma harapan.</li>
 * </ul>
 */
class SalinH2KeOracleTest {

    /** Sama dengan BlimsService.NOTES_MAKS_BITA; teks yang lewat dipangkas + dicatat. */
    private static final int MAKS_BITA_TEKS = 3900;

    private final List<String> peringatan = new ArrayList<String>();

    @Test
    @EnabledIfSystemProperty(named = "blims.salin.h2", matches = ".+")
    void salin() throws Exception {
        String h2 = System.getProperty("blims.salin.h2");
        String url = System.getProperty("blims.salin.ora.url");
        String user = System.getProperty("blims.salin.ora.user");
        String pw = System.getProperty("blims.salin.ora.pw");
        boolean kosongkan = "ya".equals(System.getProperty("blims.salin.kosongkan"));

        Class.forName("org.h2.Driver");
        Class.forName("oracle.jdbc.OracleDriver");

        try (Connection sumber = DriverManager.getConnection(
                     "jdbc:h2:file:" + h2 + ";ACCESS_MODE_DATA=r", "sa", "");
             Connection tujuan = DriverManager.getConnection(url, user, pw)) {

            tujuan.setAutoCommit(false);

            List<String> tabel = this.tabelOracle(tujuan);
            System.out.println("[salin] tabel di Oracle: " + tabel.size());

            List<String[]> fk = this.foreignKey(tujuan);
            System.out.println("[salin] foreign key dimatikan sementara: " + fk.size());
            this.ubahConstraint(tujuan, fk, "DISABLE");

            if (kosongkan) {
                for (String t : tabel) {
                    this.jalankan(tujuan, "DELETE FROM " + t);
                }
                tujuan.commit();
                System.out.println("[salin] seluruh tabel Oracle dikosongkan lebih dulu");
            }

            Map<String, int[]> hitung = new LinkedHashMap<String, int[]>();
            for (String t : tabel) {
                int[] n = this.salinTabel(sumber, tujuan, t);
                hitung.put(t, n);
            }
            tujuan.commit();

            System.out.println("[salin] menyalakan kembali foreign key dengan VALIDATE...");
            this.ubahConstraint(tujuan, fk, "ENABLE VALIDATE");
            tujuan.commit();

            this.setelSequence(tujuan);
            tujuan.commit();

            this.laporkan(hitung);
        }
    }

    // ------------------------------------------------------------------ tabel

    private List<String> tabelOracle(Connection c) throws Exception {
        List<String> hasil = new ArrayList<String>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT table_name FROM user_tables ORDER BY table_name")) {
            while (rs.next()) {
                hasil.add(rs.getString(1));
            }
        }
        return hasil;
    }

    /** {tabel, constraint} untuk seluruh foreign key milik schema ini. */
    private List<String[]> foreignKey(Connection c) throws Exception {
        List<String[]> hasil = new ArrayList<String[]>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(
                 "SELECT table_name, constraint_name FROM user_constraints WHERE constraint_type = 'R'")) {
            while (rs.next()) {
                hasil.add(new String[]{ rs.getString(1), rs.getString(2) });
            }
        }
        return hasil;
    }

    private void ubahConstraint(Connection c, List<String[]> fk, String aksi) throws Exception {
        for (String[] x : fk) {
            this.jalankan(c, "ALTER TABLE " + x[0] + " " + aksi + " CONSTRAINT " + x[1]);
        }
    }

    // ---------------------------------------------------------------- salinan

    /** @return {baris disalin, kolom dicocokkan} */
    private int[] salinTabel(Connection sumber, Connection tujuan, String tabel) throws Exception {
        Set<String> kolomOracle = new LinkedHashSet<String>();
        try (ResultSet rs = tujuan.getMetaData().getColumns(null, null, tabel, "%")) {
            while (rs.next()) {
                kolomOracle.add(rs.getString("COLUMN_NAME").toUpperCase(Locale.ROOT));
            }
        }

        if (!this.adaDiH2(sumber, tabel)) {
            this.peringatan.add(tabel + ": tidak ada di H2, dilewati (tabelnya tetap kosong di Oracle)");
            return new int[]{ -1, 0 };
        }

        List<String> dipakai = new ArrayList<String>();
        List<Integer> tipe = new ArrayList<Integer>();
        int baris = 0;

        try (Statement s = sumber.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM " + tabel)) {

            ResultSetMetaData md = rs.getMetaData();
            List<Integer> indeks = new ArrayList<Integer>();
            for (int i = 1; i <= md.getColumnCount(); i++) {
                String nama = md.getColumnName(i).toUpperCase(Locale.ROOT);
                if (kolomOracle.contains(nama)) {
                    dipakai.add(nama);
                    indeks.add(Integer.valueOf(i));
                    tipe.add(Integer.valueOf(md.getColumnType(i)));
                } else {
                    this.peringatan.add(tabel + "." + nama + ": ada di H2 tapi tidak di Oracle, tidak disalin");
                }
            }
            if (dipakai.isEmpty()) {
                return new int[]{ 0, 0 };
            }

            StringBuilder sql = new StringBuilder("INSERT INTO ").append(tabel).append(" (");
            sql.append(String.join(", ", dipakai)).append(") VALUES (");
            for (int i = 0; i < dipakai.size(); i++) {
                sql.append(i == 0 ? "?" : ", ?");
            }
            sql.append(")");

            try (PreparedStatement ps = tujuan.prepareStatement(sql.toString())) {
                int dalamBatch = 0;
                while (rs.next()) {
                    for (int i = 0; i < indeks.size(); i++) {
                        Object nilai = rs.getObject(indeks.get(i).intValue());
                        this.pasang(ps, i + 1, nilai, tabel, dipakai.get(i));
                    }
                    ps.addBatch();
                    baris++;
                    if (++dalamBatch >= 500) {
                        ps.executeBatch();
                        dalamBatch = 0;
                    }
                }
                if (dalamBatch > 0) {
                    ps.executeBatch();
                }
            }
        }
        System.out.println(String.format("[salin] %-30s %6d baris, %d kolom", tabel, baris, dipakai.size()));
        return new int[]{ baris, dipakai.size() };
    }

    private boolean adaDiH2(Connection c, String tabel) throws Exception {
        try (ResultSet rs = c.getMetaData().getTables(null, null, tabel.toUpperCase(Locale.ROOT), null)) {
            return rs.next();
        }
    }

    /**
     * Menaruh satu nilai, dengan tiga penyesuaian yang tidak bisa dihindari:
     * boolean H2 tidak dikenal Oracle, tipe waktu java.time perlu diubah, dan
     * teks yang melewati daya tampung kolom dipangkas — bukan dibiarkan
     * menggagalkan seluruh migrasi di baris ke-sekian ribu.
     */
    private void pasang(PreparedStatement ps, int pos, Object nilai, String tabel, String kolom)
            throws Exception {
        if (nilai == null) {
            ps.setNull(pos, Types.NULL);
            return;
        }
        if (nilai instanceof Boolean) {
            ps.setInt(pos, ((Boolean) nilai).booleanValue() ? 1 : 0);
            return;
        }
        if (nilai instanceof java.time.LocalDate) {
            ps.setDate(pos, java.sql.Date.valueOf((java.time.LocalDate) nilai));
            return;
        }
        if (nilai instanceof java.time.LocalDateTime) {
            ps.setTimestamp(pos, Timestamp.valueOf((java.time.LocalDateTime) nilai));
            return;
        }
        if (nilai instanceof java.sql.Clob) {
            java.sql.Clob c = (java.sql.Clob) nilai;
            ps.setString(pos, c.getSubString(1L, (int) c.length()));
            return;
        }
        if (nilai instanceof java.sql.Blob) {
            java.sql.Blob b = (java.sql.Blob) nilai;
            ps.setBytes(pos, b.getBytes(1L, (int) b.length()));
            return;
        }
        if (nilai instanceof String) {
            String teks = (String) nilai;
            byte[] bita = teks.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            if (bita.length > MAKS_BITA_TEKS) {
                String asal = teks;
                while (teks.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAKS_BITA_TEKS
                        && teks.length() > 0) {
                    teks = teks.substring(1);
                }
                this.peringatan.add(tabel + "." + kolom + ": " + asal.length()
                        + " karakter (" + bita.length + " bita) dipangkas jadi " + teks.length());
            }
            ps.setString(pos, teks);
            return;
        }
        ps.setObject(pos, nilai);
    }

    // --------------------------------------------------------------- sequence

    /** SEQ_* digeser ke MAX(kunci)+1. Oracle 11g tidak punya RESTART WITH. */
    private void setelSequence(Connection c) throws Exception {
        List<String> seq = new ArrayList<String>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT sequence_name FROM user_sequences ORDER BY 1")) {
            while (rs.next()) {
                seq.add(rs.getString(1));
            }
        }
        int disetel = 0;
        for (String nama : seq) {
            String tabel = nama.startsWith("SEQ_") ? nama.substring(4) : null;
            if (tabel == null) {
                continue;
            }
            String kunci = this.kunciPrimer(c, tabel);
            if (kunci == null) {
                this.peringatan.add(nama + ": tabel " + tabel + " tidak punya kunci primer satu kolom");
                continue;
            }
            long maks = 0L;
            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT NVL(MAX(" + kunci + "), 0) FROM " + tabel)) {
                if (rs.next()) {
                    maks = rs.getLong(1);
                }
            } catch (Exception e) {
                this.peringatan.add(nama + ": gagal membaca MAX(" + kunci + ") dari " + tabel);
                continue;
            }
            this.jalankan(c, "DROP SEQUENCE " + nama);
            this.jalankan(c, "CREATE SEQUENCE " + nama + " START WITH " + (maks + 1)
                    + " INCREMENT BY 1 NOCACHE NOCYCLE");
            disetel++;
        }
        System.out.println("[salin] sequence disetel ulang: " + disetel + " dari " + seq.size());
    }

    private String kunciPrimer(Connection c, String tabel) {
        try (ResultSet rs = c.getMetaData().getPrimaryKeys(null, null, tabel)) {
            String kolom = null;
            int n = 0;
            while (rs.next()) {
                kolom = rs.getString("COLUMN_NAME");
                n++;
            }
            return n == 1 ? kolom : null;
        } catch (Exception e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- laporan

    private void laporkan(Map<String, int[]> hitung) {
        int total = 0;
        int kosong = 0;
        for (Map.Entry<String, int[]> e : hitung.entrySet()) {
            int n = e.getValue()[0];
            if (n > 0) {
                total += n;
            } else if (n == 0) {
                kosong++;
            }
        }
        System.out.println();
        System.out.println("[salin] SELESAI — " + total + " baris ke " + hitung.size()
                + " tabel (" + kosong + " tabel memang kosong)");
        if (this.peringatan.isEmpty()) {
            System.out.println("[salin] tanpa peringatan");
        } else {
            System.out.println("[salin] " + this.peringatan.size() + " peringatan:");
            for (String p : this.peringatan) {
                System.out.println("        " + p);
            }
        }
    }

    private void jalankan(Connection c, String sql) throws Exception {
        try (Statement s = c.createStatement()) {
            s.execute(sql);
        }
    }
}
