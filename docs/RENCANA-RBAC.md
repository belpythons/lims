# Hak akses halaman (Tahap 2c)

Sejak Tahap 2c, siapa boleh membuka halaman apa **ditentukan database**
(`app_role_page`), bukan kode. Mengubahnya cukup lewat `/admin/role` — tanpa
build ulang, tanpa restart.

## 1. Keputusan client (5 Agustus 2026)

> Dari Lab: Admin, Analyst, Supervisor/Chemist, Manager.
> Dari dept lain: kalau dia me-request, dia sebagai customer — butuh approval
> atasannya, entah manager atau spv-nya. Dept lain hanya bisa akses
> **Laboratory Data** dan **Library**. Hak akses lain masih ditunggu.

Yang dijalankan sekarang:

| Role di database | Hibah awal | Catatan |
|---|---|---|
| `ADMIN` | 114 halaman (96 module + 18 layar admin) | — |
| `ANALYST`, `SUPERVISOR`, `MANAGER` | 96 halaman module | Role laboratorium menurut client |
| `REVIEWER`, `VIEWER` | 96 halaman module | **Belum disebut client.** Dibiarkan seperti perilaku hari ini sampai ada keputusan. `REVIEWER` dipakai 2 pengguna, `VIEWER` 0 pengguna |
| `CUSTOMER` | 23 halaman: seluruh Laboratory Data + Library | Peran untuk orang dept lain |

Dua hal yang **kami putuskan sendiri** dan mudah diubah kalau keliru — cukup
lewat `/admin/role`, tidak perlu menyentuh kode:

1. `/blims/laboratory/access/**` (ganti sistem login, LDAP, parameter, sandi)
   **tidak** diberikan ke `CUSTOMER`. Itu layar administrasi, bukan bagian
   Laboratory Data yang dipakai pemohon.
2. Sisa Laboratory Data diberikan **seluruhnya** ke `CUSTOMER`, termasuk
   `result-entry`, `validation`, dan `approval`, karena kalimat client adalah
   "hanya bisa akses Laboratory Data dan Library" tanpa perincian di dalamnya.
   **Perlu dikonfirmasi**: apakah pemohon dari dept lain memang boleh membuka
   halaman pengisian hasil dan validasi, atau cukup register + lihat hasil?

Yang **belum** dikerjakan dari kalimat client: alur *approval atasan* untuk
permintaan dari dept lain. Itu fitur alur kerja, bukan hak akses halaman, dan
butuh keputusan lanjutan (siapa atasannya diambil dari mana — Oracle HR punya
`POS_REPORT_TO`, lihat `docs/STRUKTUR.md`).

## 2. Cara kerjanya

**Pendaftaran halaman.** `PlatformRbacBridge.registerModulePages()` membaca
`RequestMappingHandlerMapping` — rute yang benar-benar dikenal aplikasi — lalu
memasukkan yang layak jadi halaman ke `app_page`. Tidak ada daftar URL yang
ditulis tangan, jadi halaman baru muncul sendiri di `/admin/page` pada boot
berikutnya. Kriterianya: GET, di bawah `/blims`, tanpa path variable, bukan
endpoint data/berkas (`/api`, `/export`, `/download`, `/print`, `/file`, dst).
Hasilnya **96 halaman**.

Tiga URL sengaja tidak pernah didaftarkan supaya tidak ada yang terkunci dari
pintu masuknya sendiri: `/blims`, `/blims/modules-select`, `/blims/account`.

**Penegakan.** `PageAccessInterceptor` memeriksa setiap GET ke `/blims/**`.
Halaman yang tidak terdaftar dilewatkan apa adanya — termasuk semua halaman
berparameter seperti `/blims/qms/docs/{id}`, yang penjagaannya perlu pencocokan
per pola dan jadi langkah tersendiri.

Dipasang sebagai satu interceptor, bukan `pageAccessGuard.require()` di tiap
controller: aplikasi ini punya 514 pemetaan di 64 controller, dan setiap baris
penjaga yang lupa dipasang adalah lubang yang senyap. Tabel dan kelas penjaga
yang dipakai sama persis dengan cara platform.

**Sakelar darurat**, tanpa build ulang — di `labcore/application.properties`:

```properties
app.page-access.enforce=false
```

**Pengguna baru.** `LdapAuthenticationProvider` membuat baris `users` saat orang
dept lain login pertama kali (role `CUSTOMER`). Interceptor menyinkronkan orang
itu ke `app_user` saat itu juga; kalau gagal, permintaannya **dilewatkan**, tidak
ditolak.

**Hibah hanya sekali.** Baris `app_role_page` dibuat saat halaman atau role
pertama kali terlihat. Setelah itu boot berikutnya tidak pernah menimpanya —
pencabutan yang dilakukan admin lewat UI tetap bertahan.

## 3. Bukti

Diuji di port 8127 terhadap **salinan** database produksi:

| Diuji | Hasil |
|---|---|
| 15 halaman + login sebagai `admin`, diadu dengan 8103 | identik byte-per-byte |
| `admin` membuka QMS, MPS, Maintenance, Inventory, layar admin | 200 semua |
| Pengguna uji ber-role `CUSTOMER` — Laboratory Data, Library, register | 200 |
| Pengguna uji ber-role `CUSTOMER` — QMS, MPS, Maintenance, Inventory | **403** |
| Pengguna uji ber-role `CUSTOMER` — `/blims/laboratory/access/parameter` | **403** |
| Halaman 403 | template aplikasi (`templates/error/403.html`), bukan whitelabel |

Baris uji dibuat dengan awalan `UJI` di database salinan, sesuai aturan kerja.

## 4. Yang belum

1. **Aksi tulis (POST) belum dijaga** oleh hak akses halaman. Langkah
   berikutnya memakai `requireAction(url, "CREATE"/"UPDATE"/"DELETE")`, dan
   menyembunyikan tombolnya di template dengan `hasAction(...)`.
2. **Halaman berparameter** (`/blims/qms/docs/{id}`) belum terdaftar.
3. **Alur approval atasan** untuk permintaan dari dept lain.
4. Keputusan client untuk `REVIEWER` dan `VIEWER`, serta perincian isi
   Laboratory Data untuk `CUSTOMER` (poin 1 dan 2 di bagian atas).
