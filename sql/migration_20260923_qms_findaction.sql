-- =============================================================================
-- Migrasi Skema Oracle: pelebaran C3/C4/C5 pada BLIMS_MASTER_ITEM
-- Tanggal: 23 September 2026
-- Rujukan: docs/PLANNING-PERBAIKAN-MODUL-QMS-2026.md (alur F, tabel temuan audit)
-- =============================================================================
--
-- KENAPA
--   Module baru QMS_FINDACTION menyimpan tiga uraian tindakan perbaikan audit:
--     c3 = Analisis Penyebab
--     c4 = Koreksi
--     c5 = Tindakan Korektif
--   Pada formulir client yang sungguhan, kolom Koreksi saja sudah ~185 karakter
--   karena memuat nomor memo lengkap ("...Komite Akreditasi Nasional dengan
--   nomor memo No. 087/BP32/2026-932.00"). Batas 255 terlalu sempit: begitu
--   terlampaui, penyimpanan gagal dengan ORA-12899 dan tindakan perbaikannya
--   tidak jadi tersimpan.
--
--   Pelebaran berlaku untuk SELURUH tabel karena c3/c4/c5 dipakai bersama semua
--   module. Melebarkan kolom VARCHAR2 tidak pernah memotong isi yang sudah ada
--   dan tidak menulis ulang baris, jadi aman dijalankan pada tabel berisi data.
--
-- KAPAN DIJALANKAN
--   SEBELUM men-deploy versi aplikasi yang memuat perombakan QMS. Produksi
--   memakai spring.jpa.hibernate.ddl-auto=validate, sehingga Hibernate TIDAK
--   akan melebarkan kolomnya sendiri.
--
--   bash scripts/sqlblims.sh @sql/migration_20260923_qms_findaction.sql
--
-- SIFATNYA
--   Idempoten - memeriksa lebar kolom lebih dulu, jadi aman diulang. Basis data
--   H2 pengembang ditangani BlimsSkemaMigrasi saat boot; skrip ini khusus Oracle.
-- =============================================================================

SET SERVEROUTPUT ON

DECLARE
  v_len NUMBER;

  PROCEDURE lebarkan(p_kolom IN VARCHAR2, p_target IN NUMBER) IS
    v_now NUMBER;
  BEGIN
    SELECT COUNT(*) INTO v_now
      FROM user_tab_cols
     WHERE table_name = 'BLIMS_MASTER_ITEM' AND column_name = p_kolom;
    IF v_now = 0 THEN
      DBMS_OUTPUT.PUT_LINE('[migrasi] kolom ' || p_kolom || ' tidak ada - dilewati');
      RETURN;
    END IF;

    SELECT data_length INTO v_now
      FROM user_tab_cols
     WHERE table_name = 'BLIMS_MASTER_ITEM' AND column_name = p_kolom;

    IF v_now >= p_target THEN
      DBMS_OUTPUT.PUT_LINE('[migrasi] ' || p_kolom || ' sudah ' || v_now || ' - dilewati');
    ELSE
      EXECUTE IMMEDIATE 'ALTER TABLE blims_master_item MODIFY (' || p_kolom
                     || ' VARCHAR2(' || p_target || '))';
      DBMS_OUTPUT.PUT_LINE('[migrasi] ' || p_kolom || ' dilebarkan dari ' || v_now
                     || ' ke ' || p_target);
    END IF;
  END lebarkan;

BEGIN
  lebarkan('C3', 1000);
  lebarkan('C4', 1000);
  lebarkan('C5', 1000);
END;
/

-- Verifikasi: ketiganya harus 1000.
SELECT column_name, data_length
  FROM user_tab_cols
 WHERE table_name = 'BLIMS_MASTER_ITEM'
   AND column_name IN ('C3', 'C4', 'C5')
 ORDER BY column_name;
