# Dokumen Hasil FX-03 — Nama Dokumen / Teks Terpotong (Elipsis)

## 1. Ringkasan Pekerjaan
Memperbaiki seluruh pemotongan teks/nama dokumen (NO 41) pada template modul QMS. Mengganti pola `text-overflow: ellipsis; white-space: nowrap; overflow: hidden` dan `-webkit-line-clamp` dengan wrapping yang fleksibel (`overflow-wrap: anywhere; word-break: break-word; white-space: normal`) pada nama file, judul dokumen, dan tabel modul QMS tanpa mengubah `.xl-table` global.

## 2. Daftar File yang Diubah
- `src/main/resources/templates/blims/qms-subk-year.html`: Mengganti `.xl-table` pada tabel daftar subkontraktor dengan styling wrapping normal.
- `src/main/resources/templates/blims/qms-subk-row.html`: Mengganti `.fn` ellipsis dengan `overflow-wrap: anywhere; word-break: break-word; white-space: normal`.
- `src/main/resources/templates/blims/qms-kum-detail.html`: Mengganti `.fn` ellipsis pada berkas KUM dengan text wrapping.
- `src/main/resources/templates/blims/qms-krd-detail.html`: Mengganti `.fn` ellipsis pada berkas KRD dengan text wrapping.
- `src/main/resources/templates/blims/qms-audit-detail.html`: Mengganti `.fn` ellipsis pada berkas audit internal dengan text wrapping.
- `src/main/resources/templates/blims/qms-extaudit-detail.html`: Mengganti `.fn` ellipsis pada berkas audit eksternal dengan text wrapping.
- `src/main/resources/templates/blims/qms-vendor.html`: Mengganti pemotong nama file vendor tracking dengan text wrapping.
- `src/main/resources/templates/blims/qms-survey-detail.html`: Mengganti ellipsis pada `.sv-filemeta b` dan `.sv-tablewrap td` dengan text wrapping.
- `src/main/resources/templates/blims/qms-mreport.html`: Mengganti `-webkit-line-clamp` dan ellipsis pada `.mr-ttl` dengan text wrapping.
- `src/main/resources/templates/blims/qms-layout.html`: Mengganti ellipsis pada `.qms-li b` dan `.qms-li small` dengan text wrapping.

## 3. Checklist Kriteria Selesai
- ✅ Tidak ada deklarasi `text-overflow: ellipsis` yang tersisa pada seluruh template `qms-*.html`.
- ✅ Seluruh nama berkas dan judul dokumen menggunakan `overflow-wrap: anywhere; word-break: break-word; white-space: normal`.
- ⏳ Menunggu uji browser untuk verifikasi visual dan eksekusi skrip konsol JS di lebar desktop dan mobile.

## 4. Hasil Test Otomatis
- `mvn -o -q test-compile`: Bersih tanpa error.

## 5. Keputusan / Penyimpangan dari Planning
- Sesuai instruksi planning, tidak mengubah `.xl-table` global agar modul LIMS non-QMS tidak terpengaruh.

## 6. Sisa Pekerjaan / Catatan untuk Kode Berikutnya
- Pola `overflow-wrap: anywhere; word-break: break-word; white-space: normal` pada nama file dan dokumen harus terus dipertahankan saat membuat template baru pada QA-01 sampai MS-05.
