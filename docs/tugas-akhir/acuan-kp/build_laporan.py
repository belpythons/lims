# -*- coding: utf-8 -*-
"""Bangun `LAPORAN_KP_BELVA_202312066.docx` dari `naskah/*.md`.

Ditulis ulang setelah berkas aslinya hilang dari disk bersama seluruh isi
`docs/Laporan/` yang memang tidak pernah masuk git.

**Cara kerjanya: menyulam isi ke dalam cangkang, bukan menyusun dokumen dari
nol.** Dokumen yang sudah ada lulus 36 pemeriksaan kepatuhan - margin, gaya,
format nomor halaman per bagian, header/footer, sampai posisi nomor di halaman
judul bab. Menyusun semua itu ulang dari nol berarti mempertaruhkan kepatuhan
yang sudah benar. Jadi dokumen lama dipakai sebagai **cangkang**: properti
section beserta header/footer-nya dibiarkan utuh, yang diganti hanya isi tiap
section. Delapan section dokumen ini kebetulan memetakan satu-satu ke berkas
naskah:

    section 0 awal.md   1 bab1.md   2 bab2.md   3 bab3.md
            4 bab4.md   5 bab5.md   6 (daftar pustaka, dihasilkan)   7 lampiran.md

Yang dikerjakan skrip ini:
  * `[@kunci]` dinomori ulang `[1]`, `[2]`, … menurut urutan kemunculan pertama,
    lalu DAFTAR PUSTAKA disusun pada urutan yang sama (syarat IEEE pada panduan)
  * `@@SAMPUL@@`, halaman persetujuan/pengesahan/pernyataan (format Lampiran 1-3
    panduan), `@@DAFTAR_*@@`, dan `@@HALAMAN_BARU@@` diperluas
  * gambar `![](gambar/a.png+b.png#5.4)` (berdampingan, lebar cm) atau `#putar`
  * caption dan judul lampiran diberi gaya yang benar
  * field Daftar Isi diperbarui lewat Word supaya nomor halamannya terisi

Pakai:
    python build_laporan.py
    python cek_kepatuhan.py       # wajib dijalankan sesudahnya
"""

import copy
import json
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile

from PIL import Image
from docx import Document
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_COLOR_INDEX
from docx.oxml import OxmlElement, parse_xml
from docx.oxml.ns import qn
from docx.shared import Cm, Pt
from docx.text.paragraph import Paragraph

HERE = pathlib.Path(__file__).parent
NASKAH = HERE / "naskah"
GAMBAR = HERE / "gambar"
REFERENSI = HERE / "referensi"
CANGKANG = REFERENSI / "reference_laporan.docx"
KELUARAN = HERE / "LAPORAN_KP_BELVA_202312066.docx"
# urutan pencarian: diagram & tangkapan layar terbaru dulu, lalu gambar khusus laporan
SUMBER_GAMBAR = [HERE.parents[1] / "gambar-dokumen", HERE.parents[1] / "gambar-ug", GAMBAR]
PANDOC = pathlib.Path("C:/Users/bb/AppData/Local/Pandoc/pandoc.exe")

URUT = ["awal", "bab1", "bab2", "bab3", "bab4", "bab5", "__pustaka__", "lampiran"]

JUDUL = ("Penyempurnaan Basis Data dan Pengembangan Modul Keamanan Badge, Stiker, "
         "dan Izin Barang Masuk pada Aplikasi Security Suite (SES) di PT Badak NGL")
NAMA, NIM = "Belva Pranama Sriwibowo", "202312066"
TANGGAL = "Bontang, .................... 2026"
DATA_DIRI = [("Nama Lengkap", NAMA), ("NIM", NIM), ("Program Studi", "Teknik Informatika"),
             ("Tempat Kerja Praktek", "PT Badak NGL"), ("Judul Kerja Praktek", JUDUL)]

# (jabatan, nama, nomor induk)
DOSEN = ("Dosen Pembimbing", "Irfani Zuhrufillah, S.Kom., M.Kom.", "NIDN. 0627058802")
LAPANGAN = ("Pembimbing Lapangan", "Dzulfikar Luthfi Al Manfaluthi", "No. Pekerja 132991")
KAPRODI = ("Ketua Program Studi\nTeknik Informatika", "Rianindya Chandra Hardika, S.T., M.Eng.", "NUPTK. 6861772673130322")
PIMPINAN = ("Manager Information Technology\nPT Badak NGL", "Ir. Randy Ariaputra, S.T., IPM.", "No. Pekerja 132083")

PERNYATAAN = [
    "Laporan Kerja Praktek saya ini adalah asli dan murni dibuat dan diselesaikan sendiri tanpa dibantu "
    "pihak manapun kecuali pembimbing lapangan dan dosen pembimbing.",
    "Dalam laporan Kerja Praktek ini tidak terdapat duplikasi karya tulis orang lain yang telah "
    "dipublikasikan, kecuali secara tertulis dengan jelas dicantumkan sebagai rujukan dalam naskah dengan "
    "disebutkan nama pengarang dalam daftar pustaka.",
    "Pernyataan ini saya buat dengan sebenarnya dan apabila di kemudian hari terbukti saya tidak memenuhi "
    "apa yang telah dinyatakan, maka saya bersedia menerima sanksi akademik sesuai aturan yang berlaku.",
]

# Penanda daftar -> switch field TOC, disalin persis dari dokumen yang sudah
# terbukti patuh. Daftar Isi memakai `\o` (level judul); empat daftar lainnya
# memakai `\t "<nama gaya>,1"`, BUKAN `\c`: caption di laporan ini bernomor
# sebagai teks biasa, tanpa field SEQ, sehingga `\c` tidak menemukan apa pun
# dan menghasilkan "No table of figures entries found".
FIELD_DAFTAR = {
    "@@DAFTAR_ISI@@": r'TOC \o "1-3" \h \z \u',
    "@@DAFTAR_TABEL@@": r'TOC \h \z \t "Caption Tabel,1"',
    "@@DAFTAR_GAMBAR@@": r'TOC \h \z \t "Caption Gambar,1"',
    "@@DAFTAR_MODUL@@": r'TOC \h \z \t "Caption Modul,1"',
    "@@DAFTAR_LAMPIRAN@@": r'TOC \h \z \t "Judul Lampiran,1"',
}

RX_SITASI = re.compile(r"\[@([A-Za-z0-9_.:/-]+)\]")
RX_CAPTION = re.compile(r"^(Tabel|Gambar|Modul Program)\s+[0-9L]+\.\d+\.\s")
RX_LAMPIRAN = re.compile(r"^Lampiran\s+\d+\.\s")
RX_GAMBAR_MD = re.compile(r"!\[\]\(gambar/([^)]+)\)")
RX_BUTUH = re.compile(r"\[BUTUH INPUT[^\]]*\]")


# --- sumber ----------------------------------------------------------------

def pustaka_terdaftar():
    ter = json.loads((REFERENSI / "terverifikasi.json").read_text(encoding="utf-8"))
    web = json.loads((REFERENSI / "referensi_web.json").read_text(encoding="utf-8"))
    return {e["key"]: e["ieee"] for e in ter + web if e.get("ieee")}


# --- penyiapan markdown -----------------------------------------------------

def siapkan():
    """Baca naskah, nomori sitasi, susun daftar pustaka."""
    teks = {n: (NASKAH / f"{n}.md").read_text(encoding="utf-8") for n in URUT if n != "__pustaka__"}

    # nomor sitasi menurut urutan kemunculan pertama di seluruh naskah
    nomor, urutan = {}, []
    for nama in URUT:
        if nama == "__pustaka__":
            continue
        for m in RX_SITASI.finditer(teks[nama]):
            k = m.group(1)
            if k not in nomor:
                nomor[k] = len(nomor) + 1
                urutan.append(k)

    daftar = pustaka_terdaftar()
    tanpa_entri = [k for k in urutan if k not in daftar]
    if tanpa_entri:
        print(f"  ! sitasi tanpa entri pustaka: {tanpa_entri}")

    for nama in list(teks):
        teks[nama] = RX_SITASI.sub(lambda m: f"[{nomor[m.group(1)]}]", teks[nama])

    baris = ["# DAFTAR PUSTAKA", ""]
    for k in urutan:
        baris.append(f"[{nomor[k]}] {daftar.get(k, '[BUTUH INPUT: entri pustaka ' + k + ']')}")
        baris.append("")
    teks["__pustaka__"] = "\n".join(baris)

    print(f"  sitasi: {len(urutan)} kunci unik, dinomori 1..{len(urutan)}")
    return teks


def ke_penanda_gambar(t):
    """`![](gambar/x.png)` -> penanda teks; gambarnya disisipkan sesudah disulam.

    Kalau gambar dibiarkan di markdown, pandoc menaruhnya di dokumen sementara
    lengkap dengan relasinya sendiri, dan relasi itu tidak ikut saat XML-nya
    disalin ke cangkang - hasilnya gambar rusak.
    """
    return RX_GAMBAR_MD.sub(lambda m: "@@GAMBAR:" + m.group(1).replace("gambar/", "") + "@@", t)


def render(md, tmp, nama):
    masuk = tmp / f"{nama}.md"
    keluar = tmp / f"{nama}.docx"
    masuk.write_text(ke_penanda_gambar(md), encoding="utf-8")
    subprocess.run([str(PANDOC), "-f", "markdown", "-t", "docx",
                    "--reference-doc", str(CANGKANG),
                    str(masuk), "-o", str(keluar)], check=True)
    return Document(str(keluar))


# --- penyulaman -------------------------------------------------------------

def pemisah_section(body):
    """Indeks paragraf pembawa `sectPr` - penanda akhir tiap section."""
    hasil = []
    for i, a in enumerate(body.iterchildren()):
        if a.tag != qn("w:p"):
            continue
        pr = a.find(qn("w:pPr"))
        if pr is not None and pr.find(qn("w:sectPr")) is not None:
            hasil.append(i)
    return hasil


def salin_penomoran(sumber, tujuan, elemen, peta):
    """numId hasil pandoc hanya bermakna di dokumen sementaranya.

    Definisinya disalin ke cangkang dengan nomor baru supaya tiap daftar mulai dari 1.
    """
    asal = sumber.part.numbering_part.element
    ke = tujuan.part.numbering_part.element
    for num_id in list(elemen.iter(qn("w:numId"))):
        lama = num_id.get(qn("w:val"))
        if lama not in peta:
            num = next((n for n in asal.findall(qn("w:num")) if n.get(qn("w:numId")) == lama), None)
            if num is None:
                continue
            id_abstrak = num.find(qn("w:abstractNumId")).get(qn("w:val"))
            abstrak = copy.deepcopy(next(a for a in asal.findall(qn("w:abstractNum"))
                                         if a.get(qn("w:abstractNumId")) == id_abstrak))
            baru_a = str(1 + max((int(a.get(qn("w:abstractNumId"))) for a in ke.findall(qn("w:abstractNum"))), default=0))
            baru_n = str(1 + max((int(n.get(qn("w:numId"))) for n in ke.findall(qn("w:num"))), default=0))
            abstrak.set(qn("w:abstractNumId"), baru_a)
            for e in abstrak.findall(qn("w:nsid")):       # nsid kembar membuat Word menyambung daftar
                abstrak.remove(e)
            num = copy.deepcopy(num)
            num.set(qn("w:numId"), baru_n)
            num.find(qn("w:abstractNumId")).set(qn("w:val"), baru_a)
            pertama = ke.find(qn("w:num"))
            if pertama is None:
                ke.append(abstrak)
            else:
                pertama.addprevious(abstrak)
            ke.append(num)
            peta[lama] = baru_n
        num_id.set(qn("w:val"), peta[lama])


def sulam(cangkang, bagian):
    """Ganti isi tiap section cangkang dengan isi hasil render."""
    body = cangkang.element.body
    anak = list(body.iterchildren())
    pisah = pemisah_section(body)
    akhir = anak[-1]                      # sectPr terakhir milik section pamungkas
    batas = [anak[i] for i in pisah] + [akhir]
    if len(batas) != len(URUT):
        raise SystemExit(f"cangkang punya {len(batas)} section, naskah {len(URUT)} bagian")

    mulai = 0
    for nama, penutup in zip(URUT, batas):
        # `anak` dibaca ulang tiap putaran karena penghapusan dan penyisipan
        # menggeser indeksnya; memakai indeks putaran sebelumnya membuat isi
        # lama section terakhir tidak ikut terhapus dan captionnya kembar.
        anak = list(body.iterchildren())
        henti = anak.index(penutup)
        for lama in anak[mulai:henti]:
            body.remove(lama)
        peta = {}
        for el in list(bagian[nama].element.body.iterchildren()):
            if el.tag == qn("w:sectPr"):
                continue
            salinan = copy.deepcopy(el)
            salin_penomoran(bagian[nama], cangkang, salinan, peta)
            penutup.addprevious(salinan)
        mulai = list(body.iterchildren()).index(penutup) + 1
    return cangkang


# --- pasca-proses -----------------------------------------------------------

def sisipkan_field(p, instr):
    """Ganti isi paragraf dengan field Word (TOC) yang belum dihitung."""
    for r in list(p.runs):
        r._r.getparent().remove(r._r)
    r = p.add_run()
    for tag, atrib, teks in (("w:fldChar", {qn("w:fldCharType"): "begin"}, None),
                             ("w:instrText", {qn("xml:space"): "preserve"}, f" {instr} "),
                             ("w:fldChar", {qn("w:fldCharType"): "separate"}, None),
                             ("w:t", {}, "[Daftar diperbarui saat dokumen dibuka]"),
                             ("w:fldChar", {qn("w:fldCharType"): "end"}, None)):
        el = r._r.makeelement(qn(tag), atrib)
        if teks is not None:
            el.text = teks
        r._r.append(el)


def par(sebelum, teks="", rata=None, tebal=False, ukuran=None, kiri=None, jarak=1.0, atas=0, bawah=0):
    """Paragraf tanpa indent yang disisipkan sebelum paragraf penanda."""
    p = sebelum.insert_paragraph_before("", style="Normal")
    f = p.paragraph_format
    f.first_line_indent, f.line_spacing = 0, jarak
    f.space_before, f.space_after = Pt(atas), Pt(bawah)
    if kiri is not None:
        f.left_indent = Cm(kiri)
    if rata is not None:
        p.alignment = rata
    if teks:
        r = p.add_run(teks)
        r.bold = tebal or None
        if ukuran:
            r.font.size = Pt(ukuran)
    return p


def garis_tabel(tbl, nilai):
    pr = tbl._tbl.tblPr
    for lama in pr.findall(qn("w:tblBorders")):
        pr.remove(lama)
    b = OxmlElement("w:tblBorders")
    for sisi in ("top", "left", "bottom", "right", "insideH", "insideV"):
        e = OxmlElement("w:" + sisi)
        e.set(qn("w:val"), nilai)
        if nilai != "nil":
            e.set(qn("w:sz"), "4")
            e.set(qn("w:color"), "000000")
        b.append(e)
    pr.append(b)


def isi_sel(sel, baris, rata=None):
    """baris = [(teks, tebal)]"""
    for i, (teks, tebal) in enumerate(baris):
        p = sel.paragraphs[0] if i == 0 else sel.add_paragraph()
        p.style = "Normal"
        f = p.paragraph_format
        f.first_line_indent, f.line_spacing, f.space_after = 0, 1.0, Pt(0)
        p.alignment = 0 if rata is None else rata
        if teks:
            p.add_run(teks).bold = tebal or None


def tabel_baru(doc, sebelum, kolom_cm, baris):
    t = doc.add_table(rows=baris, cols=len(kolom_cm))
    t.alignment = WD_TABLE_ALIGNMENT.CENTER
    t.autofit = False
    for kol, lebar in zip(t.columns, kolom_cm):
        kol.width = Cm(lebar)
        for sel in kol.cells:
            sel.width = Cm(lebar)
    garis_tabel(t, "nil")
    sebelum._p.addprevious(t._tbl)
    return t


def data_diri(doc, sebelum, pilih=None):
    data = [d for d in DATA_DIRI if pilih is None or d[0] in pilih]
    t = tabel_baru(doc, sebelum, (4.6, 0.5, 8.9), len(data))
    for i, (k, v) in enumerate(data):
        for j, teks in enumerate((k, ":", v)):
            isi_sel(t.cell(i, j), [(teks, False)])


def tanda_tangan(doc, sebelum, orang):
    t = tabel_baru(doc, sebelum, (7.8, 6.2) if len(orang) == 2 else (7.0,), 1)
    for j, (jabatan, nama, nomor) in enumerate(orang):
        jab = jabatan.split("\n")
        kosong = [("", False)] * (4 + 2 - len(jab))
        isi_sel(t.cell(0, j), [(x, False) for x in jab] + kosong + [(nama, True), (nomor, False)], rata=1)
        for p in t.cell(0, j).paragraphs:
            for r in p.runs:
                r.font.size = Pt(11)              # nama bergelar tetap satu baris


def cap_air(p, berkas, lebar_cm):
    """Gambar di belakang teks, di tengah halaman."""
    r = p.add_run()
    r.add_picture(str(berkas), width=Cm(lebar_cm))
    inline = r._r.find(".//" + qn("wp:inline"))
    anchor = parse_xml(
        '<wp:anchor xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" '
        'distT="0" distB="0" distL="0" distR="0" simplePos="0" relativeHeight="0" behindDoc="1" locked="0" '
        'layoutInCell="1" allowOverlap="1"><wp:simplePos x="0" y="0"/>'
        '<wp:positionH relativeFrom="margin"><wp:align>center</wp:align></wp:positionH>'
        '<wp:positionV relativeFrom="page"><wp:align>center</wp:align></wp:positionV></wp:anchor>')
    for tag in ("wp:extent", "wp:effectExtent"):
        el = inline.find(qn(tag))
        if el is not None:
            anchor.append(el)
    anchor.append(OxmlElement("wp:wrapNone"))
    for tag in ("wp:docPr", "wp:cNvGraphicFramePr", "a:graphic"):
        el = inline.find(qn(tag))
        if el is not None:
            anchor.append(el)
    inline.getparent().replace(inline, anchor)


def sampul(p):
    par(p, "LAPORAN KERJA PRAKTEK", 1, True, 14, bawah=24)
    par(p, JUDUL.upper(), 1, True, 12, bawah=72)
    par(p, "", 1, bawah=72).add_run().add_picture(str(GAMBAR / "logo-stitek.png"), width=Cm(5.5))
    for teks, bawah in (("Oleh:", 6), (NAMA, 0), (NIM, 140), ("PROGRAM STUDI TEKNIK INFORMATIKA", 0),
                        ("SEKOLAH TINGGI TEKNOLOGI BONTANG", 0), ("2026", 0)):
        par(p, teks, 1, True, 12, bawah=bawah)


def persetujuan(doc, p):
    par(p, "Laporan Kerja Praktek yang diajukan oleh:", bawah=12)
    data_diri(doc, p)
    par(p, "telah diperiksa dan disetujui untuk diajukan dalam Seminar Kerja Praktek Program Studi Teknik "
           "Informatika, Sekolah Tinggi Teknologi Bontang.", 3, jarak=1.5, atas=12, bawah=36)
    par(p, TANGGAL, 1, bawah=6)
    par(p, "Menyetujui,", 1)
    tanda_tangan(doc, p, [DOSEN])


def pengesahan(doc, p):
    cap_air(par(p, "Laporan Kerja Praktek yang telah diajukan oleh:", bawah=8), GAMBAR / "logo-stitek-watermark.png", 10)
    data_diri(doc, p)
    par(p, "Telah disetujui dan disahkan pada tanggal .................................... oleh:", atas=8, bawah=8)
    par(p, "Menyetujui,", 1, bawah=4)
    tanda_tangan(doc, p, [DOSEN, LAPANGAN])
    par(p, "Mengetahui,", 1, atas=12, bawah=4)
    tanda_tangan(doc, p, [KAPRODI, PIMPINAN])


def pernyataan(doc, p):
    par(p, "Saya mahasiswa Program Studi Teknik Informatika Sekolah Tinggi Teknologi Bontang,", 3, bawah=8)
    data_diri(doc, p, {"Nama Lengkap", "NIM", "Tempat Kerja Praktek", "Judul Kerja Praktek"})
    par(p, "Dengan ini menyatakan bahwa:", atas=8, bawah=4)
    for i, teks in enumerate(PERNYATAAN, 1):
        q = par(p, f"{i}.\t{teks}", 3, jarak=1.15, kiri=0.75)
        q.paragraph_format.first_line_indent = Cm(-0.75)
    for teks, atas in ((TANGGAL, 24), ("Yang membuat pernyataan,", 0), ("Materai Rp10.000", 24)):
        par(p, teks, kiri=7.5, atas=atas)
    par(p, NAMA, kiri=7.5, tebal=True, atas=30)
    par(p, "NIM. " + NIM, kiri=7.5)


def ttd_kata_pengantar(p):
    par(p, TANGGAL, kiri=7.5, atas=18)
    par(p, "Penulis,", kiri=7.5, bawah=54)
    par(p, NAMA, kiri=7.5, tebal=True)
    par(p, "NIM. " + NIM, kiri=7.5)


def cari_gambar(nama):
    return next((d / nama for d in SUMBER_GAMBAR if (d / nama).exists()), None)


def sisip_gambar(p, spek, tmp):
    """spek = "a.png[+b.png][#lebar_cm|#putar]". Tinggi dibatasi agar caption tetap sehalaman."""
    nama, _, opsi = spek.partition("#")
    berkas = nama.split("+")
    lebar = float(opsi) if opsi and opsi != "putar" else (14.0 if len(berkas) == 1 else 13.6 / len(berkas))
    batas_tinggi = 20.0 if len(berkas) == 1 else 14.0
    for i, n in enumerate(berkas):
        f = cari_gambar(n)
        if f is None:
            p.add_run(f"[BUTUH INPUT: gambar {n} tidak ditemukan]")
            continue
        g = Image.open(f)
        png = n.lower().endswith(".png")
        if png or opsi == "putar" or max(g.size) > 2200:   # 2200 px masih >300 dpi pada lebar cetak 14 cm
            if opsi == "putar":
                g = g.transpose(Image.Transpose.ROTATE_90)
            g.thumbnail((2200, 2200), Image.Resampling.LANCZOS)
            if png:                                        # 256 warna: berkas jauh lebih kecil
                g = g.convert("RGB").quantize(256, dither=Image.Dither.NONE)
            f = tmp / ("cetak-" + n)
            g.save(f, optimize=True)
        w, h = Image.open(f).size
        if i:
            p.add_run("   ")
        p.add_run().add_picture(str(f), width=Cm(min(lebar, batas_tinggi * w / h)))
    p.alignment = 1
    p.paragraph_format.first_line_indent = 0
    p.paragraph_format.line_spacing = 1.0
    p.paragraph_format.keep_with_next = True


def rapikan_tabel(doc):
    """Tabel isi: bergaris, huruf 11 pt, spasi tunggal, baris judul diulang."""
    for t in doc.tables:
        garis_tabel(t, "single")
        t.alignment = WD_TABLE_ALIGNMENT.CENTER
        for i, baris in enumerate(t.rows):
            trpr = baris._tr.get_or_add_trPr()
            trpr.append(OxmlElement("w:cantSplit"))
            if i == 0:
                trpr.append(OxmlElement("w:tblHeader"))
            for sel in baris.cells:
                if i == 0:
                    bayang = OxmlElement("w:shd")
                    bayang.set(qn("w:val"), "clear")
                    bayang.set(qn("w:fill"), "D9E2F3")
                    sel._tc.get_or_add_tcPr().append(bayang)
                for p in sel.paragraphs:
                    f = p.paragraph_format
                    f.first_line_indent, f.line_spacing, f.space_after = 0, 1.0, Pt(0)
                    p.alignment = 0
                    for r in p.runs:
                        r.font.size = Pt(11)
                    # tabel pendek tidak terbelah; pada tabel panjang judulnya tidak tertinggal sendirian
                    if i < 2 or (len(t.rows) <= 16 and i < len(t.rows) - 1):
                        f.keep_with_next = True
        sesudah = t._tbl.getnext()
        if sesudah is not None and sesudah.tag == qn("w:p"):
            Paragraph(sesudah, doc._body).paragraph_format.space_before = Pt(10)


def rapikan_pustaka(doc):
    """Entri rata kiri dengan indent gantung; semua halamannya bernomor di bawah tengah (panduan)."""
    mulai = False
    for p in doc.paragraphs:
        if p.style.name.startswith("Heading"):
            mulai = p.text.strip() == "DAFTAR PUSTAKA"
        elif mulai and re.match(r"\[\d+\] ", p.text):
            f = p.paragraph_format
            f.left_indent, f.first_line_indent, p.alignment = Cm(1), Cm(-1), 0
            f.line_spacing = 1.0
            f.space_after = Pt(8)
            p.runs[0].text = p.runs[0].text.replace("] ", "]\t", 1)
    bagian = doc.sections[URUT.index("__pustaka__")]
    pr = bagian._sectPr
    kaki = {r.get(qn("w:type")): r for r in pr.findall(qn("w:footerReference"))}
    if "first" in kaki:
        kaki["default"].set(qn("r:id"), kaki["first"].get(qn("r:id")))
        bagian.different_first_page_header_footer = False
        for p in bagian.header.paragraphs:
            for anak in list(p._p):
                if anak.tag != qn("w:pPr"):
                    p._p.remove(anak)


def bingkai_kode(doc):
    """Modul program: Courier New 10 (dari gaya) dan diberi bingkai, sesuai panduan."""
    gaya = doc.styles["Source Code"]
    f = gaya.paragraph_format
    f.first_line_indent, f.keep_with_next, f.keep_together = 0, True, True
    f.alignment = 0
    pr = gaya.element.get_or_add_pPr()
    for lama in pr.findall(qn("w:pBdr")):
        pr.remove(lama)
    bdr = OxmlElement("w:pBdr")
    for sisi in ("top", "left", "bottom", "right"):
        e = OxmlElement("w:" + sisi)
        for k, v in (("val", "single"), ("sz", "6"), ("space", "4"), ("color", "000000")):
            e.set(qn("w:" + k), v)
        bdr.append(e)
    # urutan skema OOXML: pBdr sebelum shd/tabs/spacing/ind/jc
    ikut = next((c for c in pr if c.tag in {qn("w:" + x) for x in ("shd", "tabs", "spacing", "ind", "jc", "outlineLvl")}), None)
    if ikut is None:
        pr.append(bdr)
    else:
        ikut.addprevious(bdr)


def tandai_butuh(doc):
    semua = list(doc.paragraphs) + [p for t in doc.tables for r in t.rows for c in r.cells for p in c.paragraphs]
    for p in semua:
        rentang = [m.span() for m in RX_BUTUH.finditer("".join(r.text for r in p.runs))]
        awal = 0
        for r in p.runs:
            akhir = awal + len(r.text)
            if any(awal < b and akhir > a for a, b in rentang):
                r.font.highlight_color = WD_COLOR_INDEX.YELLOW
            awal = akhir


def pasca(doc, tmp):
    gaya = {s.name for s in doc.styles}
    jumlah = {"halaman_baru": 0, "daftar": 0, "gambar": 0, "caption": 0, "depan": 0}
    rapikan_tabel(doc)          # sebelum halaman depan dibuat: tabelnya tanpa garis
    bingkai_kode(doc)
    depan = {"@@SAMPUL@@": sampul, "@@TTD_KATA_PENGANTAR@@": ttd_kata_pengantar,
             "@@PERSETUJUAN@@": lambda p: persetujuan(doc, p), "@@PENGESAHAN@@": lambda p: pengesahan(doc, p),
             "@@PERNYATAAN@@": lambda p: pernyataan(doc, p)}

    for p in list(doc.paragraphs):
        t = p.text.strip()

        if t in depan:
            depan[t](p)
            p._p.getparent().remove(p._p)
            jumlah["depan"] += 1
            continue

        if t == "@@HALAMAN_BARU@@":
            # dipasang sebagai "mulai halaman baru" pada paragraf berikutnya; paragraf berisi
            # pemisah halaman menghasilkan halaman kosong bila halaman sebelumnya pas penuh
            lanjut = p._p.getnext()
            while lanjut.tag != qn("w:p"):          # pandoc menyisipkan bookmark di depan judul
                lanjut = lanjut.getnext()
            Paragraph(lanjut, p._parent).paragraph_format.page_break_before = True
            p._p.getparent().remove(p._p)
            jumlah["halaman_baru"] += 1
            continue

        if t in FIELD_DAFTAR:
            sisipkan_field(p, FIELD_DAFTAR[t])
            jumlah["daftar"] += 1
            continue

        m = re.fullmatch(r"@@GAMBAR:(.+)@@", t)
        if m:
            for r in list(p.runs):
                r._r.getparent().remove(r._r)
            sisip_gambar(p, m.group(1), tmp)
            jumlah["gambar"] += 1
            continue

        if RX_CAPTION.match(t):
            jenis = t.split()[0] if not t.startswith("Modul") else "Modul"
            nama_gaya = f"Caption {jenis}"
            if nama_gaya in gaya:
                p.style = doc.styles[nama_gaya]
                jumlah["caption"] += 1
            continue

        if RX_LAMPIRAN.match(t) and "Judul Lampiran" in gaya:
            p.style = doc.styles["Judul Lampiran"]
            jumlah["caption"] += 1

    rapikan_pustaka(doc)
    tandai_butuh(doc)
    # sampul tidak bernomor halaman
    doc.sections[0].different_first_page_header_footer = True
    print("  pasca-proses:", ", ".join(f"{k}={v}" for k, v in jumlah.items()))
    return doc


def perbarui_field(path):
    """Minta Word menghitung field Daftar Isi; tanpa ini nomor halamannya kosong."""
    try:
        import win32com.client as win32
    except ImportError:
        print("  ! pywin32 tidak ada - daftar isi belum bernomor halaman")
        return
    word = win32.gencache.EnsureDispatch("Word.Application")
    word.Visible = False
    try:
        doc = word.Documents.Open(str(path))
        doc.Fields.Update()
        for toc in doc.TablesOfContents:
            toc.Update()
        doc.Save()
        doc.Close(False)
        print("  field daftar isi diperbarui lewat Word")
    finally:
        word.Quit()


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    if not PANDOC.exists():
        return print(f"pandoc tidak ada di {PANDOC}") or 2
    if not CANGKANG.exists():
        if not KELUARAN.exists():
            return print("cangkang maupun dokumen lama tidak ada") or 2
        shutil.copyfile(KELUARAN, CANGKANG)
        print(f"  cangkang dibuat dari dokumen lama -> {CANGKANG.name}")

    teks = siapkan()
    with tempfile.TemporaryDirectory() as tmp:
        tmp = pathlib.Path(tmp)
        bagian = {n: render(teks[n], tmp, n) for n in URUT}
        doc = pasca(sulam(Document(str(CANGKANG)), bagian), tmp)
        doc.save(str(KELUARAN))
    perbarui_field(KELUARAN)
    print(f"Tersimpan: {KELUARAN.name}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
