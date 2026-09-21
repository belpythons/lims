#!/bin/bash
# Buka shell SQL*Plus ke schema Oracle BLIMS (XE 11.2, produksi 8103).
#
# Pindah ke sini 27 Agu 2026 dari /home/alfian/blims-oracle/bin/ mengikuti aturan
# "semua milik B-LIMS ada di dalam B-LIMS". Kredensialnya ikut pindah ke
# ../config/oracle.properties -- SENGAJA di luar git (lihat .gitignore: /config/).
#
# Pakai:  bash /home/alfian/B-LIMS/scripts/sqlblims.sh            (interaktif)
#         bash /home/alfian/B-LIMS/scripts/sqlblims.sh @kueri.sql (jalankan berkas)
set -e
AKAR="$(cd "$(dirname "$0")/.." && pwd)"
KONFIG="$AKAR/config/oracle.properties"

if [ ! -r "$KONFIG" ]; then
  echo "sqlblims: kredensial tidak ditemukan di $KONFIG" >&2
  echo "sqlblims: berkas ini sengaja di luar git; salin dari backup atau buat ulang." >&2
  exit 1
fi

export ORACLE_HOME=/u01/app/oracle/product/11.2.0/xe
export PATH=$ORACLE_HOME/bin:$PATH
export ORACLE_SID=XE
export LD_LIBRARY_PATH=$ORACLE_HOME/lib
. "$KONFIG"
exec sqlplus -S "$BLIMS_ORA_USER/$BLIMS_ORA_PW@localhost:1521/XE" "$@"
