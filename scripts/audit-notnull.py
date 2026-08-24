# -*- coding: utf-8 -*-
"""Dijalankan DI SERVER. Mencari kolom NOT NULL bertipe teks yang isinya
string kosong pada basis data produksi -- persis kolom yang akan gagal dengan
ORA-01400 sesudah pindah ke Oracle, karena Oracle memperlakukan '' sebagai NULL.

    python3 audit_ora.py <jalur-db-tanpa-ekstensi>
"""
import subprocess, sys, os

DB = sys.argv[1] if len(sys.argv) > 1 else '/tmp/oraaudit/audit'
H2 = os.path.expanduser('~/.m2/repository/com/h2database/h2/2.2.224/h2-2.2.224.jar')
Q = chr(39)


def jalankan(sql):
    p = subprocess.run(
        ['java', '-cp', H2, 'org.h2.tools.Shell',
         '-url', 'jdbc:h2:' + DB, '-user', 'sa', '-password', ''],
        input=sql, capture_output=True, text=True)
    return p.stdout


daftar_sql = (
    "SELECT TABLE_NAME || '|' || COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS "
    "WHERE IS_NULLABLE = 'NO' AND DATA_TYPE LIKE '%CHAR%' "
    "AND TABLE_SCHEMA = 'PUBLIC' ORDER BY TABLE_NAME, COLUMN_NAME;\n"
).replace("'", Q)

kolom = []
for baris in jalankan(daftar_sql).splitlines():
    b = baris.strip()
    if '|' in b and not b.startswith('sql>') and b.count('|') == 1:
        tbl, col = [x.strip() for x in b.split('|')]
        if tbl and col and tbl.isupper() and col.isupper():
            kolom.append((tbl, col))

print('kolom NOT NULL bertipe teks: %d' % len(kolom))

# Satu pernyataan besar: UNION ALL semua hitungan, sekali jalan.
bagian = []
for tbl, col in kolom:
    bagian.append(
        "SELECT '{t}.{c}' AS KOLOM, COUNT(*) AS KOSONG FROM {t} WHERE {c} = ''"
        .format(t=tbl, c=col).replace("'", Q))
sql = ' UNION ALL '.join(bagian) + ' ORDER BY 2 DESC, 1;\n'

hasil = jalankan(sql)
bermasalah, aman, gagal = [], 0, []
for baris in hasil.splitlines():
    b = baris.strip()
    if b.startswith('sql>') or not b or '|' not in b:
        if 'Error' in b:
            gagal.append(b[:160])
        continue
    kiri, kanan = [x.strip() for x in b.rsplit('|', 1)]
    if not kanan.isdigit():
        continue
    n = int(kanan)
    if n > 0:
        bermasalah.append((kiri, n))
    else:
        aman += 1

print('')
print('=== KOLOM YANG SUDAH BERISI STRING KOSONG (akan gagal di Oracle) ===')
if bermasalah:
    for k, n in bermasalah:
        print('  %-46s %d baris' % (k, n))
else:
    print('  (tidak ada)')
print('')
print('kolom bersih : %d' % aman)
if gagal:
    print('kueri gagal  : %d' % len(gagal))
    for g in gagal[:5]:
        print('  ' + g)
