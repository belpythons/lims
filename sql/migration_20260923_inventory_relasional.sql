-- =============================================================================
-- Migrasi Skema Oracle: Mengaktifkan Tabel Relasional Modul Laboratory Inventory
-- Tanggal: 23 September 2026
-- Rujukan: docs/PLANNING-LANJUTAN-INVENTORY-BARCODE-CHATBOT.md
-- =============================================================================
--
-- LATAR BELAKANG
-- Modul Laboratory Inventory dipindahkan dari tabel generik BLIMS_MASTER_ITEM
-- ke tabel relasional milik aplikasi referensi 10.10.1.190:8094, yaitu ITEMS,
-- RACKS, SUPPLIERS, CATEGORIES, STOCK_TRANSACTIONS, dan CHAT_MESSAGES.
--
-- Keenam TABEL itu sudah tercantum di sql/03_blims_oracle.sql sejak lama karena
-- DDL digenerasi dari pemetaan JPA, tetapi SEQUENCE-nya tidak pernah ikut
-- tergenerasi. Entity memakai @SequenceGenerator (Oracle XE 11.2 tidak punya
-- kolom identity), sehingga tanpa sequence di bawah ini setiap penyimpanan
-- barang, rak, pemasok, kategori, transaksi stok, dan pesan chat akan gagal
-- dengan ORA-02289: sequence does not exist.
--
-- URUTAN WAJIB (lihat sql/README.md): jalankan berkas ini LEBIH DULU, baru
-- pasang jar/war baru. Produksi memakai ddl-auto=validate, jadi aplikasi akan
-- menolak boot bila skema belum sesuai.
--   bash scripts/sqlblims.sh @sql/migration_20260923_inventory_relasional.sql
--
-- Idempoten: aman dijalankan berulang kali.
-- =============================================================================

-- Bagian 1: pastikan tabel yang dibutuhkan memang ada.
-- Sengaja TIDAK membuat ulang tabel di sini. sql/03_blims_oracle.sql adalah
-- satu-satunya sumber definisi tabel; menyalinnya ke migrasi akan membuat dua
-- definisi yang bisa menyimpang diam-diam. Bila ada yang hilang, migrasi
-- berhenti dengan pesan jelas agar operator menerapkan DDL utama lebih dulu.
DECLARE
  v_count  NUMBER;
  v_kurang VARCHAR2(400) := '';
  TYPE t_daftar IS VARRAY(6) OF VARCHAR2(30);
  v_tabel t_daftar := t_daftar('ITEMS', 'RACKS', 'SUPPLIERS', 'CATEGORIES',
                               'STOCK_TRANSACTIONS', 'CHAT_MESSAGES');
BEGIN
  FOR i IN 1 .. v_tabel.COUNT LOOP
    SELECT COUNT(*) INTO v_count FROM user_tables WHERE table_name = v_tabel(i);
    IF v_count = 0 THEN
      v_kurang := v_kurang || v_tabel(i) || ' ';
    END IF;
  END LOOP;

  IF LENGTH(v_kurang) > 0 THEN
    RAISE_APPLICATION_ERROR(-20001,
      'Tabel berikut belum ada: ' || v_kurang ||
      '- terapkan sql/03_blims_oracle.sql lebih dulu, baru jalankan migrasi ini.');
  END IF;
END;
/

-- Bagian 2: buat sequence yang belum ada.
-- allocationSize pada entity adalah 1, jadi INCREMENT BY harus 1 juga. Kalau
-- berbeda, Hibernate dan Oracle akan berselisih soal nilai berikutnya dan
-- memunculkan tabrakan primary key yang sulit dilacak.
DECLARE
  v_count NUMBER;
  TYPE t_daftar IS VARRAY(6) OF VARCHAR2(30);
  v_seq t_daftar := t_daftar('SEQ_ITEMS', 'SEQ_RACKS', 'SEQ_SUPPLIERS',
                             'SEQ_CATEGORIES', 'SEQ_STOCK_TRANSACTIONS',
                             'SEQ_CHAT_MESSAGES');
  v_tbl t_daftar := t_daftar('ITEMS', 'RACKS', 'SUPPLIERS',
                             'CATEGORIES', 'STOCK_TRANSACTIONS',
                             'CHAT_MESSAGES');
  v_mulai NUMBER;
BEGIN
  FOR i IN 1 .. v_seq.COUNT LOOP
    SELECT COUNT(*) INTO v_count FROM user_sequences WHERE sequence_name = v_seq(i);
    IF v_count = 0 THEN
      -- Mulai dari id terbesar yang sudah ada + 1, supaya sequence tetap benar
      -- bila tabelnya sudah terisi data dari instalasi sebelumnya.
      EXECUTE IMMEDIATE 'SELECT NVL(MAX(id), 0) + 1 FROM ' || v_tbl(i) INTO v_mulai;
      EXECUTE IMMEDIATE 'CREATE SEQUENCE ' || v_seq(i) ||
                        ' START WITH ' || v_mulai || ' INCREMENT BY 1 NOCACHE';
    END IF;
  END LOOP;
END;
/

COMMIT;

-- Bagian 3: laporan keadaan akhir, supaya operator bisa memastikan hasilnya.
SELECT sequence_name, last_number
  FROM user_sequences
 WHERE sequence_name IN ('SEQ_ITEMS', 'SEQ_RACKS', 'SEQ_SUPPLIERS',
                         'SEQ_CATEGORIES', 'SEQ_STOCK_TRANSACTIONS',
                         'SEQ_CHAT_MESSAGES')
 ORDER BY sequence_name;
