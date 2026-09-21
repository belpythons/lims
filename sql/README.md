# `sql/` - skema database

| Berkas | Isi | Cara dibuat |
|---|---|---|
| `01_ddl.sql` | Seluruh sequence, tabel, constraint, dan index aplikasi | **Dihasilkan** dari pemetaan JPA, bukan ditulis tangan |

## Kenapa tidak ada `02_seed_data.sql`

Pustaka `com.badaklng:platform` punya `sql/02_seed_data.sql` untuk mengisi
`app_page`, `app_menu`, `app_cat`, dan `app_parameter`. Di aplikasi ini isian
yang sama dilakukan saat boot oleh
`com.badak.laboratory.config.PlatformRbacBridge` - nilainya identik dengan
seed resmi platform, tetapi dijalankan sebagai kode karena harus **idempoten**
(aplikasi sudah berjalan di produksi dengan database berisi data client; skema
dan isian menyusul, bukan sebaliknya).

Menyimpan salinan SQL-nya di sini berarti punya dua sumber kebenaran yang
gampang berbeda diam-diam. Jadi sengaja tidak dibuat.

**Tidak ada data laboratorium di folder ini.** Plant, Unit, Substance,
Parameter, personel, dokumen, dan data audit adalah milik client dan tidak
boleh dikarang - lihat `docs/KEAMANAN.md`.

## Membuat ulang `01_ddl.sql`

Setiap kali ada kelas `@Entity` baru atau kolom berubah:

```bash
JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64 mvn -o clean package -DskipTests
java -jar target/blims.war \
     --spring.datasource.url="jdbc:h2:mem:ddlgen;DB_CLOSE_DELAY=-1" \
     --spring.jpa.properties.javax.persistence.schema-generation.scripts.action=create \
     --spring.jpa.properties.javax.persistence.schema-generation.scripts.create-target=sql/01_ddl.sql
```

Perintah itu **berhenti dengan kode 1** setelah berkasnya jadi - dalam mode
schema-generation Hibernate hanya menulis skrip, tidak membuat tabelnya, jadi
`PlatformRbacBridge` gagal menemukan `app_cat` dan boot dihentikan. Itu wajar;
yang dipakai hanya berkas SQL-nya. Jalankan di direktori kosong supaya tidak
menyentuh `data/`.

## Database produksi

Produksi memakai **H2 file** (`data/laboratory_db`) dengan
`spring.jpa.hibernate.ddl-auto=update`, sehingga skema terbentuk sendiri.
Standar perusahaan memakai Oracle; kalau nanti pindah, hasilkan ulang DDL ini
dengan `--spring.jpa.database-platform=org.hibernate.dialect.Oracle12cDialect`
dan pindahkan datanya lebih dulu - jangan berharap `ddl-auto` yang
menanganinya.

## Catatan Tabel Legacy & Arsitektur Inventory

Tabel-tabel relasional peninggalan aplikasi purwarupa lama:
- `items`, `racks`, `suppliers`, `categories`, `stock_transactions`, `chat_messages`

adalah **peninggalan aplikasi purwarupa lama dan sengaja dibiarkan kosong**.
Seluruh modul **Laboratory Inventory (`/blims/inv/*`)** dibangun di atas entitas terpadu `blims_master_item` (dengan modul `INV_ITEM`, `INV_BATCH`, `INV_TRX`, `INV_RAK`, dan `INV_FILE`) untuk menjaga integritas data, audit trail transaksi, serta fleksibilitas tanpa perlu membuat tabel baru.

Untuk lingkungan Oracle produksi, skrip migrasi penambahan kolom fleksibel lokasi `c7, c8, c9` pada `blims_master_item` tersedia di:
- `sql/migration_20260919_inventory_location.sql`

