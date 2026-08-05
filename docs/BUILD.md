# Build — Maven

Sejak 4 Agustus 2026 aplikasi ini dibangun dengan **Maven**, mengikuti standar
pengembangan aplikasi web PT Badak LNG (lihat repo `platform`, `engineering`, dan
`mansuite` sebagai acuan).

```bash
bash scripts/build.sh        # = mvn clean package, hasil: target/blims.war
bash scripts/deploy.sh       # pasang ke 8103 + restart + verifikasi
```

Butuh **JDK 8** (`JAVA_HOME_DIR`, default `/usr/lib/jvm/java-8-openjdk-amd64`) dan
Maven 3.6+. JDK 8 sejak Tahap 2a — lihat `docs/STANDARISASI.md`.

Menjalankan lokal dan menguji:

```bash
mvn spring-boot:run -Pdev     # profil dev: database ./data-dev, port 8080
mvn test                      # uji asap konteks Spring (H2 di memori)
```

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

**Desain, tampilan, dan fitur sama persis.** Pada Tahap 1 kerangka framework juga
belum disentuh — masih Spring Boot 3.2.5 / Java 17 — supaya perbandingannya adil dan
yang berubah hanya cara artefak dirakit. (Penurunan ke 2.7.18 / Java 8 baru terjadi
di Tahap 2a, dan dibuktikan ulang dengan cara yang sama.)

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

## Langkah berikutnya

Kelanjutannya — penurunan ke Spring Boot 2.7.18 / Java 8 dan pemasangan pustaka
`com.badaklng:platform` — **sudah dikerjakan** di cabang `standarisasi/platform`.
Riwayat lengkap tiap tahap, bukti kesetaraan halaman, dan daftar penyimpangan yang
disengaja ada di **`docs/STANDARISASI.md`**.
