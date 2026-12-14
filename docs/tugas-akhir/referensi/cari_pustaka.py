"""Pencarian pustaka untuk Proposal Tugas Akhir LIMS Modular.

Mengganti Publish or Perish: skrip menembak langsung ke API publik terbuka
(Crossref, OpenAlex, dan DOAJ) tanpa API key, serta mendukung pencarian
jurnal nasional Indonesia (terindeks Sinta/DOAJ) dengan filter country_code:ID.

Pakai:
    python cari_pustaka.py            # semua topik
    python cari_pustaka.py lims-review  # satu topik saja

Hasil mentah disimpan ke mentah/<topik>.<sumber>.json agar bisa diaudit ulang.
"""

import json
import pathlib
import sys
import time
import urllib.parse
import urllib.request

MAILTO = "research@stitek.ac.id"  # Crossref/OpenAlex polite pool
USER_AGENT = f"TugasAkhir-LIMS/1.0 (mailto:{MAILTO})"
TAHUN_MIN = 2016
MENTAH = pathlib.Path(__file__).parent / "mentah"

# topik -> (kueri, mode). mode='id' memprioritaskan sumber/jurnal Indonesia di OpenAlex.
TOPIK = {
    "lims-review": ("laboratory information management system implementation challenges review", "global"),
    "lims-iso17025": ("laboratory information management system ISO 17025 accreditation", "global"),
    "data-integrity": ("laboratory data integrity ALCOA 21 CFR Part 11 audit trail LIMS", "global"),
    "instrument-gc": ("gas chromatography data system LIMS instrument integration CSV", "global"),
    "transcription-tat": ("manual transcription error laboratory turnaround time reduction LIMS", "global"),
    "open-source-lims": ("open source laboratory information management system SENAITE Bika LabKey cloud", "global"),
    "lab-inventory": ("laboratory chemical reagent inventory management expiry RFID FEFO", "global"),
    "workflow-rbac": ("approval workflow role based access control LDAP enterprise web", "global"),
    "lab40-ai": ("Laboratory 4.0 digital laboratory artificial intelligence assistant", "global"),
    "prototyping-sus": ("System Usability Scale prototyping black box testing web information system", "global"),
    "sinta-lims": ("sistem informasi laboratorium pengujian", "id"),
    "sinta-lims-en": ("laboratory information management system Indonesia", "id"),
    "sinta-inventory": ("sistem informasi inventori laboratorium kimia reagen", "id"),
    "sinta-iso17025": ("sistem informasi manajemen laboratorium ISO 17025", "id"),
    "sinta-testing-sus": ("black box testing system usability scale sistem informasi", "id"),
    "sinta-fefo-inventory": ("sistem informasi persediaan barang metode FEFO laboratorium", "id"),
    "sinta-approval-ldap": ("sistem informasi persetujuan berjenjang RBAC autentikasi web", "id"),
    "lims-sota-open": ("SENAITE OR Bika OR LabKey laboratory information management system", "global"),
    "lims-chem-inv": ("chemical reagent inventory management laboratory barcode RFID expiry", "global"),
    "lims-gc-integ": ("laboratory information management system chromatography instrument integration", "global"),
}


def decode_oa_abstract(inv_idx):
    if not isinstance(inv_idx, dict):
        return ""
    pos = {}
    for word, idxs in inv_idx.items():
        for i in idxs:
            pos[i] = word
    return " ".join(pos[k] for k in sorted(pos))[:1200]


def ambil(url):
    req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    return json.loads(urllib.request.urlopen(req, timeout=45).read())


def crossref(q, mode="global"):
    params = {
        "query.bibliographic": q,
        "filter": f"from-pub-date:{TAHUN_MIN}-01-01,type:journal-article",
        "rows": 15,
        "sort": "relevance",
        "select": "DOI,title,author,issued,container-title,publisher,URL,is-referenced-by-count,abstract",
        "mailto": MAILTO,
    }
    url = "https://api.crossref.org/works?" + urllib.parse.urlencode(params)
    out = []
    for it in ambil(url)["message"]["items"]:
        out.append(
            {
                "sumber": "crossref",
                "doi": it.get("DOI", ""),
                "judul": (it.get("title") or [""])[0],
                "penulis": [
                    f"{a.get('given', '')} {a.get('family', '')}".strip() for a in it.get("author", [])
                ][:6],
                "tahun": (it.get("issued", {}).get("date-parts") or [[None]])[0][0],
                "jurnal": (it.get("container-title") or [""])[0],
                "penerbit": it.get("publisher", ""),
                "url": it.get("URL", ""),
                "sitasi": it.get("is-referenced-by-count", 0),
                "abstrak": it.get("abstract", "")[:600],
            }
        )
    return out


def openalex(q, mode="global"):
    flt = f"from_publication_date:{TAHUN_MIN}-01-01,type:article"
    if mode == "id":
        flt += ",primary_location.source.country_code:ID"
    url = "https://api.openalex.org/works?" + urllib.parse.urlencode(
        {
            "search": q,
            "filter": flt,
            "per-page": 15,
            "mailto": MAILTO,
        }
    )
    out = []
    for it in ambil(url)["results"]:
        src = (it.get("primary_location") or {}).get("source") or {}
        best_oa = it.get("best_oa_location") or {}
        out.append(
            {
                "sumber": "openalex",
                "doi": (it.get("doi") or "").replace("https://doi.org/", ""),
                "judul": it.get("title") or "",
                "penulis": [a["author"]["display_name"] for a in it.get("authorships", [])][:6],
                "tahun": it.get("publication_year"),
                "jurnal": src.get("display_name", ""),
                "country": src.get("country_code", ""),
                "penerbit": src.get("host_organization_name", "") or "",
                "url": it.get("doi") or (it.get("primary_location") or {}).get("landing_page_url", ""),
                "sitasi": it.get("cited_by_count", 0),
                "oa": (it.get("open_access") or {}).get("is_oa", False),
                "oa_pdf": best_oa.get("pdf_url") or "",
                "abstrak": decode_oa_abstract(it.get("abstract_inverted_index")),
            }
        )
    return out


def doaj(q, mode="global"):
    url = f"https://doaj.org/api/search/articles/{urllib.parse.quote(q)}?pageSize=15"
    out = []
    for it in ambil(url).get("results", []):
        b = it.get("bibjson", {})
        doi = next((i["id"] for i in b.get("identifier", []) if i.get("type") == "doi"), "")
        link = next((l["url"] for l in b.get("link", []) if l.get("url")), "")
        pdf_link = next(
            (l["url"] for l in b.get("link", []) if l.get("url") and ("pdf" in str(l.get("content_type", "")).lower() or "pdf" in l["url"].lower())),
            "",
        )
        tahun = b.get("year")
        out.append(
            {
                "sumber": "doaj",
                "doi": doi,
                "judul": b.get("title", ""),
                "penulis": [a.get("name", "") for a in b.get("author", [])][:6],
                "tahun": int(tahun) if str(tahun).isdigit() else None,
                "jurnal": (b.get("journal") or {}).get("title", ""),
                "country": (b.get("journal") or {}).get("country", ""),
                "penerbit": (b.get("journal") or {}).get("publisher", ""),
                "url": f"https://doi.org/{doi}" if doi else link,
                "oa": True,
                "oa_pdf": pdf_link,
                "sitasi": 0,
                "abstrak": (b.get("abstract") or "")[:1200],
            }
        )
    return out


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    pilih = sys.argv[1:] or list(TOPIK)
    MENTAH.mkdir(parents=True, exist_ok=True)
    for topik in pilih:
        if topik not in TOPIK:
            print(f"Topik tidak dikenal: {topik}")
            continue
        q, mode = TOPIK[topik]
        print(f"\n{'='*100}\n## {topik} [{mode}] :: {q}\n{'='*100}")
        for nama, fn in (("crossref", crossref), ("openalex", openalex), ("doaj", doaj)):
            try:
                hasil = fn(q, mode)
            except Exception as e:
                print(f"  [{nama}] GAGAL: {type(e).__name__}: {e}")
                continue
            (MENTAH / f"{topik}.{nama}.json").write_text(
                json.dumps(hasil, indent=1, ensure_ascii=False), encoding="utf-8"
            )
            for r in hasil:
                if not r["tahun"] or r["tahun"] < TAHUN_MIN:
                    continue
                pen = r["penulis"][0] if r["penulis"] else "?"
                oa_tag = "OA" if r.get("oa") or r.get("oa_pdf") else "  "
                print(
                    f"  [{nama[:2]}] {r['tahun']} {oa_tag} c={r['sitasi']:<5} {r['doi'] or '-':<42} "
                    f"{pen[:22]:<22} | {r['judul'][:68]}"
                )
                print(f"        {r['jurnal'][:95]}")
            time.sleep(0.8)


if __name__ == "__main__":
    main()
