# Arsip Dokumen

Dokumen di folder ini **sudah tidak berlaku sebagai panduan**, tetapi tidak
dihapus karena memuat alasan di balik keputusan yang masih terlihat bentuknya di
kode. Anggap sebagai catatan sejarah, bukan rujukan kerja.

| Berkas | Isi | Digantikan oleh |
|---|---|---|
| `RENCANA-ORACLE.md` | Rencana pindah H2 ke Oracle, ditulis **sebelum** pelaksanaan | `../ORACLE.md` — keadaan sesudah cutover 24/26 Agustus 2026 |
| `RENCANA-RBAC.md` | Rancangan hak akses halaman (Tahap 2c) | Sudah berjalan lewat `config/PlatformRbacBridge.java` dan tabel `app_role_page`; diatur dari `/admin/role` tanpa rebuild |
| `RENCANA-APPROVAL.md` | Catatan serah-terima alur approval berjenjang | Sudah berjalan lewat `blims/BlimsApprovalMailService.java` dan rute `/approval` |

Dokumen yang **masih berlaku** tetap berada di `docs/`: `ORACLE.md`, `KEAMANAN.md`,
`USER_GUIDE.md`, `BUILD.md`, `DEPLOY.md`, `STRUKTUR.md`, `STANDARISASI.md`,
`ROADMAP.md`, `RECENT-UPDATES.md`. Laporan historis ada di `docs/laporan/`.
