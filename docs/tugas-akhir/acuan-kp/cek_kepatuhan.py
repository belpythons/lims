# -*- coding: utf-8 -*-
"""Periksa `LAPORAN_KP_BELVA_202312066.docx` terhadap Panduan KP STITEK Bontang 2021.

37 pemeriksaan otomatis. Ditulis ulang setelah berkas aslinya hilang dari disk
(folder `docs/Laporan/` tidak pernah masuk git, jadi tidak bisa di-checkout).

**Cara memastikan checker ini sendiri benar**: jalankan terhadap `.docx` yang
sudah ada dan sudah pernah dinyatakan patuh. Kalau hasilnya bukan 36/36, yang
salah checker-nya, bukan dokumennya - perbaiki checker lebih dulu sebelum
dipakai menilai hasil build yang baru.

Pakai:
    python cek_kepatuhan.py                 # tulis ulang CEK_KEPATUHAN_PANDUAN.md
    python cek_kepatuhan.py --diam          # hanya kode keluar, untuk dipakai skrip lain
    python cek_kepatuhan.py berkas.docx     # periksa berkas lain
"""

import collections
import pathlib
import re
import sys

from docx import Document
from docx.oxml.ns import qn

HERE = pathlib.Path(__file__).parent
DOKUMEN = HERE / "LAPORAN_KP_BELVA_202312066.docx"
LAPORAN_CEK = HERE / "CEK_KEPATUHAN_PANDUAN.md"

CM = 360000                      # EMU per sentimeter
TOLERANSI_CM = 0.06              # pembulatan Word; 0,6 mm masih dianggap sama

BAGIAN_AWAL_WAJIB = [
    "HALAMAN PERSETUJUAN DOSEN PEMBIMBING",
    "LEMBAR PENGESAHAN",            # judul menurut Lampiran 2 panduan
    "PERNYATAAN KEASLIAN LAPORAN KERJA PRAKTEK",
    "KATA PENGANTAR",
    "DAFTAR ISI",
    "DAFTAR TABEL",
    "DAFTAR GAMBAR",
    "DAFTAR MODUL PROGRAM",
    "DAFTAR LAMPIRAN",
]
BAB_WAJIB = [
    "BAB I PENDAHULUAN",
    "BAB II GAMBARAN UMUM TEMPAT KERJA PRAKTEK",
    "BAB III METODOLOGI",
    "BAB IV HASIL DAN KEGIATAN KERJA PRAKTEK",
    "BAB V PENUTUP",
    "DAFTAR PUSTAKA",
    "LAMPIRAN",
]

RX_CAPTION = re.compile(r"^(Gambar|Tabel|Modul Program)\s+([0-9L]+)\.(\d+)\.")
RX_SITASI = re.compile(r"\[(\d+)\]")
RX_PENANDA = re.compile(r"@@[A-Z_]+@@")
RX_BUTUH = re.compile(r"\[BUTUH INPUT")


class Hasil:
    """Kumpulan hasil pemeriksaan; urutannya ikut urutan pemanggilan."""

    def __init__(self):
        self.baris = []

    def cek(self, nama, lulus, ket=""):
        self.baris.append((bool(lulus), nama, str(ket)))
        return lulus

    @property
    def lulus(self):
        return sum(1 for ok, _, _ in self.baris if ok)

    @property
    def total(self):
        return len(self.baris)


# --- pembacaan dokumen ------------------------------------------------------

def isi_badan(doc):
    """Paragraf dan tabel dalam urutan tampilnya di badan dokumen.

    python-docx memisahkan `paragraphs` dan `tables`, padahal pemeriksaan posisi
    caption justru butuh urutan aslinya.
    """
    from docx.table import Table
    from docx.text.paragraph import Paragraph
    urut = []
    for anak in doc.element.body.iterchildren():
        if anak.tag == qn("w:p"):
            urut.append(Paragraph(anak, doc))
        elif anak.tag == qn("w:tbl"):
            urut.append(Table(anak, doc))
    return urut


def punya_gambar(p):
    return bool(p._p.findall(".//" + qn("a:blip")))


def teks_semua(doc):
    """Seluruh teks: paragraf badan + isi sel tabel."""
    bagian = [p.text for p in doc.paragraphs]
    for t in doc.tables:
        for r in t.rows:
            for c in r.cells:
                bagian.append(c.text)
    return "\n".join(bagian)


def fmt_nomor(sec):
    pg = sec._sectPr.find(qn("w:pgNumType"))
    if pg is None:
        return None
    return pg.get(qn("w:fmt"))


def teks_footer(sec, awal=False):
    f = sec.first_page_footer if awal else sec.footer
    return "\n".join(p.text for p in f.paragraphs)


def teks_header(sec, awal=False):
    h = sec.first_page_header if awal else sec.header
    return "\n".join(p.text for p in h.paragraphs)


def ada_field_nomor(bagian):
    """Benar bila header/footer memuat field PAGE, bukan angka yang diketik."""
    el = bagian._element
    teks = "".join(n.text or "" for n in el.iter(qn("w:instrText")))
    if "PAGE" in teks:
        return True
    # Word kadang menyimpannya sebagai field sederhana
    for fld in el.iter(qn("w:fldSimple")):
        if "PAGE" in (fld.get(qn("w:instr")) or ""):
            return True
    return False


# --- pemeriksaan ------------------------------------------------------------

def periksa(doc, h):
    sec = doc.sections
    styles = doc.styles

    # 1-2. kertas & margin
    h.cek("Ukuran kertas A4 (21 x 29,7 cm)",
          all(abs(s.page_width / CM - 21) < TOLERANSI_CM
              and abs(s.page_height / CM - 29.7) < TOLERANSI_CM for s in sec),
          f"{sec[0].page_width / CM:.1f} x {sec[0].page_height / CM:.1f} cm")

    margin_ok = all(abs(s.left_margin / CM - 4) < TOLERANSI_CM
                    and abs(s.top_margin / CM - 3) < TOLERANSI_CM
                    and abs(s.right_margin / CM - 3) < TOLERANSI_CM
                    and abs(s.bottom_margin / CM - 3) < TOLERANSI_CM for s in sec)
    h.cek("Margin kiri 4 cm; atas/kanan/bawah 3 cm", margin_ok,
          f"diperiksa pada {len(sec)} section")

    # 3-5. huruf & paragraf isi
    isi = styles["Body Text"] if "Body Text" in [s.name for s in styles] else styles["Normal"]
    nama_font = isi.font.name or styles["Normal"].font.name
    ukuran = isi.font.size or styles["Normal"].font.size
    h.cek("Huruf isi Times New Roman 12 pt",
          nama_font == "Times New Roman" and ukuran is not None and abs(ukuran.pt - 12) < 0.01,
          f"{nama_font} {ukuran.pt if ukuran else '?'} pt")

    spasi = isi.paragraph_format.line_spacing or styles["Normal"].paragraph_format.line_spacing
    h.cek("Spasi 1,5", spasi is not None and abs(spasi - 1.5) < 0.01, f"{spasi}")

    gaya_awal = [s.name for s in styles]

    def indent_efektif(gaya):
        """Telusuri rantai `base_style`.

        Indent paragraf diwarisi, tidak selalu ditulis ulang di tiap gaya; di
        dokumen ini nilainya ada di `Normal` dan diwarisi `First Paragraph`.
        """
        lihat = set()
        while gaya is not None and gaya.name not in lihat:
            lihat.add(gaya.name)
            nilai = gaya.paragraph_format.first_line_indent
            if nilai is not None:
                return nilai
            gaya = gaya.base_style
        return None

    indent = None
    if "First Paragraph" in gaya_awal:
        indent = indent_efektif(styles["First Paragraph"])
    if indent is None:
        indent = indent_efektif(isi)
    h.cek("Indent paragraf baru 1 cm",
          indent is not None and abs(indent / CM - 1) < TOLERANSI_CM,
          f"{indent / CM:.2f} cm" if indent is not None else "tidak diatur")

    gaya_kode = None
    for nama in ("Source Code", "Verbatim Char", "Modul Program"):
        if nama in gaya_awal:
            gaya_kode = styles[nama]
            break
    fk = gaya_kode.font if gaya_kode is not None else None
    h.cek("Modul program Courier New 10 pt",
          fk is not None and fk.name == "Courier New" and fk.size is not None
          and abs(fk.size.pt - 10) < 0.01,
          f"{fk.name} {fk.size.pt} pt" if fk and fk.size else "gaya kode tidak ditemukan")

    # 6-8. penomoran halaman
    h.cek("Bagian awal bernomor romawi", fmt_nomor(sec[0]) == "lowerRoman",
          f"{fmt_nomor(sec[0])}")
    sisa = [fmt_nomor(s) for s in sec[1:]]
    h.cek("Bagian isi dan lampiran bernomor latin",
          all(f in (None, "decimal") for f in sisa),
          ", ".join("decimal (bawaan)" if f is None else str(f) for f in sisa))

    bab_sec = [s for s in sec[1:-2]]
    posisi_ok = all(s._sectPr.find(qn("w:titlePg")) is not None
                    and ada_field_nomor(s.first_page_footer)
                    and ada_field_nomor(s.header) for s in bab_sec)
    h.cek("Halaman judul bab: nomor bawah-tengah; halaman lain kanan-atas", posisi_ok,
          f"{len(bab_sec)}/{len(bab_sec)} section bab")

    pus = sec[-2]
    h.cek("Daftar Pustaka bernomor di bawah tengah pada semua halaman",
          pus._sectPr.find(qn("w:titlePg")) is None and ada_field_nomor(pus.footer) and not ada_field_nomor(pus.header))

    lamp = teks_footer(sec[-1]) + teks_footer(sec[-1], awal=True)
    h.cek("Lampiran bernomor berawalan 'L'", "L" in lamp, f"footer lampiran: '{lamp.strip()[:12]}…'")

    # 9-17. bagian awal wajib
    semua = teks_semua(doc)
    for judul in BAGIAN_AWAL_WAJIB:
        h.cek(f"Bagian awal memuat {judul}", judul in semua)

    # 18-24. bab wajib
    for judul in BAB_WAJIB:
        h.cek(f"Memuat {judul}", judul in semua)

    # 25-27. penomoran gambar/tabel/modul per bab
    cap = collections.defaultdict(list)
    for p in doc.paragraphs:
        if not p.style.name.startswith("Caption"):
            continue
        m = RX_CAPTION.match(p.text.strip())
        if m:
            cap[m.group(1)].append((m.group(2), int(m.group(3))))
    for jenis in ("Gambar", "Tabel", "Modul Program"):
        salah = []
        per_bab = collections.defaultdict(list)
        for bab, no in cap.get(jenis, []):
            per_bab[bab].append(no)
        for bab, nomor in per_bab.items():
            if nomor != list(range(1, len(nomor) + 1)):
                salah.append(f"{jenis} bab {bab}: {nomor}")
        h.cek(f"{jenis} dinomori per bab dan berurutan ({len(cap.get(jenis, []))} {jenis.lower()})",
              not salah, str(salah))

    # 28-29. posisi caption
    urut = isi_badan(doc)
    from docx.table import Table
    # Tabel di bagian awal (halaman persetujuan, pengesahan, pernyataan keaslian)
    # adalah tabel TATA LETAK, bukan tabel isi, dan panduan tidak menuntutnya
    # bercaption. Batas bagian isi ditandai judul "BAB I".
    mulai_isi = next((i for i, el in enumerate(urut)
                      if not isinstance(el, Table) and el.style.name.startswith("Heading")
                      and el.text.strip().startswith("BAB I")), 0)
    salah_tabel = []
    for i, el in enumerate(urut):
        if isinstance(el, Table) and i > mulai_isi:
            sebelum = urut[i - 1] if i else None
            if not (sebelum is not None and not isinstance(sebelum, Table)
                    and sebelum.style.name == "Caption Tabel"):
                salah_tabel.append(i)
    h.cek("Caption tabel berada di atas tabel", not salah_tabel, str(salah_tabel[:5]))

    salah_gambar = []
    for i, el in enumerate(urut):
        # logo sampul dan cap air pengesahan berada di bagian awal, tidak bercaption
        if i <= mulai_isi or isinstance(el, Table) or not punya_gambar(el):
            continue
        sesudah = urut[i + 1] if i + 1 < len(urut) else None
        if not (sesudah is not None and not isinstance(sesudah, Table)
                and sesudah.style.name == "Caption Gambar"):
            salah_gambar.append(i)
    h.cek("Caption gambar berada di bawah gambar", not salah_gambar, str(salah_gambar[:5]))

    # 30-32. sitasi IEEE
    par = doc.paragraphs
    # "DAFTAR PUSTAKA" muncul dua kali: sebagai entri Daftar Isi dan sebagai judul
    # bab. Yang dicari judulnya, ditandai gaya Heading - mencari string pertama
    # akan memotong di Daftar Isi dan menyeret seluruh isi laporan ke sisi pustaka.
    batas = next((i for i, p in enumerate(par)
                  if p.text.strip() == "DAFTAR PUSTAKA" and p.style.name.startswith("Heading")),
                 len(par))

    def prosa(p):
        """Paragraf yang boleh memuat sitasi.

        Listing kode dan entri Daftar Isi dikecualikan: `navigation[0]` pada
        potongan JavaScript bukan sitasi, dan nomor di Daftar Isi adalah nomor
        halaman.
        """
        g = p.style.name
        return not (g.startswith("toc") or g in ("Source Code", "Verbatim Char")
                    or g.startswith("Caption"))

    tubuh = "\n".join(p.text for p in par[:batas] if prosa(p))
    pustaka = "\n".join(p.text for p in par[batas:])

    urutan, lihat = [], set()
    for m in RX_SITASI.finditer(tubuh):
        n = int(m.group(1))
        if n not in lihat:
            lihat.add(n)
            urutan.append(n)
    h.cek("Sitasi IEEE dinomori menurut urutan kemunculan pertama",
          urutan == list(range(1, len(urutan) + 1)),
          f"urutan kemunculan: {urutan[:12]}…")

    entri = set(int(m.group(1)) for m in RX_SITASI.finditer(pustaka))
    h.cek("Setiap sitasi punya entri di Daftar Pustaka", lihat <= entri,
          f"{len(entri)} entri untuk {len(lihat)} sitasi unik")
    h.cek("Tidak ada entri Daftar Pustaka yang tidak disitasi", entri <= lihat,
          f"tidak disitasi: {sorted(entri - lihat)}")

    # 33-34. sisa penanda & tanda butuh input
    sisa_penanda = RX_PENANDA.findall(semua)
    h.cek("Tidak ada penanda build tersisa", not sisa_penanda, str(sisa_penanda[:5]))
    butuh = len(RX_BUTUH.findall(semua))
    h.cek(f"Bagian yang butuh input ditandai jelas ({butuh} penanda)", butuh > 0)


# --- keluaran ---------------------------------------------------------------

TIDAK_OTOMATIS = [
    ("Kertas HVS 70 gr/m², sampul warna hijau", "Saat mencetak"),
    ("Halaman pembatas hijau berlogo STITEK antarbagian", "Perlu disisipkan saat mencetak"),
    ("Materai Rp10.000 pada halaman pernyataan", "Ditandai `[BUTUH INPUT]`"),
    ("Tanda tangan pada halaman persetujuan dan pengesahan", "Ditandai `[BUTUH INPUT]`"),
    ("Kesesuaian bahasa dengan PUEBI", "Perlu dibaca manusia"),
]


def tulis_laporan(h, berkas):
    b = [f"# Cek kepatuhan terhadap Panduan KP STITEK Bontang 2021", "",
         f"Dihasilkan otomatis oleh `cek_kepatuhan.py` terhadap `{berkas.name}`.", "",
         f"**{h.lulus} dari {h.total} pemeriksaan otomatis lulus.**", "",
         "| | Pemeriksaan | Keterangan |", "|---|---|---|"]
    for ok, nama, ket in h.baris:
        b.append(f"| {'✅' if ok else '❌'} | {nama} | {ket} |")
    b += ["", "## Yang tidak dapat diperiksa otomatis", "",
          "| Ketentuan panduan | Status |", "|---|---|"]
    for k, v in TIDAK_OTOMATIS:
        b.append(f"| {k} | {v} |")
    b += ["", "## Catatan", "",
          "- Nomor halaman Daftar Isi/Tabel/Gambar/Modul Program diisi otomatis lewat Word.",
          "  Bila naskah diubah, jalankan ulang `build_laporan.py`.",
          "- Pada Daftar Tabel, entri `Tabel L.1` dan `Tabel L.2` menunjukkan nomor halaman",
          "  lampiran (penomoran lampiran dimulai ulang dari 1 dengan awalan `L`).", ""]
    LAPORAN_CEK.write_text("\n".join(b), encoding="utf-8")


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    arg = [a for a in sys.argv[1:] if not a.startswith("--")]
    diam = "--diam" in sys.argv
    berkas = pathlib.Path(arg[0]) if arg else DOKUMEN
    if not berkas.exists():
        print(f"Berkas tidak ada: {berkas}")
        return 2

    h = Hasil()
    periksa(Document(str(berkas)), h)

    if not diam:
        for ok, nama, ket in h.baris:
            print(f"  {'OK  ' if ok else 'GAGAL'}  {nama}" + (f"  [{ket}]" if ket and not ok else ""))
        print(f"\n{h.lulus} dari {h.total} pemeriksaan lulus.")
        if berkas == DOKUMEN:
            tulis_laporan(h, berkas)
            print(f"Ringkasan ditulis ke {LAPORAN_CEK.name}")
    return 0 if h.lulus == h.total else 1


if __name__ == "__main__":
    raise SystemExit(main())
