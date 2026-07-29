# Keamanan

## 1. Kredensial tidak disimpan di git

`src/main/resources/application.properties` di repo ini memakai **placeholder**, bukan
kredensial asli:

```properties
spring.datasource.password=${BLIMS_DB_PASSWORD:}
hr-datasource.password=${BLIMS_HR_PASSWORD:}
ldap.service-password=${BLIMS_LDAP_PASSWORD:}
```

Alasannya: dua di antaranya adalah **kredensial korporat sungguhan** — password database
Oracle HR dan password service account LDAP. Sekali masuk ke riwayat git, kredensial itu
tersimpan permanen dan sulit dihapus, bahkan di Gitea internal sekalipun.

### Cara menyediakan nilai aslinya saat aplikasi berjalan

Baris pertama `application.properties` sudah berisi:

```properties
spring.config.import=optional:file:./config/secrets.properties
```

Jadi cukup buat berkas di **luar repo**, di sebelah jar yang berjalan:

```
/home/alfian/labcore/config/secrets.properties
```

Isinya:

```properties
spring.datasource.password=<nilai asli>
hr-datasource.password=<nilai asli>
ldap.service-password=<nilai asli>
```

`optional:` berarti aplikasi tetap jalan meski berkas itu tidak ada (berguna saat
pengembangan lokal). Berkas ini sudah masuk `.gitignore` — pastikan tetap begitu.

> Nilai asli saat ini masih ada di
> `/home/alfian/blims-work-lama/extracted/BOOT-INF/classes/application.properties`.
> Salin dari sana saat menyiapkan `secrets.properties`, **jangan** ditempel ke repo.

## 2. Temuan audit yang BELUM ditindaklanjuti

Hasil pemeriksaan aplikasi 8103, diurutkan dari yang paling mendesak. Semua ini masih
berlaku sampai sekarang:

| # | Temuan | Dampak |
|---|---|---|
| 1 | `/h2-console/**` ber-status `permitAll` **dan** `frameOptions` dimatikan | **Konsol database terbuka tanpa login.** Siapa pun yang bisa menjangkau server bisa membaca/mengubah seluruh data client. Paling mendesak. |
| 2 | Akun bawaan `admin` / `admin123` aktif di produksi (di-seed `DataInitializer`) | Password bisa ditebak siapa saja |
| 3 | CSRF dimatikan (`csrf.disable()`) | Rentan serangan lintas situs |
| 4 | Tidak ada timeout sesi, tidak ada kontrol sesi ganda | Sesi menganggur tidak pernah kedaluwarsa |
| 5 | `toString()` pada `model/User` ikut mencetak field `password` | Password bisa bocor ke berkas log |

Nomor 1 dan 2 sebaiknya diperbaiki lebih dulu — keduanya perubahan kecil di
`config/SecurityConfig.java` dan `DataInitializer`.

## 3. Hak akses (role) — keterbatasan saat ini

Hak akses di aplikasi ini **ditulis langsung di dalam kode**: ada **88 baris** pengecekan
`ROLE_ADMIN` / `ROLE_MANAGER` / dsb yang tersebar di **25 berkas Java**.

Konsekuensinya:

- Mengubah "siapa boleh mengakses apa" **harus edit kode → compile → deploy ulang**.
- Tidak ada layar admin untuk mengatur hak akses.
- **Supervisor yang cuti tidak bisa digantikan** tanpa perubahan kode.

Ini keterbatasan mendasar, bukan sekadar kurang rapi. Rencana perbaikannya ada di
`ROADMAP.md`.
