# Roadmap — ke mana aplikasi ini dibawa

> **Ditulis ulang 5 Agustus 2026.** Versi sebelumnya merencanakan pemindahan ke
> repo terpisah `BLIMS-old` (dulu `blims-gitea`) yang porting-nya ±60% jadi.
> Rencana itu **dibatalkan**: yang distandarkan justru repo ini, yaitu source
> yang benar-benar berjalan di produksi. Alasannya di bagian 1.

## 1. Kenapa rencana lama dibatalkan

Rencana lama: selesaikan porting di repo terpisah, jalankan berdampingan, lalu
pindah kalau terbukti setara.

Kenyataannya, repo terpisah itu **tampilan dan fiturnya sudah jauh berbeda** dari
yang dipakai client sehari-hari, sementara aplikasi di 8103 terus berkembang.
Jaraknya melebar, bukan menyempit — dan bagian yang paling banyak dipakai client
justru yang paling banyak berubah. Menyelesaikannya berarti mengejar sasaran yang
bergerak, dengan risiko akhirnya client menerima aplikasi yang "mirip tapi tidak
sama".

Yang dikerjakan sebagai gantinya adalah yang di dokumen lama disebut sebagai
"alternatif yang juga masuk akal": **membawa standar perusahaan ke source yang
hidup**, bukan sebaliknya. Ternyata bisa sekaligus — pustaka `com.badaklng:platform`
tetap dipasang, jadi standarnya diikuti penuh tanpa memindahkan siapa pun.

`BLIMS-old` **tidak dipakai lagi**.

## 2. Yang sudah tercapai

Semuanya di cabang `standarisasi/platform`. Rincian dan buktinya di
`STANDARISASI.md`; hak aksesnya di `RENCANA-RBAC.md`. Alur approval berjenjang
yang menjadi lanjutannya — belum dikerjakan — dirancang di `RENCANA-APPROVAL.md`.

| Kebutuhan yang mendorong perubahan | Status |
|---|---|
| Build yang bisa diulang siapa saja, dependensi terdeklarasi | **Selesai** — `pom.xml` menggantikan `javac` + tempel ke jar |
| Mengikuti bentuk proyek standar perusahaan | **Selesai** — Spring Boot 2.7.18 / Java 8, war + `weblogic.xml`, profil dev/prod, registry Gitea PTB_IT |
| Memakai pustaka bersama `com.badaklng:platform` | **Selesai** — layar admin, tabel `app_*`, `PageAccessGuard` |
| "Manajer/supervisor bisa akses menu tertentu, analis tidak" | **Selesai** — `app_role_page`, diatur lewat `/admin/role` tanpa build ulang |
| "Dept lain hanya Laboratory Data dan Library" | **Selesai** — role `CUSTOMER` dibatasi, terbukti 403 di module lain |
| "Supervisor cuti bisa digantikan sementara" | **Belum** — butuh delegasi peran; tabel `app_user_role` sudah mendukung banyak peran per user, tinggal alurnya |

## 3. Yang berikutnya

### Sekarang — menunggu review

Cabang `standarisasi/platform` menunggu review system analyst. **8103 masih
menjalankan jar lama.** Sebelum deploy: baca `STANDARISASI.md`, lalu `DEPLOY.md`.

### Berikutnya — hak akses per aksi

Sekarang penjagaan masih di tingkat halaman: boleh buka atau tidak. Yang belum:

- `requireAction(url, "CREATE"/"UPDATE"/"DELETE"/"SUBMIT")` supaya bisa
  "boleh melihat hasil uji, tidak boleh mengubahnya".
- `hasAction(...)` di template supaya tombol yang tidak berhak ikut disembunyikan.
- Menyembunyikan module yang tidak boleh dibuka dari sidebar — **mengubah
  tampilan**, jadi perlu persetujuan client lebih dulu.

Perlu keputusan client soal siapa boleh melakukan apa di dalam satu halaman.

### Berikutnya — alur approval untuk permintaan dept lain

Client: permintaan dari dept lain "butuh approval atasnya, entah itu manager nya
atau spv nya". Atasan bisa diambil dari `POS_REPORT_TO` di Oracle HR (lihat
`STRUKTUR.md`), jadi tidak perlu didaftarkan manual. Yang masih harus diputuskan:
approval-nya di titik mana, status apa saja yang ada, dan siapa yang boleh
mem-bypass.

### Berikutnya — delegasi peran (kasus "supervisor cuti")

`app_user_role` sudah mengizinkan satu orang punya beberapa peran, jadi secara
teknis tinggal: tambahkan peran Supervisor ke penggantinya lewat `/admin/user`,
cabut lagi saat yang bersangkutan kembali. Yang belum ada: masa berlaku otomatis
supaya tidak perlu diingat mencabutnya.

## 4. Hal yang harus jujur diakui

1. **Standar perusahaan memakai Spring Boot yang lebih lama** (2.7.18, dukungan
   resminya sudah berakhir) daripada versi aplikasi ini sebelumnya (3.2.5).
   Penurunan versi di Tahap 2a adalah konsekuensi mengikuti standar, **bukan**
   peningkatan teknis. Layak ditanyakan ke pemilik `platform` apakah ada rencana
   naik versi.

2. **Belum pernah dijalankan di WebLogic.** `weblogic.xml` sudah ada dan
   `packaging` sudah `war`, tapi 8103 masih dijalankan sebagai `java -jar`.
   Kalau nanti benar-benar dipindah ke WebLogic, itu harus diuji tersendiri.

3. **Database masih H2**, sedangkan standar perusahaan memakai Oracle. Skema
   sudah didokumentasikan di `sql/01_ddl.sql` dan seluruh SQL yang kami tulis
   sengaja portabel, tapi perpindahannya sendiri belum direncanakan dan bukan
   pekerjaan kecil — data client ada di dalamnya.

4. **Hak akses awal disalin dari perilaku hari ini**, bukan dari kebijakan
   tertulis. Role laboratorium mendapat semua halaman module karena memang begitu
   keadaannya sekarang, bukan karena ada yang menyatakan itu benar. Pengetatannya
   menunggu client.
