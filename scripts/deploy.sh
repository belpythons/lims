#!/usr/bin/env bash
# ============================================================================
# Pasang build/blims.jar ke instance 8103, restart, lalu verifikasi.
#
# Restart memakai kill -9 pada PID, BUKAN systemctl restart -- akun server
# tidak punya sudo. systemd (Restart=on-failure) menyalakannya kembali.
# Jangan pernah menambahkan sudo di sini, tidak akan jalan.
# ============================================================================
set -euo pipefail
cd "$(dirname "$0")/.."
ROOT=$(pwd)

JAR_BARU="$ROOT/target/blims.war"
TUJUAN=${BLIMS_DEPLOY_TARGET:-/home/alfian/labcore/laboratory-inventory-1.0.0.jar}
# Nama unit systemd masih "xlims-*" sejak sebelum aplikasi berganti nama jadi
# BLIMS. Mengganti nama unit butuh sudo, yang tidak tersedia -- jadi dibiarkan.
SERVICE=${BLIMS_SERVICE:-xlims-8103.service}
URL=${BLIMS_HEALTH_URL:-http://localhost:8103/blims/login}
TUNGGU=${BLIMS_BOOT_WAIT:-32}

[ -f "$JAR_BARU" ] || { echo "GAGAL: $JAR_BARU tidak ada. Jalankan scripts/build.sh dulu (mvn clean package)." >&2; exit 1; }

# Peringatkan kalau ada perubahan yang belum di-commit -- supaya yang ter-deploy
# selalu bisa ditelusuri ke satu commit.
if [ -n "$(git status --porcelain 2>/dev/null)" ]; then
  echo "PERINGATAN: ada perubahan yang belum di-commit."
  echo "            Sebaiknya commit dulu supaya versi yang ter-deploy jelas asalnya."
  git status --short
  read -r -p "Lanjut deploy? [y/N] " jawab
  [ "$jawab" = "y" ] || { echo "Dibatalkan."; exit 1; }
fi

echo "[1/4] pasang jar -> $TUJUAN"
cp -f "$JAR_BARU" "$TUJUAN"

echo "[2/4] restart service $SERVICE"
PID=$(systemctl show "$SERVICE" -p MainPID --value)
if [ -z "$PID" ] || [ "$PID" = "0" ]; then
  echo "GAGAL: tidak dapat PID untuk $SERVICE." >&2
  echo "       Cek nama service: systemctl list-units --type=service | grep -i blims" >&2
  exit 1
fi
echo "      PID lama: $PID"
kill -9 "$PID"

echo "[3/4] tunggu boot (~${TUNGGU} detik)"
sleep "$TUNGGU"

echo "[4/4] verifikasi $URL"
KODE=$(curl -s -o /dev/null -w '%{http_code}' "$URL" || echo 000)
if [ "$KODE" = "200" ]; then
  echo
  echo "BERHASIL - HTTP 200. Commit yang ter-deploy: $(git rev-parse --short HEAD 2>/dev/null || echo '?')"
else
  echo
  echo "GAGAL - HTTP $KODE. Aplikasi mungkin belum selesai boot atau gagal start." >&2
  echo "        Periksa log: journalctl -u $SERVICE -n 50 --no-pager" >&2
  exit 1
fi
