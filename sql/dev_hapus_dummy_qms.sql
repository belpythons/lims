-- ===========================================================================
-- MEMBUANG SELURUH DATA DUMMY MASIF QMS (blims.seed-qms-masif)
--
-- Dipakai di LAPTOP saja, di atas H2 (./data-lokal/blims_lokal). Seeder yang
-- membuat barisnya sendiri menolak jalan kalau basis datanya bukan H2, jadi di
-- Oracle produksi tidak akan pernah ada baris yang cocok dengan perintah ini -
-- tetapi tetap jangan dijalankan di sana.
--
-- CARA MENJALANKAN
--   Buka http://localhost:8090/blims/h2-console (login sebagai admin), JDBC URL
--   persis seperti di application-h2.properties, lalu tempel perintah di bawah.
--
-- KENAPA c9
--   Kelima seeder masif menandai SETIAP baris buatannya dengan c9='UJI-MASIF'
--   (lihat BlimsQmsMasifKit.PENANDA). Kolom c7/c8/c9 ditambahkan untuk INV_RAK
--   dan tidak dibaca satu pun controller maupun template QMS, jadi penandanya
--   tidak terlihat di layar sekaligus tidak berebut tempat dengan kolom `code`
--   yang di banyak module QMS sudah dipakai untuk hal lain (PIC, slot berkas,
--   jenis, kode parameter).
--
-- YANG TIDAK IKUT TERHAPUS
--   Data client asli tidak bertanda, sehingga aman:
--     - 177 entri metode TKI/TKPA (BlimsQmsMetodeSeeder)
--     - 4 dokumen legal Akta & SK (BlimsQmsDocSeeder)
--     - jadwal kegiatan 2024 (BlimsQmsJadwalSeeder)
--       Dua yang terakhir hanya ada kalau berkas seed-*.pdf milik client
--       memang tersedia di ~/labcore/uploads/blims/qms/; kalau tidak,
--       kedua seeder itu melewatinya sejak awal dan tabelnya kosong.
--     - baris buatan seeder demo lama (BlimsQmsAuditSeeder, BlimsQmsExtraSeeder, dst)
-- ===========================================================================

-- 1. Lihat dulu apa yang akan hilang (jalankan ini lebih dahulu).
SELECT module, COUNT(*) AS jumlah
  FROM blims_master_item
 WHERE c9 = 'UJI-MASIF'
 GROUP BY module
 ORDER BY jumlah DESC;

-- 2. Hapus. Tidak perlu urutan induk-anak: parent_id di tabel ini hanya kolom
--    bigint biasa, bukan foreign key, jadi tidak ada kendala referensial.
DELETE FROM blims_master_item WHERE c9 = 'UJI-MASIF';

-- 2b. Sisa module CAPA. Fitur CAPA DICABUT 23 Sep 2026 (lihat
--     docs/PLANNING-PERBAIKAN-MODUL-QMS-2026.md alur A), tetapi basis data
--     pengembang yang sudah telanjur di-seed sebelum tanggal itu masih menyimpan
--     barisnya. Tidak ada lagi kode yang membacanya - baris ini membersihkannya.
--     Aman dijalankan walau tabelnya sudah bersih.
DELETE FROM blims_master_item WHERE module IN ('QMS_CAPA', 'QMS_CAPASTEP', 'QMS_CAPALOG');

-- 2c. Sisa module Uji Profisiensi yang LAMA. Tabel datar QMS_PT diganti tampilan
--     folder (QMS_PTFOLDER/QMS_PTDOC/QMS_PTPESERTA) pada 23 Sep 2026 - alur D.
--     Alasannya sama dengan 2b: tidak ada lagi kode yang membaca module ini.
DELETE FROM blims_master_item WHERE module IN ('QMS_PT', 'QMS_PTRESULT', 'QMS_PTCERT', 'QMS_PTLOG');

-- 3. Pastikan bersih (harus 0) dan data client masih ada (harus 177).
SELECT COUNT(*) AS sisa_dummy   FROM blims_master_item WHERE c9 = 'UJI-MASIF';
SELECT COUNT(*) AS sisa_capa    FROM blims_master_item WHERE module LIKE 'QMS_CAPA%';
SELECT COUNT(*) AS sisa_pt_lama FROM blims_master_item
 WHERE module IN ('QMS_PT', 'QMS_PTRESULT', 'QMS_PTCERT', 'QMS_PTLOG');
SELECT COUNT(*) AS metode_asli  FROM blims_master_item WHERE module = 'QMS_METODE';

-- ---------------------------------------------------------------------------
-- 4. Berkasnya di disk dibuang terpisah - tidak ada perintah SQL untuk itu.
--    Semua berkas buatan seeder masif berawalan uji-masif-:
--
--      Linux/macOS : rm ~/labcore/uploads/blims/qms/uji-masif-*
--      Windows     : del "%USERPROFILE%\labcore\uploads\blims\qms\uji-masif-*"
--
--    Berkas lain di folder itu (seed-*.pdf milik client, unggahan pengguna)
--    TIDAK boleh ikut dihapus.
--
--    Isi laporan bulanan "tulis langsung" bernama mreport-body-<id>.html dan
--    tidak berawalan uji-masif-; berkasnya menjadi yatim setelah barisnya
--    dihapus tetapi tidak mengganggu apa pun. Buang manual bila perlu.
-- ---------------------------------------------------------------------------

-- ===========================================================================
-- MENGULANG DARI NOL
--   Cara paling bersih bukan skrip ini, melainkan membuang basis data lokalnya:
--     rm -rf data-lokal/ ~/labcore/uploads/blims/qms/uji-masif-*
--     mvn spring-boot:run -Dspring-boot.run.profiles=h2
--   Seedernya deterministik (Random(42)), jadi hasilnya sama persis tiap kali.
-- ===========================================================================
