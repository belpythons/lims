-- Menyelaraskan MPS_PERSON di 8103 dengan daftar personel resmi (41 orang).
--
-- TIDAK ADA BARIS YANG DIHAPUS. Ke-18 orang yang sudah ada diubah DI TEMPAT --
-- nama dipendekkan mengikuti daftar dan kelompoknya diisi -- supaya id-nya tetap
-- dan roster jadwal miliknya (anak MPS_SCHED) tidak ikut hilang.
--
-- Nama lengkap aslinya disimpan di c9 sebagai jejak, jadi perubahan ini bisa
-- dibalik. c9 hanya ditulis kalau masih kosong, sehingga skrip ini aman diulang.
set define off;

update blims_master_item set c9 = nvl(c9, 'RONGGO AHMAD WIKANSWASTO'), name = 'Ronggo', c4 = 'Daily', order_no = 1 where module = 'MPS_PERSON' and upper(name) = upper('RONGGO AHMAD WIKANSWASTO');
update blims_master_item set c9 = nvl(c9, 'LIESLI INDAH'), name = 'Liesli', c4 = 'Daily', order_no = 2 where module = 'MPS_PERSON' and upper(name) = upper('LIESLI INDAH');
update blims_master_item set c9 = nvl(c9, 'RIKA MUSTIKA'), name = 'Rika', c4 = 'Daily', order_no = 3 where module = 'MPS_PERSON' and upper(name) = upper('RIKA MUSTIKA');
update blims_master_item set c9 = nvl(c9, 'AULIA TULANANDA'), name = 'Aulia', c4 = 'Daily', order_no = 4 where module = 'MPS_PERSON' and upper(name) = upper('AULIA TULANANDA');
update blims_master_item set c9 = nvl(c9, 'TIARA SARI PERTIWI'), name = 'Tiara', c4 = 'Daily', order_no = 5 where module = 'MPS_PERSON' and upper(name) = upper('TIARA SARI PERTIWI');
update blims_master_item set c9 = nvl(c9, 'CANDRA ADITYA WIGUNA'), name = 'Candra', c4 = 'Daily', order_no = 6 where module = 'MPS_PERSON' and upper(name) = upper('CANDRA ADITYA WIGUNA');
update blims_master_item set c9 = nvl(c9, 'Agus S.'), name = 'Agus', c4 = 'Shift A', order_no = 107 where module = 'MPS_PERSON' and upper(name) = upper('Agus S.');
update blims_master_item set c9 = nvl(c9, 'FAIZA FATIKATUS SOLEHAH'), name = 'Faiza', c4 = 'Shift A', order_no = 108 where module = 'MPS_PERSON' and upper(name) = upper('FAIZA FATIKATUS SOLEHAH');
update blims_master_item set c9 = nvl(c9, 'IKA DALU PRASETYAWAN'), name = 'Dalu', c4 = 'Shift A', order_no = 109 where module = 'MPS_PERSON' and upper(name) = upper('IKA DALU PRASETYAWAN');
update blims_master_item set c9 = nvl(c9, 'MUHAMAD YUSUF SOLIHIN'), name = 'Yusuf', c4 = 'Shift B', order_no = 210 where module = 'MPS_PERSON' and upper(name) = upper('MUHAMAD YUSUF SOLIHIN');
update blims_master_item set c9 = nvl(c9, 'ARIEF RACHMAN'), name = 'Arief', c4 = 'Shift B', order_no = 211 where module = 'MPS_PERSON' and upper(name) = upper('ARIEF RACHMAN');
update blims_master_item set c9 = nvl(c9, 'ABIKRISNA REKASINA IVANOV'), name = 'Abi', c4 = 'Shift B', order_no = 212 where module = 'MPS_PERSON' and upper(name) = upper('ABIKRISNA REKASINA IVANOV');
update blims_master_item set c9 = nvl(c9, 'ADHY PRIYO PAMBUDI'), name = 'Adhy', c4 = 'Shift B', order_no = 213 where module = 'MPS_PERSON' and upper(name) = upper('ADHY PRIYO PAMBUDI');
update blims_master_item set c9 = nvl(c9, 'Ardiansyah'), name = 'Ardi', c4 = 'Shift C', order_no = 314 where module = 'MPS_PERSON' and upper(name) = upper('Ardiansyah');
update blims_master_item set c9 = nvl(c9, 'FITRIANY RATUAN'), name = 'Fitry', c4 = 'Shift C', order_no = 315 where module = 'MPS_PERSON' and upper(name) = upper('FITRIANY RATUAN');
update blims_master_item set c9 = nvl(c9, 'JALU BIMANTARA'), name = 'Jalu', c4 = 'Shift C', order_no = 316 where module = 'MPS_PERSON' and upper(name) = upper('JALU BIMANTARA');
update blims_master_item set c9 = nvl(c9, 'ROHMAT HIDAYAT'), name = 'Rohmat', c4 = 'Shift D', order_no = 417 where module = 'MPS_PERSON' and upper(name) = upper('ROHMAT HIDAYAT');
update blims_master_item set c9 = nvl(c9, 'FERRY OKTAFRIYANTO'), name = 'Ferry', c4 = 'Shift D', order_no = 418 where module = 'MPS_PERSON' and upper(name) = upper('FERRY OKTAFRIYANTO');

-- 23 orang baru
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Cheryn', 'Daily', 'Active', 51 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Cheryn'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Dewi', 'Daily', 'Active', 52 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Dewi'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Ayub', 'Daily', 'Active', 53 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Ayub'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Cepi', 'Daily', 'Active', 54 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Cepi'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Duduh', 'Daily', 'Active', 55 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Duduh'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Junaidi', 'Daily', 'Active', 56 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Junaidi'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Bahrul', 'Daily', 'Active', 57 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Bahrul'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Jumansyah', 'Daily', 'Active', 58 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Jumansyah'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Reimun', 'Daily', 'Active', 59 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Reimun'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Dedik', 'Daily', 'Active', 60 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Dedik'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Andi', 'Daily', 'Active', 61 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Andi'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Supri', 'Daily', 'Active', 62 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Supri'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Winarto', 'Daily', 'Active', 63 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Winarto'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Budiono', 'Daily', 'Active', 64 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Budiono'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Wafi', 'Shift A', 'Active', 165 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Wafi'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Daus', 'Shift A', 'Active', 166 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Daus'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Faqih', 'Shift B', 'Active', 267 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Faqih'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Nisa', 'Shift B', 'Active', 268 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Nisa'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Santi', 'Shift C', 'Active', 369 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Santi'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Rizky', 'Shift C', 'Active', 370 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Rizky'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Sekar', 'Shift D', 'Active', 471 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Sekar'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Tatik', 'Shift D', 'Active', 472 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Tatik'));
insert into blims_master_item (id, module, name, c4, status, order_no) select SEQ_BLIMS_MASTER_ITEM.nextval, 'MPS_PERSON', 'Ilham', 'Shift D', 'Active', 473 from dual where not exists (select 1 from blims_master_item where module = 'MPS_PERSON' and upper(name) = upper('Ilham'));

commit;

-- ringkasan sesudah dijalankan
select nvl(c4, '(kosong)') kelompok, count(*) jumlah
  from blims_master_item where module = 'MPS_PERSON'
 group by c4 order by 1;

