"""Pencarian pustaka untuk Laporan KP SES (Badge & Izin Barang Masuk).

Mengganti Publish or Perish: PoP adalah aplikasi desktop tertutup tanpa API dan
tidak punya MCP server resmi, jadi skrip ini menembak langsung ke sumber publik
yang sama dipakai PoP -- Crossref, OpenAlex, dan DOAJ. Semuanya tanpa API key.

Pakai:
    python cari_pustaka.py            # semua topik
    python cari_pustaka.py indexing   # satu topik saja

Hasil mentah disimpan ke mentah/<topik>.<sumber>.json agar bisa diaudit ulang.
"""

import json
import pathlib
import sys
import time
import urllib.parse
import urllib.request

MAILTO = "softsub@badaklng.com"  # Crossref/OpenAlex "polite pool"
TAHUN_MIN = 2016
MENTAH = pathlib.Path(__file__).parent / "mentah"

# topik -> kueri. Kueri Indonesia dipakai untuk menjaring jurnal SINTA/DOAJ.
TOPIK = {
    "performa-web": "web application performance optimization response time",
    "usability": "usability evaluation enterprise information system user interface",
    "desain-skema": "database schema design normalization refactoring legacy",
    "indexing": "database index optimization query performance Oracle",
    "logic-di-db": "stored procedure business logic database layer performance",
    "design-pattern": "design pattern model view controller repository service layer",
    "clean-code": "clean code maintainability software readability refactoring",
    "digitalisasi": "digitalisasi sistem informasi pencatatan manual perusahaan",
    "akses-industri": "access control visitor management system industrial facility security",
    "prototyping": "prototyping model software development methodology incremental",
    "izin-barang": "sistem informasi perizinan barang masuk gudang web",
    "bpmn": "business process model notation BPMN modeling business process",
    "pemodelan-sistem": "data flow diagram use case diagram UML system information design",
    # topik bidang Quality Assurance, dipakai BAB III sesudah laporan
    # diselaraskan ke bidang pekerjaan Quality Assurance
    "uji-perangkat-lunak": "software testing levels unit integration system testing",
    "uji-statik": "static code analysis software defect detection",
    "uji-otomatis": "automated web GUI testing tool Selenium Playwright",
    "uji-regresi": "regression testing test case prioritization web application",
    "core-web-vitals": "largest contentful paint core web vitals measurement",
    "rencana-uji": "test plan design software quality assurance process",
}


def ambil(url):
    req = urllib.request.Request(url, headers={"User-Agent": f"LaporanKP-SES/1.0 (mailto:{MAILTO})"})
    return json.loads(urllib.request.urlopen(req, timeout=45).read())


def crossref(q):
    url = (
        "https://api.crossref.org/works?"
        + urllib.parse.urlencode(
            {
                "query.bibliographic": q,
                "filter": f"from-pub-date:{TAHUN_MIN}-01-01,type:journal-article,has-abstract:true",
                "rows": 12,
                "sort": "relevance",
                "select": "DOI,title,author,issued,container-title,publisher,URL,is-referenced-by-count",
                "mailto": MAILTO,
            }
        )
    )
    out = []
    for it in ambil(url)["message"]["items"]:
        out.append(
            {
                "sumber": "crossref",
                "doi": it.get("DOI", ""),
                "judul": (it.get("title") or [""])[0],
                "penulis": [
                    f"{a.get('given','')} {a.get('family','')}".strip() for a in it.get("author", [])
                ][:6],
                "tahun": (it.get("issued", {}).get("date-parts") or [[None]])[0][0],
                "jurnal": (it.get("container-title") or [""])[0],
                "penerbit": it.get("publisher", ""),
                "url": it.get("URL", ""),
                "sitasi": it.get("is-referenced-by-count", 0),
            }
        )
    return out


def openalex(q):
    url = "https://api.openalex.org/works?" + urllib.parse.urlencode(
        {
            "search": q,
            "filter": f"from_publication_date:{TAHUN_MIN}-01-01,type:article",
            "per-page": 12,
            "mailto": MAILTO,
        }
    )
    out = []
    for it in ambil(url)["results"]:
        src = (it.get("primary_location") or {}).get("source") or {}
        out.append(
            {
                "sumber": "openalex",
                "doi": (it.get("doi") or "").replace("https://doi.org/", ""),
                "judul": it.get("title") or "",
                "penulis": [a["author"]["display_name"] for a in it.get("authorships", [])][:6],
                "tahun": it.get("publication_year"),
                "jurnal": src.get("display_name", ""),
                "penerbit": src.get("host_organization_name", "") or "",
                "url": it.get("doi") or (it.get("primary_location") or {}).get("landing_page_url", ""),
                "sitasi": it.get("cited_by_count", 0),
                "oa": (it.get("open_access") or {}).get("is_oa", False),
            }
        )
    return out


def doaj(q):
    url = f"https://doaj.org/api/search/articles/{urllib.parse.quote(q)}?pageSize=12"
    out = []
    for it in ambil(url).get("results", []):
        b = it.get("bibjson", {})
        doi = next((i["id"] for i in b.get("identifier", []) if i.get("type") == "doi"), "")
        link = next((l["url"] for l in b.get("link", []) if l.get("url")), "")
        tahun = b.get("year")
        out.append(
            {
                "sumber": "doaj",
                "doi": doi,
                "judul": b.get("title", ""),
                "penulis": [a.get("name", "") for a in b.get("author", [])][:6],
                "tahun": int(tahun) if str(tahun).isdigit() else None,
                "jurnal": (b.get("journal") or {}).get("title", ""),
                "penerbit": (b.get("journal") or {}).get("publisher", ""),
                "url": f"https://doi.org/{doi}" if doi else link,
                "sitasi": 0,
            }
        )
    return out


def main():
    # konsol Windows default cp1252; nama penulis asing sering di luar jangkauannya
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    pilih = sys.argv[1:] or list(TOPIK)
    MENTAH.mkdir(parents=True, exist_ok=True)
    for topik in pilih:
        q = TOPIK[topik]
        print(f"\n{'='*100}\n## {topik} :: {q}\n{'='*100}")
        for nama, fn in (("crossref", crossref), ("openalex", openalex), ("doaj", doaj)):
            try:
                hasil = fn(q)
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
                print(
                    f"  [{nama[:2]}] {r['tahun']} c={r['sitasi']:<5} {r['doi'] or '-':<42} "
                    f"{pen[:22]:<22} | {r['judul'][:72]}"
                )
                print(f"        {r['jurnal'][:95]}")
            time.sleep(1)


if __name__ == "__main__":
    main()
