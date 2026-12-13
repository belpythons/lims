# -*- coding: utf-8 -*-
"""Pulihkan `naskah/*.md` dari `LAPORAN_KP_BELVA_202312066.docx`.

**Kenapa ada skrip ini.** Naskah markdown di disk ternyata TERTINGGAL dari
`.docx`-nya: naskah hanya memuat 19 sitasi, sedangkan dokumen jadinya memuat 34.
Artinya badan laporan pernah diperluas langsung tanpa naskahnya ikut disimpan.
Membangun ulang dari naskah yang ada akan **menghapus isi** - jadi naskahnya
dipulihkan dulu dari dokumen, baru boleh disunting.

Dijalankan **sekali** untuk memulihkan; sesudah itu `naskah/*.md` kembali jadi
satu-satunya sumber kebenaran dan `build_laporan.py` yang mengubahnya ke `.docx`.

Yang dikembalikan ke bentuk sumber:
  * blok sampul                    -> `@@SAMPUL@@`
  * isi Daftar Isi/Tabel/Gambar/…  -> `@@DAFTAR_ISI@@` dst. (dibuat ulang Word)
  * pemisah halaman bagian awal    -> `@@HALAMAN_BARU@@`
  * sitasi `[12]`                  -> `[@kunci]` (dipetakan lewat DOI/teks IEEE)
  * jalur gambar sementara pandoc  -> `gambar/<nama asli>`
  * bagian DAFTAR PUSTAKA          -> dibuang; `build_laporan.py` menyusunnya ulang

Pakai:
    python ekstrak_naskah.py            # tulis ke naskah/ (naskah lama dicadangkan)
    python ekstrak_naskah.py --uji      # hanya laporkan, tidak menulis apa pun
"""

import json
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile

HERE = pathlib.Path(__file__).parent
DOKUMEN = HERE / "LAPORAN_KP_BELVA_202312066.docx"
NASKAH = HERE / "naskah"
REFERENSI = HERE / "referensi"
PANDOC = pathlib.Path("C:/Users/bb/AppData/Local/Pandoc/pandoc.exe")

# Judul pembuka tiap berkas naskah, sesuai pemetaan section di dokumen.
POTONG = [
    ("awal",     None,                                        "# BAB I PENDAHULUAN"),
    ("bab1",     "# BAB I PENDAHULUAN",                       "# BAB II GAMBARAN UMUM TEMPAT KERJA PRAKTEK"),
    ("bab2",     "# BAB II GAMBARAN UMUM TEMPAT KERJA PRAKTEK", "# BAB III METODOLOGI"),
    ("bab3",     "# BAB III METODOLOGI",                      "# BAB IV HASIL DAN KEGIATAN KERJA PRAKTEK"),
    ("bab4",     "# BAB IV HASIL DAN KEGIATAN KERJA PRAKTEK", "# BAB V PENUTUP"),
    ("bab5",     "# BAB V PENUTUP",                           "# DAFTAR PUSTAKA"),
    ("lampiran", "# LAMPIRAN",                                None),
]

# Urutan gambar di dokumen; pandoc menamainya image1..imageN sesuai urutan muncul.
GAMBAR_URUT = [
    "placeholder-logo.png",
    "placeholder-struktur-organisasi.png",
    "badge-pos-tahap.png",
    "badge-unggah-vendor.png",
    "mobile-gerbang.png",
]

DAFTAR = ["DAFTAR ISI", "DAFTAR TABEL", "DAFTAR GAMBAR", "DAFTAR MODUL PROGRAM", "DAFTAR LAMPIRAN"]
PENANDA_DAFTAR = {
    "DAFTAR ISI": "@@DAFTAR_ISI@@",
    "DAFTAR TABEL": "@@DAFTAR_TABEL@@",
    "DAFTAR GAMBAR": "@@DAFTAR_GAMBAR@@",
    "DAFTAR MODUL PROGRAM": "@@DAFTAR_MODUL@@",
    "DAFTAR LAMPIRAN": "@@DAFTAR_LAMPIRAN@@",
}


def jalankan_pandoc(keluar):
    subprocess.run([str(PANDOC), "-f", "docx", "-t", "markdown", "--wrap=none",
                    "--extract-media", str(keluar.parent / "media"),
                    str(DOKUMEN), "-o", str(keluar)], check=True)
    return keluar.read_text(encoding="utf-8")


def peta_sitasi(teks):
    """`[12]` -> `[@kunci]`, dipetakan lewat DOI pada entri Daftar Pustaka.

    Teks IEEE pada `terverifikasi.json` memuat DOI, dan DOI itu unik - jadi
    pemetaannya tidak bergantung pada kemiripan judul yang bisa meleset.
    """
    ter = json.loads((REFERENSI / "terverifikasi.json").read_text(encoding="utf-8"))
    web = json.loads((REFERENSI / "referensi_web.json").read_text(encoding="utf-8"))
    per_doi = {e["doi"].lower(): e["key"] for e in ter if e.get("doi")}
    per_ieee = {}
    for e in ter + web:
        if e.get("ieee"):
            per_ieee[re.sub(r"\W+", "", e["ieee"]).lower()[:90]] = e["key"]

    mulai = teks.find("# DAFTAR PUSTAKA")
    if mulai < 0:
        return {}, teks
    pustaka = teks[mulai:]
    peta = {}
    for m in re.finditer(r"^\\?\[(\d+)\\?\]\s*(.+)$", pustaka, re.M):
        no, isi = int(m.group(1)), m.group(2)
        d = re.search(r"doi:\s*(\S+?)\.?$", isi)
        kunci = per_doi.get(d.group(1).lower().rstrip(".")) if d else None
        if kunci is None:
            kunci = per_ieee.get(re.sub(r"\W+", "", isi).lower()[:90])
        if kunci:
            peta[no] = kunci
    return peta, teks[:mulai]


def rapikan(bagian, nama, peta):
    t = bagian

    # jalur media sementara -> gambar/<nama asli>
    def ganti_gambar(m):
        idx = int(re.search(r"image(\d+)", m.group(1)).group(1)) - 1
        berkas = GAMBAR_URUT[idx] if idx < len(GAMBAR_URUT) else f"image{idx + 1}.png"
        return f"![](gambar/{berkas})"
    t = re.sub(r"!\[\]\(([^)]*image\d+\.\w+)\)(\{[^}]*\})?", ganti_gambar, t)

    # sitasi kembali ke kunci
    def ganti_sitasi(m):
        no = int(m.group(1))
        return f"[@{peta[no]}]" if no in peta else m.group(0)
    t = re.sub(r"\\?\[(\d+)\\?\]", ganti_sitasi, t)

    if nama == "awal":
        # sampul: semuanya sebelum judul wajib pertama
        batas = t.find("# HALAMAN PERSETUJUAN DOSEN PEMBIMBING")
        if batas > 0:
            t = "@@SAMPUL@@\n\n" + t[batas:]
        # isi daftar otomatis diganti penandanya
        for judul in DAFTAR:
            pola = re.compile(r"(# " + re.escape(judul) + r"\n)(.*?)(?=\n# |\Z)", re.S)
            t = pola.sub(lambda m: m.group(1) + "\n" + PENANDA_DAFTAR[judul] + "\n", t)
        # pemisah halaman antarbagian awal
        t = re.sub(r"\n(?=# (?:HALAMAN|PERNYATAAN|KATA|DAFTAR))",
                   "\n@@HALAMAN_BARU@@\n\n", t)
        t = t.replace("@@SAMPUL@@\n\n@@HALAMAN_BARU@@", "@@SAMPUL@@\n\n@@HALAMAN_BARU@@")

    # Jangkar bookmark bawaan Word, mis. `[]{#_Toc245805178 .anchor}`. Itu sisa
    # penanda Daftar Isi, bukan isi; Word membuatnya lagi sendiri saat field
    # diperbarui, jadi di sumber justru harus bersih.
    t = re.sub(r"\[\]\{#[^}]*\.anchor\}", "", t)
    t = re.sub(r"\s*\{#[^}]*\}", "", t)          # atribut id pada judul

    # pandoc meng-escape tanda baca yang tidak perlu di sumber kita
    t = t.replace("\\[", "[").replace("\\]", "]").replace("\\_", "_").replace("\\*", "*")
    t = re.sub(r"\n{3,}", "\n\n", t).strip() + "\n"
    return t


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    uji = "--uji" in sys.argv
    if not PANDOC.exists():
        print(f"pandoc tidak ada di {PANDOC}")
        return 2

    with tempfile.TemporaryDirectory() as tmp:
        md = jalankan_pandoc(pathlib.Path(tmp) / "laporan.md")

    peta, _ = peta_sitasi(md)
    print(f"sitasi terpetakan: {len(peta)} dari daftar pustaka")
    if len(peta) < 30:
        print("  ! pemetaan sitasi mencurigakan sedikit - periksa referensi/*.json")

    # Pemotongan dilakukan pada teks UTUH: "# DAFTAR PUSTAKA" masih dibutuhkan
    # sebagai penanda akhir bab5, dan "# LAMPIRAN" letaknya sesudah bagian itu.
    hasil = {}
    for nama, awal, akhir in POTONG:
        i = md.find(awal) if awal else 0
        j = md.find(akhir) if akhir else len(md)
        if i < 0 or j < 0:
            print(f"  ! batas tidak ketemu untuk {nama}")
            continue
        hasil[nama] = rapikan(md[i:j], nama, peta)

    print(f"\n{'berkas':<12}{'kata lama':>10}{'kata baru':>11}   selisih")
    for nama, isi in hasil.items():
        lama = (NASKAH / f"{nama}.md")
        n_lama = len(lama.read_text(encoding='utf-8').split()) if lama.exists() else 0
        n_baru = len(isi.split())
        print(f"  {nama:<10}{n_lama:>10}{n_baru:>11}   {n_baru - n_lama:+}")

    if uji:
        print("\n--uji: tidak ada berkas ditulis.")
        return 0

    cadangan = NASKAH.parent / "naskah_sebelum_pulih"
    if not cadangan.exists():
        shutil.copytree(NASKAH, cadangan)
        print(f"\nNaskah lama dicadangkan ke {cadangan.name}/")
    for nama, isi in hasil.items():
        (NASKAH / f"{nama}.md").write_text(isi, encoding="utf-8")
    print(f"{len(hasil)} berkas naskah dipulihkan dari dokumen.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
