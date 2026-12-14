#!/usr/bin/env python3
"""星座连线数据闭环校验（loop 核心 #2）。

对每条预计算线段，从「中点 + 旋转轴角 + 长度」用 Rodrigues 公式反解出线段方向，
再还原两端点，与 HYG 真实星位置逐点比对。任何一条误差超限即 FAIL。
证明：Kotlin 侧用 Quat(axis,angle) 把单位盒 X 轴转到该方向后，细长盒两端精确落在对应恒星中心。
"""
import csv
import json
import math
import os

BASE = os.path.dirname(os.path.abspath(__file__))
HYG = os.path.join(BASE, "stars", "hygdata_v41.csv")
CONS = os.path.join(BASE, "constellations", "modern-index.json")
LINES = os.path.join(BASE, "..", "app", "app", "src", "main", "assets", "stars", "constellation_lines.json")

RADIUS = 30.0
TOL = 1e-2  # 米级容差（约 0.02°，远小于连线粗细 0.10m）


def load_hyg():
    out = {}
    with open(HYG, newline="", encoding="utf-8") as f:
        for row in csv.DictReader(f):
            hip = row.get("hip")
            if not hip:
                continue
            try:
                out[int(hip)] = (float(row["ra"]), float(row["dec"]))
            except (TypeError, ValueError):
                continue
    return out


def to_xyz(ra_hours, dec_deg):
    ra = math.radians(ra_hours * 15.0)
    dec = math.radians(dec_deg)
    cd = math.cos(dec)
    return (cd * math.cos(ra) * RADIUS, math.sin(dec) * RADIUS, cd * math.sin(ra) * RADIUS)


def rotate(v, axis, angle):
    """Rodrigues：v 绕单位轴 axis 转 angle 弧度"""
    ax, ay, az = axis
    c = math.cos(angle)
    s = math.sin(angle)
    t = 1.0 - c
    # a×v
    cxv = (ay * v[2] - az * v[1], az * v[0] - ax * v[2], ax * v[1] - ay * v[0])
    # a·v
    dot = ax * v[0] + ay * v[1] + az * v[2]
    return (
        v[0] * c + cxv[0] * s + ax * dot * t,
        v[1] * c + cxv[1] * s + ay * dot * t,
        v[2] * c + cxv[2] * s + az * dot * t,
    )


def main():
    hyg = load_hyg()
    cons = {c["id"].split()[-1]: c for c in json.load(open(CONS))["constellations"]}
    lines = json.load(open(LINES))
    assert abs(lines["radius"] - RADIUS) < 1e-9, "radius 不匹配"

    segs = lines["segments"]
    print(f"线段数: {len(segs)}")
    # 1) 段数与星座折线期望一致（88 星座 / 219 折线 / 695 段）
    expected = 0
    expected_segments = []
    for cid, c in cons.items():
        for line in c["lines"]:
            for i in range(len(line) - 1):
                expected += 1
                expected_segments.append((cid, line[i], line[i + 1]))
    assert expected == len(segs), f"段数不符: {expected} != {len(segs)}"
    print(f"段数匹配 88 星座期望: {expected}")

    max_err = 0.0
    bad = 0
    for seg, (cid, h1, h2) in zip(segs, expected_segments):
        assert seg["con"] == cid, f"星座 id 错位: {seg['con']} != {cid}"
        p1 = to_xyz(*hyg[h1])
        p2 = to_xyz(*hyg[h2])
        # 反解方向
        d = rotate((1.0, 0.0, 0.0), (seg["ax"], seg["ay"], seg["az"]), seg["ang"])
        # 还原端点
        half = seg["len"] / 2.0
        q1 = (seg["mx"] - d[0] * half, seg["my"] - d[1] * half, seg["mz"] - d[2] * half)
        q2 = (seg["mx"] + d[0] * half, seg["my"] + d[1] * half, seg["mz"] + d[2] * half)
        # 两端点应与真实星位置重合（方向可能反向，允许 q1/q2 互换）
        e1 = max(abs(q1[0] - p1[0]), abs(q1[1] - p1[1]), abs(q1[2] - p1[2]))
        e2 = max(abs(q2[0] - p2[0]), abs(q2[1] - p2[1]), abs(q2[2] - p2[2]))
        e1r = max(abs(q1[0] - p2[0]), abs(q1[1] - p2[1]), abs(q1[2] - p2[2]))
        e2r = max(abs(q2[0] - p1[0]), abs(q2[1] - p1[1]), abs(q2[2] - p1[2]))
        err = min(e1 + e2, e1r + e2r)
        max_err = max(max_err, err)
        if err > TOL:
            bad += 1

    print(f"端点还原最大误差: {max_err:.6f} m（容差 {TOL} m）")
    print(f"超限线段: {bad}")
    if bad == 0:
        print("RESULT: PASS — 695 段连线端点全部落在对应恒星中心")
    else:
        print("RESULT: FAIL")
        raise SystemExit(1)


if __name__ == "__main__":
    main()
