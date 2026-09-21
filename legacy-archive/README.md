# legacy-archive/

Arsip aplikasi "pre-blims" - modul LIMS lama yang digantikan sepenuhnya oleh
modul `blims/` (`/blims/...`) yang aktif sekarang. Dipindah ke sini (di luar
`src/`) supaya otomatis tidak ikut ter-compile/ter-scan Maven, tanpa perlu
exclude apa pun di `pom.xml`.

## Kenapa diarsipkan, bukan dihapus

Supaya riwayatnya tetap mudah ditelusuri tanpa perlu membongkar `git log`, dan
supaya kalau suatu saat perlu meninjau ulang sesuatu dari sana (mis. logika
lama yang mirip kebutuhan baru), sumbernya tinggal dibuka langsung di sini.

## Status tiap bagian sebelum diarsipkan

Semua kode di bawah ini dikonfirmasi mati per September 2026: tidak pernah
disentuh commit fitur sejak commit impor awal repo (`f979de3`) + downgrade
Java 8 (`635522e`), tidak tertaut dari UI `/blims` aktif, dan tidak ada di
`BlimsOnlyFilter.ALLOWED_PREFIXES`. Termasuk `RlsController` (`/rls`) - sempat
dicurigai masih aktif karena kata "RLS" banyak muncul di template `blims/*`,
tapi dipastikan itu hanya label field `batchCode` ("No. RLS"), bukan tautan
ke controller ini.

Isi:
- `java/.../controller/` - 19 controller (LabData, Equipment, Inventory
  Dashboard, Item, Procedure, Rls, Stock, Lhu, ShiftRoutine, WaterRoutine,
  LabModule, LabApi, HelpDesk, Chat, Cms, UserSettings, Dashboard, Report,
  Home)
- `java/.../service/` - 13 service pasangannya
- `java/.../repository/` - repository pasangan tiap model yang diarsipkan
- `java/.../model/` - 19 entity (Sample/SampleBatch/SampleTest dst.)
- `java/.../dto/` - 4 DTO
- `java/.../config/DataInitializer.java` - versi ASLI sebelum dipecah. Bagian
  Role/User-nya sudah dipindah ke `AuthAccountInitializer.java` (aktif, masih
  di `src/`) karena masih menyemai akun fallback (`admin`, `analyst1`, dst.);
  sisanya (Category/Rack/Supplier/Item/Equipment/Procedure) murni untuk modul
  mati ini.
- `templates/` - seluruh template yang hanya dirender controller di atas

**Tidak ikut diarsipkan** meski sempat masuk daftar awal:
- `model/SampleType.java` (+ repository) - ternyata masih dipakai langsung
  oleh `LimsDataInitializer` yang aktif.
- Root `templates/layout.html` - ternyata masih dipakai tiga layar admin yang
  aktif (`admin/users.html`, `admin/user_form.html`, `admin/logs.html`, milik
  `AdminController`/`LogController`). File itu **tetap ada di `src/`**, tapi
  sudah dibersihkan: menu sidebar-nya yang dulu penuh tautan ke modul mati di
  atas sudah dipangkas jadi tiga tautan yang benar-benar berfungsi (kembali
  ke aplikasi, Manajemen User, Log Aktivitas), dan CDN Bootstrap/Bootstrap
  Icons-nya diganti ke aset lokal (`static/css`, `static/js`) - lihat riwayat
  git pada file itu untuk versi sebelumnya.

## Cara mengembalikan (kalau suatu saat dibutuhkan lagi)

1. `git mv` isi `java/...` kembali ke `src/main/java/com/badak/laboratory/...`
   sesuai path aslinya, dan `templates/...` kembali ke
   `src/main/resources/templates/...`.
2. Gabungkan lagi blok Category/Rack/Supplier/Item/Equipment/Procedure dari
   `DataInitializer.java` ke dalam `AuthAccountInitializer.java` (atau
   kembalikan sebagai file terpisah) - jangan sampai dua `CommandLineRunner`
   berbeda sama-sama menyemai `Role`/`User`.
2. Jika `app.blims-only=true` sedang dipakai, tambahkan lagi prefix rute
   modul ini (`/rls`, `/equipment`, `/items`, `/stock`, dst.) ke
   `BlimsOnlyFilter.ALLOWED_PREFIXES`.
3. `mvn -q compile` untuk memastikan tidak ada yang bentrok dengan kode aktif
   yang sudah berubah sejak arsip ini dibuat.
