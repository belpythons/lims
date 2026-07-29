#!/usr/bin/env bash
# ============================================================================
# Build BLIMS dari source di repo ini.
#
#   src/main/java       -> di-compile
#   src/main/resources  -> disalin apa adanya
#   hasil               -> build/blims.jar
#
# Menggantikan blims-work-lama/build.sh yang lama. Bedanya: source diambil dari
# repo git (bukan folder hasil decompile), dan tidak ada langkah backup manual
# -- riwayat git yang menggantikannya.
# ============================================================================
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT=$(pwd)

JAVA_HOME_DIR=${JAVA_HOME_DIR:-/usr/lib/jvm/java-17-openjdk-amd64}
JAVAC="$JAVA_HOME_DIR/bin/javac"
JAR="$JAVA_HOME_DIR/bin/jar"

# Berkas besar yang tidak disimpan di git (lihat docs/DEPLOY.md)
LIB_DIR=${BLIMS_LIB_DIR:-/home/alfian/blims-deps/lib}
PRISTINE=${BLIMS_PRISTINE_JAR:-/home/alfian/blims-deps/pristine.jar}

OUT="$ROOT/build"
CLASSES="$OUT/classes"
STAGE="$OUT/stage"

# --- prasyarat ---------------------------------------------------------------
[ -x "$JAVAC" ]     || { echo "GAGAL: javac tidak ada di $JAVAC" >&2; exit 1; }
[ -d "$LIB_DIR" ]   || { echo "GAGAL: folder dependency tidak ada: $LIB_DIR
       Set BLIMS_LIB_DIR, atau lihat docs/DEPLOY.md" >&2; exit 1; }
[ -f "$PRISTINE" ]  || { echo "GAGAL: jar dasar tidak ada: $PRISTINE
       Set BLIMS_PRISTINE_JAR, atau lihat docs/DEPLOY.md" >&2; exit 1; }

echo "[1/3] compile src/main/java"
rm -rf "$CLASSES" && mkdir -p "$CLASSES"
find src/main/java -name '*.java' > "$OUT/sources.txt"
echo "      $(wc -l < "$OUT/sources.txt") berkas .java"
"$JAVAC" -encoding UTF-8 -proc:none -parameters -nowarn \
         -cp "$LIB_DIR/*" -d "$CLASSES" "@$OUT/sources.txt"

echo "[2/3] gabung resources"
rm -rf "$STAGE" && mkdir -p "$STAGE/BOOT-INF/classes"
cp -r "$CLASSES/." "$STAGE/BOOT-INF/classes/"
( cd src/main/resources && find . -type f -print0 \
    | cpio -0 -pdm --quiet "$STAGE/BOOT-INF/classes/" )

echo "[3/3] rakit jar"
cp -f "$PRISTINE" "$OUT/blims.jar"
( cd "$STAGE" && "$JAR" uf "$OUT/blims.jar" . )

echo
echo "SELESAI -> build/blims.jar ($(du -h "$OUT/blims.jar" | cut -f1))"
echo "Deploy dengan: bash scripts/deploy.sh"
