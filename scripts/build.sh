#!/usr/bin/env bash
# Build LIMS: mvn clean package -> target/lims.war
set -euo pipefail
cd "$(dirname "$0")/.."

echo "==> mvn clean package"
mvn -B clean package "$@"

echo
echo "DONE -> target/lims.war ($(du -h target/lims.war | cut -f1))"
