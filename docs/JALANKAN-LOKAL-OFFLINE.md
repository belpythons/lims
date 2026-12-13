# Build & Jalankan LIMS Lokal Secara Offline

Dokumen ini adalah ringkasan "siap offline" — cara build dan menjalankan
LIMS di laptop **tanpa koneksi jaringan sama sekali**, setelah satu kali
persiapan awal yang memang butuh internet/intranet. Detail penuh tiap mode
ada di dokumen masing-masing yang sudah ada:

- `docs/BUILD.md` — cara build dengan Maven.
- `docs/PANDUAN-RUN-LOKAL-H2.md` — mode H2, paling sederhana.
- `docs/CLONE-LOKAL-ORACLE.md` — mode Oracle lokal dengan data produksi asli.

Dokumen ini tidak mengulang detail itu — hanya menandai **langkah mana yang
butuh jaringan** dan **langkah mana yang sudah murni offline**, supaya tidak
ada kejutan saat koneksi putus di tengah kerja.

---

## 1. Kenapa build tidak otomatis offline

`pom.xml` mendeklarasikan satu repository tambahan di luar Maven Central:

```xml
<repositories>
  <repository>
    <id>gitea</id>
    <url>https://gitea.example.com/api/packages/PTB_IT/maven</url>
  </repository>
</repositories>
```

Dependensi `Spring Security` (RBAC, audit log, menu — lihat `CLAUDE.md`
§1) hanya ada di registry privat itu, bukan di Maven Central. Begitu juga
`ojdbc8` dan beberapa pustaka lain yang jarang di-mirror penuh. Jadi **sekali**
saja Maven perlu online untuk menarik semuanya ke `~/.m2/repository`.

## 2. Satu kali online: isi cache Maven penuh

Jalankan ini **saat ada koneksi** ke intranet LIMS (akses ke
`gitea.example.com` dideklarasikan langsung di `pom.xml` dan dibaca
anonim — **`~/.m2/settings.xml` tidak dibutuhkan** (berkas itu memang tidak
ada di laptop ini, dan build offline tetap jalan).

```bash
mvn dependency:go-offline
```

Ini menarik **seluruh** dependensi (termasuk transitif dari `platform`,
Quartz, Mail, Validation — lihat `CLAUDE.md` §1 soal dependensi transitif)
ke `~/.m2/repository`. Jalankan ulang setiap kali `pom.xml` berubah (versi
naik, dependensi baru) — selama itu tidak terjadi, cache lama tetap valid.

## 3. Sesudahnya: build & jalankan 100% offline

Tambahkan flag `-o` (`--offline`) — Maven menolak menyentuh jaringan sama
sekali dan gagal cepat (bukan menggantung) kalau ada dependensi yang belum
ke-cache:

```bash
mvn -o clean package -DskipTests      # -> target/lims.war
mvn -o spring-boot:run -Dspring-boot.run.profiles=h2   # jalankan langsung
```

Atau, setelah WAR jadi, jalankan tanpa Maven sama sekali (paling offline —
cuma butuh JRE, tidak ada proses Maven yang bisa mencoba konek jaringan):

```bash
java -jar target/lims.war --spring.profiles.active=h2
```

## 4. Mode H2 — paling cocok untuk offline murni

Profil `h2` (detail lengkap: `docs/PANDUAN-RUN-LOKAL-H2.md`) tidak menyentuh
jaringan apa pun saat runtime — basis data file lokal, data seeder dummy
otomatis. Ini mode yang paling aman dibawa ke tempat tanpa internet/intranet
sama sekali (pesawat, lokasi lapangan, dst), asalkan langkah 2 di atas sudah
dilakukan sebelumnya.

## 5. Mode Oracle lokal (data clone produksi) — offline setelah clone selesai

Kalau yang dipakai adalah Oracle XE lokal dari `docs/CLONE-LOKAL-ORACLE.md`,
dua hal tambahan harus sudah selesai **saat online**, sebelum bisa offline:

1. Image Docker sudah ter-pull sekali:
   ```bash
   docker pull gvenzl/oracle-xe:11
   ```
2. Proses clone (`scripts/clone-prod-oracle-to-local.sh`) sudah pernah
   dijalankan sampai selesai — ini **satu-satunya** langkah di seluruh
   dokumen ini yang memang mengharuskan koneksi ke server produksi
   (`10.10.1.187`), karena data harus ditarik dari sana.

Setelah kedua hal itu selesai, siklus harian jadi murni lokal:

```bash
docker compose -f docker/oracle-xe/docker-compose.yml up -d   # image sudah ada di cache lokal
LIMS_ORA_PW=<sandi lims lokal> java -jar target/lims.war --spring.profiles.active=oracle
```

Tidak ada SSH, tidak ada `scp`, tidak ada koneksi keluar laptop — kontainer
Oracle dan aplikasi berbicara ke `localhost` saja.

## 6. Daftar cek "benar-benar offline"

Sebelum mengandalkan setup ini di tempat tanpa jaringan, verifikasi dengan
mematikan Wi-Fi/LAN dan ulangi:

- [ ] `mvn -o clean package -DskipTests` berhasil tanpa galat jaringan.
- [ ] `java -jar target/lims.war --spring.profiles.active=h2` boot sampai
      `Started LaboratoryInventoryApplication`, halaman login bisa diakses.
- [ ] (kalau pakai mode Oracle lokal) `docker compose up -d` berhasil tanpa
      menarik image baru (`docker images` sudah menunjukkan image-nya), dan
      app dengan profil `oracle` bisa login + menampilkan data.

Kalau salah satu gagal karena mencoba konek keluar, itu tandanya langkah 2
(`dependency:go-offline`) atau §5.1/§5.2 belum benar-benar selesai saat
online — ulangi langkah itu, bukan menambah workaround baru.

---

## Status mode lokal penuh (23 Nov 2026)

Laptop ini sudah disinkronkan penuh dengan referensi `10.10.1.187:8103`:
kode di commit yang sama, skema + data Oracle hasil clone, dan `uploads/`
identik. Yang membuatnya jalan tanpa jaringan kantor:

| Bagian | Produksi | Lokal |
|---|---|---|
| Oracle | `localhost:1521/XE` di VM | Docker `lims-oracle-xe-lokal`, XE 11.2 |
| Surel | `mail.example.com:25` | Mailpit `localhost:1025`, baca di `localhost:8025` |
| LDAP | `10.10.1.1` / `ldap1.example.com` | `127.0.0.1:389` (ditolak seketika) |
| ePNK Oracle | `10.10.217.252/ELLPRD` | mati (sandi dikosongkan) |
| ePNK ClickHouse | `10.10.1.200:8123` | mati (`lims.epnk.enabled=false`) |
| HR datasource | `hr_user@XE` | tidak ada; `initialization-fail-timeout=-1` |

Semua diatur di `config/application.properties` + `config/secrets.properties`
(di luar git). Tidak ada satu pun sandi produksi tersisa di laptop; salinannya
ada di `C:\Users\bb\.lims-prod-config-backup\` dan di server.

### Junction `~/labcore` (wajib)

39 berkas sumber memakai `System.getProperty("user.home") + "/labcore/..."`
untuk menemukan `uploads/` dan `cache/`. Di server `~/labcore` adalah symlink
ke `~/LIMS`. Di Windows disamakan dengan directory junction (tidak butuh
hak admin):

```powershell
cmd /c mklink /J C:\Users\bb\labcore D:\GIT\Gitea\LIMS
```

Tanpa ini, modul QMS/Inventory/Maintenance membaca pohon berkas yang salah.

### Build

Runtime produksi adalah **JDK 17** walaupun bytecode-nya Java 8. Kompilasi
pakai JDK 8 supaya `-source 8` tidak diam-diam menautkan API Java 9+:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-8.0.502.7-hotspot'
mvn -o clean package -DskipTests
```

`clean` tidak opsional -- `mvn package` tanpa `clean` menyisakan `.class` basi.

### Menjalankan

```powershell
cd D:\GIT\Gitea\LIMS     # WAJIB dari root repo: ./config dan ./uploads relatif
java -jar target\lims.war
```

Buka `http://localhost:8090/lims/`. Tanpa `--spring.profiles.active`, sama
seperti `xlims-8103.service`.

### Catatan kinerja

Layar Inventory dan QMS jauh lebih lambat di lokal (`/inv` ~68 dtk vs ~9 dtk
di 8103). Penyebabnya **bukan** data atau skema: aplikasi memang memakai pola
N+1 (~12.300 query per muat halaman), dan tiap round-trip JDBC ke kontainer
Docker Desktop makan ~3,9 ms lewat proxy port userland, versus ~0,1 ms di
loopback asli server. 12.300 x 3,9 ms ~ 49 dtk. Diukur, bukan dikira-kira.
IP kontainer tidak bisa dirutekan langsung dari Windows, jadi proxy itu tidak
bisa dilewati tanpa memindahkan aplikasi ke dalam WSL2.
