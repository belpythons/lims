# MS-01 — Metode Uji: filter kolom, No. Terbit, Status, input admin saja

**Sheet:** NO 30 · **URL:** `/qms/p/metode-uji` → `/qms/metode/{jenis}/{lab}` (mis. `/qms/metode/TKI/gas`) ·
**Bergantung:** –

## Permintaan
1. "Masing-masing folder disini tambahin **kolom filter tabelnya**. Semua [tabel] belum ada filter tabelnya, baru
   yg buat input aja. **Input ini cuma dari admin** ya jadi yg lain gabisa input."
2. "Tiap-tiap tabel di folder itu tambahin **No. Terbit** dan **status (Active / Withdrawn)**."

Gambar: "Daftar TKI - Gas Laboratory" — baris input di atas (No. Dokumen, Judul, Revisi, Tgl. Terbit, Keterangan,
Tambah) digaris oranye; di bawahnya tabel tanpa filter.

## Kondisi sekarang (`BlimsQmsMetodeController.java`, `qms-metode-tabel.html`)
- Folder statis :67-75 — `JENIS` TKI/TKPA/TKO/TRA; `LABS` gas/wet/enviro (Oil/LNG sengaja dihapus, lihat :61-65).
  TKO tanpa folder lab (`qms-metode-tko.html`).
- `QMS_METODE`: c1=jenis, c2=nama lab, code=No. Dokumen, name=Judul, c3=Revisi, c4=Tgl Terbit (teks),
  description=Keterangan, orderNo, status selalu "Active".
- Tabel: input `form.mu-add` :49-59 (muncul bila `canWrite` = ADMIN/MANAGER/REVIEWER, :83-89);
  kolom :72-80 = No., No. Dokumen, Judul Dokumen, Revisi, Tgl Terbit, Keterangan, Berkas. **Tidak ada filter apa pun.**
- Add :208 (docno, judul, rev, terbit, ket), delete :237, file :250.
- Pengguna lain `QMS_METODE`: `BlimsParamMapping.java:42`, `BlimsSampleTest.java:42`, `BlimsController.java:5240`,
  `maintenance-general.html:451,534`, `preparation.html:111` — **jangan ubah arti field yang sudah ada**.
- Seeder: `BlimsQmsMetodeSeeder` (JSON `/blims-seed/register-metode.json`), `BlimsQmsMasifMethodSeeder`.

## Pola acuan
`qms-forms.html` sudah punya No. Terbit (c6 di Forms) + Status badge + filter bar — CSS :7-29, input :68-95,
filter :97-109, tabel :111-171; controller `BlimsQmsFormController.list` :98-125.

## Langkah
1. Field baru di `QMS_METODE`: **c5 = No. Terbit** (kosong untuk data lama → tampil "-"), `status` = **Active** /
   **Withdrawn** (data lama sudah "Active"). Pastikan c5 tidak dipakai pembaca lain (grep `QMS_METODE` + `getC5`).
2. Input (tambah) + No. Terbit + dropdown Status. Tambah juga **Edit** baris (modal) agar status bisa diubah ke Withdrawn.
3. **Hanya admin**: tambah `isAdmin(auth)` (ROLE_ADMIN) → dipakai untuk form input, edit, hapus, unggah berkas;
   route POST menolak non-admin. Pengguna lain hanya lihat + Preview/Download.
4. **Filter kolom** di setiap tabel folder (TKI/TKPA/TRA × gas/wet/enviro, dan daftar TKO): baris filter tepat di
   bawah header (`<tr class="flt">` berisi input teks per kolom No. Dokumen, Judul, Revisi, No. Terbit, Tgl Terbit,
   Keterangan + select Status). Filter sisi klien (JS kecil, tanpa library) — data per folder kecil (< 200 baris).
5. Kolom akhir: No. · No. Dokumen · Judul Dokumen · Revisi · **No. Terbit** · Tgl Terbit · Keterangan · **Status** · Berkas.
   Badge status: Active hijau, Withdrawn abu/merah (pola `st-badge` Forms).
6. Judul panjang wrap (NO 41).
7. Ini tabel acuan untuk sheet NO 31/35/36/37 ("kayak `/qms/metode/TKI/gas` versi revisi") — buat rapi dan
   reusable (mis. JS filter di satu fungsi `qmsTableFilter(tableId)` di `qms-layout :: scripts`).

## Kriteria selesai
- Semua tabel folder punya baris filter kolom; No. Terbit & Status tampil dan bisa diisi/diubah.
- Login non-admin: tidak ada form input/edit/hapus/unggah; POST langsung → ditolak.

## Uji
- Test controller: non-admin POST add → redirect dengan pesan izin, tidak menyimpan.
- Test render: header memuat "No. Terbit" dan "Status"; ada `tr.flt`.
- Browser: ketik "PENENTUAN" di filter Judul → baris tersaring; pilih Withdrawn → hanya Withdrawn.
