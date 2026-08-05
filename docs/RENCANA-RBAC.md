# Rencana Tahap 2c — hak akses pindah ke database

Belum dikerjakan. Dokumen ini rencananya, supaya bisa direview lebih dulu —
langkah ini **mengubah kontrol akses**, jadi tidak boleh dikerjakan diam-diam.

## 1. Keadaan sekarang

Hak akses aplikasi ini hampir seluruhnya ditentukan di satu tempat,
`SecurityConfig`, berdasarkan URL:

| Aturan | Berlaku untuk |
|---|---|
| `permitAll` | `/css/**`, `/js/**`, `/img/**`, `/webjars/**`, `/`, `/login`, `/feedback`, empat halaman laboratorium publik, `/blims/media-file/**`, `/blims/media-slot/**` |
| `hasRole("ADMIN")` | `/admin/**`, `/h2-console/**` |
| `hasAnyRole("ADMIN","MANAGER","SUPERVISOR","REVIEWER")` | `/lab-data/shift-routine`, `/lab-data/shift-routine/**` |
| `hasAnyRole("ADMIN","REVIEWER","MANAGER")` | `/lhu/review/**` |
| `authenticated` | **semua sisanya** |

Artinya: **seluruh module BLIMS (Laboratory Data, QMS, MPS, Maintenance,
Library, dst) terbuka untuk siapa pun yang berhasil login**, tanpa membedakan
peran. Dua aturan berperan di tengah tabel itu menunjuk `/lab-data/**` dan
`/lhu/**` — keduanya stack lama yang sudah tidak dipakai.

Menambah peran baru atau mengubah siapa boleh apa hari ini berarti **mengubah
kode dan build ulang**. Itulah yang mau dihilangkan.

## 2. Yang sudah tersedia setelah Tahap 2b

- Tabel `app_page`, `app_role`, `app_role_page`, `app_user`, `app_user_role`
  sudah ada dan terisi (18 halaman admin, 7 role, 7 user hasil sinkron).
- `PageAccessGuard` siap dipakai:
  - `require("/url/halaman")` — untuk handler GET; melempar `AccessDeniedException`
    kalau user tidak punya hibah apa pun, dan mengembalikan `page_name` yang bisa
    langsung dipakai sebagai judul halaman.
  - `requireAction("/url/halaman", "UPDATE")` — untuk handler POST.
  - `hasAction(...)` — untuk menyembunyikan tombol di template.
- Kode aksi yang tersedia: `READ`, `CREATE`, `UPDATE`, `DELETE`, `ADD`,
  `REMOVE`, `SUBMIT` (katalog `PAGE_ACTION`).
- Layar `/admin/role` dan `/admin/page` sudah hidup, jadi setelah langkah ini
  selesai **perubahan hak akses tidak perlu build ulang lagi** — cukup lewat UI.

## 3. Langkah, dengan urutan yang menjaga perilaku tetap sama

**Langkah 1 — daftar halaman, diambil dari kode.**
`scripts/daftar-halaman.py` membaca anotasi `@RequestMapping`/`@GetMapping` di
seluruh controller dan mencetak daftar URL sebenarnya. Daftar itu yang masuk
`app_page`. **Tidak ada URL yang dikarang.**

**Langkah 2 — hibah awal = persis sama dengan hari ini.**
Karena hari ini semua user yang login bisa membuka semua halaman module, hibah
awalnya: **setiap role mendapat semua aksi pada semua halaman module**, kecuali
halaman `/admin/**` yang tetap hanya untuk ADMIN. Dengan begitu penambahan
`PageAccessGuard` **tidak mengubah apa pun** — dan itu bisa diuji dengan cara
yang sama seperti tahap sebelumnya (halaman diadu byte-per-byte).

**Langkah 3 — pasang `PageAccessGuard` di controller.**
Satu baris `guard.require(...)` di setiap handler GET halaman, dan
`guard.requireAction(..., "CREATE"/"UPDATE"/"DELETE")` di handler POST.
Dikerjakan per module supaya bisa diuji sepotong-sepotong.

**Langkah 4 — pengetatan, oleh client.**
Setelah mekanismenya jalan, client menentukan siapa boleh apa lewat
`/admin/role`. Tidak ada kode yang berubah lagi.

**Langkah 5 — bersih-bersih.**
Aturan `hasAnyRole(...)` untuk `/lab-data/**` dan `/lhu/**` di `SecurityConfig`
ditinjau: stack itu sudah tidak dipakai, tetapi penghapusannya dipisah dari
langkah ini supaya tidak bercampur.

## 4. Yang harus diputuskan client (bukan oleh kami)

Matriks role × halaman. Ini **tidak boleh ditebak** — sama seperti data Plant,
Unit, Substance, dan personel, hak akses adalah keputusan client.

Yang perlu dijawab, minimal:

1. Role apa saja yang benar-benar dipakai, dan artinya apa? Saat ini ada 7 baris
   di tabel `roles`.
2. Untuk tiap module (Laboratory Data, QMS, MPS, Maintenance, Library,
   Chain of Custody, Sample Storage, Procedure): role mana yang boleh
   **melihat**, mana yang boleh **mengisi**, mana yang boleh
   **memvalidasi/menyetujui**?
3. Apakah pemisahan sudah cukup di tingkat halaman, atau perlu sampai tingkat
   tombol (mis. boleh melihat hasil uji tetapi tidak boleh mengubah)?

Sebelum jawaban itu ada, Langkah 1–3 tetap bisa dikerjakan karena hibah awalnya
menyalin perilaku yang sekarang.

## 5. Risiko dan cara mundur

| Risiko | Penanganan |
|---|---|
| Salah hibah membuat user kehilangan akses | Hibah awal = semua role dapat semua; pengetatan menyusul lewat UI dan bisa dibatalkan lewat UI juga |
| `PageAccessGuard` melempar `AccessDeniedException` yang belum ada halamannya | Sediakan halaman 403 aplikasi lebih dulu (platform punya `GlobalExceptionHandler`, tetapi sengaja tidak di-scan — lihat `docs/STANDARISASI.md`) |
| Tabel `app_*` kosong di database produksi saat pertama deploy | `PlatformRbacBridge` mengisinya saat boot, idempoten, dan dibungkus try/catch sehingga kegagalannya tidak menghentikan aplikasi |
| Sinkron user berhenti berjalan | `users` tetap sumber kebenaran login; kalau `app_user` tertinggal, yang gagal hanya pengecekan halaman, bukan login |
