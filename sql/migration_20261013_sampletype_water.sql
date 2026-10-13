-- 13-10-2026: Register Routine - Powder & Solid dihapus, Liquid diganti Water.
-- Pilihan jenis di /laboratory/register-routine dibaca dari master SAMPLETYPE
-- + kolom c1 master SUBSTANCE (BlimsController ~1269), jadi cukup ubah data.
-- Riwayat blims_sample.sample_type lama ('Liquid') sengaja TIDAK diubah.
set lines 200 pages 100
col name for a30
col c1 for a20
prompt == SEBELUM ==
select id, name, status from blims_master_item where module='SAMPLETYPE' order by id;
select c1, count(*) jml from blims_master_item where module='SUBSTANCE' and c1 in ('Liquid','Powder','Solid','Water') group by c1;

-- Powder & Solid: nonaktif (bukan DELETE, supaya bisa dipulihkan)
update blims_master_item set status='Inactive' where module='SAMPLETYPE' and name in ('Powder','Solid');
-- Liquid -> Water (lewati bila SAMPLETYPE Water sudah ada: cukup nonaktifkan Liquid)
update blims_master_item set name='Water' where module='SAMPLETYPE' and name='Liquid'
   and not exists (select 1 from blims_master_item where module='SAMPLETYPE' and name='Water');
update blims_master_item set status='Inactive' where module='SAMPLETYPE' and name='Liquid';
update blims_master_item set c1='Water' where module='SUBSTANCE' and c1='Liquid';

prompt == SESUDAH ==
select id, name, status from blims_master_item where module='SAMPLETYPE' order by id;
select c1, count(*) jml from blims_master_item where module='SUBSTANCE' and c1 in ('Liquid','Powder','Solid','Water') group by c1;
commit;
