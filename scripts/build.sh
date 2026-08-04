#!/usr/bin/env bash
# ============================================================================
# Build B-LIMS.
#
#   mvn clean package  ->  target/blims.war
#
# Menggantikan cara lama: javac manual terhadap folder jar lepas
# (/home/alfian/blims-deps/lib), lalu hasilnya ditempelkan ke dalam
# pristine.jar dengan `jar uf`.
#
# Kenapa diganti:
#   1. Tidak ada satu pun berkas yang menyatakan aplikasi ini bergantung pada
#      apa. Sekarang ada: pom.xml.
#   2. `jar uf` TIDAK PERNAH menghapus entri lama dari pristine.jar. Akibat
#      nyatanya: templates/blims/mps-training.html sudah dihapus dari source
#      (commit f3bbab5) tapi tetap ikut terkirim di jar produksi sampai hari
#      ini. Build Maven tidak bisa mengalami itu.
#   3. Build ini bisa dijalankan siapa pun tanpa menyiapkan folder jar dulu.
#
# Sudah diverifikasi setara dengan jar produksi: 538 dari 539 entri sama,
# selisih satu itu justru berkas mati di atas, dan seluruh 256 resource
# non-class identik byte-per-byte. 17 halaman diuji berdampingan dengan 8103:
# semuanya identik.
# ============================================================================
set -euo pipefail
cd "$(dirname "$0")/.."

JAVA_HOME_DIR=${JAVA_HOME_DIR:-/usr/lib/jvm/java-17-openjdk-amd64}
[ -x "$JAVA_HOME_DIR/bin/javac" ] || {
  echo "GAGAL: JDK 17 tidak ada di $JAVA_HOME_DIR" >&2
  echo "       Set JAVA_HOME_DIR ke lokasi JDK 17." >&2
  exit 1
}

echo "==> mvn clean package (JDK 17)"
JAVA_HOME="$JAVA_HOME_DIR" mvn -B clean package "$@"

echo
echo "SELESAI -> target/blims.war ($(du -h target/blims.war | cut -f1))"
echo "Deploy dengan: bash scripts/deploy.sh"
