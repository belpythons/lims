"""Verifikasi tiap DOI terpilih lalu hasilkan referensi.bib + referensi.ris.

Metadata TIDAK diketik tangan: semuanya ditarik ulang dari doi.org (content
negotiation CSL-JSON, sumbernya Crossref/DataCite). Kalau sebuah DOI tidak bisa
diresolusi, entri itu GAGAL dan tidak boleh masuk laporan.

Pakai:
    python verifikasi_pustaka.py
"""

import html
import json
import pathlib
import re
import sys
import time
import unicodedata
import urllib.error
import urllib.request

HERE = pathlib.Path(__file__).parent

# DOI terpilih -> topik pemakaian di laporan. Urutan di sini TIDAK menentukan
# nomor IEEE; nomor ditetapkan saat naskah selesai (urut kemunculan pertama).
TERPILIH = {
    # Masalah: performa & usability aplikasi enterprise
    "10.33022/ijcs.v14i1.4630": "evaluasi-usability-ui",
    "10.71097/ijsat.v16.i2.3343": "optimasi-db-response-time",
    # Akar masalah & solusi: desain/evolusi skema
    "10.1109/tkde.2024.3362273": "evolusi-skema",
    "10.51584/ijrias.2026.11080041": "normalisasi",
    # Indexing & tuning Oracle
    "10.33633/tc.v22i2.7831": "tuning-oracle-11g",
    "10.33005/sitasi.v3i1.411": "optimasi-query-index",
    "10.1145/3665323": "self-tuning-index",
    # Business logic di database (package/stored procedure/view)
    "10.33005/sitasi.v3i1.413": "query-view-stored-procedure",
    "10.11648/j.ajsea.20251301.12": "manfaat-stored-procedure",
    # Pemodelan proses bisnis (BPMN)
    "10.26740/jeisbi.v6i3.70359": "pemodelan-proses-bpmn",
    # Metodologi pengembangan
    "10.1007/s10664-023-10331-w": "prototyping",
    # Domain: keamanan fasilitas, kontrol akses, izin masuk
    "10.70729/se23517140605": "keamanan-fasilitas-industri",
    "10.14569/ijacsa.2026.0170458": "kontrol-akses-qr",
    # Digitalisasi pencatatan barang masuk
    "10.30605/atjpm.v7i1.6643": "pencatatan-barang-masuk",
    # Pemodelan sistem: DFD dan use case diagram (UML)
    "10.57152/malcom.v3i2.920": "dfd-pemodelan-sistem",
    "10.31284/j.integer.2024.v9i2.6345": "use-case-diagram-uml",
    # Bidang Quality Assurance: tingkatan pengujian, pengujian antarmuka
    # otomatis, testability, dan pengukuran Core Web Vitals
    "10.36040/jati.v9i4.14067": "tingkatan-pengujian",
    "10.36040/jati.v9i4.13969": "pengujian-web",
    "10.1016/j.infsof.2025.107928": "pengujian-gui-web",
    "10.1016/j.infsof.2024.107511": "testability-desain",
    "10.1007/s41233-023-00058-3": "core-web-vitals",
    "10.36050/q8mw3v50": "web-vitals-frontend",
}



# Cacat metadata dari sisi penerbit yang dikoreksi di sini, bukan dikarang.
# Setiap koreksi dicatat agar bisa diaudit: isi aslinya tetap ada di doi.org.
KOREKSI = {}


def csl(doi):
    req = urllib.request.Request(
        f"https://doi.org/{doi}",
        headers={
            "Accept": "application/vnd.citationstyles.csl+json",
            "User-Agent": "LaporanKP-SES/1.0 (mailto:softsub@badaklng.com)",
        },
    )
    return json.loads(urllib.request.urlopen(req, timeout=45).read())


def penulis_bersih(d, doi):
    """Daftar penulis setelah koreksi cacat metadata penerbit."""
    buang = (KOREKSI.get(doi) or {}).get("buang_penulis_mengandung")
    out = []
    for a in d.get("author") or []:
        teks = " ".join(str(a.get(k, "")) for k in ("family", "given", "literal", "name"))
        if buang and buang.lower() in teks.lower():
            continue
        out.append(a)
    return out


def nama(a):
    if "family" in a:
        # sebagian penerbit mengisi given name dengan '-' untuk nama tunggal
        given = (a.get("given") or "").strip(" -")
        return f"{a.get('family','')}, {given}".strip(", ")
    return a.get("literal", "") or a.get("name", "")


def ieee_nama(a):
    """IEEE menulis inisial di depan: 'Turetken, Oktay' -> 'O. Turetken'."""
    if "family" not in a:
        return (a.get("literal") or a.get("name") or "").strip()
    fam = (a.get("family") or "").strip()
    given = (a.get("given") or "").strip(" -")
    inisial = " ".join(f"{p[0]}." for p in given.replace(".", " ").split() if p)
    return f"{inisial} {fam}".strip()


def bersih(s):
    """Metadata penerbit sering menyimpan entitas HTML mentah (&amp;, &lt;i&gt;)."""
    return re.sub(r"<[^>]+>", "", html.unescape(str(s or ""))).strip()


def ke_ieee(d, doi, pen):
    """Satu entri Daftar Pustaka gaya IEEE (tanpa nomor; nomor diisi saat build)."""
    nm = [ieee_nama(a) for a in pen] or ["Anonim"]
    if len(nm) == 1:
        orang = nm[0]
    elif len(nm) == 2:
        orang = f"{nm[0]} and {nm[1]}"
    else:
        orang = ", ".join(nm[:-1]) + f", and {nm[-1]}"

    ekor = []
    if d.get("container-title"):
        ekor.append(f"*{bersih(d['container-title'])}*")
    if d.get("volume"):
        ekor.append(f"vol. {bersih(d['volume'])}")
    if d.get("issue"):
        ekor.append(f"no. {bersih(d['issue'])}")
    if d.get("page"):
        hal = bersih(d["page"]).replace("-", "–")
        ekor.append(f"pp. {hal}" if "–" in hal else f"p. {hal}")
    if tahun(d):
        ekor.append(str(tahun(d)))
    ekor.append(f"doi: {doi}")

    judul = bersih(d.get("title")).rstrip(".")
    return f'{orang}, "{judul}," ' + ", ".join(ekor) + "."


def tahun(d):
    for k in ("issued", "published-print", "published-online", "created"):
        dp = (d.get(k) or {}).get("date-parts")
        if dp and dp[0] and dp[0][0]:
            return dp[0][0]
    return None


def kunci(d, doi, pen):
    fam = "anon"
    if pen:
        fam = pen[0].get("family") or pen[0].get("literal") or pen[0].get("name") or "anon"
    # kunci BibTeX harus ASCII: Veľas -> velas, Chillón -> chillon
    fam = unicodedata.normalize("NFKD", str(fam)).encode("ascii", "ignore").decode()
    fam = "".join(c for c in fam if c.isalnum()) or "anon"
    return f"{fam.lower()}{tahun(d) or ''}"


def ke_bib(d, doi, key, pen_list):
    pen = " and ".join(nama(a) for a in pen_list) or "Anonim"
    f = [
        f"  author    = {{{pen}}}",
        f"  title     = {{{bersih(d.get('title'))}}}",
        f"  journal   = {{{bersih(d.get('container-title'))}}}",
        f"  year      = {{{tahun(d)}}}",
    ]
    for bib, src in (("volume", "volume"), ("number", "issue"), ("pages", "page")):
        if d.get(src):
            f.append(f"  {bib:<9} = {{{d[src]}}}")
    if d.get("publisher"):
        f.append(f"  publisher = {{{d['publisher']}}}")
    f.append(f"  doi       = {{{doi}}}")
    f.append(f"  url       = {{https://doi.org/{doi}}}")
    return "@article{" + key + ",\n" + ",\n".join(f) + "\n}\n"


def ke_ris(d, doi, pen_list):
    b = ["TY  - JOUR"]
    for a in pen_list:
        b.append(f"AU  - {nama(a)}")
    b += [
        f"TI  - {bersih(d.get('title'))}",
        f"JO  - {bersih(d.get('container-title'))}",
        f"PY  - {tahun(d)}",
    ]
    for tag, src in (("VL", "volume"), ("IS", "issue"), ("SP", "page")):
        if d.get(src):
            b.append(f"{tag}  - {d[src]}")
    if d.get("publisher"):
        b.append(f"PB  - {d['publisher']}")
    b += [f"DO  - {doi}", f"UR  - https://doi.org/{doi}", "ER  - ", ""]
    return "\n".join(b)


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    bib, ris, tabel, gagal = [], [], [], []
    for doi, topik in TERPILIH.items():
        try:
            d = csl(doi)
        except (urllib.error.HTTPError, urllib.error.URLError, TimeoutError) as e:
            gagal.append((doi, topik, f"{type(e).__name__}: {e}"))
            print(f"GAGAL  {doi:<45} {e}")
            continue
        pen_list = penulis_bersih(d, doi)
        key = kunci(d, doi, pen_list)
        bib.append(ke_bib(d, doi, key, pen_list))
        ris.append(ke_ris(d, doi, pen_list))
        pen = [nama(a) for a in pen_list]
        tabel.append(
            {
                "key": key,
                "doi": doi,
                "topik": topik,
                "judul": bersih(d.get("title")),
                "penulis": pen,
                "tahun": tahun(d),
                "jurnal": bersih(d.get("container-title")),
                "penerbit": bersih(d.get("publisher")),
                "ieee": ke_ieee(d, doi, pen_list),
                "dikoreksi": doi in KOREKSI,
            }
        )
        print(f"OK     {doi:<45} {tahun(d)}  {(pen[0] if pen else '?')[:28]:<28} {d.get('title','')[:58]}")
        time.sleep(0.4)

    (HERE / "referensi.bib").write_text("".join(bib), encoding="utf-8")
    (HERE / "referensi.ris").write_text("".join(ris), encoding="utf-8")
    (HERE / "terverifikasi.json").write_text(
        json.dumps(tabel, indent=1, ensure_ascii=False), encoding="utf-8"
    )
    print(f"\n{len(tabel)} terverifikasi, {len(gagal)} gagal.")
    for doi, topik, e in gagal:
        print(f"  - {doi} ({topik}): {e}")


if __name__ == "__main__":
    main()
