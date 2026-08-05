#!/usr/bin/env python3
"""Daftar URL halaman BLIMS, diambil langsung dari anotasi controller.

Dipakai untuk menyiapkan baris app_page pada Tahap 2c. Sengaja membaca kode,
BUKAN mengarang daftar halaman.

Pakai:  python3 scripts/daftar-halaman.py [src/main/java]
Keluaran: satu baris per (URL, method HTTP, controller), diurutkan.
"""
import os
import re
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else "src/main/java"

# @XMapping, dengan atau tanpa tanda kurung. Isi kurungnya diambil apa adanya
# lalu string pertama di dalamnya dipakai sebagai path.
MAPPING = re.compile(
    r'@(Get|Post|Put|Delete|Patch|Request)Mapping\b(?:\s*\(((?:[^()"]|"[^"]*")*)\))?')
FIRST_STRING = re.compile(r'"([^"]*)"')

rows = []
for dirpath, _dirs, files in os.walk(ROOT):
    for fn in sorted(files):
        if not fn.endswith("Controller.java"):
            continue
        with open(os.path.join(dirpath, fn), encoding="utf-8", errors="replace") as fh:
            src = fh.read()

        head, _sep, body = src.partition("public class")
        # Awalan kelas = @RequestMapping yang muncul sebelum deklarasi class
        base = ""
        m = MAPPING.search(head)
        if m and m.group(2):
            sm = FIRST_STRING.search(m.group(2))
            if sm:
                base = sm.group(1)

        for mm in MAPPING.finditer(body):
            verb = mm.group(1).upper()
            verb = "ANY" if verb == "REQUEST" else verb
            path = ""
            if mm.group(2):
                sm = FIRST_STRING.search(mm.group(2))
                if sm:
                    path = sm.group(1)
            if path and not path.startswith("/"):
                path = "/" + path
            full = (base + path) or "/"
            while "//" in full:
                full = full.replace("//", "/")
            if len(full) > 1 and full.endswith("/"):
                full = full[:-1]
            rows.append((full, verb, fn[:-5]))

uniq = sorted(set(rows))
for full, verb, cls in uniq:
    print("%-58s %-6s %s" % (full, verb, cls))
print("\n%d pemetaan unik dari %d controller"
      % (len(uniq), len({r[2] for r in uniq})), file=sys.stderr)
