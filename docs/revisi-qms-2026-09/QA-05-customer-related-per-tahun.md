# QA-05 — Customer Related: halaman awal kartu per tahun

**Sheet:** NO 29 butir 1–2 · **URL:** `/qms/p/customer-feedback` · **Bergantung:** –

## Permintaan
1. "Ketika klik sub navbar Customer Related, yg pertama muncul itu **tahunnya dulu**, contohnya kayak
   `/qms/p/kaji-ulang`."
2. "Kalo udh muncul per tahun baru pas di klik masuk ke page yg kayak di GAMBAR 1 itu."

## Pola acuan (sudah ada)
`BlimsQmsKumController.list()` (`/qms/p/kaji-ulang`) + `qms-kum.html`: kartu per tahun (tahun berdata + tahun
berjalan), badge status, progres, tombol **Buka** atau **Buat & Isi** (POST add-year). Pola yang sama baru dipakai
di `BlimsQmsSubkController` + `qms-subk.html` (versi paling ringkas — salin dari sini).

## Kondisi sekarang
- `BlimsQmsFeedbackController.java` list :91 (param `jenis,status,survey,tab`) → `qms-feedback.html`
  (395 baris, 4 tab + kartu survey dengan dropdown pemilih survey :93-101).
- Tahun = `QMS_SURVEY.c1` (satu survey ≈ satu tahun). `BlimsQmsSurveyController` create :121, detail `/qms/survey/{id}` :152.

## Langkah
1. Ubah `GET /qms/p/customer-feedback` menjadi **halaman kartu per tahun** (template baru `qms-cr-years.html`
   atau ganti isi `qms-feedback.html`): kelompokkan `QMS_SURVEY` per c1; kartu menampilkan tahun, jumlah
   responden (num2 atau jumlah `QMS_CSRESP` Included), skor rata-rata + kategori bila ada.
2. Kartu tahun tanpa survey → tombol **Buat & Isi** (POST membuat `QMS_SURVEY` tahun tsb, redirect ke halaman tahun).
3. Klik kartu → halaman tahun (hasil QA-06). Sampai QA-06 dikerjakan, arahkan ke halaman lama dengan
   `?survey={id}` supaya tidak ada tautan mati.
4. **Register Customer Feedback lama (`QMS_FEEDBACK`) — keputusan 24 Sep 2026:** tidak lagi menjadi menu/halaman
   utama; alur utama = Pilih Tahun → Unggah (G-Form + Excel) → Analisa 1 halaman. Keluhan insidental di luar survei
   pindah ke seksi **"Catatan Keluhan Khusus"** di dalam halaman tahun (dikerjakan di QA-06):
   - Di QA-05 cukup: halaman kartu tahun **tidak** menampilkan register; route lama `/qms/feedback/{id}` dan
     POST-nya tetap hidup (dipakai QA-06), data tidak dihapus.
   - Tahun sebuah catatan = tahun dari `QMS_FEEDBACK.c1` (tanggal). Kartu tahun boleh menampilkan jumlah catatan
     keluhan khusus tahun tsb sebagai angka kecil.
5. Kartu dashboard QMS (`indeksTerkini`, `qms-dash-tabs.html:292-315`) tetap mengarah ke halaman yang benar.

## Kriteria selesai
- Klik menu Customer Related → tampil kartu per tahun, persis gaya Kaji Ulang Manajemen.
- Klik tahun → masuk ke halaman analisa tahun tsb.

## Uji
- Test render daftar dengan 2 survey (2024, 2025) + tahun berjalan → 3 kartu, urut menurun.
