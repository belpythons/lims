-- Riwayat hasil rutin Lube Oil dari Excel Lab (lube_routine_FINAL.xlsx, 2020-01 s.d. 2026-10).
-- Satu baris per sampel x parameter. Dibaca BlimsRoutineResultController (tab Lube Oil + trend).
-- Tidak menyentuh tabel workflow (blims_sample/blims_sample_test).
WHENEVER SQLERROR EXIT FAILURE
CREATE TABLE blims_lube_hist (
  id        NUMBER(19)     PRIMARY KEY,
  tgl       DATE           NOT NULL,
  plant     VARCHAR2(100),
  unit      VARCHAR2(100),
  sub_unit  VARCHAR2(100),
  item      VARCHAR2(100)  NOT NULL,
  nilai     VARCHAR2(50),
  nilai_num NUMBER,
  satuan    VARCHAR2(30),
  remark    VARCHAR2(500),
  sumber    VARCHAR2(200)
);
CREATE INDEX ix_lube_hist_tgl ON blims_lube_hist (tgl);
CREATE INDEX ix_lube_hist_unit_item ON blims_lube_hist (unit, item, tgl);
EXIT
