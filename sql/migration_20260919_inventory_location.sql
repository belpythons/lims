-- =============================================================================
-- Migrasi Skema Oracle: Lokasi Rak, Shelf, & Posisi Inventory (BLIMS_MASTER_ITEM)
-- Tanggal: 19 September 2026
-- Rujukan: PLANNING-LANJUTAN-INVENTORY-BARCODE-CHATBOT.md (Gelombang 3)
-- =============================================================================

-- Tambahkan kolom c7 (Rak), c8 (Shelf), dan c9 (Posisi) pada tabel BLIMS_MASTER_ITEM
-- jika belum ada pada instalasi basis data Oracle XE target.

DECLARE
  v_count NUMBER;
BEGIN
  SELECT COUNT(*) INTO v_count FROM user_tab_cols WHERE table_name = 'BLIMS_MASTER_ITEM' AND column_name = 'C7';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'ALTER TABLE blims_master_item ADD (c7 VARCHAR2(255))';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_tab_cols WHERE table_name = 'BLIMS_MASTER_ITEM' AND column_name = 'C8';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'ALTER TABLE blims_master_item ADD (c8 VARCHAR2(255))';
  END IF;

  SELECT COUNT(*) INTO v_count FROM user_tab_cols WHERE table_name = 'BLIMS_MASTER_ITEM' AND column_name = 'C9';
  IF v_count = 0 THEN
    EXECUTE IMMEDIATE 'ALTER TABLE blims_master_item ADD (c9 VARCHAR2(255))';
  END IF;
END;
/
COMMIT;
