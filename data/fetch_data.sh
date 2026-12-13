#!/usr/bin/env bash
# 重新拉取星空数据（可复现）
set -euo pipefail
BASE="$(cd "$(dirname "$0")" && pwd)"
PROXY="${PROXY:-http://127.0.0.1:17891}"

mkdir -p "$BASE/stars" "$BASE/constellations"

curl -sL -x "$PROXY" -o "$BASE/stars/hygdata_v41.csv" \
  "https://raw.githubusercontent.com/astronexus/HYG-Database/main/hyg/CURRENT/hygdata_v41.csv"

curl -sL -x "$PROXY" -o "$BASE/constellations/modern-index.json" \
  "https://raw.githubusercontent.com/Stellarium/stellarium/master/skycultures/modern/index.json"

printf '%s\n' "数据拉取完成。运行 python3 validate_data.py 校验。"
