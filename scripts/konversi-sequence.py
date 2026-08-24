# -*- coding: utf-8 -*-
"""IDENTITY -> SEQUENCE, mengikuti pola com.badaklng:platform (AppRole/AppMenu/AppPage/AppJob):

    @GeneratedValue(strategy=GenerationType.SEQUENCE, generator="<tabel>_seq")
    @SequenceGenerator(name="<tabel>_seq", sequenceName="SEQ_<TABEL>", allocationSize=1)

allocationSize=1 wajib: platform membuat sequence-nya INCREMENT BY 1 NOCACHE NOCYCLE,
dan Oracle 11g XE tidak punya identity column sama sekali (baru ada di 12c).

Pemakaian: python3 konversi_seq.py <akar-src-java>
"""
import os, re, sys

ROOT = sys.argv[1]
RE_GV  = re.compile(r'^(\s*)@GeneratedValue\(strategy\s*=\s*GenerationType\.IDENTITY\)\s*$')
RE_TBL = re.compile(r'@Table\(name\s*=\s*"([a-z_0-9]+)"')
IMPORT = "import javax.persistence.SequenceGenerator;"

diubah, dilewati, seqs = [], [], []
for dirpath, _, files in os.walk(ROOT):
    for fn in sorted(files):
        if not fn.endswith(".java"):
            continue
        path = os.path.join(dirpath, fn)
        with open(path, encoding="utf-8") as fh:
            src = fh.read()
        if "GenerationType.IDENTITY" not in src:
            continue
        m = RE_TBL.search(src)
        if not m:
            dilewati.append((path, "tidak ada @Table")); continue
        tbl = m.group(1)
        seq = "SEQ_" + tbl.upper()
        if len(seq) > 30:
            dilewati.append((path, "nama sequence %d karakter (batas 11g = 30)" % len(seq))); continue

        out, n = [], 0
        for line in src.split("\n"):
            g = RE_GV.match(line)
            if g:
                ind = g.group(1)
                out.append('%s@GeneratedValue(strategy=GenerationType.SEQUENCE, generator="%s_seq")' % (ind, tbl))
                out.append('%s@SequenceGenerator(name="%s_seq", sequenceName="%s", allocationSize=1)' % (ind, tbl, seq))
                n += 1
            else:
                out.append(line)
        if n != 1:
            dilewati.append((path, "%d anotasi IDENTITY cocok (diharapkan tepat 1)" % n)); continue

        if IMPORT not in src:
            idx = [i for i, l in enumerate(out) if l.startswith("import javax.persistence.")]
            if not idx:
                dilewati.append((path, "tidak ada blok import javax.persistence")); continue
            pos = next((i for i in idx if out[i] > IMPORT), idx[-1] + 1)
            out.insert(pos, IMPORT)

        with open(path, "w", encoding="utf-8") as fh:
            fh.write("\n".join(out))
        diubah.append(path); seqs.append((seq, tbl))

print("DIUBAH  : %d berkas" % len(diubah))
for p, r in dilewati:
    print("DILEWATI: %s -- %s" % (p, r))
print("SEQUENCE: %d, terpanjang %d karakter" % (len(seqs), max(len(s) for s, _ in seqs) if seqs else 0))
with open(os.path.join(os.path.dirname(ROOT.rstrip("/")), "_sequences.txt"), "w") as fh:
    for seq, tbl in sorted(seqs):
        fh.write("%s|%s\n" % (seq, tbl))
