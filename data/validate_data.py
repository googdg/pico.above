#!/usr/bin/env python3
"""《星空之上》数据校验脚本（M0）
校验 HYG 星表与 Stellarium 星座数据，输出可验收的数据质量摘要。
"""
import csv
import json
import os
from collections import Counter

BASE = os.path.dirname(os.path.abspath(__file__))

# 黄道 13 星座（含蛇夫座）标准 IAU 三字母缩写
ZODIAC = ["Ari", "Tau", "Gem", "Cnc", "Leo", "Vir", "Lib",
          "Sco", "Oph", "Sgr", "Cap", "Aqr", "Psc"]


def validate_stars():
    path = os.path.join(BASE, "stars", "hygdata_v41.csv")
    total = 0
    bright = 0
    named = 0
    bsc = 0
    cons = Counter()
    hip_set = set()
    with open(path, newline="", encoding="utf-8") as f:
        reader = csv.DictReader(f)
        for row in reader:
            total += 1
            if row.get("hip"):
                hip_set.add(int(row["hip"]))
            if row.get("proper"):
                named += 1
            if row.get("hr"):
                bsc += 1
            mag = row.get("mag")
            if mag:
                try:
                    if float(mag) <= 6.5:
                        bright += 1
                except ValueError:
                    pass
            if row.get("con"):
                cons[row["con"]] += 1

    print("[HYG 星表]")
    print(f"  总星数: {total}")
    print(f"  BSC 亮星 (hr 非空): {bsc}")
    print(f"  亮星 (mag<=6.5): {bright}")
    print(f"  有专名星 (如 Antares): {named}")
    print(f"  星座缩写数: {len(cons)}")
    return hip_set, cons


def validate_constellations(hip_set):
    path = os.path.join(BASE, "constellations", "modern-index.json")
    with open(path, encoding="utf-8") as f:
        data = json.load(f)

    cons = data.get("constellations", [])
    edges = data.get("edges", [])

    used_hips = set()
    seg_count = 0
    for c in cons:
        for line in c.get("lines", []):
            used_hips.update(line)
            if len(line) >= 2:
                seg_count += len(line) - 1

    missing = used_hips - hip_set

    print("[星座数据 Stellarium]")
    print(f"  星座数: {len(cons)} (应为 88)")
    print(f"  连线端点 HIP 数: {len(used_hips)}")
    print(f"  线段数: {seg_count}")
    print(f"  连线 HIP 不在 HYG 中的数量: {len(missing)}")
    print(f"  IAU 边界边数: {len(edges)}")
    print(f"  边界 epoch: {data.get('edges_epoch')} / source: {data.get('edges_source')}")


def main():
    hip_set, cons = validate_stars()
    validate_constellations(hip_set)
    missing_z = [z for z in ZODIAC if z not in cons]
    print("[黄道 13 星座]")
    print(f"  缺失: {missing_z if missing_z else '无，全部覆盖'}")


if __name__ == "__main__":
    main()
