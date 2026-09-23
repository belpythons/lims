# FX-03 — Nama dokumen / teks terpotong (elipsis)

**Sheet:** NO 41 ("Pastikan untuk tiap-tiap nama dokumen jangan ada yg terpotong") · **Bergantung:** – ·
**Sumber temuan:** TESTING (NO 41 ❌)

## Lokasi yang terbukti terpotong
1. `qms-subk-year.html` — tabel memakai `.xl-table` bawaan: `white-space:nowrap; text-overflow:ellipsis`.
   Contoh "PT Sucofindo (Persero) Cabang Balikpapan" → "PT Sucofindo (Perse…".
2. `qms-subk-row.html` — `.km-meta .fn { overflow:hidden; text-overflow:ellipsis; white-space:nowrap }`
   (nama file checklist). Pola ini disalin dari `qms-kum-detail.html` — **periksa juga** halaman KUM, KRD, Audit.
3. `qms-vendor.html:128` — `max-width:180px; white-space:nowrap; overflow:hidden; text-overflow:ellipsis` pada nama file.

## Langkah
1. Cari pola pemotong di seluruh template QMS:
   `rg -n "text-overflow:\s*ellipsis|-webkit-line-clamp" src/main/resources/templates/blims/qms-*.html`
   dan gaya `.xl-table td` di `layout.html` / `static/css/blims.css`.
2. Untuk tabel QMS yang berisi nama/judul dokumen: pakai pola `.mu-table` (`qms-forms.html:25-26`) —
   `table-layout:fixed; white-space:normal; overflow-wrap:break-word; word-break:break-word`. Jangan ubah
   `.xl-table` global (dipakai modul LIMS lain yang sengaja satu baris) — tambahkan kelas di tabel QMS saja.
3. Nama file: ganti elipsis dengan `overflow-wrap:anywhere` (nama file panjang tanpa spasi tetap turun baris).
4. Kolom tombol Action tetap `white-space:nowrap` (hanya tombol, bukan nama).
5. Cek di lebar 1400px dan 375px (mobile).

## Kriteria selesai
- Tidak ada nama/judul dokumen yang berakhir "…" di halaman QMS yang disentuh.
- JS cek di konsol tidak menemukan sel terpotong:
  ```js
  [...document.querySelectorAll('main td, main .fn')].filter(e=>e.scrollWidth>e.clientWidth+1 && getComputedStyle(e).textOverflow==='ellipsis').length === 0
  ```

## Uji
- Jalankan cek JS di: `/qms/subk/{id}`, `/qms/subk/row/{id}`, `/qms/p/vendor-document-tracking`, `/qms/kum/{id}`,
  `/qms/audit/{id}`.
