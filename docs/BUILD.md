# Build — Maven

Sejak 4 Agustus 2026 aplikasi ini dibangun dengan **Maven**, mengikuti standar
pengembangan aplikasi web PT Badak LNG (lihat repo `platform`, `engineering`, dan
`mansuite` sebagai acuan).

```bash
bash scripts/build.sh        # = mvn clean package, hasil: target/blims.war
bash scripts/deploy.sh       # pasang ke 8103 + restart + verifikasi
```

Butuh **JDK 17** (`JAVA_HOME_DIR`, default `/usr/lib/jvm/java-17-openjdk-amd64`) dan
Maven 3.6+.

## Apa yang berubah, dan kenapa

Cara lama: `javac` manual terhadap folder jar lepas di `/home/alfian/blims-deps/lib`,
lalu hasilnya **ditempelkan** ke dalam `pristine.jar` memakai `jar uf`.

Tiga masalah nyata dari cara itu:

1. **Tidak ada yang menyatakan aplikasi ini bergantung pada apa.** Sekarang ada:
   `pom.xml`. Ini juga keluhan utama dari review system analyst.
2. **`jar uf` tidak pernah menghapus entri lama.** Akibat nyatanya:
   `templates/blims/mps-training.html` sudah dihapus dari source pada commit `f3bbab5`
   ("MPS: hapus section Training") tetapi **tetap ikut terkirim di jar produksi**
   sampai hari ini. Build Maven tidak bisa mengalami hal itu.
3. **Tidak bisa dibangun orang lain** tanpa menyiapkan folder jar dan `pristine.jar`
   lebih dulu. Sekarang cukup `mvn`.

## Yang TIDAK berubah

**Desain, tampilan, dan fitur sama persis.** Kerangka framework juga tidak disentuh —
tetap Spring Boot 3.2.5 / Java 17. Yang berubah hanya cara artefak dirakit.

Sudah dibuktikan, bukan diasumsikan:

| Pemeriksaan | Hasil |
|---|---|
| Entri `classes` jar produksi vs war Maven | 539 vs 538 — selisih satu adalah berkas mati di poin 2 di atas |
| Resource non-class (template, CSS, JS, gambar) | **256 dari 256 identik byte-per-byte** |
| Halaman diuji berdampingan 8103 vs build Maven | **14 dari 14 identik byte-per-byte** |

Pengujian dijalankan di port terpisah terhadap **salinan** database produksi. Database
asli di `/home/alfian/labcore/data/` tidak pernah disentuh.

## Dependensi yang dibuang

Dua kelompok jar ada di `blims-deps/lib` tapi tidak dipakai satu baris pun — nol
`import` di seluruh `src/main/java`, sudah diperiksa:

- **iText 8.0.2** — 13 jar (`kernel`, `layout`, `io`, `commons`, `forms`, `sign`,
  `pdfa`, `barcodes`, `font-asian`, `hyph`, `styled-xml-parser`, `svg`,
  `bouncy-castle-connector`)
- **PostgreSQL 42.6.2** — hanya disebut di satu baris komentar `application.properties`

LDAP juga tidak butuh dependensi apa pun: `service/LdapService` memakai `javax.naming`
(JNDI) yang sudah ada di dalam JDK.

## Langkah berikutnya (belum dikerjakan)

Standar perusahaan juga menuntut aplikasi memakai pustaka bersama
`com.badaklng:platform`, terutama supaya hak akses berbasis database (`app_role_page`,
`app_user_role`) menggantikan pengecekan yang sekarang di-hardcode.

Itu **belum** dilakukan dan bukan pekerjaan kecil: `platform` berjalan di Spring Boot
2.7.18 / Java 8 / `javax.*`, sedangkan aplikasi ini Spring Boot 3.2.5 / Java 17 /
`jakarta.*` di 51 berkas. Keduanya tidak bisa hidup berdampingan, jadi mengadopsi
`platform` berarti menurunkan versi framework. Biayanya sudah diukur:

| Yang harus dibongkar | Jumlah |
|---|---|
| `List.of` / `Map.of` / `Set.of` | 135 |
| `String.isBlank` / `strip` / `repeat` | 116 |
| `Stream.toList()` | 18 |
| `Optional.orElseThrow()` tanpa argumen | 13 |
| `record` | 6 |
| `switch ->` | 7 |
| berkas `jakarta.*` → `javax.*` | 51 |

Yang belum bisa diangkakan: penyesuaian API Spring 6→5 dan Hibernate 6→5.

**Desain dan tampilan tetap tidak berubah walau nanti pindah ke `platform`** — pustaka
itu mengizinkan aplikasi memakai template sendiri (template aplikasi menang atas
template pustaka lewat urutan classpath). Yang diambil dari `platform` adalah
manajemen user/peran/halaman, bukan tampilannya.
