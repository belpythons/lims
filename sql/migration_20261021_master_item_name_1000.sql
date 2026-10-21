-- 21-10-2026: BLIMS_MASTER_ITEM.NAME 250 -> 1000.
-- Uraian temuan audit (QMS_FINDING) disimpan di kolom NAME; uraian 277 karakter
-- memicu ORA-12899 dan halaman 500 di /qms/audit/{id}/finding.
-- Idempoten: hanya melebarkan bila kolom masih < 1000.
set serveroutput on
declare
  v_len number;
begin
  select char_length into v_len from user_tab_columns
   where table_name='BLIMS_MASTER_ITEM' and column_name='NAME';
  if v_len < 1000 then
    execute immediate 'alter table blims_master_item modify (name varchar2(1000 char))';
    dbms_output.put_line('NAME dilebarkan: '||v_len||' -> 1000');
  else
    dbms_output.put_line('NAME sudah '||v_len||', tidak diubah');
  end if;
end;
/
select column_name, data_type, char_length, char_used from user_tab_columns
 where table_name='BLIMS_MASTER_ITEM' and column_name='NAME';
