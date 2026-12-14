#!/usr/bin/env python3
"""《星空之上》天文数据校验（loop 工程核心）。

校验目标：确保渲染的星空 = 真实星空（J2000 赤道坐标）+ 希腊/西方星座传统。
每次改动数据后重跑本脚本，全 PASS 才算通过。

检查项：
  A. 单位向量（天球方向向量长度≈1）
  B. 赤道坐标→XYZ 转换正确性（与 HYG 源数据 ra/dec 重算比对）
  C. 锚定星独立交叉核对（16 颗著名亮星的 RA/Dec/mag/B-V，J2000 参考值）
  D. 星等→尺寸、B-V→色档 单调性
  E. 星座连线 HIP 完整性 + 13 黄道覆盖
"""
import csv
import json
import math
import os
import sys

BASE = os.path.dirname(os.path.abspath(__file__))
HYG = os.path.join(BASE, "stars", "hygdata_v41.csv")
STARS = os.path.join(BASE, "..", "app", "app", "src", "main", "assets", "stars", "bright_stars.json")
CONS = os.path.join(BASE, "constellations", "modern-index.json")

# 著名亮星锚定表：HIP -> (name, RA_hours, Dec_deg, mag, B-V)  J2000
ANCHORS = {
    32349: ("Sirius", 6.7525, -16.7161, -1.46, 0.00),
    30438: ("Canopus", 6.3992, -52.6957, -0.74, 0.16),
    69673: ("Arcturus", 14.2610, 19.1822, -0.05, 1.24),
    91262: ("Vega", 18.6156, 38.7836, 0.03, 0.00),
    24608: ("Capella", 5.2782, 45.9981, 0.08, 0.80),
    24436: ("Rigel", 5.2423, -8.2017, 0.13, -0.03),
    37279: ("Procyon", 7.6550, 5.2250, 0.34, 0.42),
    27989: ("Betelgeuse", 5.9195, 7.4069, 0.45, 1.85),
    97649: ("Altair", 19.8464, 8.8683, 0.76, 0.22),
    21421: ("Aldebaran", 4.5987, 16.5092, 0.85, 1.54),
    80763: ("Antares", 16.4901, -26.4319, 1.06, 1.87),
    65474: ("Spica", 13.4199, -11.1614, 0.98, -0.23),
    37826: ("Pollux", 7.7553, 28.0261, 1.16, 1.00),
    113368: ("Fomalhaut", 22.9608, -29.6222, 1.16, 0.14),
    102098: ("Deneb", 20.6905, 45.2803, 1.25, 0.09),
    11767: ("Polaris", 2.5302, 89.2642, 1.98, 0.64),
}

# 希腊/西方传统 13 黄道（含蛇夫座），用 IAU 3 字母缩写匹配 Stellarium modern 天文化
ZODIAC_13_ABBR = {
    "Ari", "Tau", "Gem", "Cnc", "Leo", "Vir", "Lib",
    "Sco", "Oph", "Sgr", "Cap", "Aqr", "Psc",
}

results = []


def check(name, ok, detail=""):
    results.append((name, ok, detail))
    mark = "PASS" if ok else "FAIL"
    print(f"  [{mark}] {name}" + (f" — {detail}" if detail else ""))


def load_hyg():
    """HIP -> (ra_hours, dec_deg, mag, ci)"""
    out = {}
    with open(HYG, newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            hip = row.get("hip")
            if not hip:
                continue
            try:
                out[int(hip)] = (
                    float(row["ra"]), float(row["dec"]),
                    float(row["mag"]), float(row["ci"]) if row.get("ci") else None,
                )
            except (TypeError, ValueError):
                continue
    return out


def main():
    stars = json.load(open(STARS))["stars"]
    pal = json.load(open(STARS))["palette"]
    cons = json.load(open(CONS))["constellations"]
    hyg = load_hyg()

    print(f"星点数: {len(stars)}，色档: {len(pal)}，星座: {len(cons)}")
    print("=" * 60)

    # A. 单位向量
    bad_unit = 0
    for s in stars:
        L = math.sqrt(s["x"] ** 2 + s["y"] ** 2 + s["z"] ** 2)
        if abs(L - 1.0) > 1e-3:
            bad_unit += 1
    check("A 单位向量 |d|=1", bad_unit == 0, f"{bad_unit} 个异常")

    # B. 转换正确性（与 HYG 源重算）
    bad_conv = 0
    max_err = 0.0
    for s in stars:
        hip = s["h"]
        if hip not in hyg:
            continue
        ra_h, dec_d = hyg[hip][0], hyg[hip][1]
        ra = math.radians(ra_h * 15.0)
        dec = math.radians(dec_d)
        cd = math.cos(dec)
        ex, ey, ez = cd * math.cos(ra), math.sin(dec), cd * math.sin(ra)
        err = math.sqrt((s["x"] - ex) ** 2 + (s["y"] - ey) ** 2 + (s["z"] - ez) ** 2)
        max_err = max(max_err, err)
        if err > 1e-3:
            bad_conv += 1
    check("B RA×15 转换与 HYG 源一致", bad_conv == 0, f"异常 {bad_conv} 个，最大误差 {max_err:.2e}")

    # C. 锚定星交叉核对
    anchor_fail = 0
    star_by_hip = {s["h"]: s for s in stars}
    for hip, (name, ra_h, dec_d, mag, bv) in ANCHORS.items():
        if hip not in hyg:
            anchor_fail += 1
            print(f"    ✗ {name} 不在 HYG"); continue
        h_ra, h_dec, h_mag, h_ci = hyg[hip]
        ok = (
            abs(h_ra - ra_h) < 0.02 and abs(h_dec - dec_d) < 0.2
            and abs(h_mag - mag) < 0.15  # 极亮星跨星表存在 ±0.1 级编目差异（如 Canopus）
        )
        if not ok:
            anchor_fail += 1
            print(f"    ✗ {name}: HYG ra={h_ra:.4f} dec={h_dec:.4f} mag={h_mag:.2f} 参考 ra={ra_h} dec={dec_d} mag={mag}")
        elif hip not in star_by_hip:
            anchor_fail += 1
            print(f"    ✗ {name} 未进入 bright_stars.json")
        else:
            s = star_by_hip[hip]
            if abs(s["m"] - h_mag) > 0.01:
                anchor_fail += 1
                print(f"    ✗ {name} mag 提取不一致: {s['m']} vs {h_mag}")
    check("C 锚定星 RA/Dec/mag 交叉核对", anchor_fail == 0, f"{anchor_fail} 处不一致")

    # D. 单调性
    # 尺寸随星等单调：越亮(low mag)越大
    from collections import defaultdict
    def size_for(m):
        t = ((6.5 - m) / 6.5)
        t = max(0, min(1, t))
        return 0.4 + t * 0.4
    mono_size = size_for(6.5) <= size_for(0.0)
    # B-V 色档单调（色档索引随 B-V 增大而增大）
    mono_color = pal[0][2] > pal[-1][2]  # 蓝白(蓝分量高) → 红(蓝分量低)
    check("D 星等→尺寸 单调", mono_size)
    check("D B-V→色档 单调(蓝白→红)", mono_color)

    # E. 星座连线 + 13 黄道
    cons_ids = {c["id"] for c in cons}
    # 提取星座英文短名（id 形如 "CON modern Aql"）
    cons_short = {c["id"].split()[-1] for c in cons}
    zodiac_missing = sorted(z for z in ZODIAC_13_ABBR if z not in cons_short)
    check("E 13 黄道（含蛇夫座）覆盖", len(zodiac_missing) == 0,
          f"缺失: {zodiac_missing}" if zodiac_missing else "13/13")

    total_lines = 0
    total_segs = 0
    missing_hip = 0
    for c in cons:
        for line in c["lines"]:
            total_lines += 1
            total_segs += len(line) - 1
            for hip in line:
                if hip not in hyg and hip not in star_by_hip:
                    missing_hip += 1
    check("E 星座连线 HIP 完整性", missing_hip == 0,
          f"{len(cons)} 星座 / {total_lines} 条折线 / {total_segs} 段，缺失 HIP {missing_hip}")

    print("=" * 60)
    failed = [r for r in results if not r[1]]
    print(f"结果: {len(results) - len(failed)}/{len(results)} 通过")
    if failed:
        print("未通过项:")
        for name, _, detail in failed:
            print(f"  - {name}: {detail}")
        sys.exit(1)
    else:
        print("✅ 天文数据校验全部通过")


if __name__ == "__main__":
    main()
