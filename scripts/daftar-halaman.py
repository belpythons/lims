#!/usr/bin/env python3
"""Daftar URL halaman BLIMS, diambil langsung dari anotasi controller.

Dipakai untuk menyiapkan baris app_page pada Tahap 2c. Sengaja membaca kode,
BUKAN mengarang daftar halaman.

Pakai:  python3 scripts/daftar-halaman.py [src/main/java]
Keluaran: satu baris per (method HTTP, URL), diurutkan.
"""
import os
import re
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "src/main/java"

CLASS_MAP = re.compile(r'@RequestMapping\s*\(\s*(?:value\s*=\s*)?\{?\s*"([^"]*)"')
METHOD_MAP = re.compile(
    r'@(Get|Post|Put|Delete|Patch|Request)Mapping\s*\(?\s*(?:value\s*=\s*)?\{?\s*"?([^",)}\s]*)"?')

rows = []
for dirpath, _dirs, files in os.walk(ROOT):
    for fn in files:
        if not fn.endswith("Controller.java"):
            continue
        path = os.path.join(dirpath, fn)
        with open(path, encoding="utf-8", errors="replace") as fh:
            src = fh.read()

        # Awalan kelas: @RequestMapping pertama yang muncul SEBELUM deklarasi class
        head = src.split("public class")[0]
        m = CLASS_MAP.search(head)
        base = m.group(1) if m else ""

        for mm in METHOD_MAP.finditer(src.split("public class", 1)[-1]):
            verb, url = mm.group(1).upper(), mm.group(2)
            if verb == "REQUEST":
                verb = "ANY"
            if url.startswith("@") or url in ("", "produces", "consumes", "method"):
                url = ""
            full = (base + url) if url.startswith("/") or url == "" else base + "/" + url
            full = full.replace("//", "/") or "/"
            rows.append((full, verb, fn.replace(".java", "")))

for full, verb, cls in sorted(set(rows)):
    print("%-55s %-6s %s" % (full, verb, cls))
print("\n%d pemetaan unik" % len(set(rows)), file=sys.stderr)
