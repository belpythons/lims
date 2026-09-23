# `sql/` - skema database

| Berkas | Isi | Cara dibuat |
|---|---|---|
| `01_ddl.sql` | Seluruh sequence, tabel, constraint, dan index aplikasi | **Dihasilkan** dari pemetaan JPA, bukan ditulis tangan |
| `03_blims_oracle.sql` | DDL yang sama untuk dialek Oracle | **Dihasilkan**, jangan disunting tangan |
| `migration_*.sql` | Perubahan kolom pada skema yang sudah berisi data | Ditulis tangan, **wajib idempoten** |
| `sequences.txt` | Daftar sequence beserta pemakainya | Catatan pendamping |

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

Produksi (instance 8103) memakai **Oracle XE 11.2**, schema `blims`, sejak cutover
26 Agustus 2026. H2 sudah tidak dipakai di produksi; snapshot terakhirnya disimpan di
`backup/data-h2-lama/`.

`spring.jpa.hibernate.ddl-auto=validate` - Hibernate **tidak** membentuk atau mengubah
skema. Ia hanya memeriksa bahwa tabel Oracle cocok dengan entity, lalu **menolak boot**
kalau tidak. Konsekuensinya untuk setiap kolom entity baru:

1. Hasilkan ulang `01_ddl.sql` dan `03_blims_oracle.sql` (lihat bagian di atas).
2. Tulis satu `migration_<tanggal>_<nama>.sql` yang idempoten - cek `user_tab_cols`
   dulu, baru `ALTER TABLE`. Contohnya `migration_20260919_inventory_location.sql`.
3. Jalankan ke produksi: `bash scripts/sqlblims.sh @sql/<berkas>.sql`.
4. **Baru** build dan deploy.

Urutan itu bukan kehati-hatian berlebihan: membalik langkah 3 dan 4 membuat aplikasi
gagal start sesudah jar barunya terpasang.

## Catatan Tabel Legacy & Arsitektur Inventory

Tabel-tabel relasional peninggalan aplikasi purwarupa lama:
- `items`, `racks`, `suppliers`, `categories`, `stock_transactions`, `chat_messages`

**SUDAH TIDAK BERLAKU sejak 23 September 2026.** Tabel-tabel itu kini dipakai:
modul **Laboratory Inventory** dipindahkan dari `blims_master_item` ke tabel
relasional `items`, `racks`, `suppliers`, `categories`, `stock_transactions`,
dan `chat_messages`, mengikuti aplikasi referensi 10.10.1.190:8094.

Risiko dua sumber kebenaran stok ditutup dengan aturan berikut: `stock_transactions`
adalah satu-satunya sumber pergerakan stok, dan `items.current_stock` hanya nilai
turunan yang ditulis `StockService` dalam transaksi yang sama. Tidak ada jalur lain
yang boleh menulisnya, dan `InventoryStockConsistencyTest` menjaga kesamaan keduanya.

Skrip migrasi Oracle:
- `sql/migration_20260919_inventory_location.sql` - kolom lokasi `c7, c8, c9` pada `blims_master_item` (modul `/inv` lama, kini diarsipkan)
- `sql/migration_20260923_inventory_relasional.sql` - **wajib** sebelum memasang versi baru: membuat `SEQ_ITEMS`, `SEQ_RACKS`, `SEQ_SUPPLIERS`, `SEQ_CATEGORIES`, `SEQ_STOCK_TRANSACTIONS`, dan `SEQ_CHAT_MESSAGES` yang tidak pernah ikut tergenerasi ke DDL Oracle. Tanpa sequence itu setiap penyimpanan barang gagal dengan ORA-02289.

