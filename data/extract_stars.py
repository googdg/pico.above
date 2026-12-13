#!/usr/bin/env python3
"""把 HYG 星表提取为应用内可用的紧凑 JSON（M1 空间基座）。
预计算：赤道坐标 → 天球单位方向向量；B-V → 8 档星色调色板索引；
输出调色板 + 每颗星的档位索引，供 MeshInstancesResource 按档分组实例化。
"""
import csv
import json
import math
import os

BASE = os.path.dirname(os.path.abspath(__file__))
HYG = os.path.join(BASE, "stars", "hygdata_v41.csv")
OUT = os.path.join(BASE, "..", "app", "app", "src", "main", "assets", "stars")

MAG_LIMIT = 6.5  # 裸眼可见上限

# 8 档星色（蓝白 → 白 → 黄 → 橙 → 红）
PALETTE = [
    [0.62, 0.68, 1.00],
    [0.78, 0.82, 1.00],
    [0.92, 0.94, 1.00],
    [1.00, 1.00, 0.97],
    [1.00, 0.95, 0.82],
    [1.00, 0.85, 0.62],
    [1.00, 0.76, 0.48],
    [1.00, 0.65, 0.42],
]


def bv_to_index(bv):
    if bv is None:
        return 3
    if bv < -0.3:
        return 0
    if bv < -0.1:
        return 1
    if bv < 0.2:
        return 2
    if bv < 0.4:
        return 3
    if bv < 0.7:
        return 4
    if bv < 1.0:
        return 5
    if bv < 1.4:
        return 6
    return 7


def equatorial_to_xyz(ra_hours, dec_deg):
    # HYG 的 ra 列单位是小时（0-24h），先 ×15 转成度，再转弧度
    ra = math.radians(ra_hours * 15.0)
    dec = math.radians(dec_deg)
    cd = math.cos(dec)
    return (cd * math.cos(ra), math.sin(dec), cd * math.sin(ra))


def main():
    stars = []
    with open(HYG, newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            if row.get("proper") == "Sol" or not row.get("hip"):
                continue
            try:
                mag = float(row["mag"])
                ra = float(row["ra"])
                dec = float(row["dec"])
            except (TypeError, ValueError):
                continue
            if mag > MAG_LIMIT:
                continue
            try:
                ci = float(row["ci"]) if row.get("ci") else None
            except (TypeError, ValueError):
                ci = None
            x, y, z = equatorial_to_xyz(ra, dec)
            stars.append({
                "h": int(row["hip"]),
                "n": row.get("proper") or "",
                "c": row.get("con") or "",
                "x": round(x, 6),
                "y": round(y, 6),
                "z": round(z, 6),
                "m": round(mag, 3),
                "i": bv_to_index(ci),
            })

    os.makedirs(OUT, exist_ok=True)
    out_path = os.path.join(OUT, "bright_stars.json")
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump({"palette": PALETTE, "stars": stars}, f, ensure_ascii=False, separators=(",", ":"))

    print(f"提取 {len(stars)} 颗亮星 (mag<={MAG_LIMIT}) → {out_path}")
    print(f"文件大小: {os.path.getsize(out_path) / 1024:.1f} KB")


if __name__ == "__main__":
    main()
